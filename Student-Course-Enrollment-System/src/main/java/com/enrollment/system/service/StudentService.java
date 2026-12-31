package com.enrollment.system.service;

import com.enrollment.system.dto.PasswordChangeForm;
import com.enrollment.system.dto.StudentProfileForm;
import com.enrollment.system.dto.StudentRegistrationForm;
import com.enrollment.system.entity.Student;
import com.enrollment.system.exception.BusinessValidationException;
import com.enrollment.system.exception.DuplicateResourceException;
import com.enrollment.system.exception.ResourceNotFoundException;
import com.enrollment.system.repository.StudentRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.List;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;

    public StudentService(StudentRepository studentRepository, PasswordEncoder passwordEncoder) {
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Student registerStudent(StudentRegistrationForm form) {
        String email = normalizeEmail(form.getEmail());

        if (studentRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("An account with email '" + email + "' already exists.");
        }

        if (!form.getPassword().equals(form.getConfirmPassword())) {
            throw new BusinessValidationException("Passwords do not match.");
        }

        String studentCode = generateUniqueStudentCode();

        Student student = new Student(
                studentCode,
                form.getFullName().trim(),
                email,
                passwordEncoder.encode(form.getPassword()),
                form.getDepartment().trim(),
                trimOrNull(form.getPhone()),
                form.getYearOfStudy() != null ? form.getYearOfStudy() : 1
        );

        return studentRepository.save(student);
    }

    @Transactional(readOnly = true)
    public Student getStudentByEmail(String email) {
        String normalized = normalizeEmail(email);
        return studentRepository.findByEmailIgnoreCase(normalized)
                .orElseThrow(() -> new ResourceNotFoundException("Student account not found."));
    }

    @Transactional(readOnly = true)
    public Student getStudentById(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with ID: " + id));
    }

    @Transactional
    public Student updateProfile(Long studentId, StudentProfileForm form) {
        Student student = getStudentById(studentId);
        student.setFullName(form.getFullName().trim());
        student.setDepartment(form.getDepartment().trim());
        student.setPhone(trimOrNull(form.getPhone()));
        student.setYearOfStudy(form.getYearOfStudy());
        return studentRepository.save(student);
    }

    @Transactional
    public void changePassword(Long studentId, PasswordChangeForm form) {
        Student student = getStudentById(studentId);

        if (!passwordEncoder.matches(form.getCurrentPassword(), student.getPassword())) {
            throw new BusinessValidationException("Your current password is incorrect.");
        }

        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            throw new BusinessValidationException("New password and confirmation do not match.");
        }

        if (passwordEncoder.matches(form.getNewPassword(), student.getPassword())) {
            throw new BusinessValidationException("New password must be different from your current password.");
        }

        student.setPassword(passwordEncoder.encode(form.getNewPassword()));
        studentRepository.save(student);
    }

    @Transactional(readOnly = true)
    public List<Student> searchStudents(String keyword, String department) {
        String cleanKeyword = keyword == null ? "" : keyword.trim();
        String cleanDept = department == null ? "" : department.trim();
        return studentRepository.searchStudents(cleanKeyword, cleanDept);
    }

    @Transactional(readOnly = true)
    public List<Student> getAllStudents() {
        return studentRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<String> getAllDepartments() {
        return studentRepository.findAllDepartments();
    }

    @Transactional(readOnly = true)
    public long getTotalStudents() {
        return studentRepository.count();
    }

    private String generateUniqueStudentCode() {
        int year = Year.now().getValue();
        long sequence = studentRepository.count() + 1;
        String candidate;
        do {
            candidate = String.format("STU-%d-%04d", year, sequence++);
        } while (studentRepository.existsByStudentCode(candidate));
        return candidate;
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private String trimOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
