import { getAllAppointments, completeAppointment } from "./services/appointmentRecordService.js";
import { createPatientRow } from "./components/patientRows.js";
import { getDoctorProfile, setDoctorAvailability, updateDoctor } from "./services/doctorServices.js";

const tableBody = document.getElementById("patientTableBody");
const token = localStorage.getItem("token");
let selectedDate = localDateString(new Date());
let patientName = null;

document.addEventListener("DOMContentLoaded", initializeDashboard);

async function initializeDashboard() {
  if (!token) {
    localStorage.removeItem("userRole");
    window.location.href = "/";
    return;
  }

  const datePicker = document.getElementById("datePicker");
  if (datePicker) {
    datePicker.value = selectedDate;
    datePicker.min = selectedDate;
    datePicker.addEventListener("change", event => {
      selectedDate = event.target.value;
      loadAppointments();
    });
  }
  document.getElementById("todayButton")?.addEventListener("click", () => {
    selectedDate = localDateString(new Date());
    if (datePicker) datePicker.value = selectedDate;
    loadAppointments();
  });
  document.getElementById("searchBar")?.addEventListener("input", event => {
    patientName = event.target.value.trim() || "null";
    loadAppointments();
  });
  window.addEventListener("clinic:complete-appointment", async event => {
    try {
      await completeAppointment(event.detail.appointmentId, token);
      await loadAppointments();
    } catch (error) {
      alert(error.message || "Could not complete the appointment.");
    }
  });

  try {
    const doctor = await getDoctorProfile(token);
    localStorage.setItem("doctorId", String(doctor.id));
    fillProfile(doctor);
    document.getElementById("profileForm")?.addEventListener("submit", updateProfile);
    document.getElementById("availabilityForm")?.addEventListener("submit", updateAvailability);
  } catch (error) {
    console.error("Could not load doctor profile:", error);
    alert(error.message || "Could not load the doctor profile.");
  }

  await loadAppointments();
}

async function loadAppointments() {
  if (!tableBody || !selectedDate || !token) return;

  tableBody.replaceChildren();
  try {
    const result = await getAllAppointments(selectedDate, patientName, token);
    const appointments = result.appointments || [];
    if (appointments.length === 0) {
      setTableMessage(tableBody, "No appointments found for this date.");
      return;
    }
    appointments.forEach(appointment => {
      const patient = {
        id: appointment.patientId,
        name: appointment.patientName,
        phone: appointment.patientPhone,
        email: appointment.patientEmail
      };
      tableBody.appendChild(
        createPatientRow(patient, appointment.id, appointment.doctorId, appointment)
      );
    });
  } catch (error) {
    console.error("Could not load appointments:", error);
    setTableMessage(tableBody, error.message || "Error loading appointments. Try again later.");
  }
}

function fillProfile(doctor) {
  const fields = {
    profileName: doctor.name,
    profileSpecialty: doctor.specialty,
    profileEmail: doctor.email
  };
  Object.entries(fields).forEach(([id, value]) => {
    const input = document.getElementById(id);
    if (input) input.value = value || "";
  });
}

async function updateProfile(event) {
  event.preventDefault();
  const token = localStorage.getItem("token");
  const doctorId = localStorage.getItem("doctorId");
  const updates = {
    name: document.getElementById("profileName").value.trim(),
    specialty: document.getElementById("profileSpecialty").value.trim(),
    email: document.getElementById("profileEmail").value.trim(),
    phone: document.getElementById("profilePhone").value.trim(),
    password: document.getElementById("profilePassword").value
  };
  if (!updates.phone) delete updates.phone;
  if (!updates.password) delete updates.password;

  try {
    const result = await updateDoctor(doctorId, updates, token);
    if (!result.success) throw new Error(result.message);
    alert("Profile updated.");
  } catch (error) {
    alert(error.message || "Could not update your profile.");
  }
}

async function updateAvailability(event) {
  event.preventDefault();
  const token = localStorage.getItem("token");
  const doctorId = localStorage.getItem("doctorId");
  const date = document.getElementById("availabilityDate").value;
  const start = document.getElementById("availabilityTime").value;
  const available = document.getElementById("availabilityAction").value === "available";
  if (!date || !start) {
    alert("Choose a date and time.");
    return;
  }

  const [hours, minutes] = start.split(":").map(Number);
  const startMinutes = hours * 60 + minutes;
  const endMinutes = (startMinutes + 60) % (24 * 60);
  const end = `${String(Math.floor(endMinutes / 60)).padStart(2, "0")}:${String(endMinutes % 60).padStart(2, "0")}`;
  try {
    await setDoctorAvailability(doctorId, token, {
      date,
      timeSlot: `${start}-${end}`,
      available
    });
    await loadAppointments();
    alert(available ? "Time marked available." : "Time marked unavailable.");
  } catch (error) {
    alert(error.message || "Could not update availability.");
  }
}

function setTableMessage(tableBody, message) {
  const row = document.createElement("tr");
  const cell = document.createElement("td");
  cell.colSpan = 5;
  cell.textContent = message;
  row.appendChild(cell);
  tableBody.appendChild(row);
}

function localDateString(date) {
  const localDate = new Date(date.getTime() - date.getTimezoneOffset() * 60_000);
  return localDate.toISOString().slice(0, 10);
}
