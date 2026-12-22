package com.fittrack.controller;

import com.fittrack.dto.MembershipDtos.*;
import com.fittrack.entity.MembershipStatus;
import com.fittrack.service.MembershipService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/memberships")
public class MembershipController {

    private final MembershipService membershipService;

    public MembershipController(MembershipService membershipService) {
        this.membershipService = membershipService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<MembershipResponse> createMembership(@Valid @RequestBody CreateMembershipRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(membershipService.createMembership(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','TRAINER')")
    public ResponseEntity<List<MembershipResponse>> getAllMemberships(
            @RequestParam(required = false) MembershipStatus status) {
        return ResponseEntity.ok(membershipService.getAllMemberships(status));
    }

    @GetMapping("/member/{memberId}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','TRAINER','MEMBER')")
    public ResponseEntity<List<MembershipResponse>> getMemberMemberships(@PathVariable Long memberId) {
        return ResponseEntity.ok(membershipService.getMemberMemberships(memberId));
    }

    @PostMapping("/member/{memberId}/renew")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<MembershipResponse> renewMembership(
            @PathVariable Long memberId,
            @Valid @RequestBody RenewMembershipRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(membershipService.renewMembership(memberId, request));
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MembershipResponse> cancelMembership(@PathVariable Long id) {
        return ResponseEntity.ok(membershipService.cancelMembership(id));
    }

    @PostMapping("/sync-expiry")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<Map<String, Object>> syncExpiry(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOfDate,
            @RequestParam(defaultValue = "false") boolean includeToday) {
        int expiredCount = membershipService.expireDueMemberships(asOfDate, includeToday);
        return ResponseEntity.ok(Map.of(
                "expiredMarked", expiredCount,
                "asOfDate", asOfDate != null ? asOfDate : LocalDate.now()
        ));
    }
}
