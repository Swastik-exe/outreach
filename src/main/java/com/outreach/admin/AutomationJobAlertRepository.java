package com.outreach.admin;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;

@Repository
public interface AutomationJobAlertRepository extends JpaRepository<AutomationJobAlert, String> {

    @Modifying
    @Query(value = """
            INSERT INTO automation_job_alerts (job_name, last_alert_at)
            VALUES (:jobName, :now)
            ON CONFLICT (job_name) DO UPDATE
               SET last_alert_at = EXCLUDED.last_alert_at
             WHERE automation_job_alerts.last_alert_at <= :eligibleSince
            """, nativeQuery = true)
    int claimAlert(@Param("jobName") String jobName,
                   @Param("now") OffsetDateTime now,
                   @Param("eligibleSince") OffsetDateTime eligibleSince);
}
