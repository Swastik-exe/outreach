CREATE TABLE automation_settings (
    id SMALLINT PRIMARY KEY,
    outbound_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO automation_settings (id, outbound_enabled)
VALUES (1, TRUE)
ON CONFLICT (id) DO NOTHING;
