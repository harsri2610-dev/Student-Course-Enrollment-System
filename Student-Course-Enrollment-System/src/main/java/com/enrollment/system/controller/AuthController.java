package com.enrollment.system.controller;

import com.enrollment.system.dto.DepartmentList;
import com.enrollment.system.dto.StudentRegistrationForm;
import com.enrollment.system.exception.BusinessValidationException;
import com.enrollment.system.exception.DuplicateResourceException;
import com.enrollment.system.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final StudentService studentService;

    public AuthController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping("/login")
    public String studentLoginPage(Authentication authentication) {
        if (hasRole(authentication, "ROLE_STUDENT")) {
            return "redirect:/student/dashboard";
        }
        return "student/login";
    }

    @GetMapping("/register")
    public String registerPage(Authentication authentication, Model model) {
        if (hasRole(authentication, "ROLE_STUDENT")) {
            return "redirect:/student/dashboard";
        }
        if (!model.containsAttribute("registrationForm")) {
            model.addAttribute("registrationForm", new StudentRegistrationForm());
        }
        model.addAttribute("departments", DepartmentList.ALL);
        return "student/register";
    }

    @PostMapping("/register")
    public String registerStudent(@Valid @ModelAttribute("registrationForm") StudentRegistrationForm form,
                                  BindingResult bindingResult,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        if (form.getPassword() != null && form.getConfirmPassword() != null
                && !form.getPassword().equals(form.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Passwords do not match");
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("departments", DepartmentList.ALL);
            return "student/register";
        }

        try {
            studentService.registerStudent(form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Account created successfully! Please sign in with your email and password.");
            return "redirect:/login?registered=true";
        } catch (DuplicateResourceException ex) {
            bindingResult.rejectValue("email", "email.duplicate", ex.getMessage());
            model.addAttribute("departments", DepartmentList.ALL);
            return "student/register";
        } catch (BusinessValidationException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("departments", DepartmentList.ALL);
            return "student/register";
        }
    }

    @GetMapping("/admin/login")
    public String adminLoginPage(Authentication authentication) {
        if (hasRole(authentication, "ROLE_ADMIN")) {
            return "redirect:/admin/dashboard";
        }
        return "admin/login";
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication != null
                && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals(role));
    }
}
