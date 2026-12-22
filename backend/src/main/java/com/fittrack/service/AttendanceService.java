package com.fittrack.service;

import com.fittrack.dto.AttendanceDtos.*;
import com.fittrack.entity.*;
import com.fittrack.exception.BusinessException;
import com.fittrack.exception.ConflictException;
import com.fittrack.exception.ResourceNotFoundException;
import com.fittrack.repository.AttendanceAuditLogRepository;
import com.fittrack.repository.AttendanceRepository;
import com.fittrack.repository.MemberRepository;
import com.fittrack.repository.MembershipRepository;
import com.fittrack.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepo;
    private final AttendanceAuditLogRepository auditRepo;
    private final MemberRepository memberRepo;
    private final MembershipRepository membershipRepo;
    private final MembershipService membershipService;
    private final CurrentUser currentUser;

    public AttendanceService(
            AttendanceRepository attendanceRepo,
            AttendanceAuditLogRepository auditRepo,
            MemberRepository memberRepo,
            MembershipRepository membershipRepo,
            MembershipService membershipService,
            CurrentUser currentUser) {
        this.attendanceRepo = attendanceRepo;
        this.auditRepo = auditRepo;
        this.memberRepo = memberRepo;
        this.membershipRepo = membershipRepo;
        this.membershipService = membershipService;
        this.currentUser = currentUser;
    }

    /**
     * Real-world scenario #2 & business rules:
     * - Member must be ACTIVE
     * - Member must have a valid ACTIVE membership covering the date
     * - Member cannot check in twice without checking out first
     */
    @Transactional
    public AttendanceResponse checkIn(CheckInRequest req) {
        membershipService.syncExpiredMemberships();
        Member member = memberRepo.findById(req.memberId())
                .orElseThrow(() -> new ResourceNotFoundException("Member not found with ID: " + req.memberId()));

        if (member.getStatus() != EntityStatus.ACTIVE) {
            throw new BusinessException("Cannot check in: Member " + member.getFullName() + " is INACTIVE");
        }

        LocalDate date = req.date() != null ? req.date() : LocalDate.now();
        List<Membership> activeMemberships = membershipRepo.findActiveByMemberOnDate(member.getId(), date);
        if (activeMemberships.isEmpty()) {
            throw new BusinessException("Check-in rejected: Member " + member.getFullName()
                    + " does not have an active valid membership on " + date);
        }

        if (attendanceRepo.findFirstByMemberIdAndAttendanceDateAndStatusOrderByIdDesc(
                member.getId(), date, AttendanceStatus.CHECKED_IN).isPresent()) {
            throw new ConflictException("Member " + member.getFullName()
                    + " is already checked in on " + date + " without checking out");
        }

        Attendance att = new Attendance();
        att.setMember(member);
        att.setAttendanceDate(date);
        att.setCheckInTime(req.checkInTime() != null ? req.checkInTime() : LocalTime.now().withSecond(0).withNano(0));
        att.setStatus(AttendanceStatus.CHECKED_IN);
        return toResponse(attendanceRepo.save(att));
    }

    @Transactional
    public AttendanceResponse checkOut(Long attendanceId, CheckOutRequest req) {
        Attendance att = attendanceRepo.findById(attendanceId)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance record not found with ID: " + attendanceId));

        if (att.getCheckOutTime() != null) {
            throw new ConflictException("Attendance record is already checked out");
        }

        LocalTime outTime = (req != null && req.checkOutTime() != null)
                ? req.checkOutTime()
                : LocalTime.now().withSecond(0).withNano(0);

        if (outTime.isBefore(att.getCheckInTime())) {
            throw new BusinessException("Check-out time (" + outTime + ") cannot be earlier than check-in time ("
                    + att.getCheckInTime() + ")");
        }

        att.setCheckOutTime(outTime);
        att.setStatus(AttendanceStatus.CHECKED_OUT);
        return toResponse(attendanceRepo.save(att));
    }

    /**
     * Real-world scenario #6: Receptionist/Admin corrects a forgotten check-out
     * with a mandatory reason and immutable audit trail log.
     */
    @Transactional
    public AttendanceResponse correctAttendance(Long attendanceId, CorrectionRequest req) {
        Attendance att = attendanceRepo.findById(attendanceId)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance record not found with ID: " + attendanceId));

        if (req.checkOutTime().isBefore(att.getCheckInTime())) {
            throw new BusinessException("Corrected check-out time cannot be earlier than check-in time ("
                    + att.getCheckInTime() + ")");
        }

        String actor = currentUser.email();
        LocalTime previous = att.getCheckOutTime();

        att.setCheckOutTime(req.checkOutTime());
        att.setStatus(AttendanceStatus.CORRECTED);
        att.setCorrectedBy(actor);
        att.setCorrectionReason(req.reason().trim());
        att.setCorrectedAt(LocalDateTime.now());
        att = attendanceRepo.save(att);

        AttendanceAuditLog log = new AttendanceAuditLog();
        log.setAttendance(att);
        log.setPreviousCheckOut(previous);
        log.setNewCheckOut(req.checkOutTime());
        log.setCorrectedBy(actor);
        log.setReason(req.reason().trim());
        auditRepo.save(log);

        return toResponse(att);
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> getDailyAttendance(LocalDate date) {
        LocalDate target = date != null ? date : LocalDate.now();
        return attendanceRepo.findByAttendanceDateOrderByCheckInTimeDesc(target)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> getMonthlyAttendance(int year, int month) {
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
        return attendanceRepo.findByAttendanceDateBetweenOrderByAttendanceDateDescCheckInTimeDesc(start, end)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> getMemberAttendance(Long memberId) {
        return attendanceRepo.findByMemberIdOrderByAttendanceDateDescCheckInTimeDesc(memberId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getAuditLogs(Long attendanceId) {
        List<AttendanceAuditLog> logs = attendanceId != null
                ? auditRepo.findByAttendanceIdOrderByCorrectedAtDesc(attendanceId)
                : auditRepo.findAllByOrderByCorrectedAtDesc();
        return logs.stream().map(l -> new AuditLogResponse(
                l.getId(),
                l.getAttendance().getId(),
                l.getAttendance().getMember().getFullName(),
                l.getAttendance().getAttendanceDate(),
                l.getPreviousCheckOut(),
                l.getNewCheckOut(),
                l.getCorrectedBy(),
                l.getReason(),
                l.getCorrectedAt()
        )).toList();
    }

    public AttendanceResponse toResponse(Attendance a) {
        Long minutes = null;
        if (a.getCheckInTime() != null && a.getCheckOutTime() != null) {
            minutes = Duration.between(a.getCheckInTime(), a.getCheckOutTime()).toMinutes();
        }
        return new AttendanceResponse(
                a.getId(),
                a.getMember().getId(),
                a.getMember().getFullName(),
                a.getAttendanceDate(),
                a.getCheckInTime(),
                a.getCheckOutTime(),
                minutes,
                a.getStatus(),
                a.getCorrectedBy(),
                a.getCorrectionReason(),
                a.getCorrectedAt()
        );
    }
}
