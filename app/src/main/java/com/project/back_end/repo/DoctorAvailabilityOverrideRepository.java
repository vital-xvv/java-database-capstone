package com.project.back_end.repo;

import com.project.back_end.models.DoctorAvailabilityOverride;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DoctorAvailabilityOverrideRepository
    extends JpaRepository<DoctorAvailabilityOverride, Long> {

  List<DoctorAvailabilityOverride> findByDoctor_IdAndAvailabilityDate(
      Long doctorId, LocalDate availabilityDate);

  Optional<DoctorAvailabilityOverride> findByDoctor_IdAndAvailabilityDateAndTimeSlot(
      Long doctorId, LocalDate availabilityDate, String timeSlot);

  long deleteAllByDoctor_Id(Long doctorId);
}
