# User Stories

## Admin User Stories

### 1. Administrator Login

**Title:**  
**As an** administrator, **I want** to log in with my username and password, **so that** I can securely manage doctors and the clinic platform.

**Acceptance Criteria:**
1. The administrator can submit a valid username and password.
2. Valid credentials create an authenticated session or token.
3. Invalid or missing credentials return an appropriate error and do not grant access.

**Priority:** High  
**Story Points:** 3  
**Notes:**
- The `Admin` entity contains an ID, username, and password.
- Passwords must be write-only in API responses.

### 2. Administrator Logout

**Title:**  
**As an** administrator, **I want** to log out, **so that** I can protect the clinic platform from unauthorized use.

**Acceptance Criteria:**
1. The administrator can access a logout action while authenticated.
2. The active session or token is invalidated after logout.
3. Protected administrator endpoints cannot be used after logout.

**Priority:** High  
**Story Points:** 2  
**Notes:**
- Logout should fail safely if the session or token is already invalid.

### 3. Add a Doctor

**Title:**  
**As an** administrator, **I want** to add a doctor to the portal, **so that** patients can find the doctor and book appointments.

**Acceptance Criteria:**
1. The administrator can enter the doctor's name, specialty, email, password, phone number, and available times.
2. The system rejects invalid or duplicate doctor information.
3. A successfully created doctor is available to authenticated and public doctor searches.

**Priority:** High  
**Story Points:** 5  
**Notes:**
- Names and specialties must meet the entity length constraints.
- Phone numbers must contain exactly 10 digits.

### 4. Update a Doctor Profile

**Title:**  
**As an** administrator, **I want** to update a doctor's profile, **so that** patients always see accurate professional and contact information.

**Acceptance Criteria:**
1. The administrator can update an existing doctor's name, specialty, email, phone number, password, or available times.
2. The update is rejected when required fields or formats are invalid.
3. The updated profile is returned to subsequent doctor searches.

**Priority:** Medium  
**Story Points:** 3  
**Notes:**
- Password changes must not expose the password in API responses.

### 5. Delete a Doctor

**Title:**  
**As an** administrator, **I want** to delete a doctor's profile, **so that** unavailable or inactive doctors cannot be booked.

**Acceptance Criteria:**
1. The administrator can delete a doctor by ID.
2. The system returns an error when the doctor does not exist.
3. The deleted doctor no longer appears in doctor listings.

**Priority:** High  
**Story Points:** 3  
**Notes:**
- Existing appointments and business rules must be handled before physical deletion.

### 6. View Monthly Appointment Statistics

**Title:**  
**As an** administrator, **I want** to run a stored procedure that returns the number of appointments per month, **so that** I can track clinic usage.

**Acceptance Criteria:**
1. The MySQL stored procedure accepts a reporting period or returns all available monthly counts.
2. The result contains one count for each month.
3. The result can be used to compare clinic activity over time.

**Priority:** Medium  
**Story Points:** 3  
**Notes:**
- The stored procedure should aggregate the `Appointment` records by appointment date.

## Patient User Stories

### 7. Browse Doctors Without Logging In

**Title:**  
**As a** patient, **I want** to view available doctors without logging in, **so that** I can explore clinic options before registering.

**Acceptance Criteria:**
1. A visitor can retrieve the doctor list.
2. Each doctor result includes relevant public details such as name and specialty.
3. Doctors can be filtered by name, specialty, or available time.

**Priority:** High  
**Story Points:** 3  
**Notes:**
- Password and other private doctor fields must not be returned.

### 8. Patient Registration

**Title:**  
**As a** patient, **I want** to sign up with my email and password, **so that** I can create an account and book appointments.

**Acceptance Criteria:**
1. Registration requires a name, email, password, phone number, and address.
2. Invalid email addresses, phone numbers, or field lengths are rejected.
3. Duplicate email addresses are rejected.

**Priority:** High  
**Story Points:** 5  
**Notes:**
- Patient names must contain 3–100 characters.
- Passwords must contain at least 6 characters.
- Phone numbers must contain exactly 10 digits.
- Addresses must not exceed 255 characters.

### 9. Patient Login

**Title:**  
**As a** patient, **I want** to log in with my credentials, **so that** I can manage my appointments and profile.

**Acceptance Criteria:**
1. Valid patient credentials create an authenticated session or token.
2. Invalid credentials return an authentication error.
3. A valid token grants access only to patient resources.

**Priority:** High  
**Story Points:** 3  
**Notes:**
- The password must not be exposed in responses.

### 10. Patient Logout

**Title:**  
**As a** patient, **I want** to log out, **so that** I can prevent unauthorized access to my account.

**Acceptance Criteria:**
1. The patient can access a logout action.
2. The active token or session is invalidated.
3. Protected patient endpoints cannot be used after logout.

**Priority:** High  
**Story Points:** 2  
**Notes:**
- Logout should remain safe after an expired or invalid token.

### 11. Book an Appointment

**Title:**  
**As a** patient, **I want** to book a one-hour appointment with a doctor, **so that** I can receive a consultation.

**Acceptance Criteria:**
1. The patient can select a valid doctor and future appointment date and time.
2. The system prevents booking when the doctor is unavailable or the slot is already taken.
3. A successful booking stores the patient, doctor, start time, and scheduled status.

**Priority:** High  
**Story Points:** 5  
**Notes:**
- Appointment status `0` means scheduled.
- The appointment end time is calculated as one hour after `appointmentTime`.

### 12. View Upcoming Appointments

**Title:**  
**As a** patient, **I want** to view my upcoming appointments, **so that** I can prepare for consultations.

**Acceptance Criteria:**
1. The patient can retrieve appointments associated with their account.
2. The results include the doctor, date, time, and status.
3. Other patients' appointments cannot be returned.

**Priority:** High  
**Story Points:** 3  
**Notes:**
- Results may be filtered by condition, date, or doctor name.

### 13. Update or Cancel an Appointment

**Title:**  
**As a** patient, **I want** to update or cancel an appointment, **so that** I can adjust my schedule when my plans change.

**Acceptance Criteria:**
1. The patient can modify an appointment they own.
2. The update is rejected for a past time, unavailable slot, or invalid appointment.
3. The patient can cancel an appointment they own and receive confirmation.

**Priority:** High  
**Story Points:** 5  
**Notes:**
- Canceled appointments must be removed or marked according to the final system status model.
- The patient cannot update another patient's appointment.

## Doctor User Stories

### 14. Doctor Login

**Title:**  
**As a** doctor, **I want** to log in to the portal, **so that** I can manage appointments and patient consultations.

**Acceptance Criteria:**
1. Valid doctor credentials create an authenticated session or token.
2. Invalid credentials return an authentication error.
3. The authenticated token grants access only to doctor resources.

**Priority:** High  
**Story Points:** 3  
**Notes:**
- Doctor credentials include email and password.

### 15. Doctor Logout

**Title:**  
**As a** doctor, **I want** to log out, **so that** I can protect my account and patient data.

**Acceptance Criteria:**
1. The doctor can access a logout action.
2. The active token or session is invalidated.
3. Protected doctor endpoints cannot be used after logout.

**Priority:** High  
**Story Points:** 2  
**Notes:**
- Password and authentication fields must remain write-only or hidden.

### 16. View the Appointment Calendar

**Title:**  
**As a** doctor, **I want** to view my appointments for a selected date, **so that** I can organize and prepare for consultations.

**Acceptance Criteria:**
1. The doctor can retrieve appointments by date and optional patient name.
2. Each result includes patient details, appointment time, and status.
3. The doctor cannot view appointments assigned to other doctors.

**Priority:** High  
**Story Points:** 5  
**Notes:**
- A valid doctor token is required.

### 17. Mark Doctor Unavailability

**Title:**  
**As a** doctor, **I want** to mark time slots as unavailable, **so that** patients can book only during available times.

**Acceptance Criteria:**
1. The doctor can add or remove available-time entries.
2. Removed time slots are not offered to patients.
3. The doctor cannot mark a past time as available or unavailable.

**Priority:** High  
**Story Points:** 5  
**Notes:**
- Available times are stored in the doctor's `availableTimes` list.

### 18. Update Professional Profile

**Title:**  
**As a** doctor, **I want** to update my specialty and contact information, **so that** patients have accurate details.

**Acceptance Criteria:**
1. The doctor or an authorized administrator can update the doctor's profile.
2. Email, phone, specialty, name, and available times are validated before saving.
3. Invalid formats or missing required fields return an error.

**Priority:** Medium  
**Story Points:** 3  
**Notes:**
- The specialty must contain 3–50 characters.
- The phone number must contain exactly 10 digits.

### 19. View Patient Details for an Appointment

**Title:**  
**As a** doctor, **I want** to view patient details for my upcoming appointments, **so that** I can be prepared for consultations.

**Acceptance Criteria:**
1. The doctor can retrieve patient details for an appointment assigned to that doctor.
2. The result includes the patient name and relevant contact or booking information.
3. Unauthorized access to another doctor's patient data is rejected.

**Priority:** High  
**Story Points:** 3  
**Notes:**
- Patient address and other sensitive fields should be returned only for authorized medical use.

### 20. Create a Prescription

**Title:**  
**As a** doctor, **I want** to create a prescription for a completed appointment, **so that** the patient receives medication and instructions.

**Acceptance Criteria:**
1. The doctor can submit a patient name, appointment ID, medication, dosage, and optional notes.
2. The appointment must exist and belong to the authenticated doctor.
3. The prescription is saved and the appointment status is updated.

**Priority:** High  
**Story Points:** 5  
**Notes:**
- The prescription is stored in MongoDB.
- Medication names must contain 3–100 characters.
- Doctor notes must not exceed 200 characters.

### 21. Retrieve a Prescription

**Title:**  
**As a** doctor, **I want** to retrieve a prescription by appointment ID, **so that** I can review treatment details.

**Acceptance Criteria:**
1. The doctor can request a prescription using an associated appointment ID.
2. A valid prescription is returned with medication, dosage, patient name, and notes.
3. Missing prescriptions and unauthorized requests return an appropriate error.

**Priority:** Medium  
**Story Points:** 3  
**Notes:**
- The response is linked to the MongoDB prescription document.
