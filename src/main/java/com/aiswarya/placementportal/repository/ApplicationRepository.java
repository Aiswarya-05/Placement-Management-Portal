package com.aiswarya.placementportal.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.aiswarya.placementportal.entity.Application;

@Repository
public interface ApplicationRepository
        extends JpaRepository<Application, Long> {

    List<Application> findByStudentId(Long studentId);

    List<Application> findByJobId(Long jobId);

    void deleteByStudentId(Long studentId);

    void deleteByJobId(Long jobId);

    boolean existsByStudentIdAndJobId(Long studentId, Long jobId);

    boolean existsByJobId(Long jobId);

    long countByStudentId(Long studentId);

    long countByStudentIdAndStatus(Long studentId, String status);

    long countByStatus(String status);
}