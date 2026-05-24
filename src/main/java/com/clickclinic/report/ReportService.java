package com.clickclinic.report;

import com.clickclinic.appointment.Appointment;
import com.clickclinic.appointment.AppointmentRepository;
import com.clickclinic.appointment.AppointmentStatus;
import com.clickclinic.report.ReportDtos.DoctorReportResponse;
import com.clickclinic.user.Role;
import com.clickclinic.user.User;
import java.time.LocalDate;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {
    private final AppointmentRepository appointmentRepository;

    public ReportService(AppointmentRepository appointmentRepository) {
        this.appointmentRepository = appointmentRepository;
    }

    @Transactional(readOnly = true)
    public DoctorReportResponse doctorReport(User doctor) {
        if (doctor == null || doctor.getRole() != Role.DOCTOR) {
            throw new AccessDeniedException("Only doctors can view this report");
        }

        List<Appointment> appointments = appointmentRepository.findByDoctorOrderByAppointmentDateAscAppointmentTimeAsc(doctor);
        LocalDate today = LocalDate.now();
        return new DoctorReportResponse(
                appointments.size(),
                countStatus(appointments, AppointmentStatus.SCHEDULED),
                countStatus(appointments, AppointmentStatus.CHECKED_IN),
                countStatus(appointments, AppointmentStatus.COMPLETED),
                countStatus(appointments, AppointmentStatus.CANCELLED),
                appointments.stream()
                        .filter(appointment -> appointment.getStatus() != AppointmentStatus.CANCELLED)
                        .filter(appointment -> !appointment.getAppointmentDate().isBefore(today))
                        .count(),
                appointments.stream()
                        .map(appointment -> appointment.getPatient().getId())
                        .distinct()
                        .count()
        );
    }

    private long countStatus(List<Appointment> appointments, AppointmentStatus status) {
        return appointments.stream()
                .filter(appointment -> appointment.getStatus() == status)
                .count();
    }
}
