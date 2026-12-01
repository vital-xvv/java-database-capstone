import { updateAppointment } from "./services/appointmentRecordService.js";
import { getDoctorAvailability } from "./services/doctorServices.js";

document.addEventListener("DOMContentLoaded", initializePage);

async function initializePage() {
  const token = localStorage.getItem("token");
  const params = new URLSearchParams(window.location.search);
  const appointmentId = params.get("appointmentId");
  const patientId = params.get("patientId");
  const doctorId = params.get("doctorId");
  const dateInput = document.getElementById("appointmentDate");
  const timeSelect = document.getElementById("appointmentTime");

  if (!token || !appointmentId || !patientId || !doctorId || !dateInput || !timeSelect) {
    alert("Missing appointment information. Returning to appointments.");
    window.location.href = "/pages/patientAppointments.html";
    return;
  }

  dateInput.min = localDateString(new Date());
  document.getElementById("patientName").value = params.get("patientName") || "You";
  document.getElementById("doctorName").value = params.get("doctorName") || "";
  dateInput.value = params.get("appointmentDate") || "";

  const loadTimes = async (preferredTime = "") => {
    timeSelect.replaceChildren();
    const prompt = document.createElement("option");
    prompt.value = "";
    prompt.textContent = "Select an available time";
    timeSelect.appendChild(prompt);
    if (!dateInput.value) return;
    try {
      const availableTimes = await getDoctorAvailability(doctorId, dateInput.value);
      const originalDate = params.get("appointmentDate");
      if (dateInput.value === originalDate && preferredTime
          && !availableTimes.some(slot => slot.startsWith(preferredTime))) {
        const [hours, minutes] = preferredTime.split(":").map(Number);
        const endMinutes = (hours * 60 + minutes + 60) % (24 * 60);
        const end = `${String(Math.floor(endMinutes / 60)).padStart(2, "0")}:${String(endMinutes % 60).padStart(2, "0")}`;
        availableTimes.push(`${preferredTime}-${end}`);
      }
      availableTimes.forEach(slot => {
        const option = document.createElement("option");
        option.value = slot;
        option.textContent = slot;
        timeSelect.appendChild(option);
      });
      const selectedSlot = availableTimes.find(slot => slot.startsWith(preferredTime));
      if (selectedSlot) timeSelect.value = selectedSlot;
      if (availableTimes.length === 0) prompt.textContent = "No available times";
    } catch (error) {
      alert(error.message || "Could not load doctor availability.");
    }
  };

  await loadTimes(params.get("appointmentTime") || "");
  dateInput.addEventListener("change", () => loadTimes());

  document.getElementById("updateAppointmentForm").addEventListener("submit", async event => {
    event.preventDefault();
    if (!dateInput.value || !timeSelect.value) {
      alert("Choose an available date and time.");
      return;
    }
    const startTime = timeSelect.value.split("-")[0];
    const appointment = {
      id: appointmentId,
      doctor: { id: doctorId },
      patient: { id: patientId },
      appointmentTime: `${dateInput.value}T${startTime}:00`,
      status: 0
    };

    try {
      const result = await updateAppointment(appointment, token);
      if (!result.success) throw new Error(result.message);
      alert("Appointment updated successfully.");
      window.location.href = "/pages/patientAppointments.html";
    } catch (error) {
      alert(error.message || "Could not update the appointment.");
    }
  });
}

function localDateString(date) {
  const localDate = new Date(date.getTime() - date.getTimezoneOffset() * 60_000);
  return localDate.toISOString().slice(0, 10);
}
