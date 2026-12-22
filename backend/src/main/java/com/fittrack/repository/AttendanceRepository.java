package com.fittrack.repository;

import com.fittrack.entity.Attendance;
import com.fittrack.entity.AttendanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    List<Attendance> findByAttendanceDateOrderByCheckInTimeDesc(LocalDate date);
    List<Attendance> findByAttendanceDateBetweenOrderByAttendanceDateDescCheckInTimeDesc(LocalDate start, LocalDate end);
    List<Attendance> findByMemberIdOrderByAttendanceDateDescCheckInTimeDesc(Long memberId);
    List<Attendance> findByMemberIdAndAttendanceDateBetweenOrderByAttendanceDateDescCheckInTimeDesc(
            Long memberId, LocalDate start, LocalDate end);
    Optional<Attendance> findFirstByMemberIdAndAttendanceDateAndStatusOrderByIdDesc(
            Long memberId, LocalDate date, AttendanceStatus status);
    long countByAttendanceDate(LocalDate date);
    long countByMemberId(Long memberId);
}
