
package com.aiswarya.placementportal.controller;

import com.aiswarya.placementportal.dto.CompanyDTO;
import com.aiswarya.placementportal.dto.CompanyRequestDTO;
import com.aiswarya.placementportal.entity.Company;
import com.aiswarya.placementportal.repository.CompanyRepository;
import com.aiswarya.placementportal.repository.JobRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/companies")
public class CompanyController {

    private final CompanyRepository companyRepository;
    private final JobRepository jobRepository;

    public CompanyController(CompanyRepository companyRepository, JobRepository jobRepository) {
        this.companyRepository = companyRepository;
        this.jobRepository = jobRepository;
    }

    private CompanyDTO convertToDTO(Company company) {
        return new CompanyDTO(
                company.getId(),
                company.getName(),
                company.getLocation(),
                company.getWebsite(),
                company.getDescription());
    }

    @PostMapping
    public CompanyDTO addCompany(
            @Valid @RequestBody CompanyRequestDTO request) {

        Company company = new Company();

        company.setName(request.getName().trim());
        company.setLocation(request.getLocation().trim());
        company.setWebsite(request.getWebsite().trim());
        company.setDescription(blankToNull(request.getDescription()));

        Company savedCompany = companyRepository.save(company);

        return convertToDTO(savedCompany);
    }

    @GetMapping
    public List<CompanyDTO> getAllCompanies(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String location) {
        return companyRepository.search(blankToNull(keyword), blankToNull(location))
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @GetMapping("/{id}")
    public CompanyDTO getCompanyById(@PathVariable Long id) {
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Company not found"));

        return convertToDTO(company);
    }

    @PutMapping("/{id}")
    public CompanyDTO updateCompany(
            @PathVariable Long id,
            @Valid @RequestBody CompanyRequestDTO request) {

        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Company not found"));

        company.setName(request.getName().trim());
        company.setLocation(request.getLocation().trim());
        company.setWebsite(request.getWebsite().trim());
        company.setDescription(blankToNull(request.getDescription()));

        Company savedCompany = companyRepository.save(company);

        return convertToDTO(savedCompany);
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    @DeleteMapping("/{id}")
    public String deleteCompany(@PathVariable Long id) {
        if (!companyRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found");
        }
        if (jobRepository.existsByCompany_Id(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Delete this company's jobs before deleting the company");
        }
        companyRepository.deleteById(id);
        return "Company deleted successfully";
    }
}
