package com.enrollment.system.repository;

import com.enrollment.system.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByStudentCode(String studentCode);

    @Query("""
            SELECT s FROM Student s
            WHERE (:keyword IS NULL OR :keyword = ''
                   OR LOWER(s.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(s.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(s.studentCode) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(s.department) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:department IS NULL OR :department = '' OR s.department = :department)
            ORDER BY s.createdAt DESC
            """)
    List<Student> searchStudents(@Param("keyword") String keyword, @Param("department") String department);

    @Query("SELECT DISTINCT s.department FROM Student s ORDER BY s.department")
    List<String> findAllDepartments();

    List<Student> findAllByOrderByCreatedAtDesc();
}
