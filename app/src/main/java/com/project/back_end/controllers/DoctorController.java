package com.project.back_end.controllers;

import com.project.back_end.DTO.AvailabilityUpdate;
import com.project.back_end.DTO.Login;
import com.project.back_end.models.Doctor;
import com.project.back_end.services.DoctorService;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("${api.path}doctor")
public class DoctorController {

  private final DoctorService doctorService;
  private final Service service;
  private final TokenService tokenService;

  public DoctorController(
      DoctorService doctorService, Service service, TokenService tokenService) {
    this.doctorService = doctorService;
    this.service = service;
    this.tokenService = tokenService;
  }

  @GetMapping
  public ResponseEntity<Map<String, Object>> getDoctors() {
    return ResponseEntity.ok(Map.of("doctors", doctorService.getDoctors()));
  }

  @GetMapping("/filter/{name}/{time}/{speciality}")
  public ResponseEntity<Map<String, Object>> filter(
      @PathVariable String name, @PathVariable String time, @PathVariable String speciality) {
    return ResponseEntity.ok(Map.of("doctors", service.filterDoctor(name, time, speciality)));
  }

  @PostMapping("/login")
  public ResponseEntity<Map<String, Object>> doctorLogin(@Valid @RequestBody Login credentials) {
    return service.validateDoctorLogin(credentials);
  }

  @GetMapping("/profile/{token}")
  public ResponseEntity<?> getDoctorProfile(@PathVariable String token) {
    if (!service.validateToken(token, "doctor")) {
      return unauthorized();
    }
    Long doctorId = tokenService.extractUserId(token).orElseThrow();
    return doctorService.findById(doctorId)
        .<ResponseEntity<?>>map(doctor -> ResponseEntity.ok(Map.of("doctor", doctor)))
        .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(Map.of("message", "Doctor not found")));
  }

  @PostMapping("/logout/{token}")
  public ResponseEntity<Map<String, String>> logout(@PathVariable String token) {
    tokenService.invalidateToken(token);
    return ResponseEntity.ok(Map.of("message", "Logged out"));
  }

  @PostMapping("/{token}")
  public ResponseEntity<Map<String, String>> saveDoctor(
      @Valid @RequestBody Doctor doctor, @PathVariable String token) {
    if (!service.validateToken(token, "admin")) {
      return unauthorized();
    }
    int result = doctorService.saveDoctor(doctor);
    if (result == -1) {
      return ResponseEntity.status(HttpStatus.CONFLICT)
          .body(Map.of("message", "A doctor with that email already exists"));
    }
    if (result == 0) {
      return ResponseEntity.internalServerError().body(Map.of("message", "Doctor could not be saved"));
    }
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Doctor added"));
  }

  @PutMapping("/{id}/{token}")
  public ResponseEntity<Map<String, String>> updateDoctor(
      @PathVariable Long id, @RequestBody Doctor updates, @PathVariable String token) {
    if (!isAuthorizedDoctorOrAdmin(token, id)) {
      return unauthorized();
    }
    int result = doctorService.updateDoctor(id, updates);
    if (result == -1) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Doctor not found"));
    }
    if (result == 0) {
      return ResponseEntity.status(HttpStatus.CONFLICT)
          .body(Map.of("message", "A doctor with that email already exists"));
    }
    return ResponseEntity.ok(Map.of("message", "Doctor updated"));
  }

  @PutMapping("/{token}")
  public ResponseEntity<Map<String, String>> updateDoctor(
      @RequestBody Doctor updates, @PathVariable String token) {
    if (!service.validateToken(token, "doctor") && !service.validateToken(token, "admin")) {
      return unauthorized();
    }
    Long doctorId = tokenService.extractUserId(token).orElse(null);
    if (doctorId == null) {
      return unauthorized();
    }
    int result = doctorService.updateDoctor(doctorId, updates);
    if (result == -1) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Doctor not found"));
    }
    if (result == 0) {
      return ResponseEntity.status(HttpStatus.CONFLICT)
          .body(Map.of("message", "A doctor with that email already exists"));
    }
    return ResponseEntity.ok(Map.of("message", "Doctor updated"));
  }

  @DeleteMapping("/{id}/{token}")
  public ResponseEntity<Map<String, String>> deleteDoctor(
      @PathVariable Long id, @PathVariable String token) {
    if (!service.validateToken(token, "admin")) {
      return unauthorized();
    }
    if (doctorService.deleteDoctor(id) == -1) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Doctor not found"));
    }
    return ResponseEntity.ok(Map.of("message", "Doctor deleted"));
  }

  @GetMapping("/availability/{doctorId}/{date}")
  public ResponseEntity<Map<String, Object>> publicDoctorAvailability(
      @PathVariable Long doctorId, @PathVariable LocalDate date) {
    return ResponseEntity.ok(
        Map.of("availableTimes", doctorService.getDoctorAvailability(doctorId, date)));
  }

  @GetMapping("/{user}/{doctorId}/{date}/{token}")
  public ResponseEntity<?> getDoctorAvailability(
      @PathVariable String user,
      @PathVariable Long doctorId,
      @PathVariable LocalDate date,
      @PathVariable String token) {
    if (!service.validateToken(token, user)) {
      return unauthorized();
    }
    if ("doctor".equalsIgnoreCase(user)
        && !tokenService.extractUserId(token).filter(doctorId::equals).isPresent()) {
      return unauthorized();
    }
    return ResponseEntity.ok(
        Map.of("availableTimes", doctorService.getDoctorAvailability(doctorId, date)));
  }

  @PutMapping("/{doctorId}/availability/{token}")
  public ResponseEntity<Map<String, String>> updateAvailability(
      @PathVariable Long doctorId,
      @PathVariable String token,
      @Valid @RequestBody AvailabilityUpdate update) {
    if (!isAuthorizedDoctorOrAdmin(token, doctorId)) {
      return unauthorized();
    }
    doctorService.setAvailabilityOverride(doctorId, update);
    return ResponseEntity.ok(Map.of("message", "Availability updated"));
  }

  private boolean isAuthorizedDoctorOrAdmin(String token, Long doctorId) {
    if (service.validateToken(token, "admin")) {
      return true;
    }
    return service.validateToken(token, "doctor")
        && tokenService.extractUserId(token).filter(doctorId::equals).isPresent();
  }

  private static ResponseEntity<Map<String, String>> unauthorized() {
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
        .body(Map.of("message", "Invalid or unauthorized token"));
  }
}
