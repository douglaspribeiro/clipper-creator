ALTER TABLE projects
    ADD COLUMN youtube_video_id VARCHAR(32);

ALTER TABLE projects
    ADD COLUMN source_file_status VARCHAR(32) NOT NULL DEFAULT 'NOT_DOWNLOADED';

ALTER TABLE projects
    ADD COLUMN source_file_delete_eligible BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE clips (
    id BIGINT NOT NULL AUTO_INCREMENT,
    project_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    start_seconds INT NOT NULL,
    end_seconds INT NOT NULL,
    status VARCHAR(32) NOT NULL,
    output_path VARCHAR(1024),
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_clips_project FOREIGN KEY (project_id) REFERENCES projects (id),
    CONSTRAINT chk_clips_time_range CHECK (end_seconds > start_seconds)
);

CREATE INDEX idx_clips_project_created_at ON clips (project_id, created_at);
