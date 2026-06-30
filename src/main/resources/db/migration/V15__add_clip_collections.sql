CREATE TABLE clip_collections (
    id BIGINT NOT NULL AUTO_INCREMENT,
    project_id BIGINT NOT NULL,
    name VARCHAR(120) NOT NULL,
    output_path VARCHAR(1024) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_clip_collections_project FOREIGN KEY (project_id) REFERENCES projects (id)
);

ALTER TABLE clips
    ADD COLUMN clip_type VARCHAR(32) NOT NULL DEFAULT 'INDIVIDUAL';

ALTER TABLE clips
    ADD COLUMN collection_id BIGINT NULL;

ALTER TABLE clips
    ADD COLUMN collection_order INT NULL;

ALTER TABLE clips
    ADD CONSTRAINT fk_clips_collection FOREIGN KEY (collection_id) REFERENCES clip_collections (id);
