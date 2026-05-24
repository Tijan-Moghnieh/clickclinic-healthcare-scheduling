# ClickClinic Healthcare Scheduling System

ClickClinic is a Java Spring Boot healthcare scheduling application with a browser frontend, PostgreSQL persistence, JWT authentication, and role-based access control for patients, doctors, and nurses.

## Overview

The system supports appointment booking workflows for a clinic environment. Patients can register, log in, view doctor availability, book appointments, and receive notifications. Doctors can manage weekly availability, view appointments, complete visits, create medical records, and view reports. Nurses can manage the patient queue, check in patients, and send care notifications.

## Tech Stack

- Java 17
- Spring Boot 3
- Spring Security
- JWT authentication
- PostgreSQL
- Spring Data JPA
- REST APIs
- HTML, CSS, and JavaScript frontend served by Spring Boot
- Docker Compose for local PostgreSQL

## Features

- Secure registration and login with JWT tokens
- Strong password validation
- Role-based access control for `PATIENT`, `DOCTOR`, `NURSE`, and `ADMIN`
- Patient appointment booking with doctor availability and time-slot selection
- Doctor weekly schedule grid for marking available slots
- Nurse patient queue and check-in workflow
- Notifications between clinical staff and patients
- Medical record creation by doctors
- Doctor appointment reports
- PostgreSQL-backed persistence

## Role Workflows

### Patient

- Register and log in
- Choose a doctor
- Select an available appointment date and time
- Book or cancel appointments
- View care notifications from doctors and nurses

### Doctor

- Mark available appointment slots
- View booked appointments
- Complete appointments
- Create patient medical records
- View appointment reports

### Nurse

- View the patient queue
- Check in scheduled patients
- Claim unassigned appointments during check-in
- Send care notifications to patients or doctors

## Project Structure

```text
.
├── docker-compose.yml
├── pom.xml
├── README.md
└── src
    └── main
        ├── java/com/clickclinic
        │   ├── appointment
        │   ├── auth
        │   ├── common
        │   ├── medicalrecord
        │   ├── notification
        │   ├── report
        │   ├── security
        │   └── user
        └── resources
            ├── application.yml
            └── static
```

## Run Locally

### Prerequisites

- Java 17 or newer
- Maven
- Docker Desktop
- IntelliJ IDEA recommended

### Start PostgreSQL

```bash
docker compose up -d
```

### Run the Spring Boot App

```bash
mvn spring-boot:run
```

Or run `HealthcareSchedulingApplication` directly from IntelliJ.

Open the app in your browser:

```text
http://localhost:8080
```

## Default Local Configuration

The app connects to PostgreSQL using the values in `docker-compose.yml`:

```text
Database: healthcare_scheduler
Username: scheduler
Password: scheduler
Port: 5432
```

These can be overridden using environment variables:

```text
SPRING_DATASOURCE_URL
SPRING_DATASOURCE_USERNAME
SPRING_DATASOURCE_PASSWORD
JWT_SECRET
JWT_EXPIRATION_MS
```

## API Endpoints

### Authentication

| Method | Endpoint | Description |
| --- | --- | --- |
| `POST` | `/api/auth/register` | Register a user |
| `POST` | `/api/auth/login` | Log in and receive a JWT |

### Appointments

| Method | Endpoint | Description |
| --- | --- | --- |
| `POST` | `/api/appointments` | Patient books an appointment |
| `GET` | `/api/appointments/me` | Current user's appointments |
| `GET` | `/api/appointments/nurse/queue` | Nurse patient queue |
| `PATCH` | `/api/appointments/{id}/cancel` | Cancel an appointment |
| `PATCH` | `/api/appointments/{id}/check-in` | Nurse checks in a patient |
| `PATCH` | `/api/appointments/{id}/complete` | Doctor completes an appointment |

### Doctor Availability

| Method | Endpoint | Description |
| --- | --- | --- |
| `POST` | `/api/doctors/availability` | Add a range of availability as 30-minute slots |
| `POST` | `/api/doctors/availability/slot` | Add a single availability slot |
| `DELETE` | `/api/doctors/availability/slot` | Remove a single availability slot |
| `GET` | `/api/doctors/{doctorId}/availability?date=YYYY-MM-DD` | Get available slots for a doctor |
| `GET` | `/api/doctors/availability?date=YYYY-MM-DD` | Get all available slots for a date |

### Medical Records

| Method | Endpoint | Description |
| --- | --- | --- |
| `POST` | `/api/medical-records` | Doctor creates a medical record |
| `GET` | `/api/medical-records/patient/{patientId}` | View patient medical records |

### Notifications

| Method | Endpoint | Description |
| --- | --- | --- |
| `GET` | `/api/notifications/me` | Current user's notifications |
| `POST` | `/api/notifications` | Staff sends a notification |
| `PATCH` | `/api/notifications/{id}/read` | Mark notification as read |

### Reports

| Method | Endpoint | Description |
| --- | --- | --- |
| `GET` | `/api/reports/doctor` | Doctor appointment report |

## Example API Usage

Register a doctor:

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Dana Doctor","email":"doctor@example.com","password":"Care@2026","confirmPassword":"Care@2026","role":"DOCTOR","specialty":"Cardiology"}'
```

Register a patient:

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Yasmina Patient","email":"patient@example.com","password":"Care@2026","confirmPassword":"Care@2026","role":"PATIENT","phone":"555-1000"}'
```

Log in:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"patient@example.com","password":"Care@2026"}'
```

Use the token:

```text
Authorization: Bearer <token>
```

## Suggested Demo Flow

1. Register a doctor.
2. Log in as the doctor and mark available slots in the weekly schedule.
3. Register a patient.
4. Log in as the patient and book an appointment with the doctor.
5. Register a nurse.
6. Log in as the nurse, check in the patient, and send a care notification.
7. Log in as the doctor, complete the appointment, create a medical record, and view reports.

## Security Notes

- Passwords are stored using BCrypt.
- JWT tokens are required for protected REST endpoints.
- API access is restricted by role using Spring Security.
- Use a strong production `JWT_SECRET` before deploying.

## License

This project is for educational and portfolio use.
