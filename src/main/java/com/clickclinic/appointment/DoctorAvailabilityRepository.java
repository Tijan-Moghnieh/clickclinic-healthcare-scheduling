package com.clickclinic.appointment;

import com.clickclinic.user.User;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DoctorAvailabilityRepository extends JpaRepository<DoctorAvailability, Long> {
    Optional<DoctorAvailability> findByDoctorAndDateAndStartTime(User doctor, LocalDate date, LocalTime startTime);

    List<DoctorAvailability> findByDoctorIdAndDateAndAvailableTrueOrderByStartTimeAsc(Long doctorId, LocalDate date);

    List<DoctorAvailability> findByDateAndAvailableTrueOrderByStartTimeAsc(LocalDate date);
}
