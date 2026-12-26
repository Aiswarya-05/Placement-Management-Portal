package com.aiswarya.placementportal.dto;

import jakarta.validation.constraints.NotBlank;

public class ApplicationStatusUpdateDTO {

    @NotBlank(message = "Application status cannot be empty.")
    private String status;

    public ApplicationStatusUpdateDTO() {
    }

    public ApplicationStatusUpdateDTO(String status) {
        this.status = status;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
