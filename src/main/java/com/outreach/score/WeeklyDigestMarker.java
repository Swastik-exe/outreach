package com.outreach.score;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "automation_weekly_digest_markers")
@Getter
@Setter
@NoArgsConstructor
public class WeeklyDigestMarker {

    @Id
    @Column(name = "week_start")
    private LocalDate weekStart;

    @Column(name = "completed_at", nullable = false)
    private OffsetDateTime completedAt;

    @Column(name = "job_run_id")
    private UUID jobRunId;
}
