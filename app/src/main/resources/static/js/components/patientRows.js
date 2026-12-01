export function createPatientRow(patient, appointmentId, doctorId, appointment) {
  const row = document.createElement("tr");
  const patientLink = document.createElement("button");
  patientLink.type = "button";
  patientLink.className = "patient-id";
  patientLink.textContent = patient.name || "Patient";
  patientLink.addEventListener("click", () => {
    const query = new URLSearchParams({ id: patient.id, doctorId }).toString();
    window.location.href = `/pages/patientRecord.html?${query}`;
  });

  const nameCell = document.createElement("td");
  nameCell.appendChild(patientLink);
  const phoneCell = document.createElement("td");
  phoneCell.textContent = patient.phone || "Not provided";
  const emailCell = document.createElement("td");
  emailCell.textContent = patient.email || "Not provided";
  const timeCell = document.createElement("td");
  timeCell.textContent = `${appointment.appointmentDate} ${appointment.appointmentTimeOnly}`;
  const actionCell = document.createElement("td");

  if (appointment.status === 0 && new Date(appointment.endTime) <= new Date()) {
    const completeButton = document.createElement("button");
    completeButton.type = "button";
    completeButton.textContent = "Complete";
    completeButton.addEventListener("click", () => {
      window.dispatchEvent(new CustomEvent("clinic:complete-appointment", {
        detail: { appointmentId }
      }));
    });
    actionCell.appendChild(completeButton);
  } else if (appointment.status === 1 || appointment.status === 3) {
    const prescriptionLink = document.createElement("a");
    prescriptionLink.textContent = appointment.status === 3 ? "View prescription" : "Add prescription";
    const query = new URLSearchParams({
      appointmentId,
      patientName: patient.name || ""
    });
    if (appointment.status === 3) query.set("mode", "view");
    prescriptionLink.href = `/pages/addPrescription.html?${query.toString()}`;
    actionCell.appendChild(prescriptionLink);
  } else {
    actionCell.textContent = appointment.status === 2 ? "Canceled" : "Scheduled";
  }

  row.append(nameCell, phoneCell, emailCell, timeCell, actionCell);
  return row;
}
