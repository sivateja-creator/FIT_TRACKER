package com.fittrack.controller;

import com.fittrack.dto.TrainerDtos.*;
import com.fittrack.entity.EntityStatus;
import com.fittrack.service.TrainerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/trainers")
public class TrainerController {

    private final TrainerService trainerService;

    public TrainerController(TrainerService trainerService) {
        this.trainerService = trainerService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TrainerResponse> addTrainer(@Valid @RequestBody TrainerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(trainerService.createTrainer(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','TRAINER','MEMBER')")
    public ResponseEntity<List<TrainerResponse>> getAllTrainers(
            @RequestParam(required = false) EntityStatus status) {
        return ResponseEntity.ok(trainerService.getAllTrainers(status));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','TRAINER','MEMBER')")
    public ResponseEntity<TrainerResponse> getTrainer(@PathVariable Long id) {
        return ResponseEntity.ok(trainerService.getTrainerById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TrainerResponse> updateTrainer(
            @PathVariable Long id,
            @Valid @RequestBody TrainerRequest request) {
        return ResponseEntity.ok(trainerService.updateTrainer(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> deactivateTrainer(@PathVariable Long id) {
        TrainerResponse res = trainerService.deactivateTrainer(id);
        return ResponseEntity.ok(Map.of(
                "message", "Trainer deactivated successfully",
                "trainer", res
        ));
    }

    @PostMapping("/assign")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<AssignmentResponse> assignTrainer(@Valid @RequestBody AssignmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(trainerService.assignTrainer(request));
    }

    @GetMapping("/assignments")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','TRAINER')")
    public ResponseEntity<List<AssignmentResponse>> getAllAssignments() {
        return ResponseEntity.ok(trainerService.getAllActiveAssignments());
    }

    @GetMapping("/{id}/members")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','TRAINER')")
    public ResponseEntity<List<AssignmentResponse>> getAssignedMembers(@PathVariable Long id) {
        return ResponseEntity.ok(trainerService.getTrainerAssignedMembers(id));
    }

    @PostMapping("/{id}/reassign-members")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> reassignMembers(
            @PathVariable Long id,
            @Valid @RequestBody ReassignRequest request) {
        List<AssignmentResponse> updated = trainerService.reassignAllMembers(id, request);
        return ResponseEntity.ok(Map.of(
                "reassignedCount", updated.size(),
                "assignments", updated
        ));
    }

    @GetMapping("/member/{memberId}/history")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','TRAINER','MEMBER')")
    public ResponseEntity<List<AssignmentResponse>> getMemberAssignmentHistory(@PathVariable Long memberId) {
        return ResponseEntity.ok(trainerService.getMemberAssignmentHistory(memberId));
    }
}
