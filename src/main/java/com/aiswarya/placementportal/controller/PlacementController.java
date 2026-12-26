package com.aiswarya.placementportal.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.aiswarya.placementportal.dto.PlacementRequestDTO;
import com.aiswarya.placementportal.entity.Placement;
import com.aiswarya.placementportal.repository.PlacementRepository;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/placements")
public class PlacementController {

    private static final List<String> ALLOWED_STATUSES = List.of(
            "UPCOMING",
            "ONGOING",
            "COMPLETED",
            "CANCELLED");

    private final PlacementRepository placementRepository;

    public PlacementController(PlacementRepository placementRepository) {
        this.placementRepository = placementRepository;
    }

    @PostMapping
    public Placement addPlacement(@Valid @RequestBody PlacementRequestDTO request) {
        Placement placement = new Placement();
        apply(placement, request);
        return placementRepository.save(placement);
    }

    @GetMapping
    public List<Placement> getAllPlacements(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate driveDate,
            @RequestParam(required = false) Boolean active,
            Authentication authentication) {
        String normalizedStatus = normalizeFilterStatus(status);
        Boolean effectiveActive = isAdmin(authentication) ? active : Boolean.TRUE;
        return placementRepository.search(
                blankToNull(keyword),
                normalizedStatus,
                driveDate,
                effectiveActive);
    }

    @GetMapping("/{id}")
    public Placement getPlacementById(@PathVariable Long id, Authentication authentication) {
        Placement placement = find(id);
        if (!isAdmin(authentication) && Boolean.FALSE.equals(placement.getActive())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Placement not found");
        }
        return placement;
    }

    @PutMapping("/{id}")
    public Placement updatePlacement(
            @PathVariable Long id,
            @Valid @RequestBody PlacementRequestDTO request) {
        Placement placement = find(id);
        apply(placement, request);
        return placementRepository.save(placement);
    }

    @DeleteMapping("/{id}")
    public String deletePlacement(@PathVariable Long id) {
        if (!placementRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Placement not found");
        }
        placementRepository.deleteById(id);
        return "Placement deleted successfully";
    }

    private Placement find(Long id) {
        return placementRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Placement not found"));
    }

    private void apply(Placement placement, PlacementRequestDTO request) {
        if (request.getDriveDate() != null
                && request.getRegistrationDeadline() != null
                && request.getRegistrationDeadline().isAfter(request.getDriveDate())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Registration deadline cannot be after the drive date");
        }

        String status = normalizeWriteStatus(request.getStatus(), placement.getStatus());

        placement.setCompanyName(request.getCompanyName().trim());
        placement.setJobRole(request.getJobRole().trim());
        placement.setLocation(request.getLocation().trim());
        placement.setSalary(request.getSalary());
        placement.setEligibility(blankToNull(request.getEligibility()));
        placement.setRequiredSkills(blankToNull(request.getRequiredSkills()));
        placement.setDescription(blankToNull(request.getDescription()));
        placement.setDriveDate(request.getDriveDate());
        placement.setRegistrationDeadline(request.getRegistrationDeadline());
        placement.setStatus(status);

        if (request.getActive() != null) {
            placement.setActive(request.getActive());
        } else if (placement.getId() == null) {
            placement.setActive(Boolean.TRUE);
        }
    }

    private String normalizeWriteStatus(String rawStatus, String currentStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            return currentStatus == null || currentStatus.isBlank() ? "UPCOMING" : currentStatus;
        }
        String normalized = rawStatus.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_STATUSES.contains(normalized)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid placement status. Allowed: UPCOMING, ONGOING, COMPLETED, CANCELLED");
        }
        return normalized;
    }

    private String normalizeFilterStatus(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            return null;
        }
        String normalized = rawStatus.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_STATUSES.contains(normalized)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid placement status. Allowed: UPCOMING, ONGOING, COMPLETED, CANCELLED");
        }
        return normalized;
    }

    private boolean isAdmin(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
