package com.outreach.admin;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "job_runs")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobRun {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "job_name", nullable = false, length = 80)
    private String jobName;

    @Column(name = "started_at", nullable = false)
    private OffsetDateTime startedAt;

    @Column(name = "finished_at")
    private OffsetDateTime finishedAt;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "items_processed")
    private Integer itemsProcessed;

    @Column(name = "error_summary", length = 500)
    private String errorSummary;

    @Column(nullable = false)
    private Integer attempt;

    @Column(name = "next_attempt_at")
    private OffsetDateTime nextAttemptAt;

    @Column(name = "dead_lettered_at")
    private OffsetDateTime deadLetteredAt;
}
