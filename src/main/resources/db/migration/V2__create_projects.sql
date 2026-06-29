CREATE TABLE projects (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    youtube_url VARCHAR(2048) NOT NULL,
    status VARCHAR(32) NOT NULL,
    video_path VARCHAR(1024),
    thumbnail_path VARCHAR(1024),
    duration_seconds BIGINT,
    resolution VARCHAR(32),
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_projects_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE INDEX idx_projects_user_created_at ON projects (user_id, created_at);
