package com.enrollment.system.repository;

import com.enrollment.system.entity.Enrollment;
import com.enrollment.system.entity.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    Optional<Enrollment> findByStudentIdAndCourseId(Long studentId, Long courseId);

    @Query("""
            SELECT e FROM Enrollment e
            JOIN FETCH e.student s
            JOIN FETCH e.course c
            WHERE e.id = :enrollmentId AND s.id = :studentId
            """)
    Optional<Enrollment> findByIdAndStudentIdWithDetails(@Param("enrollmentId") Long enrollmentId,
                                                         @Param("studentId") Long studentId);

    @Query("""
            SELECT e FROM Enrollment e
            JOIN FETCH e.student s
            JOIN FETCH e.course c
            WHERE e.id = :enrollmentId
            """)
    Optional<Enrollment> findByIdWithDetails(@Param("enrollmentId") Long enrollmentId);

    @Query("""
            SELECT e FROM Enrollment e
            JOIN FETCH e.course c
            WHERE e.student.id = :studentId AND e.status = :status
            ORDER BY e.enrolledAt DESC
            """)
    List<Enrollment> findByStudentIdAndStatusWithCourse(@Param("studentId") Long studentId,
                                                        @Param("status") EnrollmentStatus status);

    @Query("""
            SELECT e FROM Enrollment e
            JOIN FETCH e.course c
            WHERE e.student.id = :studentId
            ORDER BY e.enrolledAt DESC
            """)
    List<Enrollment> findByStudentIdWithCourse(@Param("studentId") Long studentId);

    @Query("""
            SELECT e FROM Enrollment e
            JOIN FETCH e.student s
            JOIN FETCH e.course c
            WHERE c.id = :courseId
            ORDER BY e.status ASC, e.enrolledAt DESC
            """)
    List<Enrollment> findByCourseIdWithStudent(@Param("courseId") Long courseId);

    @Query("""
            SELECT e FROM Enrollment e
            JOIN FETCH e.student s
            JOIN FETCH e.course c
            WHERE (:status IS NULL OR e.status = :status)
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(s.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(s.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(s.studentCode) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(c.courseCode) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(c.courseName) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY e.enrolledAt DESC
            """)
    List<Enrollment> searchEnrollments(@Param("status") EnrollmentStatus status,
                                       @Param("keyword") String keyword);

    @Query("""
            SELECT e FROM Enrollment e
            JOIN FETCH e.student s
            JOIN FETCH e.course c
            ORDER BY e.enrolledAt DESC
            """)
    List<Enrollment> findAllWithDetails();

    @Query("""
            SELECT e.student.id, COUNT(e)
            FROM Enrollment e
            WHERE e.status = :status
            GROUP BY e.student.id
            """)
    List<Object[]> countActiveEnrollmentsByStudent(@Param("status") EnrollmentStatus status);

    long countByStudentIdAndStatus(Long studentId, EnrollmentStatus status);

    long countByCourseIdAndStatus(Long courseId, EnrollmentStatus status);

    long countByStatus(EnrollmentStatus status);

    @Query("""
            SELECT COALESCE(SUM(c.credits), 0)
            FROM Enrollment e
            JOIN e.course c
            WHERE e.student.id = :studentId AND e.status = :status
            """)
    long sumCreditsByStudentIdAndStatus(@Param("studentId") Long studentId,
                                        @Param("status") EnrollmentStatus status);
}
