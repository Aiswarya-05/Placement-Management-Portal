package com.aiswarya.placementportal.dto;

import java.time.LocalDateTime;

public class ApplicationStatusEventDTO {

    private String status;
    private LocalDateTime changedAt;

    public ApplicationStatusEventDTO(String status, LocalDateTime changedAt) {
        this.status = status;
        this.changedAt = changedAt;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }
}
