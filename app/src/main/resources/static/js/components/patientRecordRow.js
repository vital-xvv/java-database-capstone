export function createPatientRecordRow(appointment) {
  const row = document.createElement("tr");
  const values = [
    appointment.appointmentDate,
    appointment.id,
    appointment.patientId
  ];
  values.forEach(value => {
    const cell = document.createElement("td");
    cell.textContent = value ?? "";
    row.appendChild(cell);
  });

  const actionCell = document.createElement("td");
  if (appointment.status === 1 || appointment.status === 3) {
    const link = document.createElement("a");
    link.textContent = appointment.status === 3 ? "View prescription" : "Add prescription";
    const query = new URLSearchParams({
      appointmentId: appointment.id,
      patientName: appointment.patientName || ""
    });
    if (appointment.status === 3) query.set("mode", "view");
    link.href = `/pages/addPrescription.html?${query.toString()}`;
    actionCell.appendChild(link);
  } else {
    actionCell.textContent = appointment.status === 2 ? "Canceled" : "No prescription";
  }
  row.appendChild(actionCell);
  return row;
}
