
package com.aiswarya.placementportal.repository;

import com.aiswarya.placementportal.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByEmail(String email);

    Optional<Student> findByEmailIgnoreCase(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailIgnoreCase(String email);

    @Query("""
            SELECT s FROM Student s
            WHERE (:keyword IS NULL OR :keyword = ''
                OR LOWER(COALESCE(s.name, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(COALESCE(s.email, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
            AND (:department IS NULL OR :department = ''
                OR LOWER(COALESCE(s.department, '')) LIKE LOWER(CONCAT('%', :department, '%')))
            AND (:minCgpa IS NULL OR s.cgpa >= :minCgpa)
            ORDER BY s.id ASC
            """)
    List<Student> search(
            @Param("keyword") String keyword,
            @Param("department") String department,
            @Param("minCgpa") Double minCgpa);

}
