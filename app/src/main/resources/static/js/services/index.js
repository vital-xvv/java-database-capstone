import { API_BASE_URL } from "../config/config.js";
import { openModal } from "../components/modals.js";

const ADMIN_API = `${API_BASE_URL}/admin`;
const DOCTOR_API = `${API_BASE_URL}/doctor/login`;

window.openModal = openModal;

document.addEventListener("DOMContentLoaded", () => {
  document.getElementById("adminLogin")?.addEventListener("click", () => openModal("adminLogin"));
  document.getElementById("doctorLogin")?.addEventListener("click", () => openModal("doctorLogin"));
  document.getElementById("patientPortal")?.addEventListener("click", () => {
    localStorage.setItem("userRole", "patient");
    window.location.href = "/pages/patientDashboard.html";
  });
});

window.adminLoginHandler = async function adminLoginHandler() {
  const username = document.getElementById("username")?.value.trim();
  const password = document.getElementById("password")?.value;
  if (!username || !password) {
    alert("Enter your username and password.");
    return;
  }

  try {
    const response = await fetch(ADMIN_API, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ username, password })
    });
    const result = await response.json();
    if (!response.ok) {
      throw new Error(result.message || "Administrator login failed.");
    }
    localStorage.setItem("token", result.token);
    window.selectRole("admin");
  } catch (error) {
    alert(error.message || "Unable to log in. Try again.");
  }
};

window.doctorLoginHandler = async function doctorLoginHandler() {
  const email = document.getElementById("email")?.value.trim();
  const password = document.getElementById("password")?.value;
  if (!email || !password) {
    alert("Enter your email and password.");
    return;
  }

  try {
    const response = await fetch(DOCTOR_API, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email, password })
    });
    const result = await response.json();
    if (!response.ok) {
      throw new Error(result.message || "Doctor login failed.");
    }
    localStorage.setItem("token", result.token);
    localStorage.setItem("doctorId", String(result.userId));
    window.selectRole("doctor");
  } catch (error) {
    alert(error.message || "Unable to log in. Try again.");
  }
};
