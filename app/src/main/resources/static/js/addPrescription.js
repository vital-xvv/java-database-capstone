import { getPrescription, savePrescription } from "./services/prescriptionServices.js";

document.addEventListener("DOMContentLoaded", initializePrescriptionPage);

async function initializePrescriptionPage() {
  const params = new URLSearchParams(window.location.search);
  const appointmentId = params.get("appointmentId");
  const mode = params.get("mode");
  const token = localStorage.getItem("token");
  const form = document.querySelector(".form-container form");
  const patientName = document.getElementById("patientName");
  const medication = document.getElementById("medicines");
  const dosage = document.getElementById("dosage");
  const notes = document.getElementById("notes");
  const saveButton = document.getElementById("savePrescription");
  const heading = document.getElementById("heading");

  if (!token || !appointmentId || !form) {
    alert("Appointment or doctor session is missing.");
    window.location.href = "/";
    return;
  }
  patientName.value = params.get("patientName") || "";
  heading.textContent = mode === "view" ? "View prescription" : "Add prescription";

  if (mode === "view") {
    try {
      const prescription = await getPrescription(appointmentId, token);
      patientName.value = prescription.patientName || "";
      medication.value = prescription.medication || "";
      dosage.value = prescription.dosage || "";
      notes.value = prescription.doctorNotes || "";
      [patientName, medication, dosage, notes].forEach(field => {
        field.readOnly = true;
      });
      saveButton.hidden = true;
    } catch (error) {
      alert(error.message || "Could not load the prescription.");
      window.location.href = `/doctorDashboard/${encodeURIComponent(token)}`;
      return;
    }
  }

  form.addEventListener("submit", async event => {
    event.preventDefault();
    const prescription = {
      patientName: patientName.value.trim(),
      appointmentId: Number(appointmentId),
      medication: medication.value.trim(),
      dosage: dosage.value.trim(),
      doctorNotes: notes.value.trim() || null
    };
    const result = await savePrescription(prescription, token);
    if (!result.success) {
      alert(result.message || "Could not save the prescription.");
      return;
    }
    alert(result.message || "Prescription saved.");
    window.selectRole("doctor");
  });
}
