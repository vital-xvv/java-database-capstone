import { API_BASE_URL } from "./config/config.js";
import { openModal } from "./components/modals.js";
import { createDoctorCard } from "./components/doctorCard.js";
import { deleteDoctor, filterDoctors, getDoctors, saveDoctor, updateDoctor } from "./services/doctorServices.js";

window.openModal = openModal;

document.addEventListener("DOMContentLoaded", () => {
  document.getElementById("addDoctorBtn")?.addEventListener("click", () => openModal("addDoctor"));
  window.addEventListener("clinic:open-add-doctor", () => openModal("addDoctor"));
  window.addEventListener("clinic:edit-doctor", event => openModal("editDoctor", event.detail));
  document.getElementById("searchBar")?.addEventListener("input", filterDoctorsOnChange);
  document.getElementById("filterTime")?.addEventListener("change", filterDoctorsOnChange);
  document.getElementById("filterSpecialty")?.addEventListener("change", filterDoctorsOnChange);
  document.getElementById("monthlyStatsBtn")?.addEventListener("click", loadMonthlyStats);
  loadDoctorCards();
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
  try {
    const name = document.getElementById("searchBar")?.value.trim() || null;
    const time = document.getElementById("filterTime")?.value || null;
    const specialty = document.getElementById("filterSpecialty")?.value || null;
    const result = await filterDoctors(name, time, specialty);
    renderDoctorCards(result.doctors || []);
  } catch (error) {
    console.error("Failed to filter doctors:", error);
    showMessage(error.message || "Failed to filter doctors.");
  }
}

function renderDoctorCards(doctors) {
  const content = document.getElementById("content");
  if (!content) return;
  content.replaceChildren();
  if (doctors.length === 0) {
    showMessage("No doctors found with the given filters.");
    return;
  }
  doctors.forEach(doctor => content.appendChild(createDoctorCard(doctor)));
}

window.adminAddDoctor = async function adminAddDoctor() {
  const doctor = readDoctorForm();
  const token = localStorage.getItem("token");
  if (!token) {
    alert("Your session has expired. Please log in again.");
    return;
  }

  const result = await saveDoctor(doctor, token);
  if (!result.success) {
    alert(result.message || "Doctor could not be added.");
    return;
  }
  closeModal();
  await loadDoctorCards();
  alert(result.message);
};

window.adminUpdateDoctor = async function adminUpdateDoctor(doctorId) {
  const doctor = readDoctorForm();
  if (!doctor.password) delete doctor.password;
  if (!doctor.phone) delete doctor.phone;
  if (doctor.availableTimes.length === 0) delete doctor.availableTimes;

  const token = localStorage.getItem("token");
  if (!token) {
    alert("Your session has expired. Please log in again.");
    return;
  }

  const result = await updateDoctor(doctorId, doctor, token);
  if (!result.success) {
    alert(result.message || "Doctor could not be updated.");
    return;
  }
  closeModal();
  await loadDoctorCards();
  alert(result.message);
};

window.removeDoctor = async function removeDoctor(doctorId) {
  const token = localStorage.getItem("token");
  if (!token) {
    alert("Your session has expired. Please log in again.");
    return;
  }
  if (!window.confirm("Delete this doctor and their appointment records?")) return;
  const result = await deleteDoctor(doctorId, token);
  if (!result.success) {
    alert(result.message || "Doctor could not be deleted.");
    return;
  }
  await loadDoctorCards();
};

function readDoctorForm() {
  return {
    name: document.getElementById("doctorName").value.trim(),
    specialty: document.getElementById("specialization").value.trim(),
    email: document.getElementById("doctorEmail").value.trim(),
    password: document.getElementById("doctorPassword").value,
    phone: document.getElementById("doctorPhone").value.trim(),
    availableTimes: [...document.querySelectorAll('input[name="availability"]:checked')]
      .map(input => input.value)
  };
}

async function loadMonthlyStats() {
  const token = localStorage.getItem("token");
  const output = document.getElementById("monthlyStats");
  if (!token || !output) return;
  output.textContent = "Loading monthly appointment totals…";
  try {
    const response = await fetch(
      `${API_BASE_URL}/admin/stats/monthly/${encodeURIComponent(token)}`
    );
    const result = await response.json();
    if (!response.ok) throw new Error(result.message || "Could not load statistics.");
    output.replaceChildren();
    for (const month of result.monthlyAppointments || []) {
      const item = document.createElement("li");
      item.textContent = `${month.month}: ${month.appointment_count}`;
      output.appendChild(item);
    }
    if (output.childElementCount === 0) output.textContent = "No appointment data yet.";
  } catch (error) {
    console.error("Failed to load monthly statistics:", error);
    output.textContent = error.message || "Could not load statistics.";
  }
}

function showMessage(message) {
  const content = document.getElementById("content");
  if (!content) return;
  content.replaceChildren();
  const paragraph = document.createElement("p");
  paragraph.textContent = message;
  content.appendChild(paragraph);
}

function closeModal() {
  const modal = document.getElementById("modal");
  if (modal) modal.style.display = "none";
}
