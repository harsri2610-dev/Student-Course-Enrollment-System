package com.enrollment.system.config;

import com.enrollment.system.entity.Admin;
import com.enrollment.system.entity.Course;
import com.enrollment.system.entity.Student;
import com.enrollment.system.repository.AdminRepository;
import com.enrollment.system.repository.CourseRepository;
import com.enrollment.system.repository.StudentRepository;
import com.enrollment.system.service.EnrollmentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Seeds sample admin, students, courses, and enrollments on startup when the database is empty.
 */
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final AdminRepository adminRepository;
    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentService enrollmentService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Value("${app.seed.admin.name:Dr. Eleanor Vance}")
    private String adminName;

    @Value("${app.seed.admin.email:admin@uniportal.edu}")
    private String adminEmail;

    @Value("${app.seed.admin.password:Admin@123}")
    private String adminPassword;

    public DataInitializer(AdminRepository adminRepository,
                           StudentRepository studentRepository,
                           CourseRepository courseRepository,
                           EnrollmentService enrollmentService,
                           PasswordEncoder passwordEncoder) {
        this.adminRepository = adminRepository;
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
        this.enrollmentService = enrollmentService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!seedEnabled) {
            return;
        }

        seedAdmin();
        if (courseRepository.count() == 0) {
            List<Course> courses = seedCourses();
            List<Student> students = seedStudents();
            seedEnrollments(students, courses);
            log.info("Seeded {} courses, {} demo students, and sample enrollments.", courses.size(), students.size());
        }
    }

    private void seedAdmin() {
        String normalizedEmail = adminEmail.trim().toLowerCase();
        if (!adminRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            Admin admin = new Admin(
                    adminName,
                    normalizedEmail,
                    passwordEncoder.encode(adminPassword),
                    "Office of Academic Affairs"
            );
            adminRepository.save(admin);
            log.info("Seeded default administrator account: {}", normalizedEmail);
        }
    }

    private List<Student> seedStudents() {
        Student s1 = getOrCreateStudent("STU-2026-0001", "Aarav Sharma", "aarav.sharma@uniportal.edu",
                "Computer Science", "+1 (555) 204-8891", 2);
        Student s2 = getOrCreateStudent("STU-2026-0002", "Maya Patel", "maya.patel@uniportal.edu",
                "Data Science & AI", "+1 (555) 391-4420", 3);
        Student s3 = getOrCreateStudent("STU-2026-0003", "Liam Chen", "liam.chen@uniportal.edu",
                "Electrical Engineering", "+1 (555) 812-0045", 2);
        return List.of(s1, s2, s3);
    }

    private Student getOrCreateStudent(String code, String name, String email, String dept, String phone, int year) {
        return studentRepository.findByEmailIgnoreCase(email)
                .orElseGet(() -> studentRepository.save(new Student(
                        code, name, email.toLowerCase(), passwordEncoder.encode("Student@123"), dept, phone, year
                )));
    }

    private List<Course> seedCourses() {
        List<Course> sampleCourses = List.of(
                new Course("CS201", "Data Structures & Algorithms",
                        "Comprehensive study of linear and non-linear data structures, asymptotic complexity, graph traversal, dynamic programming, and greedy algorithm design with practical Java implementations.",
                        "Prof. Marcus Reid", "Computer Science", 4, 35,
                        "Mon / Wed · 10:00 AM", "Spring 2027"),
                new Course("CS304", "Full-Stack Web Engineering",
                        "End-to-end modern web development covering RESTful API architecture, Spring Boot microservices, relational persistence with JPA, security best practices, and responsive frontend design.",
                        "Dr. Priya Nair", "Computer Science", 4, 30,
                        "Tue / Thu · 02:00 PM", "Spring 2027"),
                new Course("DS210", "Applied Machine Learning",
                        "Supervised and unsupervised learning pipelines, model evaluation, feature engineering, regularization, decision trees, and neural network fundamentals using real-world datasets.",
                        "Dr. Julian Mercer", "Data Science & AI", 4, 25,
                        "Mon / Wed · 01:30 PM", "Spring 2027"),
                new Course("CS312", "Database Systems & SQL",
                        "Relational algebra, normalization, indexing strategies, query optimization, transaction isolation levels, and ACID compliance using MySQL and enterprise schema design patterns.",
                        "Prof. Hannah Brooks", "Computer Science", 3, 40,
                        "Tue / Thu · 09:30 AM", "Spring 2027"),
                new Course("EE205", "Digital Signal Processing",
                        "Discrete-time signals and systems, z-transforms, FFT algorithms, digital filter design, and practical embedded audio and sensor processing applications.",
                        "Dr. Kenji Takahashi", "Electrical Engineering", 3, 28,
                        "Mon / Fri · 11:00 AM", "Spring 2027"),
                new Course("MATH240", "Linear Algebra & Applications",
                        "Vector spaces, eigenvalues, matrix factorizations, orthogonality, and least-squares optimization with applications to computer graphics, data science, and engineering.",
                        "Prof. Claire Beaumont", "Mathematics", 3, 45,
                        "Tue / Thu · 11:00 AM", "Spring 2027"),
                new Course("BUS215", "Product & Operations Strategy",
                        "Frameworks for strategic product positioning, operations scaling, financial modeling, agile delivery, and data-driven decision making for technology organizations.",
                        "Prof. Daniel Okafor", "Business Administration", 3, 30,
                        "Wed / Fri · 03:00 PM", "Spring 2027"),
                new Course("DES120", "Human-Centered UX Design",
                        "User research, information architecture, wireframing, interactive prototyping, accessibility standards, and usability testing for enterprise and academic web interfaces.",
                        "Prof. Sofia Alvarez", "Design & Media", 3, 20,
                        "Mon / Wed · 04:00 PM", "Spring 2027"),
                new Course("DS405", "Deep Learning Capstone Lab",
                        "Intensive seminar focused on transformer architectures, generative AI evaluation, responsible deployment, and a team-based research engineering project.",
                        "Dr. Julian Mercer", "Data Science & AI", 4, 2,
                        "Fri · 01:00 PM – 04:00 PM", "Spring 2027"),
                new Course("CS420", "Cloud Architecture & DevOps",
                        "Hands-on design of resilient cloud-native platforms including container orchestration, CI/CD pipelines, infrastructure as code, observability, and cost optimization.",
                        "Dr. Priya Nair", "Computer Science", 3, 5,
                        "Thu · 04:00 PM – 06:30 PM", "Spring 2027")
        );

        return courseRepository.saveAll(sampleCourses);
    }

    private void seedEnrollments(List<Student> students, List<Course> courses) {
        Student aarav = students.get(0);
        Student maya = students.get(1);
        Student liam = students.get(2);

        Course cs201 = courses.get(0);
        Course cs304 = courses.get(1);
        Course ds210 = courses.get(2);
        Course cs312 = courses.get(3);
        Course ee205 = courses.get(4);
        Course ds405 = courses.get(8); // Capacity 2 -> filled by Maya & Liam so it starts FULL!
        Course cs420 = courses.get(9); // Capacity 5 -> 3 enrolled so 2 seats left!

        enrollmentService.enrollStudent(aarav.getId(), cs201.getId());
        enrollmentService.enrollStudent(aarav.getId(), cs304.getId());
        enrollmentService.enrollStudent(aarav.getId(), cs420.getId());

        enrollmentService.enrollStudent(maya.getId(), ds210.getId());
        enrollmentService.enrollStudent(maya.getId(), cs312.getId());
        enrollmentService.enrollStudent(maya.getId(), ds405.getId());
        enrollmentService.enrollStudent(maya.getId(), cs420.getId());

        enrollmentService.enrollStudent(liam.getId(), ee205.getId());
        enrollmentService.enrollStudent(liam.getId(), ds405.getId());
        enrollmentService.enrollStudent(liam.getId(), cs420.getId());
    }
}
