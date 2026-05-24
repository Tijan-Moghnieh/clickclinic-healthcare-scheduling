package com.clickclinic.notification;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public final class NotificationDtos {
    private NotificationDtos() {
    }

    public record NotificationResponse(Long id, Long appointmentId, String message, boolean read, Instant createdAt) {
        static NotificationResponse from(Notification notification) {
            return new NotificationResponse(
                    notification.getId(),
                    notification.getAppointment() == null ? null : notification.getAppointment().getId(),
                    notification.getMessage(),
                    notification.isRead(),
                    notification.getCreatedAt()
            );
        }
    }

    public record SendNotificationRequest(@NotNull Long recipientId, Long appointmentId, @NotBlank String message) {
    }
}
