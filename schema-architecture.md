# Architecture Design Document

## Section 1: Architecture Summary

The Smart Clinic Management System is a full-stack web application that manages patients, doctors, appointments, prescriptions, and administrative operations.

The system uses a three-tier architecture:

1. **Presentation tier:** HTML, CSS, and JavaScript pages used by patients, doctors, and administrators, Thymeleaf for server-side dynamic rendering.
2. **Application tier:** Java and Spring Boot REST services that implement authentication, validation, and business rules.
3. **Data tier:** MySQL for structured clinical and scheduling data, and MongoDB for prescription records.

This separation allows the presentation, business, and persistence concerns to be developed and maintained independently. It also keeps transactional clinic records in a relational database while using a flexible document model for prescriptions.

## Section 2: System Architecture

```mermaid
flowchart LR
    Patient[Patient] --> UI[Web Interface]
    Doctor[Doctor] --> UI
    Admin[Administrator] --> UI

    UI --> API[Spring Boot REST API]

    API --> Auth[Authentication and Authorization]
    API --> UserService[User and Role Services]
    API --> AppointmentService[Appointment Service]
    API --> PrescriptionService[Prescription Service]
    API --> ClinicService[Clinical Operations Service]

    UserService --> MySQL[(MySQL)]
    AppointmentService --> MySQL
    ClinicService --> MySQL
    PrescriptionService --> MongoDB[(MongoDB)]
```

### Component Responsibilities

| Component | Responsibility |
|---|---|
| Web Interface | Collects user input and displays patients, doctors, appointments, and prescriptions |
| REST API | Provides HTTP endpoints and coordinates application operations |
| Authentication and Authorization | Verifies users and restricts actions by role |
| User and Role Services | Manages patients, doctors, administrators, and role assignments |
| Appointment Service | Creates, views, updates, and cancels appointments |
| Prescription Service | Creates and retrieves prescription documents |
| MySQL | Stores normalized, relational data and enforces referential integrity |
| MongoDB | Stores flexible prescription documents |

## Section 3: Data Architecture

### Relational Database: MySQL

MySQL stores records that require strong relationships and constraints.

#### Users

| Column | Type | Constraints |
|---|---|---|
| id | BIGINT | Primary key |
| name | VARCHAR(100) | Not null |
| email | VARCHAR(255) | Unique, not null |
| password_hash | VARCHAR(255) | Not null |
| role | VARCHAR(20) | Not null |

#### Patients

| Column | Type | Constraints |
|---|---|---|
| id | BIGINT | Primary key |
| user_id | BIGINT | Foreign key to Users, not null |
| date_of_birth | DATE | Not null |
| phone | VARCHAR(20) | Nullable |
| address | VARCHAR(255) | Nullable |

#### Doctors

| Column | Type | Constraints |
|---|---|---|
| id | BIGINT | Primary key |
| user_id | BIGINT | Foreign key to Users, not null |
| specialty | VARCHAR(100) | Not null |
| license_number | VARCHAR(50) | Unique, not null |

#### Appointments

| Column | Type | Constraints |
|---|---|---|
| id | BIGINT | Primary key |
| patient_id | BIGINT | Foreign key to Patients, not null |
| doctor_id | BIGINT | Foreign key to Doctors, not null |
| appointment_time | DATETIME | Not null |
| status | VARCHAR(20) | Not null |
| reason | VARCHAR(500) | Nullable |

#### Entity Relationships

- One user has one patient or doctor profile.
- One patient can have many appointments.
- One doctor can have many appointments.
- Each appointment belongs to one patient and one doctor.

```mermaid
erDiagram
    USERS ||--o| PATIENTS : "has profile"
    USERS ||--o| DOCTORS : "has profile"
    PATIENTS ||--o{ APPOINTMENTS : "books"
    DOCTORS ||--o{ APPOINTMENTS : "receives"

    USERS {
        bigint id PK
        varchar name
        varchar email UK
        varchar password_hash
        varchar role
    }

    PATIENTS {
        bigint id PK
        bigint user_id FK
        date date_of_birth
        varchar phone
        varchar address
    }

    DOCTORS {
        bigint id PK
        bigint user_id FK
        varchar specialty
        varchar license_number UK
    }

    APPOINTMENTS {
        bigint id PK
        bigint patient_id FK
        bigint doctor_id FK
        datetime appointment_time
        varchar status
        varchar reason
    }
```

### Document Database: MongoDB

MongoDB stores prescriptions as documents because a prescription may contain a variable number of medications and instructions.

```json
{
  "_id": "ObjectId",
  "appointmentId": 1001,
  "patientId": 2001,
  "doctorId": 3001,
  "prescribedAt": "2026-11-30T10:30:00Z",
  "medications": [
    {
      "name": "Example medication",
      "dosage": "One tablet",
      "frequency": "Twice daily",
      "durationDays": 7,
      "instructions": "Take after meals"
    }
  ],
  "notes": "Follow-up in two weeks"
}
```

## Section 4: Core Application Workflows

### Patient Appointment Workflow

```mermaid
sequenceDiagram
    actor Patient
    participant UI as Web Interface
    participant API as Spring Boot REST API
    participant DB as MySQL

    Patient->>UI: Submit appointment details
    UI->>API: POST /appointments
    API->>API: Validate user and time
    API->>DB: Check doctor availability
    DB-->>API: Availability result
    alt Slot is available
        API->>DB: Insert appointment
        DB-->>API: Created appointment
        API-->>UI: 201 Created
        UI-->>Patient: Confirmation
    else Slot is unavailable
        API-->>UI: 409 Conflict
        UI-->>Patient: Display alternative times
    end
```

### Prescription Workflow

```mermaid
sequenceDiagram
    actor Doctor
    participant API as Spring Boot REST API
    participant MySQL as MySQL
    participant MongoDB as MongoDB

    Doctor->>API: Create prescription
    API->>MySQL: Verify doctor and appointment
    MySQL-->>API: Appointment confirmed
    API->>MongoDB: Insert prescription document
    MongoDB-->>API: Prescription ID
    API-->>Doctor: Prescription created
```

## Section 5: API and Service Organization

The backend will follow a controller-service-repository structure:

- `controller` classes expose REST endpoints and map HTTP requests to application operations.
- `service` classes contain business rules and coordinate transactions.
- `repository` classes access MySQL or MongoDB.
- `model` classes represent API resources and persisted entities.
- `exception` classes provide consistent error responses.
- `security` classes implement authentication and role-based authorization.

Example endpoints:

| Method | Endpoint | Role | Purpose |
|---|---|---|---|
| POST | `/auth/login` | Public | Authenticate a user |
| POST | `/patients` | Administrator | Register a patient |
| GET | `/doctors` | Authenticated | List doctors |
| POST | `/appointments` | Patient | Create an appointment |
| GET | `/appointments/{id}` | Patient or Doctor | Retrieve appointment details |
| PATCH | `/appointments/{id}/status` | Doctor or Administrator | Update an appointment status |
| POST | `/prescriptions` | Doctor | Create a prescription |
| GET | `/prescriptions/{patientId}` | Patient or Doctor | Retrieve a patient's prescriptions |

## Section 6: Security and Data Integrity

- All passwords are stored only as strong password hashes.
- Protected operations require authentication and role-based authorization.
- Input is validated on both the client and server.
- Spring validation and parameterized repository queries prevent invalid or unsafe database operations.
- Session or token credentials are transmitted only over HTTPS.
- Sensitive operations are restricted to the least-privileged role.
- Database constraints and service-level checks prevent duplicate or conflicting appointments.
- MySQL foreign keys preserve relationships between users, patients, doctors, and appointments.
- MongoDB prescription documents retain an appointment, patient, and doctor identifier for auditing.

## Section 7: Reliability and Scalability

- Stateless REST services can be replicated behind a load balancer.
- Database connection pooling limits resource usage.
- Indexes should be added to frequently queried columns such as user email, appointment time, patient ID, and doctor ID.
- Pagination should be used for large lists of appointments and prescriptions.
- MySQL indexes and MongoDB indexes should be reviewed using production query patterns.
- Optional caching may be used for doctor and availability data.
- Application logs should exclude passwords, authentication tokens, and medical sensitive details.
- Scheduled and manual backups should be maintained for MySQL and MongoDB.

## Section 8: Deployment View

The application can be packaged with Docker and deployed with a containerized web application, MySQL database, and MongoDB database.

```mermaid
flowchart TB
    Browser[Browser] --> LB[Load Balancer or Reverse Proxy]
    LB --> App1[Spring Boot Instance]
    LB --> App2[Spring Boot Instance]
    App1 --> MySQL[(MySQL)]
    App2 --> MySQL
    App1 --> MongoDB[(MongoDB)]
    App2 --> MongoDB
```

Environment-specific database credentials and application settings should be supplied through environment variables or a secret manager rather than source control.