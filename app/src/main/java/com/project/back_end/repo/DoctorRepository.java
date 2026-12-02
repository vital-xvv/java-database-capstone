package com.project.back_end.repo;

import com.project.back_end.models.Doctor;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, Long> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT d FROM Doctor d WHERE d.id = :id")
  Optional<Doctor> findByIdForUpdate(@Param("id") Long id);

  Optional<Doctor> findByEmail(String email);

  Optional<Doctor> findByEmailIgnoreCase(String email);

  @Query("SELECT d FROM Doctor d WHERE LOWER(d.name) LIKE LOWER(CONCAT('%', :name, '%'))")
  List<Doctor> findByNameLike(@Param("name") String name);

  List<Doctor> findByNameContainingIgnoreCase(String name);

  List<Doctor> findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(String name, String specialty);

  List<Doctor> findBySpecialtyIgnoreCase(String specialty);
}
