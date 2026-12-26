
package com.aiswarya.placementportal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CompanyRequestDTO {

    @NotBlank(message = "Company name cannot be empty")
    @Size(max = 150, message = "Company name cannot exceed 150 characters")
    private String name;

    @NotBlank(message = "Company location cannot be empty")
    @Size(max = 150, message = "Location cannot exceed 150 characters")
    private String location;

    @NotBlank(message = "Website cannot be empty")
    @Pattern(regexp = "^https?://.+", message = "Enter a valid website starting with http:// or https://")
    private String website;

    @Size(max = 1000, message = "Description cannot exceed 1000 characters")
    private String description;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getWebsite() {
        return website;
    }

    public void setWebsite(String website) {
        this.website = website;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
