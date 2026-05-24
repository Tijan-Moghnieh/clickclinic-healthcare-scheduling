package com.clickclinic.medicalrecord;

import com.clickclinic.medicalrecord.MedicalRecordDtos.CreateMedicalRecordRequest;
import com.clickclinic.medicalrecord.MedicalRecordDtos.MedicalRecordResponse;
import com.clickclinic.user.Role;
import com.clickclinic.user.User;
import com.clickclinic.user.UserRepository;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MedicalRecordService {
    private final MedicalRecordRepository medicalRecordRepository;
    private final UserRepository userRepository;

    public MedicalRecordService(MedicalRecordRepository medicalRecordRepository, UserRepository userRepository) {
        this.medicalRecordRepository = medicalRecordRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public MedicalRecordResponse create(CreateMedicalRecordRequest request, User doctor) {
        if (doctor.getRole() != Role.DOCTOR && doctor.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only doctors can create medical records");
        }

        User patient = userRepository.findById(request.patientId())
                .filter(user -> user.getRole() == Role.PATIENT)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found"));

        MedicalRecord record = new MedicalRecord();
        record.setPatient(patient);
        record.setDoctor(doctor);
        record.setDiagnosis(request.diagnosis());
        record.setTreatment(request.treatment());
        record.setNotes(request.notes());
        return MedicalRecordResponse.from(medicalRecordRepository.save(record));
    }

    @Transactional(readOnly = true)
    public List<MedicalRecordResponse> byPatient(Long patientId, User user) {
        boolean allowed = user.getRole() == Role.ADMIN
                || user.getRole() == Role.DOCTOR
                || (user.getRole() == Role.PATIENT && user.getId().equals(patientId));
        if (!allowed) {
            throw new AccessDeniedException("You cannot view these medical records");
        }
        return medicalRecordRepository.findByPatientIdOrderByCreatedAtDesc(patientId)
                .stream()
                .map(MedicalRecordResponse::from)
                .toList();
    }
}
