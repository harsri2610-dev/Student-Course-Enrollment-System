package com.enrollment.system.service;

import com.enrollment.system.dto.CourseForm;
import com.enrollment.system.entity.Course;
import com.enrollment.system.exception.BusinessValidationException;
import com.enrollment.system.exception.DuplicateResourceException;
import com.enrollment.system.exception.ResourceNotFoundException;
import com.enrollment.system.repository.CourseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CourseService {

    private final CourseRepository courseRepository;

    public CourseService(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    @Transactional(readOnly = true)
    public List<Course> getAllCourses() {
        return courseRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<Course> searchCourses(String keyword, String department, Integer credits, String availability) {
        String cleanKeyword = keyword == null ? "" : keyword.trim();
        String cleanDept = department == null ? "" : department.trim();

        List<Course> results = courseRepository.searchCourses(cleanKeyword, cleanDept, credits);

        if ("available".equalsIgnoreCase(availability)) {
            return results.stream().filter(c -> !c.isFull()).toList();
        }
        if ("full".equalsIgnoreCase(availability)) {
            return results.stream().filter(Course::isFull).toList();
        }
        return results;
    }

    @Transactional(readOnly = true)
    public List<Course> getRecentCourses() {
        return courseRepository.findTop6ByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<Course> getFeaturedCourses() {
        return courseRepository.findTop4ByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public Course getCourseById(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with ID: " + id));
    }

    @Transactional
    public Course createCourse(CourseForm form) {
        String code = normalizeCode(form.getCourseCode());

        if (courseRepository.existsByCourseCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("A course with code '" + code + "' already exists.");
        }

        Course course = new Course(
                code,
                form.getCourseName().trim(),
                form.getDescription().trim(),
                form.getInstructor().trim(),
                form.getDepartment().trim(),
                form.getCredits(),
                form.getCapacity(),
                trimOrNull(form.getSchedule()),
                trimOrNull(form.getSemester())
        );

        return courseRepository.save(course);
    }

    @Transactional
    public Course updateCourse(Long id, CourseForm form) {
        Course course = getCourseById(id);
        String code = normalizeCode(form.getCourseCode());

        if (courseRepository.existsByCourseCodeIgnoreCaseAndIdNot(code, id)) {
            throw new DuplicateResourceException("Another course already uses code '" + code + "'.");
        }

        int currentEnrolled = course.getEnrolledCount() != null ? course.getEnrolledCount() : 0;
        if (form.getCapacity() < currentEnrolled) {
            throw new BusinessValidationException(
                    "Seat capacity cannot be less than the current number of enrolled students (" + currentEnrolled + ").");
        }

        course.setCourseCode(code);
        course.setCourseName(form.getCourseName().trim());
        course.setDescription(form.getDescription().trim());
        course.setInstructor(form.getInstructor().trim());
        course.setDepartment(form.getDepartment().trim());
        course.setCredits(form.getCredits());
        course.setCapacity(form.getCapacity());
        course.setSchedule(trimOrNull(form.getSchedule()));
        course.setSemester(trimOrNull(form.getSemester()));

        return courseRepository.save(course);
    }

    @Transactional
    public void deleteCourse(Long id) {
        Course course = getCourseById(id);
        courseRepository.delete(course);
    }

    @Transactional(readOnly = true)
    public List<String> getAllDepartments() {
        return courseRepository.findAllDepartments();
    }

    @Transactional(readOnly = true)
    public long getTotalCourses() {
        return courseRepository.count();
    }

    @Transactional(readOnly = true)
    public long getTotalCapacity() {
        return courseRepository.sumTotalCapacity();
    }

    @Transactional(readOnly = true)
    public long getTotalAvailableSeats() {
        return Math.max(0, courseRepository.sumTotalCapacity() - courseRepository.sumTotalEnrolled());
    }

    private String normalizeCode(String code) {
        return code == null ? "" : code.trim().toUpperCase();
    }

    private String trimOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
