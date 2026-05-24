package com.clickclinic.appointment;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public final class AppointmentDtos {
    private AppointmentDtos() {
    }

    public record BookAppointmentRequest(
            @NotNull Long doctorId,
            Long nurseId,
            @NotNull @FutureOrPresent LocalDate date,
            @NotNull LocalTime time,
            @Positive Integer durationMinutes,
            String reason
    ) {
    }

    public record AddAvailabilityRequest(
            @NotNull @FutureOrPresent LocalDate date,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime
    ) {
    }

    public record ToggleAvailabilityRequest(
            @NotNull @FutureOrPresent LocalDate date,
            @NotNull LocalTime time
    ) {
    }

    public record AppointmentResponse(
            Long id,
            Long patientId,
            String patientName,
            Long doctorId,
            String doctorName,
            Long nurseId,
            String nurseName,
            LocalDate date,
            LocalTime time,
            Integer durationMinutes,
            AppointmentStatus status,
            String reason,
            String notes,
            Instant checkedInAt,
            Instant createdAt
    ) {
        static AppointmentResponse from(Appointment appointment) {
            return new AppointmentResponse(
                    appointment.getId(),
                    appointment.getPatient().getId(),
                    appointment.getPatient().getName(),
                    appointment.getDoctor().getId(),
                    appointment.getDoctor().getName(),
                    appointment.getNurse() == null ? null : appointment.getNurse().getId(),
                    appointment.getNurse() == null ? null : appointment.getNurse().getName(),
                    appointment.getAppointmentDate(),
                    appointment.getAppointmentTime(),
                    appointment.getDurationMinutes(),
                    appointment.getStatus(),
                    appointment.getReason(),
                    appointment.getNotes(),
                    appointment.getCheckedInAt(),
                    appointment.getCreatedAt()
            );
        }
    }

    public record AvailabilityResponse(Long id, Long doctorId, LocalDate date, LocalTime startTime, LocalTime endTime, boolean available) {
        static AvailabilityResponse from(DoctorAvailability availability) {
            return new AvailabilityResponse(
                    availability.getId(),
                    availability.getDoctor().getId(),
                    availability.getDate(),
                    availability.getStartTime(),
                    availability.getEndTime(),
                    availability.isAvailable()
            );
        }
    }
}
