package com.fittrack.repository;

import com.fittrack.entity.AttendanceAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AttendanceAuditLogRepository extends JpaRepository<AttendanceAuditLog, Long> {
    List<AttendanceAuditLog> findByAttendanceIdOrderByCorrectedAtDesc(Long attendanceId);
    List<AttendanceAuditLog> findAllByOrderByCorrectedAtDesc();
}
