ALTER TABLE job_runs
    ADD COLUMN IF NOT EXISTS next_attempt_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS dead_lettered_at TIMESTAMPTZ;

CREATE INDEX IF NOT EXISTS idx_job_runs_retry
    ON job_runs(status, next_attempt_at)
    WHERE next_attempt_at IS NOT NULL;
