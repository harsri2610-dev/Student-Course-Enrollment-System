package com.enrollment.system.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleNotFound(ResourceNotFoundException ex, HttpServletRequest request, Model model) {
        populateError(model, 404, "Not Found", ex.getMessage(), request);
        return "error";
    }

    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleMissingStaticResource(NoResourceFoundException ex, HttpServletRequest request, Model model) {
        populateError(model, 404, "Page Not Found", "The page or resource you requested could not be found.", request);
        return "error";
    }

    @ExceptionHandler({DuplicateResourceException.class, CourseFullException.class, BusinessValidationException.class})
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleBusinessConflict(RuntimeException ex, HttpServletRequest request, Model model) {
        populateError(model, 409, "Action Could Not Be Completed", ex.getMessage(), request);
        return "error";
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleGenericError(Exception ex, HttpServletRequest request, Model model) {
        log.error("Unhandled error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        populateError(model, 500, "Something Went Wrong",
                "An unexpected error occurred while processing your request. Please try again.", request);
        return "error";
    }

    private void populateError(Model model, int status, String title, String message, HttpServletRequest request) {
        String uri = request.getRequestURI() != null ? request.getRequestURI() : "/";
        boolean isAdminRoute = uri.startsWith("/admin");
        model.addAttribute("statusCode", status);
        model.addAttribute("errorTitle", title);
        model.addAttribute("errorMessage", message);
        model.addAttribute("backUrl", isAdminRoute ? "/admin/dashboard" : "/");
        model.addAttribute("backLabel", isAdminRoute ? "Return to Admin Dashboard" : "Return to Home");
    }
}
