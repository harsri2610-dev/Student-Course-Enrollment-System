-- =====================================================================
-- Student Course Enrollment System - MySQL Schema (enrollment_db)
-- Note: Spring Boot also creates/updates these tables automatically
-- with spring.jpa.hibernate.ddl-auto=update and seeds demo accounts,
-- courses, and enrollments via DataInitializer on first startup.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS enrollment_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE enrollment_db;

CREATE TABLE IF NOT EXISTS admins (
  id BIGINT NOT NULL AUTO_INCREMENT,
  full_name VARCHAR(100) NOT NULL,
  email VARCHAR(150) NOT NULL,
  password VARCHAR(255) NOT NULL,
  department VARCHAR(100) NOT NULL DEFAULT 'Academic Administration',
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_admins_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS students (
  id BIGINT NOT NULL AUTO_INCREMENT,
  student_code VARCHAR(30) NOT NULL,
  full_name VARCHAR(100) NOT NULL,
  email VARCHAR(150) NOT NULL,
  password VARCHAR(255) NOT NULL,
  department VARCHAR(100) NOT NULL,
  phone VARCHAR(20) NULL,
  year_of_study INT NOT NULL DEFAULT 1,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_students_email (email),
  UNIQUE KEY uk_students_code (student_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS courses (
  id BIGINT NOT NULL AUTO_INCREMENT,
  course_code VARCHAR(20) NOT NULL,
  course_name VARCHAR(150) NOT NULL,
  description VARCHAR(1500) NOT NULL,
  instructor VARCHAR(100) NOT NULL,
  department VARCHAR(100) NOT NULL,
  credits INT NOT NULL,
  capacity INT NOT NULL,
  enrolled_count INT NOT NULL DEFAULT 0,
  schedule VARCHAR(100) NULL,
  semester VARCHAR(50) NULL,
  version BIGINT NULL DEFAULT 0,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_courses_code (course_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS enrollments (
  id BIGINT NOT NULL AUTO_INCREMENT,
  student_id BIGINT NOT NULL,
  course_id BIGINT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'ENROLLED',
  enrolled_at DATETIME(6) NOT NULL,
  cancelled_at DATETIME(6) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_enrollment_student_course (student_id, course_id),
  CONSTRAINT fk_enrollment_student FOREIGN KEY (student_id)
    REFERENCES students (id) ON DELETE CASCADE,
  CONSTRAINT fk_enrollment_course FOREIGN KEY (course_id)
    REFERENCES courses (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Optional: Sample course inserts (only needed if app.seed.enabled=false)
INSERT IGNORE INTO courses
  (course_code, course_name, description, instructor, department, credits, capacity, enrolled_count, schedule, semester, version, created_at, updated_at)
VALUES
  ('CS201', 'Data Structures & Algorithms', 'Comprehensive study of linear and non-linear data structures, asymptotic complexity, graph traversal, dynamic programming, and greedy algorithm design with practical Java implementations.', 'Prof. Marcus Reid', 'Computer Science', 4, 35, 0, 'Mon / Wed · 10:00 AM', 'Spring 2027', 0, NOW(), NOW()),
  ('CS304', 'Full-Stack Web Engineering', 'End-to-end modern web development covering RESTful API architecture, Spring Boot microservices, relational persistence with JPA, security best practices, and responsive frontend design.', 'Dr. Priya Nair', 'Computer Science', 4, 30, 0, 'Tue / Thu · 02:00 PM', 'Spring 2027', 0, NOW(), NOW()),
  ('DS210', 'Applied Machine Learning', 'Supervised and unsupervised learning pipelines, model evaluation, feature engineering, regularization, decision trees, and neural network fundamentals using real-world datasets.', 'Dr. Julian Mercer', 'Data Science & AI', 4, 25, 0, 'Mon / Wed · 01:30 PM', 'Spring 2027', 0, NOW(), NOW()),
  ('CS312', 'Database Systems & SQL', 'Relational algebra, normalization, indexing strategies, query optimization, transaction isolation levels, and ACID compliance using MySQL and enterprise schema design patterns.', 'Prof. Hannah Brooks', 'Computer Science', 3, 40, 0, 'Tue / Thu · 09:30 AM', 'Spring 2027', 0, NOW(), NOW()),
  ('EE205', 'Digital Signal Processing', 'Discrete-time signals and systems, z-transforms, FFT algorithms, digital filter design, and practical embedded audio and sensor processing applications.', 'Dr. Kenji Takahashi', 'Electrical Engineering', 3, 28, 0, 'Mon / Fri · 11:00 AM', 'Spring 2027', 0, NOW(), NOW()),
  ('MATH240', 'Linear Algebra & Applications', 'Vector spaces, eigenvalues, matrix factorizations, orthogonality, and least-squares optimization with applications to computer graphics, data science, and engineering.', 'Prof. Claire Beaumont', 'Mathematics', 3, 45, 0, 'Tue / Thu · 11:00 AM', 'Spring 2027', 0, NOW(), NOW()),
  ('BUS215', 'Product & Operations Strategy', 'Frameworks for strategic product positioning, operations scaling, financial modeling, agile delivery, and data-driven decision making for technology organizations.', 'Prof. Daniel Okafor', 'Business Administration', 3, 30, 0, 'Wed / Fri · 03:00 PM', 'Spring 2027', 0, NOW(), NOW()),
  ('DES120', 'Human-Centered UX Design', 'User research, information architecture, wireframing, interactive prototyping, accessibility standards, and usability testing for enterprise and academic web interfaces.', 'Prof. Sofia Alvarez', 'Design & Media', 3, 20, 0, 'Mon / Wed · 04:00 PM', 'Spring 2027', 0, NOW(), NOW());
