package com.outreach.score;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Repository
public interface WeeklyDigestMarkerRepository
        extends JpaRepository<WeeklyDigestMarker, LocalDate> {

    @Modifying
    @Transactional
    @Query(value = """
            INSERT INTO automation_weekly_digest_markers
                (week_start, completed_at, job_run_id)
            VALUES (:weekStart, :completedAt, :jobRunId)
            ON CONFLICT (week_start) DO UPDATE
               SET completed_at = EXCLUDED.completed_at,
                   job_run_id = EXCLUDED.job_run_id
            """, nativeQuery = true)
    void upsert(@Param("weekStart") LocalDate weekStart,
                @Param("completedAt") OffsetDateTime completedAt,
                @Param("jobRunId") UUID jobRunId);
}
