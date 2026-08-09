CREATE TABLE documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id BIGINT NOT NULL REFERENCES users(id),
    filename VARCHAR(255) NOT NULL,
    segment_count INTEGER NOT NULL,
    ingested_at TIMESTAMP NOT NULL DEFAULT NOW()
);

ALTER TABLE documents ADD CONSTRAINT uq_documents_user_filename UNIQUE (user_id, filename);
