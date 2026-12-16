package com.outreach.admin;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Entity
@Table(name = "automation_job_alerts")
@Getter
@Setter
@NoArgsConstructor
public class AutomationJobAlert {

    @Id
    @Column(name = "job_name", length = 80)
    private String jobName;

    @Column(name = "last_alert_at", nullable = false)
    private OffsetDateTime lastAlertAt;
}
