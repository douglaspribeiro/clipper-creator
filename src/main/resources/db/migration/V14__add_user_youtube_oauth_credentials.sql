ALTER TABLE user_social_accounts
    ADD COLUMN oauth_client_id VARCHAR(512) NULL;

ALTER TABLE user_social_accounts
    ADD COLUMN oauth_client_secret VARCHAR(512) NULL;
