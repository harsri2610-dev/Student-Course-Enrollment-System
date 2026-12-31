package com.enrollment.system.controller;

import com.enrollment.system.entity.Course;
import com.enrollment.system.entity.Student;
import com.enrollment.system.service.CourseService;
import com.enrollment.system.service.EnrollmentService;
import com.enrollment.system.service.StudentService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Controller
public class HomeController {

    private final CourseService courseService;
    private final StudentService studentService;
    private final EnrollmentService enrollmentService;

    public HomeController(CourseService courseService,
                          StudentService studentService,
                          EnrollmentService enrollmentService) {
        this.courseService = courseService;
        this.studentService = studentService;
        this.enrollmentService = enrollmentService;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("totalCourses", courseService.getTotalCourses());
        model.addAttribute("totalStudents", studentService.getTotalStudents());
        model.addAttribute("totalAvailableSeats", courseService.getTotalAvailableSeats());
        model.addAttribute("departmentCount", courseService.getAllDepartments().size());
        model.addAttribute("featuredCourses", courseService.getFeaturedCourses());
        return "index";
    }

    @GetMapping("/courses")
    public String publicCatalog(@RequestParam(required = false) String keyword,
                                @RequestParam(required = false) String department,
                                @RequestParam(required = false) Integer credits,
                                @RequestParam(required = false) String availability,
                                Authentication authentication,
                                Model model) {
        List<Course> courses = courseService.searchCourses(keyword, department, credits, availability);
        Map<Long, Long> enrolledMap = resolveStudentEnrollmentMap(authentication);

        model.addAttribute("courses", courses);
        model.addAttribute("departments", courseService.getAllDepartments());
        model.addAttribute("keyword", keyword != null ? keyword : "");
        model.addAttribute("selectedDepartment", department != null ? department : "");
        model.addAttribute("selectedCredits", credits);
        model.addAttribute("selectedAvailability", availability != null ? availability : "");
        model.addAttribute("enrolledMap", enrolledMap);
        model.addAttribute("isStudentAuthenticated", isStudent(authentication));
        return "courses";
    }

    @GetMapping("/courses/{id}")
    public String publicCourseDetail(@PathVariable Long id,
                                     Authentication authentication,
                                     Model model) {
        Course course = courseService.getCourseById(id);
        Map<Long, Long> enrolledMap = resolveStudentEnrollmentMap(authentication);

        model.addAttribute("course", course);
        model.addAttribute("isEnrolled", enrolledMap.containsKey(course.getId()));
        model.addAttribute("enrollmentId", enrolledMap.get(course.getId()));
        model.addAttribute("isStudentAuthenticated", isStudent(authentication));
        return "course-detail";
    }

    private boolean isStudent(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_STUDENT"));
    }

    private Map<Long, Long> resolveStudentEnrollmentMap(Authentication authentication) {
        if (!isStudent(authentication)) {
            return Collections.emptyMap();
        }
        Student student = studentService.getStudentByEmail(authentication.getName());
        return enrollmentService.getActiveEnrollmentIdByCourseForStudent(student.getId());
    }
}
