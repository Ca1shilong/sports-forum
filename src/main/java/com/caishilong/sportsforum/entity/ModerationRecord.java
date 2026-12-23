package com.caishilong.sportsforum.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "moderation_record", indexes = @Index(name = "idx_record_report", columnList = "report_id"))
public class ModerationRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long reportId;
    @Column(nullable = false)
    private Long adminId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private TargetType targetType;
    @Column(nullable = false)
    private Long targetId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private ModerationAction action;
    @Column(length = 500)
    private String note;
    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected ModerationRecord() {}
    public ModerationRecord(Long reportId, Long adminId, TargetType targetType, Long targetId,
                            ModerationAction action, String note, LocalDateTime createdAt) {
        this.reportId = reportId;
        this.adminId = adminId;
        this.targetType = targetType;
        this.targetId = targetId;
        this.action = action;
        this.note = note;
        this.createdAt = createdAt;
    }
    public Long getId() { return id; }
    public Long getReportId() { return reportId; }
    public Long getAdminId() { return adminId; }
    public TargetType getTargetType() { return targetType; }
    public Long getTargetId() { return targetId; }
    public ModerationAction getAction() { return action; }
    public String getNote() { return note; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
