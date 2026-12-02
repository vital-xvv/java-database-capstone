package com.project.back_end.services;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Admin;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;

@org.springframework.stereotype.Service
public class Service {

  private final AdminRepository adminRepository;
  private final DoctorRepository doctorRepository;
  private final PatientRepository patientRepository;
  private final TokenService tokenService;
  private final PasswordService passwordService;

  public Service(
      AdminRepository adminRepository,
      DoctorRepository doctorRepository,
      PatientRepository patientRepository,
      TokenService tokenService,
      PasswordService passwordService) {
    this.adminRepository = adminRepository;
    this.doctorRepository = doctorRepository;
    this.patientRepository = patientRepository;
    this.tokenService = tokenService;
    this.passwordService = passwordService;
  }

  public boolean validateToken(String token, String role) {
    return tokenService.validateToken(token, role);
  }

  public ResponseEntity<Map<String, Object>> validateAdmin(Admin credentials) {
    Optional<Admin> adminOptional = adminRepository.findByUsername(credentials.getUsername());
    if (adminOptional.isEmpty()
        || !passwordService.matches(credentials.getPassword(), adminOptional.get().getPassword())) {
      return error(HttpStatus.UNAUTHORIZED, "Invalid username or password");
    }

    Admin admin = adminOptional.get();
    if (passwordService.needsUpgrade(admin.getPassword())) {
      admin.setPassword(passwordService.encode(credentials.getPassword()));
      adminRepository.save(admin);
    }
    return loginResponse("admin", admin.getId(), admin.getUsername());
  }

  public ResponseEntity<Map<String, Object>> validateDoctorLogin(Login credentials) {
    String identifier = credentials.getIdentifier();
    Optional<Doctor> doctorOptional = doctorRepository.findByEmailIgnoreCase(identifier);
    if (doctorOptional.isEmpty()
        || !passwordService.matches(credentials.getPassword(), doctorOptional.get().getPassword())) {
      return error(HttpStatus.UNAUTHORIZED, "Invalid email or password");
    }

    Doctor doctor = doctorOptional.get();
    if (passwordService.needsUpgrade(doctor.getPassword())) {
      doctor.setPassword(passwordService.encode(credentials.getPassword()));
      doctorRepository.save(doctor);
    }
    return loginResponse("doctor", doctor.getId(), doctor.getEmail());
  }

  public ResponseEntity<Map<String, Object>> validatePatientLogin(Login credentials) {
    String identifier = credentials.getIdentifier();
    Optional<Patient> patientOptional = patientRepository.findByEmailIgnoreCase(identifier);
    if (patientOptional.isEmpty()
        || !passwordService.matches(credentials.getPassword(), patientOptional.get().getPassword())) {
      return error(HttpStatus.UNAUTHORIZED, "Invalid email or password");
    }

    Patient patient = patientOptional.get();
    if (passwordService.needsUpgrade(patient.getPassword())) {
      patient.setPassword(passwordService.encode(credentials.getPassword()));
      patientRepository.save(patient);
    }
    return loginResponse("patient", patient.getId(), patient.getEmail());
  }

  @Transactional(readOnly = true)
  public List<Doctor> filterDoctor(String name, String time, String specialty) {
    String normalizedName = normalizeFilter(name);
    String normalizedTime = normalizeFilter(time);
    String normalizedSpecialty = normalizeFilter(specialty);

    return doctorRepository.findAll().stream()
        .filter(doctor -> normalizedName == null
            || doctor.getName().toLowerCase(Locale.ROOT).contains(normalizedName.toLowerCase(Locale.ROOT)))
        .filter(doctor -> normalizedSpecialty == null
            || doctor.getSpecialty().equalsIgnoreCase(normalizedSpecialty))
        .filter(doctor -> normalizedTime == null
            || doctor.getAvailableTimes().stream().anyMatch(slot -> matchesTime(slot, normalizedTime)))
        .toList();
  }

  public boolean validatePatient(String email, String phone) {
    return patientRepository.findByEmailOrPhone(email, phone).isEmpty();
  }

  private ResponseEntity<Map<String, Object>> loginResponse(String role, Long id, String subject) {
    Map<String, Object> response = new LinkedHashMap<>();
    response.put("message", "Login successful");
    response.put("token", tokenService.generateToken(role, id, subject));
    response.put("role", role);
    response.put("userId", id);
    return ResponseEntity.ok(response);
  }

  private ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
    return ResponseEntity.status(status).body(Map.of("message", message));
  }

  private static String normalizeFilter(String value) {
    if (value == null || value.isBlank() || "null".equalsIgnoreCase(value)) {
      return null;
    }
    return value.trim();
  }

  private static boolean matchesTime(String slot, String filter) {
    if (slot == null) {
      return false;
    }
    String normalizedFilter = filter.toUpperCase(Locale.ROOT);
    if ("AM".equals(normalizedFilter) || "PM".equals(normalizedFilter)) {
      String[] bounds = slot.split("-", 2);
      if (bounds.length != 2) {
        return false;
      }
      try {
        int hour = LocalTime.parse(bounds[0].trim()).getHour();
        return "AM".equals(normalizedFilter) ? hour < 12 : hour >= 12;
      } catch (DateTimeParseException ex) {
        return false;
      }
    }
    return slot.toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT));
  }
}
