package com.clickclinic.appointment;

import com.clickclinic.appointment.AppointmentDtos.AppointmentResponse;
import com.clickclinic.appointment.AppointmentDtos.BookAppointmentRequest;
import com.clickclinic.user.User;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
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
@RequestMapping("/api/appointments")
public class AppointmentController {
    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    @PreAuthorize("hasRole('PATIENT')")
    public AppointmentResponse book(@Valid @RequestBody BookAppointmentRequest request, @AuthenticationPrincipal User user) {
        return appointmentService.book(request, user);
    }

    @GetMapping("/me")
    public List<AppointmentResponse> mine(@AuthenticationPrincipal User user) {
        return appointmentService.mine(user);
    }

    @GetMapping("/nurse/queue")
    @PreAuthorize("hasAnyRole('NURSE','ADMIN')")
    public List<AppointmentResponse> nurseQueue(@AuthenticationPrincipal User user) {
        return appointmentService.nurseQueue(user);
    }

    @PatchMapping("/{id}/cancel")
    public AppointmentResponse cancel(@PathVariable Long id, @AuthenticationPrincipal User user) {
        return appointmentService.cancel(id, user);
    }

    @PatchMapping("/{id}/check-in")
    @PreAuthorize("hasAnyRole('NURSE','ADMIN')")
    public AppointmentResponse checkIn(@PathVariable Long id, @AuthenticationPrincipal User user) {
        return appointmentService.checkIn(id, user);
    }

    @PatchMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('DOCTOR','ADMIN')")
    public AppointmentResponse complete(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body, @AuthenticationPrincipal User user) {
        String notes = body == null ? null : body.get("notes");
        return appointmentService.complete(id, notes, user);
    }
}
