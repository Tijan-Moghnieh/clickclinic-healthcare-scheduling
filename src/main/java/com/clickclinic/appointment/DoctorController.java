package com.clickclinic.appointment;

import com.clickclinic.appointment.AppointmentDtos.AddAvailabilityRequest;
import com.clickclinic.appointment.AppointmentDtos.AvailabilityResponse;
import com.clickclinic.appointment.AppointmentDtos.ToggleAvailabilityRequest;
import com.clickclinic.user.User;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {
    private final AppointmentService appointmentService;

    public DoctorController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping("/availability")
    @PreAuthorize("hasRole('DOCTOR')")
    public List<AvailabilityResponse> addAvailability(@Valid @RequestBody AddAvailabilityRequest request, @AuthenticationPrincipal User doctor) {
        return appointmentService.addAvailability(request, doctor);
    }

    @PostMapping("/availability/slot")
    @PreAuthorize("hasRole('DOCTOR')")
    public AvailabilityResponse addAvailabilitySlot(@Valid @RequestBody ToggleAvailabilityRequest request, @AuthenticationPrincipal User doctor) {
        return appointmentService.addAvailabilitySlot(request, doctor);
    }

    @DeleteMapping("/availability/slot")
    @PreAuthorize("hasRole('DOCTOR')")
    public void removeAvailabilitySlot(@Valid @RequestBody ToggleAvailabilityRequest request, @AuthenticationPrincipal User doctor) {
        appointmentService.removeAvailabilitySlot(request, doctor);
    }

    @GetMapping("/{doctorId}/availability")
    public List<AvailabilityResponse> availability(
            @PathVariable Long doctorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return appointmentService.availability(doctorId, date);
    }

    @GetMapping("/availability")
    public List<AvailabilityResponse> availabilityByDate(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return appointmentService.availabilityByDate(date);
    }
}
