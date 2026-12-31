package com.enrollment.system;

import com.enrollment.system.entity.Course;
import com.enrollment.system.entity.Enrollment;
import com.enrollment.system.entity.EnrollmentStatus;
import com.enrollment.system.entity.Student;
import com.enrollment.system.repository.CourseRepository;
import com.enrollment.system.repository.EnrollmentRepository;
import com.enrollment.system.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class StudentCourseEnrollmentIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void publicPagesRenderWithSeedData() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("UniEnroll")))
                .andExpect(content().string(containsString("Course Enrollment")));

        mockMvc.perform(get("/courses"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("CS201")))
                .andExpect(content().string(containsString("Data Structures")));

        mockMvc.perform(get("/courses").param("keyword", "Machine Learning"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("DS210")));
    }

    @Test
    void authenticationIsolationBetweenStudentAndAdmin() throws Exception {
        // Unauthenticated redirects
        mockMvc.perform(get("/student/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/admin/login"));

        // Valid student login works
        mockMvc.perform(formLogin("/login")
                        .user("email", "aarav.sharma@uniportal.edu")
                        .password("Student@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/dashboard"));

        // Admin credentials rejected at student login
        mockMvc.perform(formLogin("/login")
                        .user("email", "admin@uniportal.edu")
                        .password("Admin@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=true"));

        // Valid admin login works
        mockMvc.perform(formLogin("/admin/login")
                        .user("email", "admin@uniportal.edu")
                        .password("Admin@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));

        // Student credentials rejected at admin login
        mockMvc.perform(formLogin("/admin/login")
                        .user("email", "aarav.sharma@uniportal.edu")
                        .password("Student@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login?error=true"));

        // Logged-in student cannot access admin dashboard
        mockMvc.perform(get("/admin/dashboard")
                        .with(user("aarav.sharma@uniportal.edu").roles("STUDENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentRegistrationHashesPasswordAndPreventsDuplicates() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Neha Verma")
                        .param("email", "neha.verma@uniportal.edu")
                        .param("department", "Computer Science")
                        .param("yearOfStudy", "2")
                        .param("phone", "555-9090")
                        .param("password", "SecurePass123")
                        .param("confirmPassword", "SecurePass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered=true"));

        Student created = studentRepository.findByEmailIgnoreCase("neha.verma@uniportal.edu").orElseThrow();
        assertThat(created.getStudentCode()).startsWith("STU-");
        assertThat(created.getPassword()).isNotEqualTo("SecurePass123");
        assertThat(passwordEncoder.matches("SecurePass123", created.getPassword())).isTrue();

        // Duplicate registration should stay on form with error
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Neha Duplicate")
                        .param("email", "neha.verma@uniportal.edu")
                        .param("department", "Mathematics")
                        .param("yearOfStudy", "1")
                        .param("password", "SecurePass123")
                        .param("confirmPassword", "SecurePass123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("already exists")));
    }

    @Test
    void enrollmentPreventsDuplicateAndFullAndSupportsCancelAndReenroll() throws Exception {
        Student aarav = studentRepository.findByEmailIgnoreCase("aarav.sharma@uniportal.edu").orElseThrow();
        Course math240 = courseRepository.findByCourseCodeIgnoreCase("MATH240").orElseThrow();
        Course ds405Full = courseRepository.findByCourseCodeIgnoreCase("DS405").orElseThrow();
        int initialMathEnrolled = math240.getEnrolledCount();

        // 1. Enroll in MATH240 succeeds and redirects to confirmation
        mockMvc.perform(post("/student/enroll/" + math240.getId())
                        .with(csrf())
                        .with(user(aarav.getEmail()).roles("STUDENT"))
                        .param("source", "courses"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/student/enrollments/*/confirmation"));

        Enrollment enrollment = enrollmentRepository.findByStudentIdAndCourseId(aarav.getId(), math240.getId()).orElseThrow();
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(courseRepository.findById(math240.getId()).orElseThrow().getEnrolledCount())
                .isEqualTo(initialMathEnrolled + 1);

        // 2. Confirmation page loads cleanly
        mockMvc.perform(get("/student/enrollments/" + enrollment.getId() + "/confirmation")
                        .with(user(aarav.getEmail()).roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Enrollment Confirmed!")))
                .andExpect(content().string(containsString("MATH240")));

        // 3. Duplicate enrollment is rejected
        mockMvc.perform(post("/student/enroll/" + math240.getId())
                        .with(csrf())
                        .with(user(aarav.getEmail()).roles("STUDENT"))
                        .param("source", "courses"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/courses"))
                .andExpect(flash().attributeExists("errorMessage"));

        // 4. Full course (DS405) enrollment is rejected
        assertThat(ds405Full.isFull()).isTrue();
        mockMvc.perform(post("/student/enroll/" + ds405Full.getId())
                        .with(csrf())
                        .with(user(aarav.getEmail()).roles("STUDENT"))
                        .param("source", "courses"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/courses"))
                .andExpect(flash().attributeExists("errorMessage"));

        // 5. Cancel releases seat
        mockMvc.perform(post("/student/enrollments/" + enrollment.getId() + "/cancel")
                        .with(csrf())
                        .with(user(aarav.getEmail()).roles("STUDENT")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/enrollments"))
                .andExpect(flash().attributeExists("successMessage"));

        assertThat(enrollmentRepository.findById(enrollment.getId()).orElseThrow().getStatus())
                .isEqualTo(EnrollmentStatus.CANCELLED);
        assertThat(courseRepository.findById(math240.getId()).orElseThrow().getEnrolledCount())
                .isEqualTo(initialMathEnrolled);

        // 6. Re-enrolling reactivates the enrollment and increments seat count
        mockMvc.perform(post("/student/enroll/" + math240.getId())
                        .with(csrf())
                        .with(user(aarav.getEmail()).roles("STUDENT"))
                        .param("source", "courses"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/student/enrollments/*/confirmation"));

        assertThat(enrollmentRepository.findById(enrollment.getId()).orElseThrow().getStatus())
                .isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(courseRepository.findById(math240.getId()).orElseThrow().getEnrolledCount())
                .isEqualTo(initialMathEnrolled + 1);
    }

    @Test
    void studentProfileAndPasswordUpdateWork() throws Exception {
        mockMvc.perform(post("/student/profile")
                        .with(csrf())
                        .with(user("aarav.sharma@uniportal.edu").roles("STUDENT"))
                        .param("fullName", "Aarav K. Sharma")
                        .param("department", "Data Science & AI")
                        .param("yearOfStudy", "3")
                        .param("phone", "555-7777"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/profile"))
                .andExpect(flash().attributeExists("successMessage"));

        Student updated = studentRepository.findByEmailIgnoreCase("aarav.sharma@uniportal.edu").orElseThrow();
        assertThat(updated.getFullName()).isEqualTo("Aarav K. Sharma");
        assertThat(updated.getDepartment()).isEqualTo("Data Science & AI");

        mockMvc.perform(post("/student/profile/password")
                        .with(csrf())
                        .with(user("aarav.sharma@uniportal.edu").roles("STUDENT"))
                        .param("currentPassword", "Student@123")
                        .param("newPassword", "NewSecure@456")
                        .param("confirmPassword", "NewSecure@456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/profile"))
                .andExpect(flash().attributeExists("successMessage"));

        Student afterPass = studentRepository.findByEmailIgnoreCase("aarav.sharma@uniportal.edu").orElseThrow();
        assertThat(passwordEncoder.matches("NewSecure@456", afterPass.getPassword())).isTrue();
    }

    @Test
    void adminCrudCourseAndDashboardWorkflowsWork() throws Exception {
        mockMvc.perform(get("/admin/dashboard")
                        .with(user("admin@uniportal.edu").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Admin Dashboard")))
                .andExpect(content().string(containsString("Active Enrollments")));

        // Create course
        mockMvc.perform(post("/admin/courses")
                        .with(csrf())
                        .with(user("admin@uniportal.edu").roles("ADMIN"))
                        .param("courseCode", "SE410")
                        .param("courseName", "Software Architecture Patterns")
                        .param("description", "Explore layered, hexagonal, event-driven, and microservice architectures with Java and Spring Boot.")
                        .param("instructor", "Dr. Alan Foster")
                        .param("department", "Computer Science")
                        .param("credits", "4")
                        .param("capacity", "20")
                        .param("schedule", "Tue / Thu · 04:00 PM")
                        .param("semester", "Spring 2027"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/courses"))
                .andExpect(flash().attributeExists("successMessage"));

        Course created = courseRepository.findByCourseCodeIgnoreCase("SE410").orElseThrow();

        // Update course
        mockMvc.perform(post("/admin/courses/" + created.getId())
                        .with(csrf())
                        .with(user("admin@uniportal.edu").roles("ADMIN"))
                        .param("courseCode", "SE410")
                        .param("courseName", "Enterprise Software Architecture")
                        .param("description", "Updated syllabus exploring distributed systems, clean architecture, and Spring Boot scalability.")
                        .param("instructor", "Dr. Alan Foster")
                        .param("department", "Computer Science")
                        .param("credits", "4")
                        .param("capacity", "25")
                        .param("schedule", "Tue / Thu · 04:30 PM")
                        .param("semester", "Spring 2027"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/courses"));

        assertThat(courseRepository.findById(created.getId()).orElseThrow().getCourseName())
                .isEqualTo("Enterprise Software Architecture");
        assertThat(courseRepository.findById(created.getId()).orElseThrow().getCapacity()).isEqualTo(25);

        // View admin pages
        mockMvc.perform(get("/admin/students").with(user("admin@uniportal.edu").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aarav Sharma")));

        mockMvc.perform(get("/admin/enrollments").with(user("admin@uniportal.edu").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("ENR-")));

        // Delete course
        mockMvc.perform(post("/admin/courses/" + created.getId() + "/delete")
                        .with(csrf())
                        .with(user("admin@uniportal.edu").roles("ADMIN")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/courses"));

        assertThat(courseRepository.findById(created.getId())).isEmpty();
    }

    @Test
    void allPublicStudentAndAdminTemplatesRenderCleanly() throws Exception {
        Student aarav = studentRepository.findByEmailIgnoreCase("aarav.sharma@uniportal.edu").orElseThrow();
        Course cs201 = courseRepository.findByCourseCodeIgnoreCase("CS201").orElseThrow();
        Course ds405 = courseRepository.findByCourseCodeIgnoreCase("DS405").orElseThrow();

        // Public & Auth templates
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/courses")).andExpect(status().isOk());
        mockMvc.perform(get("/courses/" + cs201.getId())).andExpect(status().isOk());
        mockMvc.perform(get("/courses/" + ds405.getId())).andExpect(status().isOk());
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/register")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/login")).andExpect(status().isOk());

        // Student templates
        mockMvc.perform(get("/student/dashboard").with(user(aarav.getEmail()).roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Welcome back, Aarav Sharma!")));
        mockMvc.perform(get("/student/courses").with(user(aarav.getEmail()).roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("CS201")));
        mockMvc.perform(get("/student/courses/" + cs201.getId()).with(user(aarav.getEmail()).roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("You Are Enrolled")));
        mockMvc.perform(get("/student/courses/" + ds405.getId()).with(user(aarav.getEmail()).roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Course Full")));
        mockMvc.perform(get("/student/enrollments").with(user(aarav.getEmail()).roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("My Enrollments")));
        mockMvc.perform(get("/student/profile").with(user(aarav.getEmail()).roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Profile Settings")));

        // Admin templates
        mockMvc.perform(get("/admin/dashboard").with(user("admin@uniportal.edu").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/courses").with(user("admin@uniportal.edu").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/courses/new").with(user("admin@uniportal.edu").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/courses/" + cs201.getId()).with(user("admin@uniportal.edu").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Enrolled Students Roster")));
        mockMvc.perform(get("/admin/courses/" + cs201.getId() + "/edit").with(user("admin@uniportal.edu").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Update Course Details")));
        mockMvc.perform(get("/admin/students").with(user("admin@uniportal.edu").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/students/" + aarav.getId()).with(user("admin@uniportal.edu").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Enrollment History")));
        mockMvc.perform(get("/admin/enrollments").with(user("admin@uniportal.edu").roles("ADMIN")))
                .andExpect(status().isOk());

        // Validation: admin cannot reduce capacity below current enrolled count (DS405 has 2 enrolled)
        mockMvc.perform(post("/admin/courses/" + ds405.getId())
                        .with(csrf())
                        .with(user("admin@uniportal.edu").roles("ADMIN"))
                        .param("courseCode", "DS405")
                        .param("courseName", ds405.getCourseName())
                        .param("description", ds405.getDescription())
                        .param("instructor", ds405.getInstructor())
                        .param("department", ds405.getDepartment())
                        .param("credits", "4")
                        .param("capacity", "1")
                        .param("schedule", ds405.getSchedule())
                        .param("semester", ds405.getSemester()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("cannot be less than the current number of enrolled students")));

        // 404 error page renders gracefully
        mockMvc.perform(get("/courses/999999"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Course not found")));
    }
}
