ALTER TABLE projects
    ADD COLUMN gemini_video_info_json TEXT;

ALTER TABLE projects
    ADD COLUMN gemini_ranking_json TEXT;

ALTER TABLE clips
    ADD COLUMN category VARCHAR(40);

ALTER TABLE clips
    ADD COLUMN thumbnail_text VARCHAR(120);

ALTER TABLE clips
    ADD COLUMN video_format VARCHAR(20);

ALTER TABLE clips
    ADD COLUMN objective_video TEXT;

ALTER TABLE clips
    ADD COLUMN initial_hook TEXT;

ALTER TABLE clips
    ADD COLUMN suggested_caption TEXT;

ALTER TABLE clips
    ADD COLUMN suggested_tags TEXT;

ALTER TABLE clips
    ADD COLUMN viral_score INT;

ALTER TABLE clips
    ADD COLUMN main_emotion VARCHAR(120);

ALTER TABLE clips
    ADD COLUMN retention_potential INT;

ALTER TABLE clips
    ADD COLUMN comments_potential INT;

ALTER TABLE clips
    ADD COLUMN shares_potential INT;

ALTER TABLE clips
    ADD COLUMN subscribers_potential INT;

ALTER TABLE clip_collections
    ADD COLUMN thumbnail_text VARCHAR(120);

ALTER TABLE clip_collections
    ADD COLUMN theme VARCHAR(255);

ALTER TABLE clip_collections
    ADD COLUMN video_format VARCHAR(20);

ALTER TABLE clip_collections
    ADD COLUMN duration_total_seconds INT;

ALTER TABLE clip_collections
    ADD COLUMN objective_video TEXT;

ALTER TABLE clip_collections
    ADD COLUMN description TEXT;

ALTER TABLE clip_collections
    ADD COLUMN initial_hook TEXT;

ALTER TABLE clip_collections
    ADD COLUMN editing_tips TEXT;

ALTER TABLE clip_collections
    ADD COLUMN suggested_caption TEXT;

ALTER TABLE clip_collections
    ADD COLUMN suggested_tags TEXT;

ALTER TABLE clip_collections
    ADD COLUMN viral_score INT;
