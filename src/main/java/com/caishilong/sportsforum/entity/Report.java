package com.caishilong.sportsforum.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "report", indexes = {
    @Index(name = "idx_report_status_created", columnList = "status,created_at"),
    @Index(name = "idx_report_target", columnList = "target_type,target_id")
})
public class Report {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long reporterId;
    @Enumerated(EnumType.STRING) @Column(name = "target_type", nullable = false, length = 10)
    private TargetType targetType;
    @Column(name = "target_id", nullable = false)
    private Long targetId;
    @Column(nullable = false, length = 500)
    private String reason;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 12)
    private ReportStatus status = ReportStatus.PENDING;
    private Long handledById;
    private LocalDateTime handledAt;
    @Column(length = 500)
    private String handleNote;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Report() {}
    public Report(Long reporterId, TargetType targetType, Long targetId, String reason) {
        this.reporterId = reporterId;
        this.targetType = targetType;
        this.targetId = targetId;
        this.reason = reason;
    }
    public void startHandle() { this.status = ReportStatus.PROCESSING; }
    public void resolve() { this.status = ReportStatus.RESOLVED; }
    public void reject() { this.status = ReportStatus.REJECTED; }
    public void completeBy(Long adminId, String note, LocalDateTime time) {
        this.handledById = adminId;
        this.handleNote = note;
        this.handledAt = time;
    }
    public Long getId() { return id; }
    public Long getReporterId() { return reporterId; }
    public TargetType getTargetType() { return targetType; }
    public Long getTargetId() { return targetId; }
    public String getReason() { return reason; }
    public ReportStatus getStatus() { return status; }
    public Long getHandledById() { return handledById; }
    public LocalDateTime getHandledAt() { return handledAt; }
    public String getHandleNote() { return handleNote; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
