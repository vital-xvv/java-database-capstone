function renderHeader() {
  const headerDiv = document.getElementById("header");
  if (!headerDiv) return;

  const role = localStorage.getItem("userRole");
  const path = window.location.pathname;
  let actions = "";

  if (role === "admin") {
    actions = `
      <button id="header-add-doctor" class="adminBtn" type="button">Add Doctor</button>
      <button id="header-logout" class="adminBtn" type="button">Logout</button>`;
  } else if (role === "doctor") {
    actions = `
      <button id="header-home" class="adminBtn" type="button">Appointments</button>
      <button id="header-logout" class="adminBtn" type="button">Logout</button>`;
  } else if (role === "loggedPatient") {
    actions = `
      <button id="header-home" class="adminBtn" type="button">Find Doctors</button>
      <button id="header-appointments" class="adminBtn" type="button">Appointments</button>
      <button id="header-logout" class="adminBtn" type="button">Logout</button>`;
  } else if (role === "patient" || path.endsWith("/patientDashboard.html")) {
    actions = `
      <button id="header-patient-login" class="adminBtn" type="button">Login</button>
      <button id="header-patient-signup" class="adminBtn" type="button">Sign Up</button>`;
  } else if (path === "/") {
    actions = `<a class="adminBtn" href="/pages/patientDashboard.html">Find Doctors</a>`;
  }

  headerDiv.innerHTML = `
    <header class="header">
      <a class="logo-section" href="/" aria-label="Smart Clinic home">
        <img src="/assets/images/logo/logo.png" alt="" class="logo-img">
        <span class="logo-title">Smart Clinic</span>
      </a>
      <nav aria-label="Main navigation">${actions}</nav>
    </header>`;

  document.getElementById("header-add-doctor")?.addEventListener("click", () => {
    window.dispatchEvent(new CustomEvent("clinic:open-add-doctor"));
  });
  document.getElementById("header-home")?.addEventListener("click", () => {
    if (role === "doctor") {
      window.location.href = `/doctorDashboard/${encodeURIComponent(localStorage.getItem("token") || "")}`;
    } else {
      window.location.href = "/pages/loggedPatientDashboard.html";
    }
  });
  document.getElementById("header-appointments")?.addEventListener("click", () => {
    window.location.href = "/pages/patientAppointments.html";
  });
  document.getElementById("header-patient-login")?.addEventListener("click", () => {
    window.dispatchEvent(new CustomEvent("clinic:open-patient-modal", {
      detail: { type: "patientLogin" }
    }));
  });
  document.getElementById("header-patient-signup")?.addEventListener("click", () => {
    window.dispatchEvent(new CustomEvent("clinic:open-patient-modal", {
      detail: { type: "patientSignup" }
    }));
  });
  document.getElementById("header-logout")?.addEventListener("click", logout);
}

async function logout() {
  const role = localStorage.getItem("userRole");
  const token = localStorage.getItem("token");
  const routeRole = role === "loggedPatient" ? "patient" : role;

  try {
    if (token && ["admin", "doctor", "patient"].includes(routeRole)) {
      const response = await fetch(
        `/${routeRole}/logout/${encodeURIComponent(token)}`,
        { method: "POST" }
      );
      if (!response.ok) {
        throw new Error("The server could not invalidate this session.");
      }
    }
  } catch (error) {
    console.error("Logout request failed:", error);
    alert("The session was cleared in this browser, but server logout could not be confirmed.");
  } finally {
    localStorage.removeItem("token");
    localStorage.removeItem("doctorId");
    localStorage.removeItem("userRole");
    window.location.href = routeRole === "patient" ? "/pages/patientDashboard.html" : "/";
  }
}

window.logout = logout;
window.logoutPatient = logout;

if (document.readyState === "loading") {
  document.addEventListener("DOMContentLoaded", renderHeader);
} else {
  renderHeader();
}
