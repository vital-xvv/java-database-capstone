package com.project.back_end.services;

import com.project.back_end.models.Appointment;
import com.project.back_end.models.Prescription;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.PrescriptionRepository;
import java.util.Optional;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PrescriptionService {

  private final PrescriptionRepository prescriptionRepository;
  private final AppointmentRepository appointmentRepository;

  public PrescriptionService(
      PrescriptionRepository prescriptionRepository,
      AppointmentRepository appointmentRepository) {
    this.prescriptionRepository = prescriptionRepository;
    this.appointmentRepository = appointmentRepository;
  }

  @Transactional
  public Prescription savePrescription(Prescription request, Long doctorId) {
    Appointment appointment = appointmentRepository.findByIdAndDoctor_Id(request.getAppointmentId(), doctorId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));
    if (appointment.getStatus() != Appointment.STATUS_COMPLETED) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Prescriptions require a completed appointment");
    }
    if (prescriptionRepository.existsByAppointmentId(request.getAppointmentId())) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "A prescription already exists for this appointment");
    }

    request.setPatientName(appointment.getPatient().getName());
    Prescription saved = prescriptionRepository.save(request);
    appointment.setStatus(Appointment.STATUS_PRESCRIPTION_ISSUED);
    appointmentRepository.save(appointment);
    return saved;
  }

  @Transactional
  public org.springframework.http.ResponseEntity<java.util.Map<String, String>> savePrescription(
      Prescription prescription) {
    try {
      Prescription saved = prescriptionRepository.save(prescription);
      return org.springframework.http.ResponseEntity.status(org.springframework.http.HttpStatus.CREATED)
          .body(java.util.Map.of("message", "Prescription saved", "id",
              saved.getId() == null ? "" : saved.getId()));
    } catch (RuntimeException ex) {
      return org.springframework.http.ResponseEntity.status(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR)
          .body(java.util.Map.of("message", "Internal server error"));
    }
  }

  @Transactional(readOnly = true)
  public Optional<Prescription> getPrescription(Long appointmentId, Long doctorId) {
    boolean appointmentBelongsToDoctor =
        appointmentRepository.findByIdAndDoctor_Id(appointmentId, doctorId).isPresent();
    if (!appointmentBelongsToDoctor) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found");
    }
    List<Prescription> prescriptions = prescriptionRepository.findByAppointmentId(appointmentId);
    return prescriptions.isEmpty() ? Optional.empty() : Optional.of(prescriptions.get(0));
  }

  @Transactional(readOnly = true)
  public org.springframework.http.ResponseEntity<java.util.Map<String, Object>> getPrescription(
      Long appointmentId) {
    try {
      List<Prescription> prescriptions = prescriptionRepository.findByAppointmentId(appointmentId);
      if (prescriptions.isEmpty()) {
        return org.springframework.http.ResponseEntity.status(org.springframework.http.HttpStatus.NOT_FOUND)
            .body(java.util.Map.of("message", "No prescription found"));
      }
      return org.springframework.http.ResponseEntity.ok(java.util.Map.of("prescriptions", prescriptions));
    } catch (RuntimeException ex) {
      return org.springframework.http.ResponseEntity.status(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR)
          .body(java.util.Map.of("message", "Internal server error"));
    }
  }
}
