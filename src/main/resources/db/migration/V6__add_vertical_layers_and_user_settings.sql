ALTER TABLE projects
    ADD COLUMN vertical_enabled BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE projects
    ADD COLUMN main_layer_x_percent INT NOT NULL DEFAULT 0;

ALTER TABLE projects
    ADD COLUMN main_layer_y_percent INT NOT NULL DEFAULT 0;

ALTER TABLE projects
    ADD COLUMN main_layer_width_percent INT NOT NULL DEFAULT 100;

ALTER TABLE projects
    ADD COLUMN main_layer_height_percent INT NOT NULL DEFAULT 100;

ALTER TABLE projects
    ADD COLUMN camera_layer_x_percent INT NOT NULL DEFAULT 64;

ALTER TABLE projects
    ADD COLUMN camera_layer_y_percent INT NOT NULL DEFAULT 68;

ALTER TABLE projects
    ADD COLUMN camera_layer_width_percent INT NOT NULL DEFAULT 32;

ALTER TABLE projects
    ADD COLUMN camera_layer_height_percent INT NOT NULL DEFAULT 18;

CREATE TABLE user_video_settings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    download_quality VARCHAR(16) NOT NULL DEFAULT 'P720',
    vertical_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    main_layer_x_percent INT NOT NULL DEFAULT 0,
    main_layer_y_percent INT NOT NULL DEFAULT 0,
    main_layer_width_percent INT NOT NULL DEFAULT 100,
    main_layer_height_percent INT NOT NULL DEFAULT 100,
    camera_layer_x_percent INT NOT NULL DEFAULT 64,
    camera_layer_y_percent INT NOT NULL DEFAULT 68,
    camera_layer_width_percent INT NOT NULL DEFAULT 32,
    camera_layer_height_percent INT NOT NULL DEFAULT 18,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_user_video_settings_user UNIQUE (user_id),
    CONSTRAINT fk_user_video_settings_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE user_social_accounts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    platform VARCHAR(32) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT FALSE,
    display_name VARCHAR(120),
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_user_social_accounts_user_platform UNIQUE (user_id, platform),
    CONSTRAINT fk_user_social_accounts_user FOREIGN KEY (user_id) REFERENCES users (id)
);
