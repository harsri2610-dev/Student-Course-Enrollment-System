package com.enrollment.system.repository;

import com.enrollment.system.entity.Course;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {

    Optional<Course> findByCourseCodeIgnoreCase(String courseCode);

    boolean existsByCourseCodeIgnoreCase(String courseCode);

    boolean existsByCourseCodeIgnoreCaseAndIdNot(String courseCode, Long id);

    List<Course> findAllByOrderByCreatedAtDesc();

    List<Course> findTop4ByOrderByCreatedAtDesc();

    List<Course> findTop6ByOrderByCreatedAtDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Course c WHERE c.id = :id")
    Optional<Course> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            SELECT c FROM Course c
            WHERE (:keyword IS NULL OR :keyword = ''
                   OR LOWER(c.courseName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(c.courseCode) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(c.instructor) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(c.description) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:department IS NULL OR :department = '' OR c.department = :department)
              AND (:credits IS NULL OR c.credits = :credits)
            ORDER BY c.createdAt DESC, c.courseCode ASC
            """)
    List<Course> searchCourses(@Param("keyword") String keyword,
                               @Param("department") String department,
                               @Param("credits") Integer credits);

    @Query("SELECT DISTINCT c.department FROM Course c ORDER BY c.department")
    List<String> findAllDepartments();

    @Query("SELECT COALESCE(SUM(c.capacity), 0) FROM Course c")
    long sumTotalCapacity();

    @Query("SELECT COALESCE(SUM(c.enrolledCount), 0) FROM Course c")
    long sumTotalEnrolled();
}
