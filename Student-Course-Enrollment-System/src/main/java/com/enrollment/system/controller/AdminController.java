package com.enrollment.system.controller;

import com.enrollment.system.dto.CourseForm;
import com.enrollment.system.dto.DepartmentList;
import com.enrollment.system.entity.Admin;
import com.enrollment.system.entity.Course;
import com.enrollment.system.entity.Enrollment;
import com.enrollment.system.entity.Student;
import com.enrollment.system.exception.BusinessValidationException;
import com.enrollment.system.exception.DuplicateResourceException;
import com.enrollment.system.exception.ResourceNotFoundException;
import com.enrollment.system.repository.AdminRepository;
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
@RequestMapping("/admin")
public class AdminController {

    private final AdminRepository adminRepository;
    private final StudentService studentService;
    private final CourseService courseService;
    private final EnrollmentService enrollmentService;

    public AdminController(AdminRepository adminRepository,
                           StudentService studentService,
                           CourseService courseService,
                           EnrollmentService enrollmentService) {
        this.adminRepository = adminRepository;
        this.studentService = studentService;
        this.courseService = courseService;
        this.enrollmentService = enrollmentService;
    }

    @GetMapping
    public String adminRoot() {
        return "redirect:/admin/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        Admin admin = getCurrentAdmin(authentication);
        long totalCourses = courseService.getTotalCourses();
        long totalStudents = studentService.getTotalStudents();
        long activeEnrollments = enrollmentService.getTotalActiveEnrollments();
        long totalCapacity = courseService.getTotalCapacity();
        long availableSeats = courseService.getTotalAvailableSeats();
        int occupancyRate = totalCapacity > 0
                ? (int) Math.min(100, Math.round(((totalCapacity - availableSeats) * 100.0) / totalCapacity))
                : 0;

        model.addAttribute("currentAdmin", admin);
        model.addAttribute("activePage", "dashboard");
        model.addAttribute("totalStudents", totalStudents);
        model.addAttribute("totalCourses", totalCourses);
        model.addAttribute("activeEnrollments", activeEnrollments);
        model.addAttribute("availableSeats", availableSeats);
        model.addAttribute("totalCapacity", totalCapacity);
        model.addAttribute("occupancyRate", occupancyRate);
        model.addAttribute("recentEnrollments", enrollmentService.getRecentEnrollments(6));
        model.addAttribute("courses", courseService.getRecentCourses());
        return "admin/dashboard";
    }

    @GetMapping("/courses")
    public String manageCourses(@RequestParam(required = false) String keyword,
                                @RequestParam(required = false) String department,
                                @RequestParam(required = false) String availability,
                                Authentication authentication,
                                Model model) {
        Admin admin = getCurrentAdmin(authentication);
        List<Course> courses = courseService.searchCourses(keyword, department, null, availability);

        model.addAttribute("currentAdmin", admin);
        model.addAttribute("activePage", "courses");
        model.addAttribute("courses", courses);
        model.addAttribute("departments", courseService.getAllDepartments());
        model.addAttribute("keyword", keyword != null ? keyword : "");
        model.addAttribute("selectedDepartment", department != null ? department : "");
        model.addAttribute("selectedAvailability", availability != null ? availability : "");
        return "admin/courses";
    }

    @GetMapping("/courses/new")
    public String newCourseForm(Authentication authentication, Model model) {
        Admin admin = getCurrentAdmin(authentication);
        model.addAttribute("currentAdmin", admin);
        model.addAttribute("activePage", "courses");
        model.addAttribute("courseForm", new CourseForm());
        model.addAttribute("departments", DepartmentList.ALL);
        model.addAttribute("isEdit", false);
        return "admin/course-form";
    }

    @PostMapping("/courses")
    public String createCourse(@Valid @ModelAttribute("courseForm") CourseForm form,
                               BindingResult bindingResult,
                               Authentication authentication,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("currentAdmin", getCurrentAdmin(authentication));
            model.addAttribute("activePage", "courses");
            model.addAttribute("departments", DepartmentList.ALL);
            model.addAttribute("isEdit", false);
            return "admin/course-form";
        }

        try {
            Course saved = courseService.createCourse(form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Course " + saved.getCourseCode() + " – " + saved.getCourseName() + " has been created.");
            return "redirect:/admin/courses";
        } catch (DuplicateResourceException ex) {
            bindingResult.rejectValue("courseCode", "courseCode.duplicate", ex.getMessage());
            model.addAttribute("currentAdmin", getCurrentAdmin(authentication));
            model.addAttribute("activePage", "courses");
            model.addAttribute("departments", DepartmentList.ALL);
            model.addAttribute("isEdit", false);
            return "admin/course-form";
        }
    }

    @GetMapping("/courses/{id}")
    public String viewCourse(@PathVariable Long id, Authentication authentication, Model model) {
        Admin admin = getCurrentAdmin(authentication);
        Course course = courseService.getCourseById(id);
        List<Enrollment> enrollments = enrollmentService.getEnrollmentsForCourse(id);

        model.addAttribute("currentAdmin", admin);
        model.addAttribute("activePage", "courses");
        model.addAttribute("course", course);
        model.addAttribute("enrollments", enrollments);
        return "admin/course-detail";
    }

    @GetMapping("/courses/{id}/edit")
    public String editCourseForm(@PathVariable Long id, Authentication authentication, Model model) {
        Admin admin = getCurrentAdmin(authentication);
        Course course = courseService.getCourseById(id);

        model.addAttribute("currentAdmin", admin);
        model.addAttribute("activePage", "courses");
        model.addAttribute("courseForm", CourseForm.fromEntity(course));
        model.addAttribute("currentEnrolledCount", course.getEnrolledCount());
        model.addAttribute("departments", DepartmentList.ALL);
        model.addAttribute("isEdit", true);
        return "admin/course-form";
    }

    @PostMapping("/courses/{id}")
    public String updateCourse(@PathVariable Long id,
                               @Valid @ModelAttribute("courseForm") CourseForm form,
                               BindingResult bindingResult,
                               Authentication authentication,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        Course existing = courseService.getCourseById(id);

        if (bindingResult.hasErrors()) {
            form.setId(id);
            model.addAttribute("currentAdmin", getCurrentAdmin(authentication));
            model.addAttribute("activePage", "courses");
            model.addAttribute("currentEnrolledCount", existing.getEnrolledCount());
            model.addAttribute("departments", DepartmentList.ALL);
            model.addAttribute("isEdit", true);
            return "admin/course-form";
        }

        try {
            Course updated = courseService.updateCourse(id, form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Course " + updated.getCourseCode() + " – " + updated.getCourseName() + " updated successfully.");
            return "redirect:/admin/courses";
        } catch (DuplicateResourceException ex) {
            form.setId(id);
            bindingResult.rejectValue("courseCode", "courseCode.duplicate", ex.getMessage());
            model.addAttribute("currentAdmin", getCurrentAdmin(authentication));
            model.addAttribute("activePage", "courses");
            model.addAttribute("currentEnrolledCount", existing.getEnrolledCount());
            model.addAttribute("departments", DepartmentList.ALL);
            model.addAttribute("isEdit", true);
            return "admin/course-form";
        } catch (BusinessValidationException ex) {
            form.setId(id);
            bindingResult.rejectValue("capacity", "capacity.invalid", ex.getMessage());
            model.addAttribute("currentAdmin", getCurrentAdmin(authentication));
            model.addAttribute("activePage", "courses");
            model.addAttribute("currentEnrolledCount", existing.getEnrolledCount());
            model.addAttribute("departments", DepartmentList.ALL);
            model.addAttribute("isEdit", true);
            return "admin/course-form";
        }
    }

    @PostMapping("/courses/{id}/delete")
    public String deleteCourse(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        Course course = courseService.getCourseById(id);
        courseService.deleteCourse(id);
        redirectAttributes.addFlashAttribute("successMessage",
                "Course " + course.getCourseCode() + " – " + course.getCourseName() + " has been deleted.");
        return "redirect:/admin/courses";
    }

    @GetMapping("/students")
    public String viewStudents(@RequestParam(required = false) String keyword,
                               @RequestParam(required = false) String department,
                               Authentication authentication,
                               Model model) {
        Admin admin = getCurrentAdmin(authentication);
        List<Student> students = studentService.searchStudents(keyword, department);
        Map<Long, Long> enrollmentCounts = enrollmentService.getActiveEnrollmentCountsByStudent();

        model.addAttribute("currentAdmin", admin);
        model.addAttribute("activePage", "students");
        model.addAttribute("students", students);
        model.addAttribute("enrollmentCounts", enrollmentCounts);
        model.addAttribute("departments", studentService.getAllDepartments());
        model.addAttribute("keyword", keyword != null ? keyword : "");
        model.addAttribute("selectedDepartment", department != null ? department : "");
        return "admin/students";
    }

    @GetMapping("/students/{id}")
    public String viewStudentDetail(@PathVariable Long id, Authentication authentication, Model model) {
        Admin admin = getCurrentAdmin(authentication);
        Student student = studentService.getStudentById(id);
        List<Enrollment> enrollments = enrollmentService.getAllEnrollmentsForStudent(id);

        model.addAttribute("currentAdmin", admin);
        model.addAttribute("activePage", "students");
        model.addAttribute("student", student);
        model.addAttribute("enrollments", enrollments);
        model.addAttribute("totalCredits", enrollmentService.getTotalEnrolledCreditsForStudent(id));
        model.addAttribute("activeCount", enrollmentService.getActiveEnrollmentCountForStudent(id));
        return "admin/student-detail";
    }

    @GetMapping("/enrollments")
    public String viewEnrollments(@RequestParam(required = false, defaultValue = "ALL") String status,
                                  @RequestParam(required = false) String keyword,
                                  Authentication authentication,
                                  Model model) {
        Admin admin = getCurrentAdmin(authentication);
        List<Enrollment> enrollments = enrollmentService.searchEnrollments(status, keyword);

        model.addAttribute("currentAdmin", admin);
        model.addAttribute("activePage", "enrollments");
        model.addAttribute("enrollments", enrollments);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("keyword", keyword != null ? keyword : "");
        model.addAttribute("activeTotal", enrollmentService.getTotalActiveEnrollments());
        model.addAttribute("cancelledTotal", enrollmentService.getTotalCancelledEnrollments());
        return "admin/enrollments";
    }

    @PostMapping("/enrollments/{id}/cancel")
    public String adminCancelEnrollment(@PathVariable Long id,
                                        @RequestParam(required = false, defaultValue = "enrollments") String source,
                                        @RequestParam(required = false) Long refId,
                                        RedirectAttributes redirectAttributes) {
        try {
            Enrollment cancelled = enrollmentService.cancelEnrollmentByAdmin(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Enrollment " + cancelled.getReferenceCode() + " for "
                            + cancelled.getStudent().getFullName() + " has been cancelled.");
        } catch (BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        if ("course".equals(source) && refId != null) {
            return "redirect:/admin/courses/" + refId;
        }
        if ("student".equals(source) && refId != null) {
            return "redirect:/admin/students/" + refId;
        }
        return "redirect:/admin/enrollments";
    }

    private Admin getCurrentAdmin(Authentication authentication) {
        return adminRepository.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Administrator account not found."));
    }
}
