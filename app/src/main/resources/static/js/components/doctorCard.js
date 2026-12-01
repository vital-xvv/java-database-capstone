import { getPatientData } from "../services/patientServices.js";

export function createDoctorCard(doctor) {
  const card = document.createElement("article");
  card.className = "doctor-card";

  const name = document.createElement("h3");
  name.textContent = doctor.name;
  const specialty = document.createElement("p");
  specialty.textContent = doctor.specialty;
  const email = document.createElement("p");
  email.textContent = doctor.email;
  const schedule = document.createElement("p");
  schedule.textContent = `Available times: ${(doctor.availableTimes || []).join(", ") || "Check dates"}`;

  const details = document.createElement("div");
  details.className = "doctor-info";
  details.append(name, specialty, email, schedule);
  card.appendChild(details);

  const actions = document.createElement("div");
  actions.className = "doctor-actions";
  const role = localStorage.getItem("userRole");

  if (role === "admin") {
    const edit = document.createElement("button");
    edit.type = "button";
    edit.textContent = "Edit";
    edit.addEventListener("click", () => {
      window.dispatchEvent(new CustomEvent("clinic:edit-doctor", { detail: doctor }));
    });

    const remove = document.createElement("button");
    remove.type = "button";
    remove.textContent = "Delete";
    remove.addEventListener("click", () => window.removeDoctor?.(doctor.id));
    actions.append(edit, remove);
  } else if (role === "loggedPatient") {
    const book = document.createElement("button");
    book.type = "button";
    book.textContent = "Book appointment";
    book.addEventListener("click", async event => {
      const token = localStorage.getItem("token");
      if (!token) {
        alert("Please log in to book an appointment.");
        window.location.href = "/pages/patientDashboard.html";
        return;
      }
      try {
        const patient = await getPatientData(token);
        if (!patient) throw new Error("Could not load your patient profile.");
        if (typeof window.showBookingOverlay !== "function") {
          throw new Error("Booking form is unavailable.");
        }
        window.showBookingOverlay(event, doctor, patient);
      } catch (error) {
        alert(error.message || "Could not start booking.");
      }
    });
    actions.appendChild(book);
  } else if (role === "patient") {
    const book = document.createElement("button");
    book.type = "button";
    book.textContent = "Log in to book";
    book.addEventListener("click", () => {
      window.dispatchEvent(new CustomEvent("clinic:open-patient-modal", {
        detail: { type: "patientLogin" }
      }));
    });
    actions.appendChild(book);
  }

  card.appendChild(actions);
  return card;
}
