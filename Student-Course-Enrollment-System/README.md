# Student Course Enrollment System (UniEnroll)

A complete, full-stack university **Student Course Enrollment System** built with **Java 17**, **Spring Boot 3.4**, **Spring Security 6**, **Spring Data JPA**, **MySQL**, **Thymeleaf**, and **HTML/CSS/JavaScript**.

## Features

### Student Portal
- **Registration & Login**: Student registration (name, email, password, department, year of study, optional phone) with auto-generated Student ID (`STU-YYYY-XXXX`), BCrypt password hashing, validation, and secure login/logout.
- **Student Dashboard**: Personalized welcome banner, live KPI cards (available courses, enrolled courses, credits, open seats), recently added courses table, active enrollments preview, and quick navigation.
- **Course Discovery**: Search and filter courses by keyword (title, code, instructor), department, credit hours, and seat availability (`Open Only` / `Full Only`).
- **Course Enrollment**: One-click enrollment with transactional row locking, duplicate-enrollment prevention, full-course protection, printable confirmation receipt, cancellation with automatic seat release, and re-enrollment history.
- **Profile Management**: Update personal/academic details and securely change password (verifies current password against BCrypt hash).

### Admin Console
- **Isolated Admin Login**: Separate `/admin/login` authentication chain backed strictly by the `admins` table (`ROLE_ADMIN`). Student credentials cannot access `/admin/**`, and admin credentials cannot log in on the student portal.
- **Admin Dashboard**: Statistics for total students, total courses, active enrollments, seat occupancy percentage, recent enrollment activity, and capacity snapshot.
- **Course Management**: Full CRUD (create, view roster, edit, delete) with duplicate course-code prevention and protection against reducing capacity below current enrolled count.
- **Student Directory & Enrollment Ledger**: Search/filter students by keyword and department, view individual student profiles & histories, filter all enrollments by status (`ALL`, `ENROLLED`, `CANCELLED`), and cancel active enrollments if needed.

## Tech Stack
- **Backend**: Java 17, Spring Boot 3.4.1, Spring MVC, Spring Data JPA, Spring Security 6, Jakarta Bean Validation
- **Database**: MySQL 8 (production/default) · H2 in MySQL compatibility mode (automated test profile)
- **Frontend**: Thymeleaf, responsive CSS (navy blue & purple theme), vanilla JavaScript, inline SVG icons
- **Build**: Maven Wrapper (`mvnw` / `mvnw.cmd`)

## Project Structure
```text
Student-Course-Enrollment-System/
├── database/
│   └── enrollment_db.sql                 # MySQL DDL & optional sample seed script
├── pom.xml                               # Maven dependencies & Spring Boot plugin
├── mvnw / mvnw.cmd                       # Maven Wrapper (no global Maven required)
└── src/
    ├── main/
    │   ├── java/com/enrollment/system/
    │   │   ├── StudentCourseEnrollmentApplication.java
    │   │   ├── config/                   # SecurityConfig & DataInitializer
    │   │   ├── controller/               # Home, Auth, Student, Admin controllers
    │   │   ├── dto/                      # Validated form DTOs & DepartmentList
    │   │   ├── entity/                   # Student, Admin, Course, Enrollment
    │   │   ├── exception/                # Custom exceptions & GlobalExceptionHandler
    │   │   ├── repository/               # Spring Data JPA repositories
    │   │   └── service/                  # Business logic & UserDetails services
    │   └── resources/
    │       ├── application.properties    # MySQL & app configuration
    │       ├── static/css/style.css      # Responsive university UI stylesheet
    │       ├── static/js/script.js       # Modals, toggles, alerts & validation helpers
    │       └── templates/                # Thymeleaf pages (public, student, admin)
    └── test/
        ├── java/com/enrollment/system/   # End-to-end integration tests
        └── resources/application-test.properties
```

## Database Setup (MySQL)

1. Ensure **MySQL 8.0+** is running on `localhost:3306`.
2. (Optional) Execute `database/enrollment_db.sql` in MySQL Workbench or the MySQL CLI to create `enrollment_db` manually.  
   *The app also connects with `createDatabaseIfNotExist=true` and `spring.jpa.hibernate.ddl-auto=update`, so tables are created automatically on startup.*
3. Configure your database credentials via environment variables (recommended) **or** edit `src/main/resources/application.properties`:
   ```properties
   spring.datasource.url=${DB_URL:jdbc:mysql://localhost:3306/enrollment_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC}
   spring.datasource.username=${DB_USERNAME:root}
   spring.datasource.password=${DB_PASSWORD:CHANGE_ME}
   ```

## Running the Application

### Option 1: Using Environment Variables (PowerShell)
```powershell
cd Student-Course-Enrollment-System
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your_mysql_password"
.\mvnw.cmd spring-boot:run
```

### Option 2: Using macOS / Linux
```bash
cd Student-Course-Enrollment-System
export DB_USERNAME=root
export DB_PASSWORD=your_mysql_password
./mvnw spring-boot:run
```

### Option 3: Running Without MySQL (Embedded Test Profile)
To quickly preview and verify the full application using the embedded H2 database (MySQL mode):
```powershell
.\mvnw.cmd spring-boot:test-run -Dspring-boot.run.profiles=test
```

Open **http://localhost:8080** in your browser.

## Running Automated Tests
```powershell
.\mvnw.cmd test
```

## Default Demo Accounts
Seeded automatically on startup when `app.seed.enabled=true`:

| Role | Portal URL | Email | Password |
| :--- | :--- | :--- | :--- |
| **Admin** | `http://localhost:8080/admin/login` | `admin@uniportal.edu` | `Admin@123` |
| **Student** | `http://localhost:8080/login` | `aarav.sharma@uniportal.edu` | `Student@123` |
| **Student** | `http://localhost:8080/login` | `maya.patel@uniportal.edu` | `Student@123` |
| **Student** | `http://localhost:8080/login` | `liam.chen@uniportal.edu` | `Student@123` |

## Sample Course Seed Data
Ten realistic university courses are pre-loaded across 6 departments:
- **Open courses**: `CS201`, `CS304`, `DS210`, `CS312`, `EE205`, `MATH240`, `BUS215`, `DES120`
- **Almost full course**: `CS420` – Cloud Architecture & DevOps (3/5 enrolled — 2 seats remaining)
- **Full course**: `DS405` – Deep Learning Capstone Lab (2/2 enrolled — demonstrates full-seat prevention)

## Key Routes

| Route | Access | Description |
| :--- | :--- | :--- |
| `/` | Public | Landing page with live campus metrics |
| `/courses`, `/courses/{id}` | Public | Course catalog with search/filter & details |
| `/register`, `/login` | Public | Student registration & sign in |
| `/student/dashboard` | `ROLE_STUDENT` | Personalized student dashboard |
| `/student/courses` | `ROLE_STUDENT` | Search/filter courses & enroll |
| `/student/enrollments` | `ROLE_STUDENT` | Active enrollments, receipts & cancellation |
| `/student/profile` | `ROLE_STUDENT` | Edit profile & change password |
| `/admin/login` | Public | Separate administrator sign in |
| `/admin/dashboard` | `ROLE_ADMIN` | Dashboard statistics & capacity overview |
| `/admin/courses` | `ROLE_ADMIN` | Course management (add, edit, view roster, delete) |
| `/admin/students` | `ROLE_ADMIN` | Student directory & profiles |
| `/admin/enrollments` | `ROLE_ADMIN` | Enrollment ledger & cancellation |
