export function getAppointments(appointment) {
  const row = document.createElement("tr");
  [
    appointment.patientName || "You",
    appointment.doctorName,
    appointment.appointmentDate,
    appointment.appointmentTimeOnly
  ].forEach(value => {
    const cell = document.createElement("td");
    cell.textContent = value ?? "";
    row.appendChild(cell);
  });

  const actionCell = document.createElement("td");
  if (appointment.status === 0) {
    const link = document.createElement("a");
    link.textContent = "Edit";
    const query = new URLSearchParams({
      appointmentId: appointment.id,
      patientId: appointment.patientId,
      patientName: appointment.patientName || "You",
      doctorName: appointment.doctorName,
      doctorId: appointment.doctorId,
      appointmentDate: appointment.appointmentDate,
      appointmentTime: appointment.appointmentTimeOnly
    });
    link.href = `/pages/updateAppointment.html?${query.toString()}`;
    actionCell.appendChild(link);
  } else {
    actionCell.textContent = appointment.status === 2 ? "Canceled" : "Completed";
  }
  row.appendChild(actionCell);
  return row;
}
