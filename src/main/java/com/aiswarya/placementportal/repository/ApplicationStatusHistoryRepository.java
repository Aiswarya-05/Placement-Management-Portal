package com.aiswarya.placementportal.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aiswarya.placementportal.entity.ApplicationStatusHistory;

public interface ApplicationStatusHistoryRepository extends JpaRepository<ApplicationStatusHistory, Long> {

    List<ApplicationStatusHistory> findByApplicationIdOrderByChangedAtAscIdAsc(Long applicationId);

    void deleteByApplicationId(Long applicationId);
}
