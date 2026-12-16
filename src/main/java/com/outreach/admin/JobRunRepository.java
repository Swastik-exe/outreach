package com.outreach.admin;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobRunRepository extends JpaRepository<JobRun, UUID> {
    Optional<JobRun> findTopByJobNameOrderByStartedAtDesc(String jobName);

    Optional<JobRun> findTopByJobNameAndStatusOrderByStartedAtDesc(
            String jobName, String status);

    @Query("""
            SELECT j FROM JobRun j
            WHERE j.jobName IN :names
            ORDER BY j.startedAt DESC
            """)
    List<JobRun> findRecentForNames(@Param("names") List<String> names);

    long countByJobNameAndStatusAndStartedAtAfter(
            String jobName, String status, OffsetDateTime startedAt);

    long countByJobNameAndStartedAtAfter(String jobName, OffsetDateTime startedAt);

    @Modifying
    @Query("DELETE FROM JobRun j WHERE j.startedAt < :cutoff")
    int deleteOlderThan(@Param("cutoff") OffsetDateTime cutoff);

    List<JobRun> findByStatusAndAttemptLessThanAndNextAttemptAtLessThanEqual(
            String status, int attempt, OffsetDateTime nextAttemptAt);

    @Modifying
    @Query("""
            UPDATE JobRun j
            SET j.status = 'RETRYING'
            WHERE j.id = :id
              AND j.status = 'FAILED'
              AND j.nextAttemptAt <= :now
            """)
    int claimRetry(@Param("id") UUID id, @Param("now") OffsetDateTime now);
}
