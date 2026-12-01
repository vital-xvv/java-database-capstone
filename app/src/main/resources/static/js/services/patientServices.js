import { API_BASE_URL } from "../config/config.js";

const PATIENT_API = `${API_BASE_URL}/patient`;

async function readResponse(response) {
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new Error(data.message || `Request failed with status ${response.status}`);
  }
  return data;
}

export async function patientSignup(patient) {
  try {
    const result = await readResponse(await fetch(PATIENT_API, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(patient)
    }));
    return { success: true, message: result.message };
  } catch (error) {
    return { success: false, message: error.message };
  }
}

export async function patientLogin(credentials) {
  try {
    return await fetch(`${PATIENT_API}/login`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(credentials)
    });
  } catch (error) {
    console.error("Could not log in patient:", error);
    throw error;
  }
}

export async function getPatientData(token) {
  try {
    const result = await readResponse(await fetch(
      `${PATIENT_API}/${encodeURIComponent(token)}`
    ));
    if (!result.patient) {
      throw new Error("The patient response did not contain a patient profile.");
    }
    return result.patient;
  } catch (error) {
    console.error("Could not load patient profile:", error);
    throw error;
  }
}

export async function getPatientAppointments(id, token, user) {
  try {
    const result = await readResponse(await fetch(
      `${PATIENT_API}/${encodeURIComponent(id)}/${encodeURIComponent(user)}/${encodeURIComponent(token)}`
    ));
    if (!Array.isArray(result.appointments)) {
      throw new Error("The appointment response did not contain an appointment list.");
    }
    return result.appointments;
  } catch (error) {
    console.error("Could not load patient appointments:", error);
    throw error;
  }
}

export async function filterAppointments(condition, name, token) {
  try {
    const filter = value => encodeURIComponent(value == null || value === "" ? "null" : value);
    const result = await readResponse(await fetch(
      `${PATIENT_API}/filter/${filter(condition)}/${filter(name)}/${encodeURIComponent(token)}`
    ));
    if (!Array.isArray(result.appointments)) {
      throw new Error("The appointment response did not contain an appointment list.");
    }
    return result.appointments;
  } catch (error) {
    console.error("Could not filter patient appointments:", error);
    throw error;
  }
}
