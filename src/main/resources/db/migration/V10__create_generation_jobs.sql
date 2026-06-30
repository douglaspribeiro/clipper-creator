CREATE TABLE generation_jobs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    project_id BIGINT NOT NULL,
    clip_id BIGINT NULL,
    user_email VARCHAR(320) NOT NULL,
    type VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    message VARCHAR(500) NOT NULL,
    current_clip_id BIGINT NULL,
    error TEXT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_generation_jobs_project_status_created (project_id, status, created_at, id),
    INDEX idx_generation_jobs_status_created (status, created_at, id)
);
