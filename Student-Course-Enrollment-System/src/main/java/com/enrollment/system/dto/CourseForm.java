package com.enrollment.system.dto;

import com.enrollment.system.entity.Course;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CourseForm {

    private Long id;

    @NotBlank(message = "Course code is required")
    @Size(min = 2, max = 20, message = "Course code must be between 2 and 20 characters")
    private String courseCode;

    @NotBlank(message = "Course name is required")
    @Size(min = 3, max = 150, message = "Course name must be between 3 and 150 characters")
    private String courseName;

    @NotBlank(message = "Description is required")
    @Size(min = 10, max = 1500, message = "Description must be between 10 and 1500 characters")
    private String description;

    @NotBlank(message = "Instructor name is required")
    @Size(max = 100, message = "Instructor name must not exceed 100 characters")
    private String instructor;

    @NotBlank(message = "Department is required")
    @Size(max = 100, message = "Department must not exceed 100 characters")
    private String department;

    @NotNull(message = "Credits are required")
    @Min(value = 1, message = "Credits must be at least 1")
    @Max(value = 12, message = "Credits must not exceed 12")
    private Integer credits = 3;

    @NotNull(message = "Seat capacity is required")
    @Min(value = 1, message = "Capacity must be at least 1")
    @Max(value = 500, message = "Capacity must not exceed 500")
    private Integer capacity = 30;

    @Size(max = 100, message = "Schedule must not exceed 100 characters")
    private String schedule;

    @Size(max = 50, message = "Semester must not exceed 50 characters")
    private String semester = "Spring 2027";

    public static CourseForm fromEntity(Course course) {
        CourseForm form = new CourseForm();
        form.setId(course.getId());
        form.setCourseCode(course.getCourseCode());
        form.setCourseName(course.getCourseName());
        form.setDescription(course.getDescription());
        form.setInstructor(course.getInstructor());
        form.setDepartment(course.getDepartment());
        form.setCredits(course.getCredits());
        form.setCapacity(course.getCapacity());
        form.setSchedule(course.getSchedule());
        form.setSemester(course.getSemester());
        return form;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public void setCourseCode(String courseCode) {
        this.courseCode = courseCode;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getInstructor() {
        return instructor;
    }

    public void setInstructor(String instructor) {
        this.instructor = instructor;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public Integer getCredits() {
        return credits;
    }

    public void setCredits(Integer credits) {
        this.credits = credits;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public String getSchedule() {
        return schedule;
    }

    public void setSchedule(String schedule) {
        this.schedule = schedule;
    }

    public String getSemester() {
        return semester;
    }

    public void setSemester(String semester) {
        this.semester = semester;
    }
}
