-- Alert when investments fall more than usual (portfolio -2% in a day / -3% over 3 recorded days, holding -5% in a day).
ALTER TABLE notification_preferences ADD COLUMN investment_alerts BOOLEAN NOT NULL DEFAULT TRUE;
