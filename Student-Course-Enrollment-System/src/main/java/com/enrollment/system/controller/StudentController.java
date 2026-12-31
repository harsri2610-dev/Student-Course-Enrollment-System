package com.enrollment.system.controller;

import com.enrollment.system.dto.DepartmentList;
import com.enrollment.system.dto.PasswordChangeForm;
import com.enrollment.system.dto.StudentProfileForm;
import com.enrollment.system.entity.Course;
import com.enrollment.system.entity.Enrollment;
import com.enrollment.system.entity.Student;
import com.enrollment.system.exception.BusinessValidationException;
import com.enrollment.system.exception.CourseFullException;
import com.enrollment.system.exception.DuplicateResourceException;
import com.enrollment.system.service.CourseService;
import com.enrollment.system.service.EnrollmentService;
import com.enrollment.system.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/student")
public class StudentController {

    private final StudentService studentService;
    private final CourseService courseService;
    private final EnrollmentService enrollmentService;

    public StudentController(StudentService studentService,
                             CourseService courseService,
                             EnrollmentService enrollmentService) {
        this.studentService = studentService;
        this.courseService = courseService;
        this.enrollmentService = enrollmentService;
    }

    @GetMapping
    public String studentRoot() {
        return "redirect:/student/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        Student student = getCurrentStudent(authentication);
        List<Enrollment> activeEnrollments = enrollmentService.getActiveEnrollmentsForStudent(student.getId());
        Map<Long, Long> enrolledMap = enrollmentService.getActiveEnrollmentIdByCourseForStudent(student.getId());

        model.addAttribute("currentStudent", student);
        model.addAttribute("activePage", "dashboard");
        model.addAttribute("totalAvailableCourses", courseService.getTotalCourses());
        model.addAttribute("enrolledCount", activeEnrollments.size());
        model.addAttribute("totalCredits", enrollmentService.getTotalEnrolledCreditsForStudent(student.getId()));
        model.addAttribute("openSeats", courseService.getTotalAvailableSeats());
        model.addAttribute("recentCourses", courseService.getRecentCourses());
        model.addAttribute("activeEnrollments", activeEnrollments);
        model.addAttribute("enrolledMap", enrolledMap);
        return "student/dashboard";
    }

    @GetMapping("/courses")
    public String browseCourses(@RequestParam(required = false) String keyword,
                                @RequestParam(required = false) String department,
                                @RequestParam(required = false) Integer credits,
                                @RequestParam(required = false) String availability,
                                Authentication authentication,
                                Model model) {
        Student student = getCurrentStudent(authentication);
        List<Course> courses = courseService.searchCourses(keyword, department, credits, availability);
        Map<Long, Long> enrolledMap = enrollmentService.getActiveEnrollmentIdByCourseForStudent(student.getId());

        model.addAttribute("currentStudent", student);
        model.addAttribute("activePage", "courses");
        model.addAttribute("courses", courses);
        model.addAttribute("departments", courseService.getAllDepartments());
        model.addAttribute("keyword", keyword != null ? keyword : "");
        model.addAttribute("selectedDepartment", department != null ? department : "");
        model.addAttribute("selectedCredits", credits);
        model.addAttribute("selectedAvailability", availability != null ? availability : "");
        model.addAttribute("enrolledMap", enrolledMap);
        return "student/courses";
    }

    @GetMapping("/courses/{id}")
    public String courseDetails(@PathVariable Long id, Authentication authentication, Model model) {
        Student student = getCurrentStudent(authentication);
        Course course = courseService.getCourseById(id);
        Map<Long, Long> enrolledMap = enrollmentService.getActiveEnrollmentIdByCourseForStudent(student.getId());

        model.addAttribute("currentStudent", student);
        model.addAttribute("activePage", "courses");
        model.addAttribute("course", course);
        model.addAttribute("isEnrolled", enrolledMap.containsKey(course.getId()));
        model.addAttribute("enrollmentId", enrolledMap.get(course.getId()));
        return "student/course-detail";
    }

    @PostMapping("/enroll/{courseId}")
    public String enroll(@PathVariable Long courseId,
                         @RequestParam(required = false, defaultValue = "courses") String source,
                         Authentication authentication,
                         RedirectAttributes redirectAttributes) {
        Student student = getCurrentStudent(authentication);

        try {
            Enrollment enrollment = enrollmentService.enrollStudent(student.getId(), courseId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Enrollment confirmed! You are now enrolled in " + enrollment.getCourse().getCourseCode()
                            + " – " + enrollment.getCourse().getCourseName() + ".");
            return "redirect:/student/enrollments/" + enrollment.getId() + "/confirmation";
        } catch (DuplicateResourceException | CourseFullException | BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return switch (source) {
                case "dashboard" -> "redirect:/student/dashboard";
                case "detail" -> "redirect:/student/courses/" + courseId;
                default -> "redirect:/student/courses";
            };
        }
    }

    @GetMapping("/enrollments/{id}/confirmation")
    public String enrollmentConfirmation(@PathVariable Long id,
                                         Authentication authentication,
                                         Model model) {
        Student student = getCurrentStudent(authentication);
        Enrollment enrollment = enrollmentService.getEnrollmentConfirmation(student.getId(), id);

        model.addAttribute("currentStudent", student);
        model.addAttribute("activePage", "enrollments");
        model.addAttribute("enrollment", enrollment);
        return "student/confirmation";
    }

    @GetMapping("/enrollments")
    public String myEnrollments(Authentication authentication, Model model) {
        Student student = getCurrentStudent(authentication);
        List<Enrollment> activeEnrollments = enrollmentService.getActiveEnrollmentsForStudent(student.getId());
        List<Enrollment> allEnrollments = enrollmentService.getAllEnrollmentsForStudent(student.getId());
        List<Enrollment> cancelledEnrollments = allEnrollments.stream()
                .filter(e -> !e.isActive())
                .toList();

        model.addAttribute("currentStudent", student);
        model.addAttribute("activePage", "enrollments");
        model.addAttribute("activeEnrollments", activeEnrollments);
        model.addAttribute("cancelledEnrollments", cancelledEnrollments);
        model.addAttribute("totalCredits", enrollmentService.getTotalEnrolledCreditsForStudent(student.getId()));
        return "student/enrollments";
    }

    @PostMapping("/enrollments/{id}/cancel")
    public String cancelEnrollment(@PathVariable Long id,
                                   @RequestParam(required = false, defaultValue = "enrollments") String source,
                                   @RequestParam(required = false) Long courseId,
                                   Authentication authentication,
                                   RedirectAttributes redirectAttributes) {
        Student student = getCurrentStudent(authentication);

        try {
            Enrollment cancelled = enrollmentService.cancelEnrollmentForStudent(student.getId(), id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Enrollment cancelled for " + cancelled.getCourse().getCourseCode()
                            + " – " + cancelled.getCourse().getCourseName() + ". Your seat has been released.");
        } catch (BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        if ("detail".equals(source) && courseId != null) {
            return "redirect:/student/courses/" + courseId;
        }
        return "redirect:/student/enrollments";
    }

    @GetMapping("/profile")
    public String profile(Authentication authentication, Model model) {
        Student student = getCurrentStudent(authentication);

        StudentProfileForm profileForm = new StudentProfileForm();
        profileForm.setFullName(student.getFullName());
        profileForm.setDepartment(student.getDepartment());
        profileForm.setPhone(student.getPhone());
        profileForm.setYearOfStudy(student.getYearOfStudy());

        model.addAttribute("currentStudent", student);
        model.addAttribute("activePage", "profile");
        model.addAttribute("profileForm", profileForm);
        model.addAttribute("passwordForm", new PasswordChangeForm());
        model.addAttribute("departments", DepartmentList.ALL);
        model.addAttribute("enrolledCount", enrollmentService.getActiveEnrollmentCountForStudent(student.getId()));
        model.addAttribute("totalCredits", enrollmentService.getTotalEnrolledCreditsForStudent(student.getId()));
        return "student/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@Valid @ModelAttribute("profileForm") StudentProfileForm form,
                                BindingResult bindingResult,
                                Authentication authentication,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        Student student = getCurrentStudent(authentication);

        if (bindingResult.hasErrors()) {
            model.addAttribute("currentStudent", student);
            model.addAttribute("activePage", "profile");
            model.addAttribute("passwordForm", new PasswordChangeForm());
            model.addAttribute("departments", DepartmentList.ALL);
            model.addAttribute("enrolledCount", enrollmentService.getActiveEnrollmentCountForStudent(student.getId()));
            model.addAttribute("totalCredits", enrollmentService.getTotalEnrolledCreditsForStudent(student.getId()));
            return "student/profile";
        }

        studentService.updateProfile(student.getId(), form);
        redirectAttributes.addFlashAttribute("successMessage", "Your profile details have been updated.");
        return "redirect:/student/profile";
    }

    @PostMapping("/profile/password")
    public String changePassword(@Valid @ModelAttribute("passwordForm") PasswordChangeForm form,
                                 BindingResult bindingResult,
                                 Authentication authentication,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        Student student = getCurrentStudent(authentication);

        if (form.getNewPassword() != null && form.getConfirmPassword() != null
                && !form.getNewPassword().equals(form.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Passwords do not match");
        }

        if (bindingResult.hasErrors()) {
            StudentProfileForm profileForm = new StudentProfileForm();
            profileForm.setFullName(student.getFullName());
            profileForm.setDepartment(student.getDepartment());
            profileForm.setPhone(student.getPhone());
            profileForm.setYearOfStudy(student.getYearOfStudy());

            model.addAttribute("currentStudent", student);
            model.addAttribute("activePage", "profile");
            model.addAttribute("profileForm", profileForm);
            model.addAttribute("departments", DepartmentList.ALL);
            model.addAttribute("enrolledCount", enrollmentService.getActiveEnrollmentCountForStudent(student.getId()));
            model.addAttribute("totalCredits", enrollmentService.getTotalEnrolledCreditsForStudent(student.getId()));
            return "student/profile";
        }

        try {
            studentService.changePassword(student.getId(), form);
            redirectAttributes.addFlashAttribute("successMessage", "Your password has been updated securely.");
        } catch (BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/student/profile";
    }

    private Student getCurrentStudent(Authentication authentication) {
        return studentService.getStudentByEmail(authentication.getName());
    }
}
