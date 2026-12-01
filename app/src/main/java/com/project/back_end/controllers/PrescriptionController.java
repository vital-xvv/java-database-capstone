package com.project.back_end.controllers;

import com.project.back_end.models.Prescription;
import com.project.back_end.services.PrescriptionService;
import com.project.back_end.services.Service;
import com.project.back_end.services.TokenService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("${api.path}prescription")
public class PrescriptionController {

  private final PrescriptionService prescriptionService;
  private final Service service;
  private final TokenService tokenService;

  public PrescriptionController(
      PrescriptionService prescriptionService, Service service, TokenService tokenService) {
    this.prescriptionService = prescriptionService;
    this.service = service;
    this.tokenService = tokenService;
  }

  @PostMapping("/{token}")
  public ResponseEntity<Map<String, Object>> savePrescription(
      @Valid @RequestBody Prescription prescription, @PathVariable String token) {
    if (!service.validateToken(token, "doctor")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(Map.of("message", "Invalid or expired doctor token"));
    }
    Long doctorId = tokenService.extractUserId(token).orElseThrow();
    Prescription saved = prescriptionService.savePrescription(prescription, doctorId);
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
        "message", "Prescription saved",
        "prescriptionId", saved.getId()));
  }

  @GetMapping("/{appointmentId}/{token}")
  public ResponseEntity<?> getPrescription(
      @PathVariable Long appointmentId, @PathVariable String token) {
    if (!service.validateToken(token, "doctor")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(Map.of("message", "Invalid or expired doctor token"));
    }
    Long doctorId = tokenService.extractUserId(token).orElseThrow();
    return prescriptionService.getPrescription(appointmentId, doctorId)
        .<ResponseEntity<?>>map(prescription -> ResponseEntity.ok(Map.of("prescription", prescription)))
        .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(Map.of("message", "Prescription not found")));
  }
}
