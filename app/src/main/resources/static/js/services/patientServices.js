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

export function patientLogin(credentials) {
  return fetch(`${PATIENT_API}/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(credentials)
  });
}

export async function getPatientData(token) {
  const result = await readResponse(await fetch(
    `${PATIENT_API}/${encodeURIComponent(token)}`
  ));
  return result.patient;
}

export async function getPatientAppointments(id, token, user) {
  const result = await readResponse(await fetch(
    `${PATIENT_API}/${encodeURIComponent(id)}/${encodeURIComponent(user)}/${encodeURIComponent(token)}`
  ));
  return result.appointments ?? [];
}

export async function filterAppointments(condition, name, token) {
  const filter = value => encodeURIComponent(value == null || value === "" ? "null" : value);
  return readResponse(await fetch(
    `${PATIENT_API}/filter/${filter(condition)}/${filter(name)}/${encodeURIComponent(token)}`
  ));
}
