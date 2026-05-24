package com.clickclinic.medicalrecord;

import com.clickclinic.medicalrecord.MedicalRecordDtos.CreateMedicalRecordRequest;
import com.clickclinic.medicalrecord.MedicalRecordDtos.MedicalRecordResponse;
import com.clickclinic.user.User;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/medical-records")
public class MedicalRecordController {
    private final MedicalRecordService medicalRecordService;

    public MedicalRecordController(MedicalRecordService medicalRecordService) {
        this.medicalRecordService = medicalRecordService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('DOCTOR','ADMIN')")
    public MedicalRecordResponse create(@Valid @RequestBody CreateMedicalRecordRequest request, @AuthenticationPrincipal User user) {
        return medicalRecordService.create(request, user);
    }

    @GetMapping("/patient/{patientId}")
    public List<MedicalRecordResponse> byPatient(@PathVariable Long patientId, @AuthenticationPrincipal User user) {
        return medicalRecordService.byPatient(patientId, user);
    }
}
