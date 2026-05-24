package com.clickclinic.notification;

import com.clickclinic.appointment.Appointment;
import com.clickclinic.appointment.AppointmentRepository;
import com.clickclinic.notification.NotificationDtos.NotificationResponse;
import com.clickclinic.notification.NotificationDtos.SendNotificationRequest;
import com.clickclinic.user.Role;
import com.clickclinic.user.User;
import com.clickclinic.user.UserRepository;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            AppointmentRepository appointmentRepository
    ) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
    }

    public void appointmentBooked(Appointment appointment) {
        create(appointment.getDoctor(), appointment, "New appointment with " + appointment.getPatient().getName());
        create(appointment.getPatient(), appointment, "Appointment confirmed with Dr. " + appointment.getDoctor().getName());
        if (appointment.getNurse() != null) {
            create(appointment.getNurse(), appointment, "You were assigned to assist " + appointment.getPatient().getName());
        }
    }

    public void appointmentCancelled(Appointment appointment) {
        create(appointment.getDoctor(), appointment, "Appointment cancelled with " + appointment.getPatient().getName());
        create(appointment.getPatient(), appointment, "Your appointment with Dr. " + appointment.getDoctor().getName() + " was cancelled");
        if (appointment.getNurse() != null) {
            create(appointment.getNurse(), appointment, "Assigned appointment was cancelled");
        }
    }

    public void patientCheckedIn(Appointment appointment) {
        create(appointment.getDoctor(), appointment, appointment.getPatient().getName() + " has checked in");
    }

    public void appointmentCompleted(Appointment appointment) {
        create(appointment.getPatient(), appointment, "Your appointment with Dr. " + appointment.getDoctor().getName() + " is complete");
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> mine(User user) {
        return notificationRepository.findByUserOrderByCreatedAtDesc(user)
                .stream()
                .map(NotificationResponse::from)
                .toList();
    }

    @Transactional
    public NotificationResponse markRead(Long id, User user) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found"));
        if (!notification.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You can only update your own notifications");
        }
        notification.setRead(true);
        return NotificationResponse.from(notification);
    }

    @Transactional
    public NotificationResponse send(SendNotificationRequest request, User sender) {
        if (sender.getRole() != Role.NURSE && sender.getRole() != Role.DOCTOR && sender.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only clinical staff can send notifications");
        }
        User recipient = userRepository.findById(request.recipientId())
                .orElseThrow(() -> new IllegalArgumentException("Recipient not found"));
        Appointment appointment = request.appointmentId() == null ? null : appointmentRepository.findById(request.appointmentId())
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found"));
        String senderLabel = sender.getRole() == Role.NURSE ? "Nurse " + sender.getName() : "Dr. " + sender.getName();
        return NotificationResponse.from(create(recipient, appointment, senderLabel + ": " + request.message()));
    }

    private Notification create(User recipient, Appointment appointment, String message) {
        Notification notification = new Notification();
        notification.setUser(recipient);
        notification.setAppointment(appointment);
        notification.setMessage(message);
        return notificationRepository.save(notification);
    }
}
