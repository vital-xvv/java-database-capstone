import { getAppointments } from "./components/appointmentRow.js";
import { getAppointmentRecord } from "./services/appointmentRecordService.js";

const tableBody = document.getElementById("patientTableBody");
const filterSelect = document.getElementById("appointmentFilter");

async function loadAppointments(filter = "upcoming") {
  if (!tableBody) return;
  tableBody.replaceChildren();
  try {
    const appointments = await getAppointmentRecord();
    const today = new Date().setHours(0, 0, 0, 0);
    const filteredAppointments = appointments.filter(appointment => {
      const appointmentDate = new Date(appointment.appointmentTime).getTime();
      if (filter === "upcoming") return appointmentDate >= today && appointment.status === 0;
      if (filter === "past") return appointmentDate < today || appointment.status !== 0;
      return true;
    });

    if (filteredAppointments.length === 0) {
      setMessage(`No ${filter} appointments found.`);
      return;
    }
    filteredAppointments.forEach(appointment => {
      tableBody.appendChild(getAppointments(appointment));
    });
  } catch (error) {
    console.error("Could not load appointments:", error);
    setMessage(error.message || "Could not load appointments.");
  }
}

function setMessage(message) {
  const row = document.createElement("tr");
  const cell = document.createElement("td");
  cell.colSpan = 5;
  cell.textContent = message;
  row.appendChild(cell);
  tableBody.appendChild(row);
}

filterSelect?.addEventListener("change", event => loadAppointments(event.target.value));
loadAppointments(filterSelect?.value === "past" ? "past" : "upcoming");
