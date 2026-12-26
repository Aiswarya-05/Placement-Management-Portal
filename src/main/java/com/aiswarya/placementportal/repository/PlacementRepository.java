package com.aiswarya.placementportal.repository;

import java.time.LocalDate;
import java.util.List;

import com.aiswarya.placementportal.entity.Placement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PlacementRepository extends JpaRepository<Placement, Long> {

    @Query("""
            SELECT p FROM Placement p
            WHERE (:keyword IS NULL OR :keyword = ''
                OR LOWER(COALESCE(p.companyName, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(COALESCE(p.jobRole, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(COALESCE(p.location, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(COALESCE(p.requiredSkills, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(COALESCE(p.description, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
            AND (:status IS NULL OR :status = ''
                OR UPPER(COALESCE(p.status, 'UPCOMING')) = UPPER(:status))
            AND (:driveDate IS NULL OR p.driveDate = :driveDate)
            AND (:active IS NULL OR COALESCE(p.active, true) = :active)
            ORDER BY p.id ASC
            """)
    List<Placement> search(
            @Param("keyword") String keyword,
            @Param("status") String status,
            @Param("driveDate") LocalDate driveDate,
            @Param("active") Boolean active);
}