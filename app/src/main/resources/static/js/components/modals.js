// modals.js
export function openModal(type, doctor = null) {
  let modalContent = '';
  if (type === 'addDoctor') {
    modalContent = `
         <h2>Add Doctor</h2>
         <input type="text" id="doctorName" placeholder="Doctor Name" class="input-field">
         <select id="specialization" class="input-field select-dropdown">
             <option value="">Specialization</option>
                        <option value="cardiologist">Cardiologist</option>
                        <option value="dermatologist">Dermatologist</option>
                        <option value="neurologist">Neurologist</option>
                        <option value="pediatrician">Pediatrician</option>
                        <option value="orthopedic">Orthopedic</option>
                        <option value="gynecologist">Gynecologist</option>
                        <option value="psychiatrist">Psychiatrist</option>
                        <option value="dentist">Dentist</option>
                        <option value="ophthalmologist">Ophthalmologist</option>
                        <option value="ent">ENT Specialist</option>
                        <option value="urologist">Urologist</option>
                        <option value="oncologist">Oncologist</option>
                        <option value="gastroenterologist">Gastroenterologist</option>
                        <option value="general">General Physician</option>

        </select>
        <input type="email" id="doctorEmail" placeholder="Email" class="input-field">
        <input type="password" id="doctorPassword" placeholder="Password" class="input-field">
        <input type="text" id="doctorPhone" placeholder="Mobile No." class="input-field">
        <div class="availability-container">
        <label class="availabilityLabel">Select Availability:</label>
          <div class="checkbox-group">
              <label><input type="checkbox" name="availability" value="09:00-10:00"> 9:00 AM - 10:00 AM</label>
              <label><input type="checkbox" name="availability" value="10:00-11:00"> 10:00 AM - 11:00 AM</label>
              <label><input type="checkbox" name="availability" value="11:00-12:00"> 11:00 AM - 12:00 PM</label>
              <label><input type="checkbox" name="availability" value="12:00-13:00"> 12:00 PM - 1:00 PM</label>
          </div>
        </div>
        <button class="dashboard-btn" id="saveDoctorBtn">Save</button>
      `;
  } else if (type === "editDoctor") {
    modalContent = `
      <h2>Update Doctor</h2>
      <input type="text" id="doctorName" placeholder="Doctor Name" class="input-field">
      <input type="text" id="specialization" placeholder="Specialty" class="input-field">
      <input type="email" id="doctorEmail" placeholder="Email" class="input-field">
      <input type="password" id="doctorPassword" placeholder="New password (optional)" class="input-field">
      <input type="tel" id="doctorPhone" placeholder="123-456-7890" maxlength="12" class="input-field">
      <div class="availability-container">
        <label class="availabilityLabel">Available times:</label>
        <div class="checkbox-group">
          ${["09:00-10:00", "10:00-11:00", "11:00-12:00", "12:00-13:00"]
            .map(time => `<label><input type="checkbox" name="availability" value="${time}"> ${time}</label>`)
            .join("")}
        </div>
      </div>
      <button class="dashboard-btn" id="updateDoctorBtn">Update</button>
    `;
  } else if (type === 'patientLogin') {
    modalContent = `
        <h2>Patient Login</h2>
        <input type="text" id="email" placeholder="Email" class="input-field">
        <input type="password" id="password" placeholder="Password" class="input-field">
        <button class="dashboard-btn" id="loginBtn">Login</button>
      `;
  }
  else if (type === "patientSignup") {
    modalContent = `
      <h2>Patient Signup</h2>
      <input type="text" id="name" placeholder="Name" class="input-field">
      <input type="email" id="email" placeholder="Email" class="input-field">
      <input type="password" id="password" placeholder="Password" class="input-field">
      <input type="text" id="phone" placeholder="Phone" class="input-field">
      <input type="text" id="address" placeholder="Address" class="input-field">
      <button class="dashboard-btn" id="signupBtn">Signup</button>
    `;

  } else if (type === 'adminLogin') {
    modalContent = `
        <h2>Admin Login</h2>
        <input type="text" id="username" name="username" placeholder="Username" class="input-field">
        <input type="password" id="password" name="password" placeholder="Password" class="input-field">
        <button class="dashboard-btn" id="adminLoginBtn" >Login</button>
      `;
  } else if (type === 'doctorLogin') {
    modalContent = `
        <h2>Doctor Login</h2>
        <input type="text" id="email" placeholder="Email" class="input-field">
        <input type="password" id="password" placeholder="Password" class="input-field">
        <button class="dashboard-btn" id="doctorLoginBtn" >Login</button>
      `;
  }

  document.getElementById('modal-body').innerHTML = modalContent;
  document.getElementById('modal').style.display = 'block';

  if (type === "editDoctor" && doctor) {
    document.getElementById("doctorName").value = doctor.name || "";
    document.getElementById("specialization").value = doctor.specialty || "";
    document.getElementById("doctorEmail").value = doctor.email || "";
    document.getElementById("doctorPhone").value = doctor.phone || "";
    document.querySelectorAll('input[name="availability"]').forEach(input => {
      input.checked = (doctor.availableTimes || []).includes(input.value);
    });
  }

  document.getElementById('closeModal').onclick = () => {
    document.getElementById('modal').style.display = 'none';
  };

  if (type === "patientSignup") {
    document.getElementById("signupBtn").addEventListener("click", () => window.signupPatient?.());
  }

  if (type === "patientLogin") {
    document.getElementById("loginBtn").addEventListener("click", () => window.loginPatient?.());
  }

  if (type === 'addDoctor') {
    document.getElementById('saveDoctorBtn').addEventListener('click', () => window.adminAddDoctor?.());
  }

  if (type === "editDoctor") {
    document.getElementById("updateDoctorBtn").addEventListener("click", () => {
      window.adminUpdateDoctor?.(doctor?.id);
    });
  }

  if (type === 'adminLogin') {
    document.getElementById('adminLoginBtn').addEventListener('click', () => window.adminLoginHandler?.());
  }

  if (type === 'doctorLogin') {
    document.getElementById('doctorLoginBtn').addEventListener('click', () => window.doctorLoginHandler?.());
  }
}

window.openModal = openModal;
