package com.project.back_end.services;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.PatientRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PatientService {

  private final PatientRepository patientRepository;
  private final AppointmentRepository appointmentRepository;
  private final PasswordService passwordService;

  public PatientService(
      PatientRepository patientRepository,
      AppointmentRepository appointmentRepository,
      PasswordService passwordService) {
    this.patientRepository = patientRepository;
    this.appointmentRepository = appointmentRepository;
    this.passwordService = passwordService;
  }

  @Transactional
  public Patient createPatient(Patient patient) {
    patient.setPassword(passwordService.encode(patient.getPassword()));
    return patientRepository.save(patient);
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
