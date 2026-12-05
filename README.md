# MediTrack – Personal Health Record & Medicine Management System

> **Your Health Records, Medicines and Care – All in One Place.**

MediTrack is a Java-based web application that helps individuals manage their personal health information in one centralized platform. Built using the **MVC (Model-View-Controller) architecture**, Jakarta Servlets, JSP, JDBC, and MySQL, it provides features for maintaining health profiles, tracking medical history, managing medicines, scheduling doctor appointments, monitoring medication adherence, and generating printable health reports.

The application follows a clean, responsive **Soft Wellness** interface and incorporates security measures such as BCrypt password hashing, CSRF protection, XSS output escaping, session management, and user-level data isolation.

---

## 1. Project Objectives

- Provide a centralized platform for securely maintaining personal medical information.
- Manage prescribed medicines with multiple daily schedules.
- Track daily medication adherence through TAKEN, MISSED, and PENDING statuses.
- Maintain medical history and associated medical documents.
- Schedule doctor appointments and preserve consultation notes.
- Provide medication adherence analytics and a consolidated health dashboard.
- Generate printable personal health summary reports.
- Protect user accounts and ensure that personal health information remains isolated between users.

---

## 2. Implemented Features

### Authentication and Session Management
- User registration and login.
- BCrypt password hashing using jBCrypt 0.4.
- Session fixation prevention through session invalidation during login.
- HttpOnly session cookies.
- No-cache headers on protected pages.
- CSRF-protected POST-only logout.

### Personal Health Profile and BMI
- Create and update personal health profiles.
- Store demographics, blood group, emergency contacts, allergies, and existing conditions.
- Record optional height and weight.
- Calculate BMI dynamically using height and weight.
- Display BMI as an informational calculation without automated diagnosis or medical recommendations.

### Medical Records Management
- Add, view, edit, and delete medical history records.
- Store diagnosis, treatment, doctor, hospital, visit date, and notes.
- Display records chronologically.

### Medical Document Management
- Upload, download, and delete PDF, JPG, JPEG, and PNG documents.
- Maximum upload size: 10 MB.
- Support standalone documents and documents linked to medical records.
- Validate file extensions, MIME types, and binary signatures.
- Store files outside the web root using UUID-based filenames.

### Medicine Management
- Add and edit prescribed medicines.
- Configure multiple daily schedules for each medicine.
- Maintain medicine statuses:
  - ACTIVE
  - COMPLETED
  - DISCONTINUED
- Preserve historical medication schedules.

### Daily Reminders and Medication History
- Generate daily medication logs.
- Track dose statuses: TAKEN, MISSED, and PENDING.
- Use the Asia/Kolkata timezone for medication date and time handling.
- View date-filtered medication history.

*Note: Daily reminders are generated when the reminder functionality is accessed. The application does not currently implement background push notifications.*

### Doctor Appointments
- Schedule upcoming doctor appointments.
- Reschedule active appointments.
- Cancel appointments while preserving their history.
- Mark appointments as completed.
- Store and update post-consultation notes.

### Dashboard and Health Analytics
- Unified dashboard with health summaries.
- Today's medication progress.
- Three nearest upcoming appointments.
- Chronological recent activity.
- Medication adherence calculations:

  `Taken / (Taken + Missed) × 100`

- Analytics filters:
  - Last 7 Days
  - Last 30 Days
  - Last 90 Days
  - All Time
  - Custom Date Range
- Graceful handling of insufficient data.

### Printable Health Report
- Consolidated personal health summary.
- Includes health profile and BMI, medical records, medicines, appointment consultation notes, medical document metadata, and medication adherence.
- Browser-based printing and PDF saving using `window.print()`.

---

## 3. Technology Stack

| Layer | Technology | Version / Details |
|---|---|---|
| Programming Language | Java | JDK 25.0.1, compiler release 21 |
| Build Tool | Apache Maven / Maven Wrapper | Maven 3.9.16, Wrapper 3.3.4 |
| Web Layer | Jakarta Servlet API | 6.0.0 |
| Presentation | JSP, HTML5, CSS3, JavaScript | Vanilla JavaScript |
| Architecture | MVC + DAO | Layered architecture |
| Security | jBCrypt | 0.4 |
| Database Connectivity | JDBC | MySQL Connector/J 8.3.0 |
| Database | MySQL Server | 8.0.45 |
| Servlet Container | Apache Tomcat | 10.1.62 |
| Testing | JUnit Jupiter | 5.10.2 |

**Frontend design:** Soft Wellness UI using warm cream backgrounds, sage green accents, responsive layouts, and Inter / Plus Jakarta Sans typography.

---

## 4. Architecture

MediTrack follows the **MVC (Model-View-Controller) architecture with the DAO (Data Access Object) pattern**.

### Application Layers

- **Model:** Represents application entities such as users, health profiles, medicines, medical records, appointments, and medication logs.
- **View:** JSP pages responsible for displaying application data and collecting user input.
- **Controller:** Jakarta Servlets handle HTTP requests, authentication, validation, application logic coordination, and navigation.
- **DAO:** Performs database operations using JDBC and parameterized SQL queries.
- **Utility:** Provides shared functionality for database connections, password hashing, date/time handling, HTML escaping, and file storage.

### Project Folder Structure

```text
MediTrack/
├── .mvn/
│   └── wrapper/
├── src/
│   ├── main/
│   │   ├── java/com/meditrack/
│   │   │   ├── dao/
│   │   │   │   ├── AppointmentDAO.java
│   │   │   │   ├── HealthAnalyticsDAO.java
│   │   │   │   ├── HealthProfileDAO.java
│   │   │   │   ├── MedicalDocumentDAO.java
│   │   │   │   ├── MedicalRecordDAO.java
│   │   │   │   ├── MedicationLogDAO.java
│   │   │   │   ├── MedicineDAO.java
│   │   │   │   ├── MedicineScheduleDAO.java
│   │   │   │   └── UserDAO.java
│   │   │   ├── model/
│   │   │   ├── servlet/
│   │   │   └── util/
│   │   ├── resources/
│   │   │   ├── db.properties
│   │   │   └── db.properties.example
│   │   └── webapp/
│   │       ├── WEB-INF/
│   │       ├── css/
│   │       ├── js/
│   │       ├── includes/
│   │       ├── index.jsp
│   │       ├── login.jsp
│   │       ├── register.jsp
│   │       ├── dashboard.jsp
│   │       ├── health-profile.jsp
│   │       ├── medical-records.jsp
│   │       ├── medicines.jsp
│   │       ├── reminders.jsp
│   │       ├── medication-history.jsp
│   │       ├── appointments.jsp
│   │       ├── health-analytics.jsp
│   │       └── health-report.jsp
│   └── test/java/com/meditrack/
├── stage1_init.sql
├── stage2_users.sql
├── stage3_health_profiles.sql
├── stage4_medical_records.sql
├── stage5_medicines.sql
├── stage6_appointments.sql
├── stage7_medical_documents.sql
├── phase1_health_profile_bmi.sql
├── mvnw
├── mvnw.cmd
├── mvn.cmd
├── pom.xml
├── .gitignore
└── README.md
```

The source code is organized into `dao`, `model`, `servlet`, and `util` packages. The JSP views are maintained under `src/main/webapp`.

---

## 5. Prerequisites

The following software is required to **build and run MediTrack locally from source code**.

- **Java JDK 21 or later** – The project was developed using Java 25.0.1 with Maven compiler release 21.
- **MySQL Server 8.0 or later** – For relational database storage.
- **Apache Tomcat 10.1 or later** – For running Jakarta Servlet 6.0 applications.
- **Apache Maven 3.9 or later** – Optional when using the included Maven Wrapper.

**Important:** These dependencies are required on the machine hosting the application. Users accessing an already deployed MediTrack instance through a web browser do not need to install Java, Maven, MySQL, or Tomcat on their personal devices.

---

## 6. Clone the Repository

Clone the public GitHub repository:

```bash
git clone https://github.com/Bhoomika023/MediTrack.git
```

Navigate into the project directory:

```bash
cd MediTrack
```

---

## 7. Database Setup

### Step 1 – Start MySQL

Ensure that MySQL Server 8.0 or later is installed and running.

### Step 2 – Create the Database Schema

For a fresh installation, execute:

```text
stage1_init.sql
```

This script creates the `meditrack_db` database and the complete application schema, including:

1. users
2. health_profiles
3. medical_records
4. medicines
5. medicine_schedules
6. medication_logs
7. appointments
8. medical_documents

**Important:** `stage1_init.sql` is the fresh-installation option. Do not automatically execute the stage-specific scripts afterward if the complete schema has already been created.

### Alternative – Stage-Specific Database Scripts

The repository also contains individual SQL scripts:

| Script | Purpose |
|---|---|
| `stage2_users.sql` | User accounts |
| `stage3_health_profiles.sql` | Personal health profiles |
| `stage4_medical_records.sql` | Medical history |
| `stage5_medicines.sql` | Medicines, schedules, and medication logs |
| `stage6_appointments.sql` | Doctor appointments |
| `stage7_medical_documents.sql` | Medical document metadata |
| `phase1_health_profile_bmi.sql` | Height and weight migration |

These scripts are provided for stage-specific setup or migration scenarios. Before executing them, inspect the existing database schema and the contents of each script to avoid duplicate table or column creation.

The BMI migration adds nullable `height_cm` and `weight_kg` columns without storing a separate BMI value.

---

## 8. Database and Upload Storage Configuration

### Step 1 – Create the Configuration File

Copy the example configuration:

**Windows PowerShell:**

```powershell
Copy-Item src\main\resources\db.properties.example src\main\resources\db.properties
```

### Step 2 – Configure Database Credentials

Open `src/main/resources/db.properties` and configure your local MySQL credentials:

```properties
db.driver=com.mysql.cj.jdbc.Driver
db.url=jdbc:mysql://localhost:3306/meditrack_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
db.user=YOUR_MYSQL_USER
db.password=YOUR_MYSQL_PASSWORD
upload.dir=C:/meditrack_storage/uploads
```

Replace the placeholder username and password with your own database credentials.

**Security warning:** Never commit `db.properties` or real database credentials to GitHub.

### Upload Storage Configuration

Medical documents are stored outside the Tomcat web application directory.

The upload directory is resolved in the following order:

1. JVM system property: `-Dmeditrack.upload.dir=<path>`
2. `upload.dir` configured in `db.properties`
3. Fallback directory: `${user.home}/meditrack_storage/uploads`

Uploaded files use UUID-based filenames and are not directly exposed as public web resources.

Ensure that the application has permission to read and write to the configured upload directory.

---

## 9. Build the Application

MediTrack includes the Maven Wrapper, so a separate Maven installation is optional.

### Run Automated Tests

**Windows:**

```powershell
.\mvnw.cmd clean test
```

**Linux / macOS:**

```bash
./mvnw clean test
```

### Package the Application

```powershell
.\mvnw.cmd package -DskipTests
```

### Clean, Test, and Package

```powershell
.\mvnw.cmd clean package
```

After a successful build, the deployable WAR file is generated at:

```text
target/meditrack.war
```

**Testing note:** The integration tests use the MySQL database configured in `db.properties`. Configure a dedicated test database before executing the full test suite. Do not run integration tests against a production database containing real user records.

---

## 10. Tomcat Deployment

MediTrack uses Apache Tomcat 10.1 and Jakarta Servlet 6.0.

### Step 1 – Configure Tomcat

Install Apache Tomcat 10.1 or later and configure its HTTP connector.

The development environment uses port `8081`. You can use another available port by adjusting the Tomcat connector configuration.

### Step 2 – Build the WAR

```powershell
.\mvnw.cmd clean package -DskipTests
```

Ensure that `db.properties` is configured before packaging the application.

### Step 3 – Deploy the WAR

Copy the generated WAR file into Tomcat's `webapps` directory:

```powershell
Copy-Item target\meditrack.war "<TOMCAT_HOME>\webapps\meditrack.war" -Force
```

### Step 4 – Start Tomcat

```powershell
& "<TOMCAT_HOME>\bin\startup.bat"
```

Tomcat automatically deploys the WAR file.

### Step 5 – Open MediTrack

Visit:

```text
http://localhost:8081/meditrack/
```

**Note:** `localhost` refers to the machine running Tomcat. For access from other devices, deploy the application on a reachable server and configure the appropriate network access, database connectivity, and security settings.

---

## 11. Application Routes

The default local application base URL is:

`http://localhost:8081/meditrack/`

| Route | Description |
|---|---|
| `/` | Public landing page |
| `/register` | User registration |
| `/login` | User login |
| `/logout` | CSRF-protected sign out |
| `/dashboard` | Unified health dashboard |
| `/health-profile` | Personal health profile |
| `/health-profile/edit` | Edit health profile |
| `/medical-records` | Medical history |
| `/medical-records/add` | Add medical record |
| `/medical-documents/download?id=<id>` | Download medical document |
| `/medicines` | Medicine management |
| `/medicines/add` | Add medicine |
| `/reminders` | Daily medication reminders |
| `/medication-history` | Medication history |
| `/appointments` | Doctor appointments |
| `/appointments/add` | Schedule appointment |
| `/health-analytics` | Medication adherence analytics |
| `/health-report` | Printable health report |
| `/db-test` | Authenticated database connectivity check |

Protected routes require authentication.

---

## 12. Testing

MediTrack includes **82 automated JUnit 5 tests** across 10 test classes.

### Test Coverage

- Authentication and registration validation.
- Password hashing.
- Health profile validation and BMI calculations.
- Medical record validation.
- Medicine and schedule functionality.
- Appointment validation and management.
- Medical document validation and storage.
- Date and time utilities.
- JDBC database connectivity.
- DAO persistence and user-level isolation.
- Medication schedules and reminder generation.
- Analytics calculations.
- Asia/Kolkata timezone boundary handling.

### Execute the Test Suite

```powershell
.\mvnw.cmd clean test
```

The project has previously completed the automated test suite with:

- **82 tests**
- **0 failures**
- **0 errors**
- **0 skipped tests**

The test suite includes database integration tests that require a correctly configured MySQL database.

The automated tests do not replace full browser-based verification of every HTTP route, visual layout, and client-side interaction.

---

## 13. Security Features

MediTrack incorporates several security measures to protect personal health information.

### Password Security
- BCrypt password hashing using `BCrypt.gensalt(12)`.
- Passwords are not stored as plain text.

### Session Security
- Session fixation prevention.
- HttpOnly session cookies.
- No-cache headers for protected pages.
- POST-only logout with CSRF validation.

### CSRF Protection
- Synchronizer-token-based CSRF protection.
- Validation on state-changing POST requests.
- Invalid or missing tokens return HTTP 403.
- GET requests to logout return HTTP 405.

### User-Level Data Isolation
- DAO operations are scoped to the authenticated user's ID.
- Users cannot access or modify another user's records through normal application operations.

### XSS Protection
- User-controlled output is escaped using shared `HtmlUtil` methods.
- Error messages and form values are handled using HTML escaping.

### SQL Injection Protection
- Parameterized JDBC queries using `PreparedStatement`.

### Medical Document Security
- PDF, JPG, JPEG, and PNG file-type restrictions.
- Maximum file size of 10 MB.
- Extension, MIME type, and binary signature validation.
- UUID-based storage filenames.
- Storage outside the Tomcat web root.
- Authenticated document access and ownership checks.
- `X-Content-Type-Options: nosniff`.

### Diagnostic Protection
- Database diagnostics require authentication.
- Database exception details are logged server-side rather than exposed to users.

---

## 14. Known Limitations

- Automated email-based password recovery is not implemented.
- Role-based administrator accounts are outside the current project scope.
- Automated medical diagnosis and treatment recommendations are not provided.
- Daily reminders are generated when the reminder functionality is accessed; background push notifications are not implemented.
- Integration tests use the configured MySQL database rather than an embedded in-memory database.
- Automated tests do not cover every browser interaction or visual behavior.
- A publicly hosted production instance is not included with this source repository.

MediTrack is an educational healthcare management project and is not intended to replace professional medical advice, diagnosis, or treatment.

---

## 15. Future Enhancements

Potential future improvements include:

- Email-based password recovery.
- Background medication reminder notifications.
- Calendar integration for doctor appointments.
- Additional health trend visualizations.
- Exportable reports in additional formats.
- Enhanced accessibility and usability improvements.

---

## 16. Author

**Bhoomika M**

GitHub: [@Bhoomika023](https://github.com/Bhoomika023)

**Project Repository:** [MediTrack](https://github.com/Bhoomika023/MediTrack)

---

*Built with Java, Jakarta Servlets, JSP, JDBC, MySQL, and a focus on secure personal health management.*
