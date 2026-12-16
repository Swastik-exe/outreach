CREATE TABLE job_runs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    job_name VARCHAR(80) NOT NULL,
    started_at TIMESTAMPTZ NOT NULL,
    finished_at TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL,
    items_processed INT,
    error_summary VARCHAR(500),
    attempt INT NOT NULL DEFAULT 1
);

CREATE INDEX idx_job_runs_name_started
    ON job_runs(job_name, started_at DESC);
