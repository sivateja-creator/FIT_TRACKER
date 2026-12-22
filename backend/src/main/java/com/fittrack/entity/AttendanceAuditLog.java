package com.fittrack.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "attendance_audit_logs")
public class AttendanceAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attendance_id", nullable = false)
    private Attendance attendance;

    @Column(name = "previous_check_out")
    private LocalTime previousCheckOut;

    @Column(name = "new_check_out", nullable = false)
    private LocalTime newCheckOut;

    @Column(name = "corrected_by", nullable = false, length = 120)
    private String correctedBy;

    @Column(nullable = false, length = 255)
    private String reason;

    @Column(name = "corrected_at", nullable = false, updatable = false)
    private LocalDateTime correctedAt;

    @PrePersist
    protected void onCreate() {
        this.correctedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Attendance getAttendance() { return attendance; }
    public void setAttendance(Attendance attendance) { this.attendance = attendance; }

    public LocalTime getPreviousCheckOut() { return previousCheckOut; }
    public void setPreviousCheckOut(LocalTime previousCheckOut) { this.previousCheckOut = previousCheckOut; }

    public LocalTime getNewCheckOut() { return newCheckOut; }
    public void setNewCheckOut(LocalTime newCheckOut) { this.newCheckOut = newCheckOut; }

    public String getCorrectedBy() { return correctedBy; }
    public void setCorrectedBy(String correctedBy) { this.correctedBy = correctedBy; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public LocalDateTime getCorrectedAt() { return correctedAt; }
    public void setCorrectedAt(LocalDateTime correctedAt) { this.correctedAt = correctedAt; }
}
