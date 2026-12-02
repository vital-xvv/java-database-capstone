package com.project.back_end.controllers;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Patient;
import com.project.back_end.services.PatientService;
import com.project.back_end.services.Service;
import com.project.back_end.services.TokenService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("${api.path}patient")
public class PatientController {

  private final PatientService patientService;
  private final Service service;
  private final TokenService tokenService;

  public PatientController(
      PatientService patientService, Service service, TokenService tokenService) {
    this.patientService = patientService;
    this.service = service;
    this.tokenService = tokenService;
  }

  @GetMapping("/{token}")
  public ResponseEntity<?> getPatient(@PathVariable String token) {
    if (!service.validateToken(token, "patient")) {
      return unauthorized();
    }
    Long patientId = tokenService.extractUserId(token).orElseThrow();
    return patientService.findById(patientId)
        .<ResponseEntity<?>>map(patient -> ResponseEntity.ok(Map.of("patient", patient)))
        .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(Map.of("message", "Patient not found")));
  }

  @PostMapping
  public ResponseEntity<Map<String, String>> createPatient(@Valid @RequestBody Patient patient) {
    if (!service.validatePatient(patient.getEmail(), patient.getPhone())) {
      return ResponseEntity.status(HttpStatus.CONFLICT)
          .body(Map.of("message", "A patient with that email or phone already exists"));
    }
    try {
      patientService.createPatient(patient);
      return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Patient registered"));
    } catch (DataIntegrityViolationException ex) {
      return ResponseEntity.status(HttpStatus.CONFLICT)
          .body(Map.of("message", "A patient with that email or phone already exists"));
    }
  }

  @PostMapping("/login")
  public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody Login credentials) {
    return service.validatePatientLogin(credentials);
  }

  @PostMapping("/logout/{token}")
  public ResponseEntity<Map<String, String>> logout(@PathVariable String token) {
    tokenService.invalidateToken(token);
    return ResponseEntity.ok(Map.of("message", "Logged out"));
  }

  @GetMapping("/{id}/{user}/{token}")
  public ResponseEntity<?> getPatientAppointment(
      @PathVariable Long id, @PathVariable String user, @PathVariable String token) {
    if ("patient".equalsIgnoreCase(user)) {
      if (!service.validateToken(token, "patient")
          || !tokenService.extractUserId(token).filter(id::equals).isPresent()) {
        return unauthorized();
      }
      return ResponseEntity.ok(
          Map.of("appointments", patientService.getUpcomingPatientAppointments(id)));
    }
    if ("doctor".equalsIgnoreCase(user)) {
      if (!service.validateToken(token, "doctor")) {
        return unauthorized();
      }
      Long doctorId = tokenService.extractUserId(token).orElseThrow();
      return ResponseEntity.ok(
          Map.of("appointments", patientService.getPatientAppointmentForDoctor(id, doctorId)));
    }
    return ResponseEntity.badRequest().body(Map.of("message", "Unsupported user role"));
  }

  @GetMapping("/{id}/{token}")
  public ResponseEntity<?> getPatientAppointments(
      @PathVariable Long id, @PathVariable String token) {
    if (!service.validateToken(token, "patient")
        || tokenService.extractUserId(token).filter(id::equals).isEmpty()) {
      return unauthorized();
    }
    return ResponseEntity.ok(
        Map.of("appointments", patientService.getPatientAppointment(id)));
  }

  @GetMapping("/filter/{condition}/{name}/{token}")
  public ResponseEntity<?> filterPatientAppointment(
      @PathVariable String condition, @PathVariable String name, @PathVariable String token) {
    if (!service.validateToken(token, "patient")) {
      return unauthorized();
    }
    Long patientId = tokenService.extractUserId(token).orElseThrow();
    return ResponseEntity.ok(Map.of(
        "appointments",
        patientService.filterByDoctorAndCondition(patientId, name, condition)));
  }

  private static ResponseEntity<Map<String, String>> unauthorized() {
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
        .body(Map.of("message", "Invalid or expired token"));
  }
}
