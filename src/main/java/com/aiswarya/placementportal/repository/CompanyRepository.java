
package com.aiswarya.placementportal.repository;

import java.util.List;

import com.aiswarya.placementportal.entity.Company;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    @Query("""
            SELECT c FROM Company c
            WHERE (:keyword IS NULL OR :keyword = ''
                OR LOWER(COALESCE(c.name, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(COALESCE(c.description, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(COALESCE(c.website, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
            AND (:location IS NULL OR :location = ''
                OR LOWER(COALESCE(c.location, '')) LIKE LOWER(CONCAT('%', :location, '%')))
            ORDER BY c.id ASC
            """)
    List<Company> search(
            @Param("keyword") String keyword,
            @Param("location") String location);
}
