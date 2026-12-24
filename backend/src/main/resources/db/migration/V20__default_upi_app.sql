-- User's default UPI app (super.money, PhonePe, ...) preselected on transaction entry.
ALTER TABLE user_preferences ADD COLUMN default_upi_app VARCHAR(30);
