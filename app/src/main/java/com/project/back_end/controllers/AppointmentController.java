package com.project.back_end.controllers;

import com.project.back_end.models.Appointment;
import com.project.back_end.services.AppointmentService;
import com.project.back_end.services.Service;
import com.project.back_end.services.TokenService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("${api.path}appointments")
public class AppointmentController {

  private final AppointmentService appointmentService;
  private final Service service;
  private final TokenService tokenService;

  public AppointmentController(
      AppointmentService appointmentService, Service service, TokenService tokenService) {
    this.appointmentService = appointmentService;
    this.service = service;
    this.tokenService = tokenService;
  }

  @GetMapping("/{date}/{patientName}/{token}")
  public ResponseEntity<?> getAppointments(
      @PathVariable LocalDate date,
      @PathVariable String patientName,
      @PathVariable String token) {
    if (!service.validateToken(token, "doctor")) {
      return unauthorized();
    }
    Long doctorId = tokenService.extractUserId(token).orElseThrow();
    return ResponseEntity.ok(Map.of(
        "appointments", appointmentService.getAppointments(doctorId, date, patientName)));
  }

  @GetMapping("/{id}/patient/{token}")
  public ResponseEntity<?> getPatientDetailsForAppointment(
      @PathVariable Long id, @PathVariable String token) {
    if (!service.validateToken(token, "doctor")) {
      return unauthorized();
    }
    Long doctorId = tokenService.extractUserId(token).orElseThrow();
    return ResponseEntity.ok(Map.of(
        "appointment", appointmentService.getAppointmentForDoctor(id, doctorId)));
  }

  @PostMapping("/{token}")
  public ResponseEntity<?> bookAppointment(
      @Valid @RequestBody Appointment appointment, @PathVariable String token) {
    if (!service.validateToken(token, "patient")) {
      return unauthorized();
    }
    Long patientId = tokenService.extractUserId(token).orElseThrow();
    Appointment saved = appointmentService.bookAppointment(appointment, patientId);
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
        "message", "Appointment booked",
        "appointmentId", saved.getId()));
  }

  @PutMapping("/{token}")
  public ResponseEntity<?> updateAppointment(
      @RequestBody Appointment appointment, @PathVariable String token) {
    if (!service.validateToken(token, "patient")) {
      return unauthorized();
    }
    Long patientId = tokenService.extractUserId(token).orElseThrow();
    Appointment updated = appointmentService.updateAppointment(appointment, patientId);
    return ResponseEntity.ok(Map.of(
        "message", "Appointment updated",
        "appointmentId", updated.getId()));
  }

  @DeleteMapping("/{id}/{token}")
  public ResponseEntity<?> cancelAppointment(
      @PathVariable Long id, @PathVariable String token) {
    if (!service.validateToken(token, "patient")) {
      return unauthorized();
    }
    Long patientId = tokenService.extractUserId(token).orElseThrow();
    appointmentService.cancelAppointment(id, patientId);
    return ResponseEntity.ok(Map.of("message", "Appointment canceled"));
  }

  @PatchMapping("/{id}/complete/{token}")
  public ResponseEntity<?> completeAppointment(
      @PathVariable Long id, @PathVariable String token) {
    if (!service.validateToken(token, "doctor")) {
      return unauthorized();
    }
    Long doctorId = tokenService.extractUserId(token).orElseThrow();
    appointmentService.completeAppointment(id, doctorId);
    return ResponseEntity.ok(Map.of("message", "Appointment completed"));
  }

  private static ResponseEntity<Map<String, String>> unauthorized() {
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
        .body(Map.of("message", "Invalid or expired token"));
  }
}
