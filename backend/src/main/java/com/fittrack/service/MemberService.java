package com.fittrack.service;

import com.fittrack.dto.MemberDtos.*;
import com.fittrack.entity.EntityStatus;
import com.fittrack.entity.Member;
import com.fittrack.entity.Membership;
import com.fittrack.entity.TrainerAssignment;
import com.fittrack.exception.ConflictException;
import com.fittrack.exception.ResourceNotFoundException;
import com.fittrack.repository.MemberRepository;
import com.fittrack.repository.MembershipRepository;
import com.fittrack.repository.TrainerAssignmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class MemberService {

    private final MemberRepository memberRepo;
    private final MembershipRepository membershipRepo;
    private final TrainerAssignmentRepository assignmentRepo;

    public MemberService(
            MemberRepository memberRepo,
            MembershipRepository membershipRepo,
            TrainerAssignmentRepository assignmentRepo) {
        this.memberRepo = memberRepo;
        this.membershipRepo = membershipRepo;
        this.assignmentRepo = assignmentRepo;
    }

    @Transactional
    public MemberResponse createMember(MemberRequest req) {
        String email = req.email().trim().toLowerCase();
        if (memberRepo.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Member with email '" + email + "' already exists");
        }
        Member m = new Member();
        applyFields(m, req, email);
        m = memberRepo.save(m);
        return toResponse(m);
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> getAllMembers(String search, EntityStatus status) {
        List<Member> members;
        if (search != null && !search.isBlank()) {
            String q = search.trim();
            members = memberRepo.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrPhoneContaining(q, q, q);
            if (status != null) {
                members = members.stream().filter(m -> m.getStatus() == status).toList();
            }
        } else if (status != null) {
            members = memberRepo.findByStatus(status);
        } else {
            members = memberRepo.findAll();
        }
        return members.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public MemberResponse getMemberById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public MemberResponse updateMember(Long id, MemberRequest req) {
        Member existing = findEntity(id);
        String email = req.email().trim().toLowerCase();
        if (memberRepo.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ConflictException("Another member already uses email '" + email + "'");
        }
        applyFields(existing, req, email);
        existing = memberRepo.save(existing);
        return toResponse(existing);
    }

    /**
     * Soft deletion: marks the member INACTIVE to preserve historical payment,
     * attendance, and subscription records.
     */
    @Transactional
    public MemberResponse deactivateMember(Long id) {
        Member existing = findEntity(id);
        existing.setStatus(EntityStatus.INACTIVE);
        existing = memberRepo.save(existing);
        return toResponse(existing);
    }

    @Transactional
    public MemberResponse reactivateMember(Long id) {
        Member existing = findEntity(id);
        existing.setStatus(EntityStatus.ACTIVE);
        existing = memberRepo.save(existing);
        return toResponse(existing);
    }

    public Member findEntity(Long id) {
        return memberRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found with ID: " + id));
    }

    private void applyFields(Member m, MemberRequest req, String normalizedEmail) {
        m.setFullName(req.fullName().trim());
        m.setEmail(normalizedEmail);
        m.setPhone(req.phone().trim());
        m.setGender(req.gender());
        m.setDateOfBirth(req.dateOfBirth());
        m.setAddress(req.address());
        m.setJoiningDate(req.joiningDate() != null ? req.joiningDate() : (m.getJoiningDate() != null ? m.getJoiningDate() : LocalDate.now()));
        m.setHeight(req.height());
        m.setWeight(req.weight());
        m.setEmergencyContact(req.emergencyContact());
        if (req.status() != null) {
            m.setStatus(req.status());
        } else if (m.getStatus() == null) {
            m.setStatus(EntityStatus.ACTIVE);
        }
    }

    public MemberResponse toResponse(Member m) {
        Double bmi = null;
        if (m.getHeight() != null && m.getHeight() > 0 && m.getWeight() != null && m.getWeight() > 0) {
            double meters = m.getHeight() > 3.0 ? m.getHeight() / 100.0 : m.getHeight();
            bmi = Math.round((m.getWeight() / (meters * meters)) * 10.0) / 10.0;
        }

        Optional<Membership> latestMembership = membershipRepo.findTopByMemberIdOrderByEndDateDescIdDesc(m.getId());
        String planName = null;
        LocalDate expiry = null;
        String membershipStatus = "NONE";
        if (latestMembership.isPresent()) {
            Membership ms = latestMembership.get();
            planName = ms.getPlan().getName();
            expiry = ms.getEndDate();
            if (ms.getStatus().name().equals("ACTIVE") && ms.getEndDate().isBefore(LocalDate.now())) {
                membershipStatus = "EXPIRED";
            } else {
                membershipStatus = ms.getStatus().name();
            }
        }

        Optional<TrainerAssignment> ta = assignmentRepo.findFirstByMemberIdAndStatusOrderByStartDateDesc(m.getId(), "ACTIVE");
        String trainerName = ta.map(a -> a.getTrainer().getName()).orElse(null);
        Long trainerId = ta.map(a -> a.getTrainer().getId()).orElse(null);

        return new MemberResponse(
                m.getId(),
                m.getFullName(),
                m.getEmail(),
                m.getPhone(),
                m.getGender(),
                m.getDateOfBirth(),
                m.getAddress(),
                m.getJoiningDate(),
                m.getHeight(),
                m.getWeight(),
                bmi,
                m.getEmergencyContact(),
                m.getStatus(),
                planName,
                expiry,
                membershipStatus,
                trainerName,
                trainerId
        );
    }
}
