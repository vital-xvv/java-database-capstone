package com.project.back_end.services;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.Map;

@Service
public class AppointmentService {

  private final AppointmentRepository appointmentRepository;
  private final DoctorRepository doctorRepository;
  private final PatientRepository patientRepository;
  private final DoctorService doctorService;
  private TokenService tokenService;

  public AppointmentService(
      AppointmentRepository appointmentRepository,
      DoctorRepository doctorRepository,
      PatientRepository patientRepository,
      DoctorService doctorService) {
    this.appointmentRepository = appointmentRepository;
    this.doctorRepository = doctorRepository;
    this.patientRepository = patientRepository;
    this.doctorService = doctorService;
  }

  @Autowired
  public AppointmentService(
      AppointmentRepository appointmentRepository,
      DoctorRepository doctorRepository,
      PatientRepository patientRepository,
      DoctorService doctorService,
      TokenService tokenService) {
    this.appointmentRepository = appointmentRepository;
    this.doctorRepository = doctorRepository;
    this.patientRepository = patientRepository;
    this.doctorService = doctorService;
    this.tokenService = tokenService;
  }

  @Transactional
  public Appointment bookAppointment(Appointment request, Long patientId) {
    if (request.getDoctor() == null || request.getDoctor().getId() == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A doctor is required");
    }
    if (request.getAppointmentTime() == null
        || !request.getAppointmentTime().isAfter(LocalDateTime.now())) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment time must be in the future");
    }

    Doctor doctor = doctorRepository.findByIdForUpdate(request.getDoctor().getId())
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found"));
    Patient patient = patientRepository.findById(patientId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Patient account no longer exists"));

    if (!doctorService.isAvailableAt(doctor, request.getAppointmentTime())) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "The doctor is not available at that time");
    }

    Appointment appointment = new Appointment(
        doctor, patient, request.getAppointmentTime(), Appointment.STATUS_SCHEDULED);
    return appointmentRepository.save(appointment);
  }

  @Transactional
  public int bookAppointment(Appointment appointment) {
    if (appointment == null || appointment.getPatient() == null
        || appointment.getPatient().getId() == null) {
      return 0;
    }
    try {
      bookAppointment(appointment, appointment.getPatient().getId());
      return 1;
    } catch (RuntimeException ex) {
      return 0;
    }
  }

  @Transactional
  public Appointment updateAppointment(Appointment request, Long patientId) {
    if (request.getId() == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment ID is required");
    }
    Appointment appointment = appointmentRepository.findByIdAndPatient_Id(request.getId(), patientId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));
    if (appointment.getStatus() != Appointment.STATUS_SCHEDULED
        || !appointment.getAppointmentTime().isAfter(LocalDateTime.now())) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Only future scheduled appointments can be changed");
    }

    Long targetDoctorId = request.getDoctor() == null || request.getDoctor().getId() == null
        ? appointment.getDoctor().getId()
        : request.getDoctor().getId();
    Doctor doctor = doctorRepository.findByIdForUpdate(targetDoctorId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found"));
    LocalDateTime appointmentTime = request.getAppointmentTime() == null
        ? appointment.getAppointmentTime()
        : request.getAppointmentTime();
    if (!appointmentTime.isAfter(LocalDateTime.now())) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment time must be in the future");
    }
    if (!doctorService.isAvailableAt(doctor, appointmentTime, appointment.getId())) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "The doctor is not available at that time");
    }

    appointment.setDoctor(doctor);
    appointment.setAppointmentTime(appointmentTime);
    return appointmentRepository.save(appointment);
  }

  @Transactional
  public org.springframework.http.ResponseEntity<Map<String, String>> updateAppointment(
      Appointment appointment) {
    if (appointment == null || appointment.getId() == null
        || appointment.getPatient() == null || appointment.getPatient().getId() == null) {
      return org.springframework.http.ResponseEntity.badRequest()
          .body(Map.of("message", "Invalid appointment"));
    }
    try {
      updateAppointment(appointment, appointment.getPatient().getId());
      return org.springframework.http.ResponseEntity.ok(Map.of("message", "Appointment updated"));
    } catch (RuntimeException ex) {
      return org.springframework.http.ResponseEntity.status(HttpStatus.BAD_REQUEST)
          .body(Map.of("message", ex.getMessage() == null ? "Could not update appointment" : ex.getMessage()));
    }
  }

  @Transactional
  public void cancelAppointment(Long appointmentId, Long patientId) {
    Appointment appointment = appointmentRepository.findByIdAndPatient_Id(appointmentId, patientId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));
    if (appointment.getStatus() != Appointment.STATUS_SCHEDULED) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Only scheduled appointments can be canceled");
    }
    appointment.setStatus(Appointment.STATUS_CANCELED);
    appointmentRepository.save(appointment);
  }

  @Transactional
  public org.springframework.http.ResponseEntity<Map<String, String>> cancelAppointment(
      long id, String token) {
    if (tokenService == null) {
      return org.springframework.http.ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(Map.of("message", "Invalid token"));
    }
    Long patientId = tokenService.extractUserId(token).orElse(null);
    if (patientId == null) {
      return org.springframework.http.ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(Map.of("message", "Invalid token"));
    }
    try {
      cancelAppointment(id, patientId);
      return org.springframework.http.ResponseEntity.ok(Map.of("message", "Appointment canceled"));
    } catch (RuntimeException ex) {
      return org.springframework.http.ResponseEntity.status(HttpStatus.BAD_REQUEST)
          .body(Map.of("message", ex.getMessage() == null ? "Could not cancel appointment" : ex.getMessage()));
    }
  }

  @Transactional(readOnly = true)
  public List<AppointmentDTO> getAppointments(Long doctorId, LocalDate date, String patientName) {
    LocalDateTime start = date.atStartOfDay();
    LocalDateTime end = date.plusDays(1).atStartOfDay();
    String normalizedName = normalize(patientName);
    return appointmentRepository
        .findByDoctor_IdAndAppointmentTimeGreaterThanEqualAndAppointmentTimeLessThanOrderByAppointmentTimeAsc(
            doctorId, start, end)
        .stream()
        .filter(appointment -> normalizedName == null
            || appointment.getPatient().getName().toLowerCase(java.util.Locale.ROOT)
                .contains(normalizedName.toLowerCase(java.util.Locale.ROOT)))
        .map(AppointmentDTO::new)
        .toList();
  }

  @Transactional(readOnly = true)
  public Map<String, Object> getAppointment(String patientName, LocalDate date, String token) {
    if (tokenService == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token service unavailable");
    }
    Long doctorId = tokenService.extractUserId(token)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid token"));
    return Map.of("appointments", getAppointments(doctorId, date, patientName));
  }

  @Transactional(readOnly = true)
  public List<AppointmentDTO> getAppointmentsForPatient(Long patientId) {
    return appointmentRepository.findByPatient_IdOrderByAppointmentTimeDesc(patientId).stream()
        .map(AppointmentDTO::new)
        .toList();
  }

  @Transactional(readOnly = true)
  public AppointmentDTO getAppointmentForDoctor(Long appointmentId, Long doctorId) {
    Appointment appointment = appointmentRepository.findByIdAndDoctor_Id(appointmentId, doctorId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));
    return new AppointmentDTO(appointment);
  }

  @Transactional(readOnly = true)
  public List<AppointmentDTO> getAppointmentsForDoctorAndPatient(Long doctorId, Long patientId) {
    return appointmentRepository
        .findByPatient_IdAndDoctor_IdOrderByAppointmentTimeDesc(patientId, doctorId)
        .stream()
        .map(AppointmentDTO::new)
        .toList();
  }

  @Transactional
  public void completeAppointment(Long appointmentId, Long doctorId) {
    Appointment appointment = appointmentRepository.findByIdAndDoctor_Id(appointmentId, doctorId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));
    if (appointment.getStatus() != Appointment.STATUS_SCHEDULED
        || appointment.getEndTime().isAfter(LocalDateTime.now())) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Only elapsed scheduled appointments can be completed");
    }
    appointment.setStatus(Appointment.STATUS_COMPLETED);
    appointmentRepository.save(appointment);
  }

  private static String normalize(String value) {
    if (value == null || value.isBlank() || "null".equalsIgnoreCase(value)) {
      return null;
    }
    return value.trim();
  }
}
