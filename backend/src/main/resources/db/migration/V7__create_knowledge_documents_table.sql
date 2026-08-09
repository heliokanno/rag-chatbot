CREATE TABLE IF NOT EXISTS knowledge_documents (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         BIGINT REFERENCES users(id),
    filename        VARCHAR(500) NOT NULL,
    file_path       VARCHAR(1000),
    domain          VARCHAR(50) NOT NULL,
    category        VARCHAR(50) NOT NULL,
    source_type     VARCHAR(50) NOT NULL,
    document_type   VARCHAR(50),
    language        VARCHAR(20),
    project         VARCHAR(100),
    version         VARCHAR(50),
    segment_count   INTEGER NOT NULL DEFAULT 0,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE(user_id, filename, domain, category)
);

CREATE INDEX IF NOT EXISTS idx_knowledge_docs_domain ON knowledge_documents(domain);
CREATE INDEX IF NOT EXISTS idx_knowledge_docs_category ON knowledge_documents(category);
CREATE INDEX IF NOT EXISTS idx_knowledge_docs_user ON knowledge_documents(user_id);
