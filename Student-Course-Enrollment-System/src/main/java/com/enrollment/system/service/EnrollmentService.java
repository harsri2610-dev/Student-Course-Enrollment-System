package com.enrollment.system.service;

import com.enrollment.system.entity.Course;
import com.enrollment.system.entity.Enrollment;
import com.enrollment.system.entity.EnrollmentStatus;
import com.enrollment.system.entity.Student;
import com.enrollment.system.exception.BusinessValidationException;
import com.enrollment.system.exception.CourseFullException;
import com.enrollment.system.exception.DuplicateResourceException;
import com.enrollment.system.exception.ResourceNotFoundException;
import com.enrollment.system.repository.CourseRepository;
import com.enrollment.system.repository.EnrollmentRepository;
import com.enrollment.system.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;

    public EnrollmentService(EnrollmentRepository enrollmentRepository,
                             CourseRepository courseRepository,
                             StudentRepository studentRepository) {
        this.enrollmentRepository = enrollmentRepository;
        this.courseRepository = courseRepository;
        this.studentRepository = studentRepository;
    }

    @Transactional
    public Enrollment enrollStudent(Long studentId, Long courseId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student account not found."));

        // Acquire write lock on the course row to prevent concurrent over-enrollment.
        Course course = courseRepository.findByIdForUpdate(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with ID: " + courseId));

        Optional<Enrollment> existingOpt = enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId);
        if (existingOpt.isPresent()) {
            Enrollment existing = existingOpt.get();
            if (existing.getStatus() == EnrollmentStatus.ENROLLED) {
                throw new DuplicateResourceException(
                        "You are already enrolled in " + course.getCourseCode() + " – " + course.getCourseName() + ".");
            }

            if (course.isFull()) {
                throw new CourseFullException(
                        "Sorry, " + course.getCourseCode() + " – " + course.getCourseName() + " has no available seats.");
            }

            existing.setStatus(EnrollmentStatus.ENROLLED);
            existing.setEnrolledAt(LocalDateTime.now());
            existing.setCancelledAt(null);
            course.setEnrolledCount(course.getEnrolledCount() + 1);
            courseRepository.save(course);
            return enrollmentRepository.save(existing);
        }

        if (course.isFull()) {
            throw new CourseFullException(
                    "Sorry, " + course.getCourseCode() + " – " + course.getCourseName() + " is currently full.");
        }

        Enrollment enrollment = new Enrollment(student, course);
        course.setEnrolledCount(course.getEnrolledCount() + 1);
        courseRepository.save(course);
        return enrollmentRepository.save(enrollment);
    }

    @Transactional
    public Enrollment cancelEnrollmentForStudent(Long studentId, Long enrollmentId) {
        Enrollment enrollment = enrollmentRepository.findByIdAndStudentIdWithDetails(enrollmentId, studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment record not found."));

        return performCancellation(enrollment);
    }

    @Transactional
    public Enrollment cancelEnrollmentByAdmin(Long enrollmentId) {
        Enrollment enrollment = enrollmentRepository.findByIdWithDetails(enrollmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment record not found."));

        return performCancellation(enrollment);
    }

    private Enrollment performCancellation(Enrollment enrollment) {
        if (enrollment.getStatus() == EnrollmentStatus.CANCELLED) {
            throw new BusinessValidationException("This enrollment has already been cancelled.");
        }

        Course course = courseRepository.findByIdForUpdate(enrollment.getCourse().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Associated course not found."));

        enrollment.setStatus(EnrollmentStatus.CANCELLED);
        enrollment.setCancelledAt(LocalDateTime.now());
        course.setEnrolledCount(Math.max(0, course.getEnrolledCount() - 1));
        courseRepository.save(course);
        return enrollmentRepository.save(enrollment);
    }

    @Transactional(readOnly = true)
    public Enrollment getEnrollmentConfirmation(Long studentId, Long enrollmentId) {
        return enrollmentRepository.findByIdAndStudentIdWithDetails(enrollmentId, studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment confirmation not found."));
    }

    @Transactional(readOnly = true)
    public List<Enrollment> getActiveEnrollmentsForStudent(Long studentId) {
        return enrollmentRepository.findByStudentIdAndStatusWithCourse(studentId, EnrollmentStatus.ENROLLED);
    }

    @Transactional(readOnly = true)
    public List<Enrollment> getAllEnrollmentsForStudent(Long studentId) {
        return enrollmentRepository.findByStudentIdWithCourse(studentId);
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> getActiveEnrollmentIdByCourseForStudent(Long studentId) {
        return enrollmentRepository.findByStudentIdAndStatusWithCourse(studentId, EnrollmentStatus.ENROLLED)
                .stream()
                .collect(Collectors.toMap(e -> e.getCourse().getId(), Enrollment::getId));
    }

    @Transactional(readOnly = true)
    public Set<Long> getEnrolledCourseIdsForStudent(Long studentId) {
        return getActiveEnrollmentIdByCourseForStudent(studentId).keySet();
    }

    @Transactional(readOnly = true)
    public long getActiveEnrollmentCountForStudent(Long studentId) {
        return enrollmentRepository.countByStudentIdAndStatus(studentId, EnrollmentStatus.ENROLLED);
    }

    @Transactional(readOnly = true)
    public long getTotalEnrolledCreditsForStudent(Long studentId) {
        return enrollmentRepository.sumCreditsByStudentIdAndStatus(studentId, EnrollmentStatus.ENROLLED);
    }

    @Transactional(readOnly = true)
    public List<Enrollment> getEnrollmentsForCourse(Long courseId) {
        return enrollmentRepository.findByCourseIdWithStudent(courseId);
    }

    @Transactional(readOnly = true)
    public List<Enrollment> searchEnrollments(String statusFilter, String keyword) {
        EnrollmentStatus status = null;
        if ("ENROLLED".equalsIgnoreCase(statusFilter)) {
            status = EnrollmentStatus.ENROLLED;
        } else if ("CANCELLED".equalsIgnoreCase(statusFilter)) {
            status = EnrollmentStatus.CANCELLED;
        }
        String cleanKeyword = keyword == null ? "" : keyword.trim();
        return enrollmentRepository.searchEnrollments(status, cleanKeyword);
    }

    @Transactional(readOnly = true)
    public List<Enrollment> getRecentEnrollments(int limit) {
        List<Enrollment> all = enrollmentRepository.findAllWithDetails();
        return all.size() <= limit ? all : all.subList(0, limit);
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> getActiveEnrollmentCountsByStudent() {
        Map<Long, Long> map = new HashMap<>();
        for (Object[] row : enrollmentRepository.countActiveEnrollmentsByStudent(EnrollmentStatus.ENROLLED)) {
            map.put((Long) row[0], (Long) row[1]);
        }
        return map;
    }

    @Transactional(readOnly = true)
    public long getTotalActiveEnrollments() {
        return enrollmentRepository.countByStatus(EnrollmentStatus.ENROLLED);
    }

    @Transactional(readOnly = true)
    public long getTotalCancelledEnrollments() {
        return enrollmentRepository.countByStatus(EnrollmentStatus.CANCELLED);
    }
}
