package com.project.back_end.services;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.PatientRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Autowired;

@Service
public class PatientService {

  private final PatientRepository patientRepository;
  private final AppointmentRepository appointmentRepository;
  private final PasswordService passwordService;
  private TokenService tokenService;

  public PatientService(
      PatientRepository patientRepository,
      AppointmentRepository appointmentRepository,
      PasswordService passwordService) {
    this.patientRepository = patientRepository;
    this.appointmentRepository = appointmentRepository;
    this.passwordService = passwordService;
  }

  @Autowired
  public PatientService(
      PatientRepository patientRepository,
      AppointmentRepository appointmentRepository,
      PasswordService passwordService,
      TokenService tokenService) {
    this.patientRepository = patientRepository;
    this.appointmentRepository = appointmentRepository;
    this.passwordService = passwordService;
    this.tokenService = tokenService;
  }

  @Transactional
  public int createPatient(Patient patient) {
    try {
      patient.setPassword(passwordService.encode(patient.getPassword()));
      patientRepository.save(patient);
      return 1;
    } catch (RuntimeException ex) {
      return 0;
    }
  }

  @Transactional(readOnly = true)
  public Optional<Patient> findById(Long id) {
    return patientRepository.findById(id);
  }

  @Transactional(readOnly = true)
  public Optional<Patient> findByEmail(String email) {
    return patientRepository.findByEmailIgnoreCase(email);
  }

  @Transactional(readOnly = true)
  public List<AppointmentDTO> getPatientAppointment(Long patientId) {
    return appointmentRepository.findByPatient_IdOrderByAppointmentTimeDesc(patientId).stream()
        .map(AppointmentDTO::new)
        .toList();
  }

  @Transactional(readOnly = true)
  public List<AppointmentDTO> getUpcomingPatientAppointments(Long patientId) {
    LocalDateTime now = LocalDateTime.now();
    return appointmentRepository.findByPatient_IdOrderByAppointmentTimeDesc(patientId).stream()
        .filter(appointment -> appointment.getStatus() == 0
            && appointment.getAppointmentTime().isAfter(now))
        .map(AppointmentDTO::new)
        .toList();
  }

  @Transactional(readOnly = true)
  public List<AppointmentDTO> getPatientAppointmentForDoctor(Long patientId, Long doctorId) {
    return appointmentRepository
        .findByPatient_IdAndDoctor_IdOrderByAppointmentTimeDesc(patientId, doctorId).stream()
        .map(AppointmentDTO::new)
        .toList();
  }

  @Transactional(readOnly = true)
  public List<AppointmentDTO> filterByCondition(Long patientId, String condition) {
    String normalizedCondition = normalize(condition);
    if (normalizedCondition == null || "all".equalsIgnoreCase(normalizedCondition)) {
      return getPatientAppointment(patientId);
    }
    if (!"future".equalsIgnoreCase(normalizedCondition)
        && !"past".equalsIgnoreCase(normalizedCondition)) {
      throw new IllegalArgumentException("Condition must be 'past', 'future', or 'all'");
    }

    LocalDateTime now = LocalDateTime.now();
    return appointmentRepository.findByPatient_IdOrderByAppointmentTimeDesc(patientId).stream()
        .filter(appointment -> matchesCondition(appointment, normalizedCondition, now))
        .map(AppointmentDTO::new)
        .toList();
  }

  @Transactional(readOnly = true)
  public List<AppointmentDTO> filterByDoctor(Long patientId, String doctorName) {
    String normalizedName = normalize(doctorName);
    if (normalizedName == null) {
      return getPatientAppointment(patientId);
    }
    return appointmentRepository.findByPatientAndDoctorName(patientId, normalizedName).stream()
        .map(AppointmentDTO::new)
        .toList();
  }

  @Transactional(readOnly = true)
  public List<AppointmentDTO> filterByDoctorAndCondition(
      Long patientId, String doctorName, String condition) {
    String normalizedName = normalize(doctorName);
    String normalizedCondition = normalize(condition);
    if (normalizedName == null) {
      return filterByCondition(patientId, normalizedCondition);
    }
    if (normalizedCondition == null || "all".equalsIgnoreCase(normalizedCondition)) {
      return filterByDoctor(patientId, normalizedName);
    }
    if (!"future".equalsIgnoreCase(normalizedCondition)
        && !"past".equalsIgnoreCase(normalizedCondition)) {
      throw new IllegalArgumentException("Condition must be 'past', 'future', or 'all'");
    }

    LocalDateTime now = LocalDateTime.now();
    return appointmentRepository.findByPatientAndDoctorName(patientId, normalizedName).stream()
        .filter(appointment -> matchesCondition(appointment, normalizedCondition, now))
        .map(AppointmentDTO::new)
        .toList();
  }

  @Transactional(readOnly = true)
  public ResponseEntity<Map<String, Object>> getPatientAppointment(Long id, String token) {
    if (tokenService == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(Map.of("message", "Invalid token"));
    }
    Long tokenPatientId = tokenService.extractUserId(token).orElse(null);
    if (tokenPatientId == null || !tokenPatientId.equals(id)) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(Map.of("message", "Unauthorized"));
    }
    return ResponseEntity.ok(Map.of("appointments", getPatientAppointment(id)));
  }

  @Transactional(readOnly = true)
  public ResponseEntity<Map<String, Object>> filterByCondition(String condition, Long id) {
    try {
      return ResponseEntity.ok(Map.of("appointments", filterByCondition(id, condition)));
    } catch (IllegalArgumentException ex) {
      return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }
  }

  @Transactional(readOnly = true)
  public ResponseEntity<Map<String, Object>> filterByDoctor(String name, Long patientId) {
    return ResponseEntity.ok(Map.of("appointments", filterByDoctor(patientId, name)));
  }

  @Transactional(readOnly = true)
  public ResponseEntity<Map<String, Object>> filterByDoctorAndCondition(
      String condition, String name, long patientId) {
    try {
      return ResponseEntity.ok(Map.of(
          "appointments", filterByDoctorAndCondition(patientId, name, condition)));
    } catch (IllegalArgumentException ex) {
      return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }
  }

  @Transactional(readOnly = true)
  public ResponseEntity<Map<String, Object>> getPatientDetails(String token) {
    if (tokenService == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(Map.of("message", "Invalid token"));
    }
    Long patientId = tokenService.extractUserId(token).orElse(null);
    if (patientId == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(Map.of("message", "Invalid token"));
    }
    Optional<Patient> patient = patientRepository.findById(patientId);
    return patient.<ResponseEntity<Map<String, Object>>>map(value ->
            ResponseEntity.ok(Map.of("patient", value)))
        .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(Map.of("message", "Patient not found")));
  }

  private static boolean matchesCondition(
      Appointment appointment, String condition, LocalDateTime now) {
    boolean upcoming = appointment.getStatus() == 0 && appointment.getAppointmentTime().isAfter(now);
    return "future".equalsIgnoreCase(condition) ? upcoming : !upcoming;
  }

  private static String normalize(String value) {
    if (value == null || value.isBlank() || "null".equalsIgnoreCase(value)) {
      return null;
    }
    return value.trim();
  }
}
