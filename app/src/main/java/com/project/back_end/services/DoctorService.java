package com.project.back_end.services;

import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.DoctorAvailabilityOverride;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorAvailabilityOverrideRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.DTO.AvailabilityUpdate;
import com.project.back_end.DTO.Login;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;

@Service
public class DoctorService {

  private final DoctorRepository doctorRepository;
  private final AppointmentRepository appointmentRepository;
  private final DoctorAvailabilityOverrideRepository availabilityOverrideRepository;
  private final PasswordService passwordService;
  private final Validator validator;
  private TokenService tokenService;

  public DoctorService(
      DoctorRepository doctorRepository,
      AppointmentRepository appointmentRepository,
      DoctorAvailabilityOverrideRepository availabilityOverrideRepository,
      PasswordService passwordService,
      Validator validator) {
    this.doctorRepository = doctorRepository;
    this.appointmentRepository = appointmentRepository;
    this.availabilityOverrideRepository = availabilityOverrideRepository;
    this.passwordService = passwordService;
    this.validator = validator;
  }

  @Autowired
  public DoctorService(
      DoctorRepository doctorRepository,
      AppointmentRepository appointmentRepository,
      DoctorAvailabilityOverrideRepository availabilityOverrideRepository,
      PasswordService passwordService,
      Validator validator,
      TokenService tokenService) {
    this.doctorRepository = doctorRepository;
    this.appointmentRepository = appointmentRepository;
    this.availabilityOverrideRepository = availabilityOverrideRepository;
    this.passwordService = passwordService;
    this.validator = validator;
    this.tokenService = tokenService;
  }

  @Transactional(readOnly = true)
  public List<Doctor> getDoctors() {
    return doctorRepository.findAll();
  }

  @Transactional(readOnly = true)
  public Optional<Doctor> findById(Long id) {
    return doctorRepository.findById(id);
  }

  @Transactional(readOnly = true)
  public Optional<Doctor> findByEmail(String email) {
    return doctorRepository.findByEmailIgnoreCase(email);
  }

  @Transactional(readOnly = true)
  public org.springframework.http.ResponseEntity<java.util.Map<String, String>> validateDoctor(
      Login login) {
    if (login == null || login.getIdentifier() == null || login.getPassword() == null) {
      return org.springframework.http.ResponseEntity.status(org.springframework.http.HttpStatus.UNAUTHORIZED)
          .body(java.util.Map.of("message", "Invalid credentials"));
    }
    Optional<Doctor> doctor = doctorRepository.findByEmailIgnoreCase(login.getIdentifier());
    if (doctor.isEmpty()
        || !passwordService.matches(login.getPassword(), doctor.get().getPassword())) {
      return org.springframework.http.ResponseEntity.status(org.springframework.http.HttpStatus.UNAUTHORIZED)
          .body(java.util.Map.of("message", "Invalid credentials"));
    }
    if (passwordService.needsUpgrade(doctor.get().getPassword())) {
      doctor.get().setPassword(passwordService.encode(login.getPassword()));
      doctorRepository.save(doctor.get());
    }
    if (tokenService == null) {
      return org.springframework.http.ResponseEntity.status(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR)
          .body(java.util.Map.of("message", "Token service unavailable"));
    }
    String token = tokenService.generateToken("doctor", doctor.get().getId(), doctor.get().getEmail());
    return org.springframework.http.ResponseEntity.ok(java.util.Map.of("token", token));
  }

  @Transactional
  public int saveDoctor(Doctor doctor) {
    if (doctorRepository.findByEmailIgnoreCase(doctor.getEmail()).isPresent()) {
      return -1;
    }
    if (doctor.getAvailableTimes() != null) {
      validateAvailabilityTimes(doctor.getAvailableTimes());
    }
    doctor.setPassword(passwordService.encode(doctor.getPassword()));
    doctorRepository.save(doctor);
    return 1;
  }

  @Transactional
  public int updateDoctor(Long id, Doctor updates) {
    Optional<Doctor> doctorOptional = doctorRepository.findById(id);
    if (doctorOptional.isEmpty()) {
      return -1;
    }

    Doctor doctor = doctorOptional.get();
    if (updates.getEmail() != null
        && !updates.getEmail().equalsIgnoreCase(doctor.getEmail())
        && doctorRepository.findByEmailIgnoreCase(updates.getEmail()).isPresent()) {
      return 0;
    }

    if (updates.getName() != null) {
      doctor.setName(updates.getName());
    }
    if (updates.getSpecialty() != null) {
      doctor.setSpecialty(updates.getSpecialty());
    }
    if (updates.getEmail() != null) {
      doctor.setEmail(updates.getEmail());
    }
    if (updates.getPhone() != null) {
      doctor.setPhone(updates.getPhone());
    }
    if (updates.getAvailableTimes() != null && !updates.getAvailableTimes().isEmpty()) {
      validateAvailabilityTimes(updates.getAvailableTimes());
      doctor.setAvailableTimes(updates.getAvailableTimes());
    }
    if (updates.getPassword() != null && !updates.getPassword().isBlank()) {
      doctor.setPassword(updates.getPassword());
    }

    Set<ConstraintViolation<Doctor>> violations = validator.validate(doctor);
    if (!violations.isEmpty()) {
      throw new ConstraintViolationException(violations);
    }
    if (updates.getPassword() != null && !updates.getPassword().isBlank()) {
      doctor.setPassword(passwordService.encode(updates.getPassword()));
    }
    doctorRepository.save(doctor);
    return 1;
  }

  @Transactional
  public int deleteDoctor(Long doctorId) {
    Optional<Doctor> doctorOptional = doctorRepository.findById(doctorId);
    if (doctorOptional.isEmpty()) {
      return -1;
    }
    availabilityOverrideRepository.deleteAllByDoctor_Id(doctorId);
    appointmentRepository.deleteAllByDoctor_Id(doctorId);
    doctorRepository.delete(doctorOptional.get());
    return 1;
  }

  @Transactional(readOnly = true)
  public List<String> getDoctorAvailability(Long doctorId, LocalDate date) {
    Optional<Doctor> doctorOptional = doctorRepository.findById(doctorId);
    if (doctorOptional.isEmpty() || date.isBefore(LocalDate.now())) {
      return List.of();
    }

    LocalDateTime start = date.atStartOfDay();
    LocalDateTime end = date.plusDays(1).atStartOfDay();
    List<Appointment> appointments =
        appointmentRepository.findByDoctor_IdAndAppointmentTimeGreaterThanEqualAndAppointmentTimeLessThan(
            doctorId, start, end);

    LinkedHashSet<String> dateAvailability = new LinkedHashSet<>(doctorOptional.get().getAvailableTimes());
    availabilityOverrideRepository.findByDoctor_IdAndAvailabilityDate(doctorId, date)
        .forEach(override -> {
          if (override.isAvailable()) {
            dateAvailability.add(override.getTimeSlot());
          } else {
            dateAvailability.remove(override.getTimeSlot());
          }
        });

    return dateAvailability.stream()
        .filter(slot -> isValidAvailabilityTime(slot))
        .filter(slot -> {
          LocalTime slotStart = parseStart(slot);
          LocalDateTime candidateStart = date.atTime(slotStart);
          LocalDateTime candidateEnd = candidateStart.plusHours(1);
          return candidateStart.isAfter(LocalDateTime.now())
              && appointments.stream().noneMatch(appointment -> appointment.getStatus() == 0
                  && overlaps(candidateStart, candidateEnd, appointment.getAppointmentTime(),
                      appointment.getAppointmentTime().plusHours(1)));
        })
        .sorted(java.util.Comparator.comparing(DoctorService::parseStart))
        .toList();
  }

  @Transactional
  public void setAvailabilityOverride(Long doctorId, AvailabilityUpdate update) {
    LocalDate date = update.getDate();
    String slot = update.getTimeSlot().trim();
    if (date.isBefore(LocalDate.now()) || !isValidAvailabilityTime(slot)) {
      throw new IllegalArgumentException("Availability must be a valid one-hour slot on a current or future date");
    }

    LocalDateTime slotStart = date.atTime(parseStart(slot));
    if (!slotStart.isAfter(LocalDateTime.now())) {
      throw new IllegalArgumentException("Availability cannot be changed for a past time");
    }
    Doctor doctor = doctorRepository.findByIdForUpdate(doctorId)
        .orElseThrow(() -> new IllegalArgumentException("Doctor not found"));
    if (!update.getAvailable()) {
      LocalDateTime slotEnd = slotStart.plusHours(1);
      boolean hasBooking = appointmentRepository
          .findByDoctor_IdAndAppointmentTimeGreaterThanEqualAndAppointmentTimeLessThan(
              doctorId, date.atStartOfDay(), date.plusDays(1).atStartOfDay())
          .stream()
          .anyMatch(appointment -> appointment.getStatus() == Appointment.STATUS_SCHEDULED
              && overlaps(slotStart, slotEnd, appointment.getAppointmentTime(),
                  appointment.getAppointmentTime().plusHours(1)));
      if (hasBooking) {
        throw new IllegalArgumentException("A booked time slot cannot be marked unavailable");
      }
    }
    DoctorAvailabilityOverride override = availabilityOverrideRepository
        .findByDoctor_IdAndAvailabilityDateAndTimeSlot(doctorId, date, slot)
        .orElseGet(DoctorAvailabilityOverride::new);
    override.setDoctor(doctor);
    override.setAvailabilityDate(date);
    override.setTimeSlot(slot);
    override.setAvailable(update.getAvailable());
    availabilityOverrideRepository.save(override);
  }

  @Transactional(readOnly = true)
  public List<Doctor> findDoctorByName(String name) {
    if (normalize(name) == null) {
      return getDoctors();
    }
    return doctorRepository.findByNameContainingIgnoreCase(name.trim());
  }

  @Transactional(readOnly = true)
  public List<Doctor> filterDoctorByNameAndSpecialty(String name, String specialty) {
    String normalizedName = normalize(name);
    String normalizedSpecialty = normalize(specialty);
    if (normalizedName == null && normalizedSpecialty == null) {
      return getDoctors();
    }
    if (normalizedName == null) {
      return filterDoctorBySpecialty(normalizedSpecialty);
    }
    if (normalizedSpecialty == null) {
      return findDoctorByName(normalizedName);
    }
    return doctorRepository.findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(
        normalizedName, normalizedSpecialty);
  }

  @Transactional(readOnly = true)
  public List<Doctor> filterDoctorBySpecialty(String specialty) {
    return doctorRepository.findBySpecialtyIgnoreCase(specialty);
  }

  @Transactional(readOnly = true)
  public List<Doctor> filterDoctorByTime(String time) {
    String normalizedTime = normalize(time);
    if (normalizedTime == null) {
      return getDoctors();
    }
    return getDoctors().stream()
        .filter(doctor -> doctor.getAvailableTimes().stream()
            .anyMatch(slot -> matchesTimeOfDay(slot, normalizedTime)))
        .toList();
  }

  @Transactional(readOnly = true)
  public List<Doctor> filterDoctorByNameAndTime(String name, String time) {
    String normalizedName = normalize(name);
    String normalizedTime = normalize(time);
    return getDoctors().stream()
        .filter(doctor -> normalizedName == null
            || doctor.getName().toLowerCase(Locale.ROOT)
                .contains(normalizedName.toLowerCase(Locale.ROOT)))
        .filter(doctor -> normalizedTime == null || doctor.getAvailableTimes().stream()
            .anyMatch(slot -> matchesTimeOfDay(slot, normalizedTime)))
        .toList();
  }

  @Transactional(readOnly = true)
  public List<Doctor> filterDoctorByTimeAndSpecialty(String time, String specialty) {
    String normalizedTime = normalize(time);
    String normalizedSpecialty = normalize(specialty);
    if (normalizedSpecialty == null) {
      return normalizedTime == null ? getDoctors() : filterDoctorByTime(normalizedTime);
    }
    return doctorRepository.findBySpecialtyIgnoreCase(normalizedSpecialty).stream()
        .filter(doctor -> normalizedTime == null || doctor.getAvailableTimes().stream()
            .anyMatch(slot -> matchesTimeOfDay(slot, normalizedTime)))
        .toList();
  }

  @Transactional(readOnly = true)
  public List<Doctor> filterDoctorByNameAndSpecialtyAndTime(
      String name, String specialty, String time) {
    String normalizedName = normalize(name);
    String normalizedSpecialty = normalize(specialty);
    String normalizedTime = normalize(time);
    return getDoctors().stream()
        .filter(doctor -> normalizedName == null
            || doctor.getName().toLowerCase(Locale.ROOT)
                .contains(normalizedName.toLowerCase(Locale.ROOT)))
        .filter(doctor -> normalizedSpecialty == null
            || doctor.getSpecialty().equalsIgnoreCase(normalizedSpecialty))
        .filter(doctor -> normalizedTime == null || doctor.getAvailableTimes().stream()
            .anyMatch(slot -> matchesTimeOfDay(slot, normalizedTime)))
        .toList();
  }

  public boolean isAvailableAt(Doctor doctor, LocalDateTime appointmentTime) {
    return isAvailableAt(doctor, appointmentTime, null);
  }

  public boolean isAvailableAt(
      Doctor doctor, LocalDateTime appointmentTime, Long ignoredAppointmentId) {
    if (appointmentTime == null || !appointmentTime.isAfter(LocalDateTime.now())) {
      return false;
    }
    LocalTime start = appointmentTime.toLocalTime();
    String requestedSlot = start + "-" + start.plusHours(1);
    boolean listed = doctor.getAvailableTimes().stream().anyMatch(slot -> {
      if (!isValidAvailabilityTime(slot)) {
        return false;
      }
      LocalTime slotStart = parseStart(slot);
      LocalTime slotEnd = parseEnd(slot);
      return slotStart.equals(start) && slotEnd.equals(start.plusHours(1));
    });
    var override = availabilityOverrideRepository
        .findByDoctor_IdAndAvailabilityDateAndTimeSlot(
            doctor.getId(), appointmentTime.toLocalDate(), requestedSlot);
    if (override.isPresent()) {
      listed = override.get().isAvailable();
    }
    if (!listed) {
      return false;
    }

    LocalDateTime startOfDay = appointmentTime.toLocalDate().atStartOfDay();
    LocalDateTime endOfDay = startOfDay.plusDays(1);
    return appointmentRepository
        .findByDoctor_IdAndAppointmentTimeGreaterThanEqualAndAppointmentTimeLessThan(
            doctor.getId(), startOfDay, endOfDay)
        .stream()
        .filter(appointment -> appointment.getStatus() == 0
            && !appointment.getId().equals(ignoredAppointmentId))
        .noneMatch(appointment -> overlaps(appointmentTime, appointmentTime.plusHours(1),
            appointment.getAppointmentTime(), appointment.getAppointmentTime().plusHours(1)));
  }

  public static void validateAvailabilityTimes(List<String> availableTimes) {
    for (String slot : availableTimes) {
      if (!isValidAvailabilityTime(slot)) {
        throw new IllegalArgumentException("Available times must use HH:mm-HH:mm format with a one-hour duration");
      }
    }
  }

  private static boolean isValidAvailabilityTime(String slot) {
    if (slot == null) {
      return false;
    }
    String[] bounds = slot.split("-", -1);
    if (bounds.length != 2) {
      return false;
    }
    try {
      LocalTime start = LocalTime.parse(bounds[0].trim());
      LocalTime end = LocalTime.parse(bounds[1].trim());
      return start.plusHours(1).equals(end);
    } catch (DateTimeParseException ex) {
      return false;
    }
  }

  private static LocalTime parseStart(String slot) {
    return LocalTime.parse(slot.split("-", 2)[0].trim());
  }

  private static LocalTime parseEnd(String slot) {
    return LocalTime.parse(slot.split("-", 2)[1].trim());
  }

  private static boolean matchesTimeOfDay(String slot, String time) {
    if (time == null || !isValidAvailabilityTime(slot)) {
      return false;
    }
    String normalizedTime = time.toUpperCase(Locale.ROOT);
    int hour = parseStart(slot).getHour();
    if ("AM".equals(normalizedTime)) {
      return hour < 12;
    }
    if ("PM".equals(normalizedTime)) {
      return hour >= 12;
    }
    return slot.toLowerCase(Locale.ROOT).contains(time.toLowerCase(Locale.ROOT));
  }

  private static boolean overlaps(
      LocalDateTime firstStart,
      LocalDateTime firstEnd,
      LocalDateTime secondStart,
      LocalDateTime secondEnd) {
    return firstStart.isBefore(secondEnd) && secondStart.isBefore(firstEnd);
  }

  private static String normalize(String value) {
    if (value == null || value.isBlank() || "null".equalsIgnoreCase(value)) {
      return null;
    }
    return value.trim();
  }
}
