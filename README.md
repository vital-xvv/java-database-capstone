# Smart Clinic Management System

Spring Boot application for managing clinic patients, doctors, appointments, and prescriptions. MySQL stores relational records; MongoDB stores prescription documents.

## Requirements

- Java 17
- Maven 3.9+
- MySQL and MongoDB instances

Create the MySQL database and MongoDB database before starting the application. Provide their connection settings and a JWT signing secret through environment variables rather than committing credentials:

```powershell
$env:SPRING_DATASOURCE_URL = "jdbc:mysql://localhost:3306/cms"
$env:SPRING_DATASOURCE_USERNAME = "your-mysql-user"
$env:SPRING_DATASOURCE_PASSWORD = "your-mysql-password"
$env:SPRING_DATA_MONGODB_URI = "mongodb://localhost:27017/clinic"
$env:JWT_SECRET = "replace-with-a-random-secret-at-least-32-bytes-long"
```

Run the backend from the `app` directory:

```powershell
cd app
mvn spring-boot:run
```

## Bootstrap administrator

On first startup, an administrator can be created by setting both properties below. They map to the environment variables shown here. The account is created only when the admin table is empty.

```powershell
$env:CLINIC_BOOTSTRAP_ADMIN_USERNAME = "admin"
$env:CLINIC_BOOTSTRAP_ADMIN_PASSWORD = "choose-a-strong-password"
```

If only one bootstrap value is set, startup fails explicitly. Do not use example credentials outside local development.

## Tests

Run the backend tests from `app`:

```powershell
mvn test
```

The schema and data-storage decisions are documented in [schema-design.md](./schema-design.md); architecture details are in [schema-architecture.md](./schema-architecture.md).
