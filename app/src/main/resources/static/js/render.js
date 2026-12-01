window.selectRole = function selectRole(role) {
  localStorage.setItem("userRole", role);
  const token = localStorage.getItem("token");

  if (role === "admin" && token) {
    window.location.href = `/adminDashboard/${encodeURIComponent(token)}`;
  } else if (role === "doctor" && token) {
    window.location.href = `/doctorDashboard/${encodeURIComponent(token)}`;
  } else if (role === "loggedPatient") {
    window.location.href = "/pages/loggedPatientDashboard.html";
  } else if (role === "patient") {
    window.location.href = "/pages/patientDashboard.html";
  }
};

window.renderContent = function renderContent() {
  const role = localStorage.getItem("userRole");
  if (!role && window.location.pathname !== "/") {
    window.location.href = "/";
  }
};
