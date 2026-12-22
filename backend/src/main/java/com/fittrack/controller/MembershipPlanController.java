package com.fittrack.controller;

import com.fittrack.dto.MembershipDtos.*;
import com.fittrack.service.MembershipService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/membership-plans")
public class MembershipPlanController {

    private final MembershipService membershipService;

    public MembershipPlanController(MembershipService membershipService) {
        this.membershipService = membershipService;
    }

    @GetMapping
    public ResponseEntity<List<PlanResponse>> getAllPlans(
            @RequestParam(defaultValue = "false") boolean activeOnly) {
        return ResponseEntity.ok(membershipService.getAllPlans(activeOnly));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PlanResponse> createPlan(@Valid @RequestBody PlanRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(membershipService.createPlan(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PlanResponse> updatePlan(
            @PathVariable Long id,
            @Valid @RequestBody PlanRequest request) {
        return ResponseEntity.ok(membershipService.updatePlan(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> deactivatePlan(@PathVariable Long id) {
        membershipService.deactivatePlan(id);
        return ResponseEntity.ok(Map.of("message", "Membership plan deactivated"));
    }
}
