import { getDoctors, filterDoctors } from "./services/doctorServices.js";
import { openModal } from "./components/modals.js";
import { createDoctorCard } from "./components/doctorCard.js";
import { patientSignup, patientLogin } from "./services/patientServices.js";

window.openModal = openModal;

document.addEventListener("DOMContentLoaded", () => {
  document.getElementById("patientSignup")?.addEventListener("click", () => openModal("patientSignup"));
  document.getElementById("patientLogin")?.addEventListener("click", () => openModal("patientLogin"));
  window.addEventListener("clinic:open-patient-modal", event => openModal(event.detail.type));
  document.getElementById("searchBar")?.addEventListener("input", filterDoctorsOnChange);
  document.getElementById("filterTime")?.addEventListener("change", filterDoctorsOnChange);
  document.getElementById("filterSpecialty")?.addEventListener("change", filterDoctorsOnChange);
  loadDoctorCards();
});

async function loadDoctorCards() {
  try {
    renderDoctorCards(await getDoctors());
  } catch (error) {
    console.error("Failed to load doctors:", error);
    renderMessage(error.message || "Failed to load doctors.");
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
    renderMessage(error.message || "Could not filter doctors.");
  }
}

function renderDoctorCards(doctors) {
  const content = document.getElementById("content");
  if (!content) return;
  content.replaceChildren();
  if (doctors.length === 0) {
    renderMessage("No doctors found with the selected filters.");
    return;
  }
  doctors.forEach(doctor => content.appendChild(createDoctorCard(doctor)));
}

function renderMessage(message) {
  const content = document.getElementById("content");
  if (!content) return;
  content.replaceChildren();
  const paragraph = document.createElement("p");
  paragraph.textContent = message;
  content.appendChild(paragraph);
}

window.signupPatient = async function signupPatientHandler() {
  const patient = {
    name: document.getElementById("name").value.trim(),
    email: document.getElementById("email").value.trim(),
    password: document.getElementById("password").value,
    phone: document.getElementById("phone").value.trim(),
    address: document.getElementById("address").value.trim()
  };
  const result = await patientSignup(patient);
  if (!result.success) {
    alert(result.message || "Registration failed.");
    return;
  }
  alert(result.message || "Registration successful. Please log in.");
  openModal("patientLogin");
};

window.loginPatient = async function loginPatientHandler() {
  const credentials = {
    email: document.getElementById("email").value.trim(),
    password: document.getElementById("password").value
  };
  try {
    const response = await patientLogin(credentials);
    const result = await response.json();
    if (!response.ok) throw new Error(result.message || "Invalid credentials.");
    localStorage.setItem("token", result.token);
    window.selectRole("loggedPatient");
  } catch (error) {
    alert(error.message || "Unable to log in. Try again.");
  }
};
