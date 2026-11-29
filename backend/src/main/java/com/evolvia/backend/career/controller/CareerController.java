package com.evolvia.backend.career.controller;

import com.evolvia.backend.career.dto.CareerRoleResponse;
import com.evolvia.backend.career.service.CareerCatalogueService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Exposes the curated career role catalogue for assessment selection.
 */
@RestController
@RequestMapping("/api/v1/careers")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class CareerController {

    private final CareerCatalogueService careerCatalogueService;

    @GetMapping
    public ResponseEntity<List<CareerRoleResponse>> listCareers() {
        return ResponseEntity.ok(careerCatalogueService.listCareerRoles());
    }
}

