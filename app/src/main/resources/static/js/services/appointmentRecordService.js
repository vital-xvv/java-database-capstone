// appointmentRecordService.js
import { API_BASE_URL } from "../config/config.js";
import { getPatientAppointments, getPatientData } from "./patientServices.js";
const APPOINTMENT_API = `${API_BASE_URL}/appointments`;

export async function getAppointmentRecord() {
  const token = localStorage.getItem("token");
  if (!token) throw new Error("Please log in to view your appointments.");
  const patient = await getPatientData(token);
  return getPatientAppointments(patient.id, token, "patient");
}

//This is for the doctor to get all the patient Appointments
export async function getAllAppointments(date, patientName, token) {
  try {
    const response = await fetch(
      `${APPOINTMENT_API}/${encodeURIComponent(date)}/${encodeURIComponent(patientName)}/${encodeURIComponent(token)}`
    );
    const data = await response.json();
    if (!response.ok) {
      throw new Error(data.message || "Failed to fetch appointments");
    }
    if (!Array.isArray(data.appointments)) {
      throw new Error("The appointment response did not contain an appointment list.");
    }
    return data;
  } catch (error) {
    console.error("Could not load doctor appointments:", error);
    throw error;
  }
}

export async function bookAppointment(appointment, token) {
  try {
    const response = await fetch(`${APPOINTMENT_API}/${token}`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json"
      },
      body: JSON.stringify(appointment)
    });

    const data = await response.json();
    return {
      success: response.ok,
      message: data.message || "Something went wrong"
    };
  } catch (error) {
    console.error("Error while booking appointment:", error);
    return {
      success: false,
      message: "Network error. Please try again later."
    };
  }
}

export async function updateAppointment(appointment, token) {
  try {
    const response = await fetch(`${APPOINTMENT_API}/${token}`, {
      method: "PUT",
      headers: {
        "Content-Type": "application/json"
      },
      body: JSON.stringify(appointment)
    });

    const data = await response.json();
    return {
      success: response.ok,
      message: data.message || "Something went wrong"
    };
  } catch (error) {
    console.error("Error while booking appointment:", error);
    return {
      success: false,
      message: "Network error. Please try again later."
    };
  }
}

export async function cancelAppointment(appointmentId, token) {
  const response = await fetch(
    `${APPOINTMENT_API}/${encodeURIComponent(appointmentId)}/${encodeURIComponent(token)}`,
    { method: "DELETE" }
  );
  const data = await response.json();
  if (!response.ok) throw new Error(data.message || "Appointment could not be canceled.");
  return data;
}

export async function completeAppointment(appointmentId, token) {
  const response = await fetch(
    `${APPOINTMENT_API}/${encodeURIComponent(appointmentId)}/complete/${encodeURIComponent(token)}`,
    { method: "PATCH" }
  );
  const data = await response.json();
  if (!response.ok) throw new Error(data.message || "Appointment could not be completed.");
  return data;
}
