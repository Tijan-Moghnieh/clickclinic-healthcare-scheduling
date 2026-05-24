package com.clickclinic.appointment;

import com.clickclinic.user.User;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    boolean existsByDoctorAndAppointmentDateAndAppointmentTimeAndStatusNot(
            User doctor,
            LocalDate appointmentDate,
            LocalTime appointmentTime,
            AppointmentStatus status
    );

    List<Appointment> findByPatientOrderByAppointmentDateAscAppointmentTimeAsc(User patient);

    List<Appointment> findByDoctorOrderByAppointmentDateAscAppointmentTimeAsc(User doctor);

    List<Appointment> findByNurseOrderByAppointmentDateAscAppointmentTimeAsc(User nurse);

    List<Appointment> findByStatusNotOrderByAppointmentDateAscAppointmentTimeAsc(AppointmentStatus status);
}
