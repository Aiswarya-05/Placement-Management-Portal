
package com.aiswarya.placementportal.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.aiswarya.placementportal.entity.Job;

public interface JobRepository extends JpaRepository<Job, Long> {

    boolean existsByCompany_Id(Long companyId);

    @Query("""
            SELECT DISTINCT j FROM Job j
            LEFT JOIN j.company c
            WHERE (:keyword IS NULL OR :keyword = ''
                OR LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(COALESCE(j.description, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(COALESCE(j.requiredSkills, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(COALESCE(c.name, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
            AND (:skill IS NULL OR :skill = ''
                OR LOWER(COALESCE(j.requiredSkills, '')) LIKE LOWER(CONCAT('%', :skill, '%')))
            AND (:eligibility IS NULL OR :eligibility = ''
                OR LOWER(COALESCE(j.eligibility, '')) LIKE LOWER(CONCAT('%', :eligibility, '%')))
            AND (:location IS NULL OR :location = ''
                OR LOWER(COALESCE(j.location, '')) LIKE LOWER(CONCAT('%', :location, '%')))
            AND (:jobType IS NULL OR :jobType = ''
                OR LOWER(j.jobType) = LOWER(:jobType))
            AND (:companyId IS NULL OR c.id = :companyId)
            AND (:minSalary IS NULL OR (j.salary IS NOT NULL AND j.salary >= :minSalary))
            AND (:maxSalary IS NULL OR (j.salary IS NOT NULL AND j.salary <= :maxSalary))
            AND (:deadlineBefore IS NULL OR (j.applicationDeadline IS NOT NULL AND j.applicationDeadline <= :deadlineBefore))
            AND (:active IS NULL OR COALESCE(j.active, true) = :active)
            """)
    List<Job> search(
            @Param("keyword") String keyword,
            @Param("skill") String skill,
            @Param("eligibility") String eligibility,
            @Param("location") String location,
            @Param("jobType") String jobType,
            @Param("companyId") Long companyId,
            @Param("minSalary") Double minSalary,
            @Param("maxSalary") Double maxSalary,
            @Param("deadlineBefore") LocalDate deadlineBefore,
            @Param("active") Boolean active,
            Sort sort);
}
