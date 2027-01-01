-- A dismissed inbox entry must not cause the same holding alert to be sent again today.
-- Keep the event identity independently of the user's dismissible notification.
CREATE TABLE holding_alert_deduplication (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    dedupe_key VARCHAR(200) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, dedupe_key)
);
