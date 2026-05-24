package com.clickclinic.notification;

import com.clickclinic.notification.NotificationDtos.NotificationResponse;
import com.clickclinic.notification.NotificationDtos.SendNotificationRequest;
import com.clickclinic.user.User;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/me")
    public List<NotificationResponse> mine(@AuthenticationPrincipal User user) {
        return notificationService.mine(user);
    }

    @PatchMapping("/{id}/read")
    public NotificationResponse markRead(@PathVariable Long id, @AuthenticationPrincipal User user) {
        return notificationService.markRead(id, user);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('NURSE','DOCTOR','ADMIN')")
    public NotificationResponse send(@Valid @RequestBody SendNotificationRequest request, @AuthenticationPrincipal User user) {
        return notificationService.send(request, user);
    }
}
