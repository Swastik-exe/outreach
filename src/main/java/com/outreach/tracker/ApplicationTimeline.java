package com.outreach.tracker;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.PostgreSQLEnumJdbcType;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "application_timeline")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ApplicationTimeline {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @org.springframework.lang.Nullable
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id")
    @org.springframework.lang.Nullable
    private Application application;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "status", nullable = false)
    private AppStatus status;

    @Column(name = "notes", columnDefinition = "text")
    @org.springframework.lang.Nullable
    private String notes;

    @Column(name = "occurred_at")
    @org.springframework.lang.Nullable
    private OffsetDateTime occurredAt;

    /** user | system */
    @Column(name = "created_by", length = 20)
    @org.springframework.lang.Nullable
    private String createdBy;
}
