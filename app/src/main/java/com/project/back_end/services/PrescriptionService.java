package com.project.back_end.services;

import com.project.back_end.models.Appointment;
import com.project.back_end.models.Prescription;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.PrescriptionRepository;
import java.util.Optional;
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

  @Transactional(readOnly = true)
  public Optional<Prescription> getPrescription(Long appointmentId, Long doctorId) {
    boolean appointmentBelongsToDoctor =
        appointmentRepository.findByIdAndDoctor_Id(appointmentId, doctorId).isPresent();
    if (!appointmentBelongsToDoctor) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found");
    }
    return prescriptionRepository.findByAppointmentId(appointmentId);
  }
}
