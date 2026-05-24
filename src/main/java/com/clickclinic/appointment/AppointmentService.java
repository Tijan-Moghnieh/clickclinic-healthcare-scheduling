package com.clickclinic.appointment;

import com.clickclinic.appointment.AppointmentDtos.AddAvailabilityRequest;
import com.clickclinic.appointment.AppointmentDtos.AppointmentResponse;
import com.clickclinic.appointment.AppointmentDtos.AvailabilityResponse;
import com.clickclinic.appointment.AppointmentDtos.BookAppointmentRequest;
import com.clickclinic.appointment.AppointmentDtos.ToggleAvailabilityRequest;
import com.clickclinic.notification.NotificationService;
import com.clickclinic.user.Role;
import com.clickclinic.user.User;
import com.clickclinic.user.UserRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentService {
    private final AppointmentRepository appointmentRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            DoctorAvailabilityRepository availabilityRepository,
            UserRepository userRepository,
            NotificationService notificationService
    ) {
        this.appointmentRepository = appointmentRepository;
        this.availabilityRepository = availabilityRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public AppointmentResponse book(BookAppointmentRequest request, User patient) {
        if (patient.getRole() != Role.PATIENT) {
            throw new AccessDeniedException("Only patients can book appointments");
        }

        User doctor = userRepository.findById(request.doctorId())
                .filter(user -> user.getRole() == Role.DOCTOR)
                .orElseThrow(() -> new IllegalArgumentException("Doctor not found"));
        User nurse = request.nurseId() == null ? null : userRepository.findById(request.nurseId())
                .filter(user -> user.getRole() == Role.NURSE)
                .orElseThrow(() -> new IllegalArgumentException("Nurse not found"));

        DoctorAvailability availability = availabilityRepository.findByDoctorAndDateAndStartTime(doctor, request.date(), request.time())
                .filter(DoctorAvailability::isAvailable)
                .orElseThrow(() -> new IllegalArgumentException("Selected doctor is not available at that time"));

        boolean booked = appointmentRepository.existsByDoctorAndAppointmentDateAndAppointmentTimeAndStatusNot(
                doctor,
                request.date(),
                request.time(),
                AppointmentStatus.CANCELLED
        );
        if (booked) {
            throw new IllegalArgumentException("This appointment slot is already booked");
        }

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setNurse(nurse);
        appointment.setAppointmentDate(request.date());
        appointment.setAppointmentTime(request.time());
        appointment.setDurationMinutes(request.durationMinutes() == null ? 30 : request.durationMinutes());
        appointment.setReason(request.reason());

        availability.setAvailable(false);
        Appointment saved = appointmentRepository.save(appointment);
        notificationService.appointmentBooked(saved);
        return AppointmentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> mine(User user) {
        List<Appointment> appointments = switch (user.getRole()) {
            case PATIENT -> appointmentRepository.findByPatientOrderByAppointmentDateAscAppointmentTimeAsc(user);
            case DOCTOR -> appointmentRepository.findByDoctorOrderByAppointmentDateAscAppointmentTimeAsc(user);
            case NURSE -> appointmentRepository.findByNurseOrderByAppointmentDateAscAppointmentTimeAsc(user);
            case ADMIN -> appointmentRepository.findAll();
        };
        return appointments.stream().map(AppointmentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> nurseQueue(User nurse) {
        if (nurse.getRole() != Role.NURSE && nurse.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only nurses can view the patient queue");
        }
        return appointmentRepository.findByStatusNotOrderByAppointmentDateAscAppointmentTimeAsc(AppointmentStatus.CANCELLED)
                .stream()
                .map(AppointmentResponse::from)
                .toList();
    }

    @Transactional
    public AppointmentResponse cancel(Long id, User user) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found"));
        ensureParticipantOrAdmin(appointment, user);
        appointment.setStatus(AppointmentStatus.CANCELLED);
        availabilityRepository.findByDoctorAndDateAndStartTime(
                appointment.getDoctor(),
                appointment.getAppointmentDate(),
                appointment.getAppointmentTime()
        ).ifPresent(slot -> slot.setAvailable(true));
        notificationService.appointmentCancelled(appointment);
        return AppointmentResponse.from(appointment);
    }

    @Transactional
    public AppointmentResponse checkIn(Long id, User user) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found"));
        if (user.getRole() != Role.NURSE && user.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only nurses can check in patients");
        }
        if (appointment.getNurse() == null && user.getRole() == Role.NURSE) {
            appointment.setNurse(user);
        }
        appointment.setStatus(AppointmentStatus.CHECKED_IN);
        appointment.setCheckedInAt(Instant.now());
        notificationService.patientCheckedIn(appointment);
        return AppointmentResponse.from(appointment);
    }

    @Transactional
    public AppointmentResponse complete(Long id, String notes, User doctor) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found"));
        if (doctor.getRole() != Role.ADMIN && !appointment.getDoctor().getId().equals(doctor.getId())) {
            throw new AccessDeniedException("Only the assigned doctor can complete this appointment");
        }
        appointment.setStatus(AppointmentStatus.COMPLETED);
        appointment.setNotes(notes);
        notificationService.appointmentCompleted(appointment);
        return AppointmentResponse.from(appointment);
    }

    @Transactional
    public List<AvailabilityResponse> addAvailability(AddAvailabilityRequest request, User doctor) {
        if (doctor == null) {
            throw new AccessDeniedException("Please log in again before adding availability");
        }
        if (doctor.getRole() != Role.DOCTOR) {
            throw new AccessDeniedException("Only doctors can add availability");
        }
        if (!request.endTime().isAfter(request.startTime())) {
            throw new IllegalArgumentException("End time must be after start time");
        }
        if (request.startTime().plusMinutes(30).isAfter(request.endTime())) {
            throw new IllegalArgumentException("Availability must be at least 30 minutes");
        }

        List<AvailabilityResponse> slots = new ArrayList<>();
        LocalTime slotStart = request.startTime();
        while (!slotStart.plusMinutes(30).isAfter(request.endTime())) {
            LocalTime slotEnd = slotStart.plusMinutes(30);
            DoctorAvailability availability = availabilityRepository
                    .findByDoctorAndDateAndStartTime(doctor, request.date(), slotStart)
                    .orElseGet(DoctorAvailability::new);
            if (availability.getDoctor() == null) {
                availability.setDoctor(doctor);
                availability.setDate(request.date());
                availability.setStartTime(slotStart);
            }
            availability.setEndTime(slotEnd);
            availability.setAvailable(true);
            slots.add(AvailabilityResponse.from(availabilityRepository.save(availability)));
            slotStart = slotEnd;
        }
        return slots;
    }

    @Transactional(readOnly = true)
    public List<AvailabilityResponse> availability(Long doctorId, LocalDate date) {
        return availabilityRepository.findByDoctorIdAndDateAndAvailableTrueOrderByStartTimeAsc(doctorId, date)
                .stream()
                .map(AvailabilityResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AvailabilityResponse> availabilityByDate(LocalDate date) {
        return availabilityRepository.findByDateAndAvailableTrueOrderByStartTimeAsc(date)
                .stream()
                .map(AvailabilityResponse::from)
                .toList();
    }

    @Transactional
    public AvailabilityResponse addAvailabilitySlot(ToggleAvailabilityRequest request, User doctor) {
        ensureDoctor(doctor);
        DoctorAvailability availability = availabilityRepository
                .findByDoctorAndDateAndStartTime(doctor, request.date(), request.time())
                .orElseGet(DoctorAvailability::new);
        if (availability.getDoctor() == null) {
            availability.setDoctor(doctor);
            availability.setDate(request.date());
            availability.setStartTime(request.time());
        }
        availability.setEndTime(request.time().plusMinutes(30));
        availability.setAvailable(true);
        return AvailabilityResponse.from(availabilityRepository.save(availability));
    }

    @Transactional
    public void removeAvailabilitySlot(ToggleAvailabilityRequest request, User doctor) {
        ensureDoctor(doctor);
        DoctorAvailability availability = availabilityRepository
                .findByDoctorAndDateAndStartTime(doctor, request.date(), request.time())
                .orElseThrow(() -> new IllegalArgumentException("Availability slot not found"));
        if (!availability.isAvailable()) {
            throw new IllegalArgumentException("Booked slots cannot be removed");
        }
        availabilityRepository.delete(availability);
    }

    private void ensureParticipantOrAdmin(Appointment appointment, User user) {
        boolean participant = appointment.getPatient().getId().equals(user.getId())
                || appointment.getDoctor().getId().equals(user.getId())
                || (appointment.getNurse() != null && appointment.getNurse().getId().equals(user.getId()));
        if (user.getRole() != Role.ADMIN && !participant) {
            throw new AccessDeniedException("You can only manage appointments assigned to you");
        }
    }

    private void ensureDoctor(User doctor) {
        if (doctor == null) {
            throw new AccessDeniedException("Please log in again before changing availability");
        }
        if (doctor.getRole() != Role.DOCTOR) {
            throw new AccessDeniedException("Only doctors can change availability");
        }
    }
}
