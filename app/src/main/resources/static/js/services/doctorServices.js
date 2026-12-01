import { API_BASE_URL } from "../config/config.js";

const DOCTOR_API = `${API_BASE_URL}/doctor`;

async function readResponse(response) {
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new Error(data.message || `Request failed with status ${response.status}`);
  }
  return data;
}

export async function getDoctors() {
  try {
    const result = await readResponse(await fetch(DOCTOR_API));
    if (!Array.isArray(result.doctors)) {
      throw new Error("The doctor response did not contain a doctor list.");
    }
    return result.doctors;
  } catch (error) {
    console.error("Could not load doctors:", error);
    throw error;
  }
}

export async function deleteDoctor(doctorId, token) {
  try {
    const result = await readResponse(await fetch(
      `${DOCTOR_API}/${encodeURIComponent(doctorId)}/${encodeURIComponent(token)}`,
      { method: "DELETE" }
    ));
    return { success: true, message: result.message };
  } catch (error) {
    console.error("Could not delete doctor:", error);
    return { success: false, message: error.message };
  }
}

export async function saveDoctor(doctor, token) {
  try {
    const result = await readResponse(await fetch(`${DOCTOR_API}/${encodeURIComponent(token)}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(doctor)
    }));
    return { success: true, message: result.message };
  } catch (error) {
    console.error("Could not save doctor:", error);
    return { success: false, message: error.message };
  }
}

export async function updateDoctor(doctorId, doctor, token) {
  try {
    const result = await readResponse(await fetch(
      `${DOCTOR_API}/${encodeURIComponent(doctorId)}/${encodeURIComponent(token)}`,
      {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(doctor)
      }
    ));
    return { success: true, message: result.message };
  } catch (error) {
    console.error("Could not update doctor:", error);
    return { success: false, message: error.message };
  }
}

export async function filterDoctors(name, time, specialty) {
  try {
    const filters = [name, time, specialty].map(value =>
      encodeURIComponent(value == null || value === "" ? "null" : value)
    );
    const result = await readResponse(await fetch(`${DOCTOR_API}/filter/${filters.join("/")}`));
    if (!Array.isArray(result.doctors)) {
      throw new Error("The doctor response did not contain a doctor list.");
    }
    return result.doctors;
  } catch (error) {
    console.error("Could not filter doctors:", error);
    throw error;
  }
}

export async function getDoctorAvailability(doctorId, date) {
  const result = await readResponse(await fetch(
    `${DOCTOR_API}/availability/${encodeURIComponent(doctorId)}/${encodeURIComponent(date)}`
  ));
  return result.availableTimes ?? [];
}

export async function getDoctorProfile(token) {
  const result = await readResponse(await fetch(
    `${DOCTOR_API}/profile/${encodeURIComponent(token)}`
  ));
  return result.doctor;
}

export async function setDoctorAvailability(doctorId, token, update) {
  const result = await readResponse(await fetch(
    `${DOCTOR_API}/${encodeURIComponent(doctorId)}/availability/${encodeURIComponent(token)}`,
    {
      method: "PUT",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(update)
    }
  ));
  return result;
}
