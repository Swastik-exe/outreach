CREATE TABLE automation_job_alerts (
    job_name VARCHAR(80) PRIMARY KEY,
    last_alert_at TIMESTAMPTZ NOT NULL
);

ALTER TABLE career_health_scores
    ADD COLUMN stale_at TIMESTAMPTZ;

CREATE TABLE automation_weekly_digest_markers (
    week_start DATE PRIMARY KEY,
    completed_at TIMESTAMPTZ NOT NULL,
    job_run_id UUID REFERENCES job_runs(id) ON DELETE SET NULL
);
