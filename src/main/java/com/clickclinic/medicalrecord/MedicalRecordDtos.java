package com.clickclinic.medicalrecord;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public final class MedicalRecordDtos {
    private MedicalRecordDtos() {
    }

    public record CreateMedicalRecordRequest(
            @NotNull Long patientId,
            String diagnosis,
            String treatment,
            String notes
    ) {
    }

    public record MedicalRecordResponse(
            Long id,
            Long patientId,
            String patientName,
            Long doctorId,
            String doctorName,
            String diagnosis,
            String treatment,
            String notes,
            Instant createdAt
    ) {
        static MedicalRecordResponse from(MedicalRecord record) {
            return new MedicalRecordResponse(
                    record.getId(),
                    record.getPatient().getId(),
                    record.getPatient().getName(),
                    record.getDoctor().getId(),
                    record.getDoctor().getName(),
                    record.getDiagnosis(),
                    record.getTreatment(),
                    record.getNotes(),
                    record.getCreatedAt()
            );
        }
    }
}
