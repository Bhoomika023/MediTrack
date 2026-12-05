# MediTrack – Personal Health Record & Medicine Management System

> **Tagline:** *"Your Health Records, Medicines and Care – All in One Place."*

MediTrack is a Java web application built with the classic **MVC (Model-View-Controller)** pattern using Jakarta Servlets, JSP, JDBC, and MySQL. It enables individuals to manage personal health profiles, calculate informational BMI from stored height and weight, record clinical histories and medical documents, schedule daily medications with dose tracking, coordinate doctor appointments, view adherence analytics, and generate printable health summary reports.

---

## 1. Project Objectives

- Provide a centralized, user-friendly platform for maintaining personal medical information securely.
- Track prescribed medications across multiple daily schedules and log daily dose adherence (`TAKEN`, `MISSED`, `PENDING`).
- Store clinical diagnoses alongside verified PDF/image medical documents outside the web root.
- Coordinate upcoming doctor appointments and maintain post-visit consultation notes.
- Deliver unified dashboard visibility, adherence analytics, and print-ready personal health reports.
- Enforce strong authentication, session protection, CSRF defense, XSS escaping, and strict per-user data isolation.

---

## 2. Actual Implemented Features

- **Authentication & Session Management:** User registration and login with BCrypt password hashing (`jBCrypt 0.4`), session fixation prevention (session invalidation on login), `HttpOnly` session cookies, no-cache headers on protected views, and CSRF-protected `POST`-only logout.
- **Personal Health Profile & BMI:** Create/update personal demographics, blood group, emergency contact details, allergies, existing conditions, optional height (`30.0–300.0 cm`), and weight (`1.0–500.0 kg`). BMI (`weight_kg / (height_m^2)`) is computed dynamically at runtime as an informational calculation (no automated diagnoses or medical recommendations).
- **Medical Records CRUD:** Add, edit, view, and delete personal medical history records ordered chronologically by visit date.
- **Medical Document Management:** Upload, download, and delete PDF, JPG, JPEG, and PNG documents (up to `10 MB`) either standalone or linked to a medical record, with extension, MIME type, binary magic-byte verification, UUID-based disk filenames, and `ON DELETE SET NULL` record preservation.
- **Medicine Management & Multi-Time Schedules:** Add/edit prescriptions with multiple daily `HH:mm` schedules, transition statuses (`ACTIVE`, `COMPLETED`, `DISCONTINUED`), and filter out inactive historical schedules when displaying active schedules.
- **Daily Reminders & Medication History:** Idempotent daily dose generation pinned to `Asia/Kolkata`, real-time marking (`TAKEN`, `MISSED`, `PENDING`), and date-filtered historical medication logs.
- **Doctor Appointments & Consultation History:** Schedule upcoming visits (past date/time rejected), reschedule active visits, cancel appointments (retained read-only in history), mark visits `COMPLETED` with persisted consultation notes, and update notes on completed visits.
- **Unified Dashboard & Health Analytics:** Consolidated summary cards, today's dose progress bar, nearest 3 upcoming appointments, chronological recent activity feed, and adherence metrics (`Taken / (Taken + Missed)`) across `Last 7 Days`, `Last 30 Days`, `Last 90 Days`, `All Time`, and `Custom` date ranges, with graceful empty-data handling (`"Not enough data yet"`).
- **Printable Health Report:** Consolidated view combining profile + BMI, medical records, medicines, appointment consultation notes, medical document metadata, and overall medication adherence with `@media print` styling (`window.print()`).

---

## 3. Technology Stack

| Layer | Technology | Version | Purpose |
| :--- | :--- | :--- | :--- |
| **Language** | Java (JDK) | 25.0.1 (compiler release 21) | Backend models, DAOs, servlets, and utilities |
| **Build Tool** | Apache Maven / Maven Wrapper | 3.9.16 (`wrapper 3.3.4`) | Dependency resolution, testing, and WAR packaging |
| **Web Tier** | Jakarta Servlet API | 6.0.0 | HTTP request routing and session controllers |
| **Presentation** | JSP / HTML5 / CSS3 / Vanilla JS | Soft Wellness UI | Server-rendered views, responsive layout, validation |
| **Security** | jBCrypt & Session CSRF | 0.4 | Password hashing, CSRF validation, output escaping |
| **Persistence** | JDBC (`mysql-connector-j`) | 8.3.0 | Parameterized SQL via `PreparedStatement` |
| **Database** | MySQL Server | 8.0.45 | Relational persistence (`meditrack_db`) |
| **Servlet Container** | Apache Tomcat | 10.1.62 (Port 8081) | Jakarta EE 10 runtime container |
| **Testing** | JUnit Jupiter | 5.10.2 | Unit and DAO integration tests |

---

## 4. Architecture & Folder Structure

MediTrack follows an **MVC + DAO** layered architecture:
- **Models (`com.meditrack.model`)** — Plain Java objects representing domain entities and runtime helpers (such as dynamic BMI calculation).
- **DAOs (`com.meditrack.dao`)** — Parameterized JDBC queries scoping every read/write strictly to `user_id`.
- **Servlets (`com.meditrack.servlet`)** — Authenticated `@WebServlet` controllers handling GET views, POST mutations, CSRF validation, and redirects.
- **Utilities (`com.meditrack.util`)** — Shared DB connection, password hashing, HTML escaping (`HtmlUtil`), file validation/storage (`FileStorageUtil`), and `Asia/Kolkata` date/time (`DateTimeUtil`).
- **Views (`src/main/webapp`)** — Soft Wellness JSP pages sharing `includes/sidebar.jsp` and `includes/topbar.jsp`.

```text
MediTrack/
├── .mvn/
│   └── wrapper/
│       └── maven-wrapper.properties              # Standard Maven Wrapper configuration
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
│   │   │   │   ├── Appointment.java
│   │   │   │   ├── HealthActivity.java
│   │   │   │   ├── HealthProfile.java
│   │   │   │   ├── MedicalDocument.java
│   │   │   │   ├── MedicalRecord.java
│   │   │   │   ├── MedicationLog.java
│   │   │   │   ├── Medicine.java
│   │   │   │   ├── MedicineSchedule.java
│   │   │   │   └── User.java
│   │   │   ├── servlet/
│   │   │   │   ├── AppointmentServlet.java
│   │   │   │   ├── DashboardServlet.java
│   │   │   │   ├── DBTestServlet.java
│   │   │   │   ├── HealthAnalyticsServlet.java
│   │   │   │   ├── HealthProfileServlet.java
│   │   │   │   ├── HealthReportServlet.java
│   │   │   │   ├── LoginServlet.java
│   │   │   │   ├── LogoutServlet.java
│   │   │   │   ├── MedicalDocumentServlet.java
│   │   │   │   ├── MedicalRecordServlet.java
│   │   │   │   ├── MedicationHistoryServlet.java
│   │   │   │   ├── MedicineServlet.java
│   │   │   │   ├── RegisterServlet.java
│   │   │   │   └── ReminderServlet.java
│   │   │   └── util/
│   │   │       ├── DateTimeUtil.java
│   │   │       ├── DBConnection.java
│   │   │       ├── FileStorageUtil.java
│   │   │       ├── HtmlUtil.java
│   │   │       └── PasswordUtil.java
│   │   ├── resources/
│   │   │   ├── db.properties                     # Local credentials (ignored by Git)
│   │   │   └── db.properties.example             # Configuration template
│   │   └── webapp/
│   │       ├── WEB-INF/web.xml
│   │       ├── css/style.css
│   │       ├── js/app.js
│   │       ├── includes/
│   │       │   ├── sidebar.jsp
│   │       │   └── topbar.jsp
│   │       ├── index.jsp
│   │       ├── register.jsp
│   │       ├── login.jsp
│   │       ├── dashboard.jsp
│   │       ├── health-profile.jsp
│   │       ├── health-profile-form.jsp
│   │       ├── medical-records.jsp
│   │       ├── medical-record-form.jsp
│   │       ├── medicines.jsp
│   │       ├── medicine-form.jsp
│   │       ├── reminders.jsp
│   │       ├── medication-history.jsp
│   │       ├── appointments.jsp
│   │       ├── appointment-form.jsp
│   │       ├── health-analytics.jsp
│   │       └── health-report.jsp
│   └── test/java/com/meditrack/
│       ├── Stage2AuthenticationTest.java
│       ├── Stage3HealthProfileTest.java
│       ├── Stage4MedicalRecordTest.java
│       ├── Stage5MedicineTest.java
│       ├── Stage6AppointmentTest.java
│       ├── Stage7MedicalDocumentTest.java
│       ├── Stage8HealthAnalyticsTest.java
│       └── util/
│           ├── DateTimeUtilTest.java
│           ├── DBConnectionTest.java
│           └── TimezoneBoundaryTest.java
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

---

## 5. Prerequisites

- **Java JDK 21+** (verified with Java 25.0.1 compiling to release 21)
- **MySQL Server 8.0+**
- **Apache Tomcat 10.1+** (Jakarta EE 10 / Servlet 6.0; configured on port `8081` in this project)
- **Apache Maven 3.9+** *(optional if using the included Maven Wrapper `./mvnw` / `.\mvnw.cmd`)*

---

## 6. Database Setup & SQL Execution Order

1. Ensure MySQL 8.0+ is running locally.
2. Execute the SQL scripts in order against MySQL:
   - **Option A — Fresh setup (single script):**
     Run `stage1_init.sql`. It creates `meditrack_db` and all 8 application tables (`users`, `health_profiles` including `height_cm`/`weight_kg`, `medical_records`, `medicines`, `medicine_schedules`, `medication_logs`, `appointments`, `medical_documents`).
   - **Option B — Incremental stage-by-stage setup / migration:**
     Execute sequentially in this order:
     1. `stage1_init.sql` (creates `meditrack_db` and baseline schema)
     2. `stage2_users.sql` (`users`)
     3. `stage3_health_profiles.sql` (`health_profiles`)
     4. `stage4_medical_records.sql` (`medical_records`)
     5. `stage5_medicines.sql` (`medicines`, `medicine_schedules`, `medication_logs`)
     6. `stage6_appointments.sql` (`appointments`)
     7. `stage7_medical_documents.sql` (`medical_documents`)
     8. `phase1_health_profile_bmi.sql` *(safe idempotent migration adding nullable `height_cm DECIMAL(5,2)` and `weight_kg DECIMAL(5,2)` without dropping or recreating `health_profiles`)*

---

## 7. Database & Upload Storage Configuration

1. Copy the template file:
   ```powershell
   Copy-Item src\main\resources\db.properties.example src\main\resources\db.properties
   ```
2. Edit `src/main/resources/db.properties` with your local credentials (never commit `db.properties`):
   ```properties
   db.driver=com.mysql.cj.jdbc.Driver
   db.url=jdbc:mysql://localhost:3306/meditrack_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
   db.user=YOUR_MYSQL_USER
   db.password=YOUR_MYSQL_PASSWORD
   upload.dir=C:/meditrack_storage/uploads
   ```
3. **Upload Storage Resolution Order (`FileStorageUtil`):**
   1. JVM system property `-Dmeditrack.upload.dir=<path>`
   2. `upload.dir` in `src/main/resources/db.properties`
   3. Fallback directory `${user.home}/meditrack_storage/uploads`
   All uploaded files are stored outside the Tomcat `webapps` folder using UUID-based filenames (`<uuid>_<timestamp>.<ext>`).

---

## 8. Maven Build Commands

Use the standard Maven Wrapper (`.\mvnw.cmd` on Windows, `./mvnw` on Unix) or the portable `.\mvn.cmd` helper:

- **Run the complete automated test suite:**
  ```powershell
  .\mvnw.cmd clean test
  ```
- **Build the deployable WAR (`target/meditrack.war`):**
  ```powershell
  .\mvnw.cmd package -DskipTests
  ```
- **Run full test suite and package together:**
  ```powershell
  .\mvnw.cmd clean package
  ```

---

## 9. Tomcat Deployment Instructions

1. Verify Tomcat 10.1+ is configured on your target HTTP port (this project uses port `8081` in Tomcat's `conf/server.xml`).
2. Stop Tomcat if running, remove any stale `webapps/meditrack` folder and `webapps/meditrack.war`, and copy `target/meditrack.war` into `<TOMCAT_HOME>\webapps\meditrack.war`:
   ```powershell
   Copy-Item target\meditrack.war "<TOMCAT_HOME>\webapps\meditrack.war" -Force
   ```
3. Start Tomcat (`<TOMCAT_HOME>\bin\startup.bat` or `catalina.bat run`) with `JAVA_HOME` pointing to JDK 21+.

---

## 10. Application URLs

Default local URL base: `http://localhost:8081/meditrack/`

| Route | Purpose |
| :--- | :--- |
| `/` | Public landing page |
| `/register` (`/register.jsp`) | Account registration |
| `/login` (`/login.jsp`) | Sign in |
| `/logout` | `POST`-only CSRF-protected sign out |
| `/dashboard` | Unified wellness dashboard |
| `/health-profile`, `/health-profile/edit` | Health profile & dynamic BMI view/form |
| `/medical-records`, `/medical-records/add` | Medical records & document repository |
| `/medical-documents/download?id=<id>` | Authenticated document download |
| `/medicines`, `/medicines/add` | Medicines & daily schedule management |
| `/reminders` | Today's dose reminders (`TAKEN` / `MISSED` / `PENDING`) |
| `/medication-history` | Date-filtered medication adherence history |
| `/appointments`, `/appointments/add` | Upcoming visits & consultation notes history |
| `/health-analytics` | Adherence breakdown & analytics filters |
| `/health-report` | Printable Personal Health Summary Report |
| `/db-test` | Authenticated database connectivity check |

---

## 11. Testing Instructions

The project includes **82 automated JUnit 5 tests** across 10 classes:
- **Unit Tests (21):** Password hashing & registration validation (`Stage2`), health profile validation & BMI math/null safety (`Stage3`), medical record validation (`Stage4`), medicine helpers (`Stage5`), appointment helpers (`Stage6`), file extension/MIME/magic-byte & temp disk storage (`Stage7`), and `Asia/Kolkata` helpers (`DateTimeUtilTest`).
- **Database Integration Tests (61):** DAO/MySQL persistence, multi-tenant isolation, `height_cm`/`weight_kg` persistence, transactions, schedule history, reminders, analytics, JDBC connectivity (`DBConnectionTest`), and midnight IST boundary checks (`TimezoneBoundaryTest`). Integration tests require `meditrack_db` and valid `db.properties` and clean up their own synthetic rows.

Run all tests:
```powershell
.\mvnw.cmd clean test
```

---

## 12. Security Features

- **Password Security:** Salted BCrypt hashes via `PasswordUtil` (`BCrypt.gensalt(12)`).
- **Session Fixation Prevention:** `LoginServlet` invalidates any existing session and issues a fresh session on authentication; `web.xml` enforces `<http-only>true</http-only>` cookie tracking.
- **CSRF Protection:** Synchronizer `csrfToken` validated on every state-changing `POST` route, including `/logout`, `/health-profile/*`, `/medical-records/*`, `/medical-documents/*`, `/medicines/*`, `/reminders/update-status`, and `/appointments/*`. Missing/invalid tokens return HTTP `403 Forbidden`; `GET /logout` returns HTTP `405 Method Not Allowed`.
- **Multi-Tenant Isolation:** Every DAO read/update/delete scopes queries by authenticated `session.getAttribute("userId")`.
- **XSS Output Escaping:** User-supplied text and request error messages are HTML-escaped via `HtmlUtil.escape(...)`, `HtmlUtil.formValue(...)`, and `HtmlUtil.escapeWithLineBreaks(...)`.
- **Diagnostic Hardening:** `/db-test` requires an active authenticated session, sets `no-cache` headers, logs SQL errors server-side only, and never reveals raw SQL exception messages or credentials.
- **Upload Validation:** Extension whitelist, MIME check, binary magic-byte inspection, `10 MB` cap, filename sanitization, external UUID storage, and `X-Content-Type-Options: nosniff`.

---

## 13. Known Limitations

- Integration tests execute against the configured MySQL database in `src/main/resources/db.properties` rather than an embedded in-memory database.
- The Maven JUnit suite tests utilities and DAO persistence directly; full HTTP servlet and browser UI behavior require running Tomcat and browser inspection.
- Automated email password-reset, role-based administrator accounts, and automated medical diagnosis alerts are out of scope for this college project.

---

## 14. Screenshots

*(Placeholders — capture live browser screenshots after launching Tomcat locally on `http://localhost:8081/meditrack/`)*

- **Landing Page & Authentication:** `<!-- docs/screenshots/login-dashboard-placeholder.png -->`
- **Unified Dashboard:** `<!-- docs/screenshots/dashboard-placeholder.png -->`
- **Health Profile & Dynamic BMI:** `<!-- docs/screenshots/health-profile-bmi-placeholder.png -->`
- **Medicines & Daily Reminders:** `<!-- docs/screenshots/reminders-placeholder.png -->`
- **Health Analytics & Printable Report:** `<!-- docs/screenshots/health-report-placeholder.png -->`
