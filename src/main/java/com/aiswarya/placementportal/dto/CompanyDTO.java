
package com.aiswarya.placementportal.dto;

public class CompanyDTO {

    private Long id;
    private String name;
    private String location;
    private String website;
    private String description;

    public CompanyDTO() {
    }

    public CompanyDTO(Long id, String name, String location,
            String website, String description) {
        this.id = id;
        this.name = name;
        this.location = location;
        this.website = website;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getLocation() {
        return location;
    }

    public String getWebsite() {
        return website;
    }

    public String getDescription() {
        return description;
    }
}
