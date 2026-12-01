import { getPatientAppointments, getPatientData, filterAppointments } from "./services/patientServices.js";
import { cancelAppointment } from "./services/appointmentRecordService.js";

const tableBody = document.getElementById("patientTableBody");
const token = localStorage.getItem("token");
let patientId;

document.addEventListener("DOMContentLoaded", initializePage);

async function initializePage() {
  try {
    if (!token) throw new Error("Please log in to view your appointments.");
    const patient = await getPatientData(token);
    patientId = Number(patient.id);
    const appointments = await getPatientAppointments(patientId, token, "patient");
    renderAppointments(appointments);
  } catch (error) {
    console.error("Could not load patient appointments:", error);
    renderMessage(error.message || "Failed to load your appointments.");
  }
}

function renderAppointments(appointments) {
  if (!tableBody) return;
  tableBody.replaceChildren();
  if (!appointments.length) {
    renderMessage("No appointments found.");
    return;
  }

  appointments.forEach(appointment => {
    const row = document.createElement("tr");
    const values = [
      appointment.patientName || "You",
      appointment.doctorName,
      appointment.appointmentDate,
      appointment.appointmentTimeOnly
    ];
    values.forEach(value => {
      const cell = document.createElement("td");
      cell.textContent = value ?? "";
      row.appendChild(cell);
    });

    const actions = document.createElement("td");
    if (appointment.status === 0) {
      const edit = document.createElement("button");
      edit.type = "button";
      edit.textContent = "Edit";
      edit.addEventListener("click", () => redirectToUpdatePage(appointment));
      const cancel = document.createElement("button");
      cancel.type = "button";
      cancel.textContent = "Cancel";
      cancel.addEventListener("click", () => cancelPatientAppointment(appointment.id));
      actions.append(edit, cancel);
    } else {
      actions.textContent = appointment.status === 2
        ? "Canceled"
        : appointment.status === 3 ? "Prescription issued" : "Completed";
    }
    row.appendChild(actions);
    tableBody.appendChild(row);
  });
}

function redirectToUpdatePage(appointment) {
  const query = new URLSearchParams({
    appointmentId: appointment.id,
    patientId: appointment.patientId,
    patientName: appointment.patientName || "You",
    doctorName: appointment.doctorName,
    doctorId: appointment.doctorId,
    appointmentDate: appointment.appointmentDate,
    appointmentTime: appointment.appointmentTimeOnly
  });
  window.location.href = `/pages/updateAppointment.html?${query.toString()}`;
}

async function cancelPatientAppointment(appointmentId) {
  if (!window.confirm("Cancel this appointment?")) return;
  try {
    await cancelAppointment(appointmentId, token);
    await handleFilterChange();
  } catch (error) {
    alert(error.message || "Could not cancel this appointment.");
  }
}

async function handleFilterChange() {
  const name = document.getElementById("searchBar")?.value.trim() || null;
  const selected = document.getElementById("appointmentFilter")?.value;
  const condition = selected === "allAppointments" ? null : selected || null;
  try {
    const result = await filterAppointments(condition, name, token);
    renderAppointments((result.appointments || [])
      .filter(appointment => appointment.patientId === patientId));
  } catch (error) {
    console.error("Could not filter appointments:", error);
    renderMessage(error.message || "Could not filter appointments.");
  }
}

function renderMessage(message) {
  if (!tableBody) return;
  tableBody.replaceChildren();
  const row = document.createElement("tr");
  const cell = document.createElement("td");
  cell.colSpan = 5;
  cell.textContent = message;
  row.appendChild(cell);
  tableBody.appendChild(row);
}

document.getElementById("searchBar")?.addEventListener("input", handleFilterChange);
document.getElementById("appointmentFilter")?.addEventListener("change", handleFilterChange);
