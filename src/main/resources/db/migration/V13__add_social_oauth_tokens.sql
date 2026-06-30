ALTER TABLE user_social_accounts
    ADD COLUMN access_token TEXT NULL;

ALTER TABLE user_social_accounts
    ADD COLUMN refresh_token TEXT NULL;

ALTER TABLE user_social_accounts
    ADD COLUMN token_expires_at TIMESTAMP NULL;
