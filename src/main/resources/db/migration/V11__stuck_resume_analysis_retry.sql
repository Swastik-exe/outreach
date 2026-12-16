ALTER TABLE resumes
    ADD COLUMN IF NOT EXISTS analysis_attempts INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ;

UPDATE resumes
   SET updated_at = COALESCE(updated_at, created_at, NOW())
 WHERE updated_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_resumes_analysis_retry
    ON resumes(analysis_status, updated_at)
    WHERE analysis_status IN ('pending', 'processing', 'failed');
