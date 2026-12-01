import { getDoctors, filterDoctors, getDoctorAvailability } from "./services/doctorServices.js";
import { createDoctorCard } from "./components/doctorCard.js";
import { bookAppointment } from "./services/appointmentRecordService.js";

document.addEventListener("DOMContentLoaded", () => {
  loadDoctorCards();
  document.getElementById("searchBar")?.addEventListener("input", filterDoctorsOnChange);
  document.getElementById("filterTime")?.addEventListener("change", filterDoctorsOnChange);
  document.getElementById("filterSpecialty")?.addEventListener("change", filterDoctorsOnChange);
});

async function loadDoctorCards() {
  try {
    renderDoctorCards(await getDoctors());
  } catch (error) {
    console.error("Failed to load doctors:", error);
    showMessage(error.message || "Failed to load doctors.");
  }
}

async function filterDoctorsOnChange() {
  const name = document.getElementById("searchBar")?.value.trim() || null;
  const time = document.getElementById("filterTime")?.value || null;
  const specialty = document.getElementById("filterSpecialty")?.value || null;
  try {
    const result = await filterDoctors(name, time, specialty);
    renderDoctorCards(result.doctors || []);
  } catch (error) {
    console.error("Failed to filter doctors:", error);
    showMessage(error.message || "Could not filter doctors.");
  }
}

function renderDoctorCards(doctors) {
  const content = document.getElementById("content");
  if (!content) return;
  content.replaceChildren();
  if (!doctors.length) {
    showMessage("No doctors found with the selected filters.");
    return;
  }
  doctors.forEach(doctor => content.appendChild(createDoctorCard(doctor)));
}

export function showBookingOverlay(_event, doctor, patient) {
  document.querySelector(".modalApp")?.remove();
  const modal = document.createElement("section");
  modal.className = "modalApp";
  modal.setAttribute("role", "dialog");
  modal.setAttribute("aria-modal", "true");

  const heading = document.createElement("h2");
  heading.textContent = "Book an appointment";
  const patientLabel = document.createElement("label");
  patientLabel.textContent = `Patient: ${patient.name}`;
  const doctorLabel = document.createElement("p");
  doctorLabel.textContent = `Doctor: ${doctor.name} (${doctor.specialty})`;
  const dateLabel = document.createElement("label");
  dateLabel.htmlFor = "appointment-date";
  dateLabel.textContent = "Date";
  const dateInput = document.createElement("input");
  dateInput.type = "date";
  dateInput.id = "appointment-date";
  dateInput.min = localDateString(new Date());
  const timeLabel = document.createElement("label");
  timeLabel.htmlFor = "appointment-time";
  timeLabel.textContent = "Available time";
  const timeSelect = document.createElement("select");
  timeSelect.id = "appointment-time";
  const placeholder = document.createElement("option");
  placeholder.value = "";
  placeholder.textContent = "Select a date first";
  timeSelect.appendChild(placeholder);
  const confirmButton = document.createElement("button");
  confirmButton.type = "button";
  confirmButton.textContent = "Confirm booking";
  const closeButton = document.createElement("button");
  closeButton.type = "button";
  closeButton.textContent = "Close";

  modal.append(
    heading, patientLabel, doctorLabel, dateLabel, dateInput,
    timeLabel, timeSelect, confirmButton, closeButton
  );
  document.body.appendChild(modal);

  closeButton.addEventListener("click", () => modal.remove());
  dateInput.addEventListener("change", async () => {
    timeSelect.replaceChildren();
    const prompt = document.createElement("option");
    prompt.value = "";
    prompt.textContent = "Select time";
    timeSelect.appendChild(prompt);
    if (!dateInput.value) return;
    try {
      const times = await getDoctorAvailability(doctor.id, dateInput.value);
      times.forEach(time => {
        const option = document.createElement("option");
        option.value = time;
        option.textContent = time;
        timeSelect.appendChild(option);
      });
      if (times.length === 0) prompt.textContent = "No available times";
    } catch (error) {
      prompt.textContent = "Could not load availability";
      alert(error.message || "Could not load availability.");
    }
  });

  confirmButton.addEventListener("click", async () => {
    if (!dateInput.value || !timeSelect.value) {
      alert("Choose an available date and time.");
      return;
    }
    const token = localStorage.getItem("token");
    const startTime = timeSelect.value.split("-")[0];
    const appointment = {
      doctor: { id: doctor.id },
      patient: { id: patient.id },
      appointmentTime: `${dateInput.value}T${startTime}:00`,
      status: 0
    };
    try {
      const result = await bookAppointment(appointment, token);
      if (!result.success) throw new Error(result.message);
      alert("Appointment booked successfully.");
      modal.remove();
    } catch (error) {
      alert(error.message || "Could not book the appointment.");
    }
  });
}

window.showBookingOverlay = showBookingOverlay;

function showMessage(message) {
  const content = document.getElementById("content");
  if (!content) return;
  content.replaceChildren();
  const paragraph = document.createElement("p");
  paragraph.textContent = message;
  content.appendChild(paragraph);
}

function localDateString(date) {
  const localDate = new Date(date.getTime() - date.getTimezoneOffset() * 60_000);
  return localDate.toISOString().slice(0, 10);
}
