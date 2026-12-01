package com.project.back_end.repo;

import com.project.back_end.models.Appointment;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

  List<Appointment> findByPatient_IdOrderByAppointmentTimeDesc(Long patientId);

  List<Appointment> findByPatient_IdAndDoctor_IdOrderByAppointmentTimeDesc(
      Long patientId, Long doctorId);

  List<Appointment> findByPatient_IdAndStatusOrderByAppointmentTimeAsc(Long patientId, int status);

  List<Appointment> findByDoctor_IdAndAppointmentTimeGreaterThanEqualAndAppointmentTimeLessThanOrderByAppointmentTimeAsc(
      Long doctorId, LocalDateTime start, LocalDateTime end);

  List<Appointment> findByDoctor_IdAndAppointmentTimeGreaterThanEqualAndAppointmentTimeLessThan(
      Long doctorId, LocalDateTime start, LocalDateTime end);

  Optional<Appointment> findByIdAndPatient_Id(Long id, Long patientId);

  Optional<Appointment> findByIdAndDoctor_Id(Long id, Long doctorId);

  @Query("""
      SELECT a FROM Appointment a
      WHERE a.doctor.id = :doctorId
        AND a.status = 0
        AND a.appointmentTime < :candidateEnd
        AND a.appointmentTime > :candidateStartMinusDuration
      """)
  List<Appointment> findScheduledOverlappingAppointments(
      @Param("doctorId") Long doctorId,
      @Param("candidateStartMinusDuration") LocalDateTime candidateStartMinusDuration,
      @Param("candidateEnd") LocalDateTime candidateEnd);

  @Query("""
      SELECT a FROM Appointment a
      WHERE a.patient.id = :patientId
        AND LOWER(a.doctor.name) LIKE LOWER(CONCAT('%', :doctorName, '%'))
      ORDER BY a.appointmentTime DESC
      """)
  List<Appointment> findByPatientAndDoctorName(
      @Param("patientId") Long patientId, @Param("doctorName") String doctorName);

  @Query("""
      SELECT a FROM Appointment a
      WHERE a.patient.id = :patientId
        AND a.status = :status
        AND LOWER(a.doctor.name) LIKE LOWER(CONCAT('%', :doctorName, '%'))
      ORDER BY a.appointmentTime DESC
      """)
  List<Appointment> findByPatientAndDoctorNameAndStatus(
      @Param("patientId") Long patientId,
      @Param("doctorName") String doctorName,
      @Param("status") int status);

  @Modifying
  @Transactional
  @Query("UPDATE Appointment a SET a.status = :status WHERE a.id = :id")
  int updateStatus(@Param("status") int status, @Param("id") long id);

  @Modifying
  @Transactional
  long deleteAllByDoctor_Id(Long doctorId);
}
