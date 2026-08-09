-- Altera colunas TIMESTAMP para TIMESTAMPTZ em todas as tabelas existentes.
-- TIMESTAMPTZ é o padrão definido na documentação do projeto para campos de data/hora.

ALTER TABLE users
    ALTER COLUMN created_at TYPE TIMESTAMPTZ;

ALTER TABLE conversations
    ALTER COLUMN created_at TYPE TIMESTAMPTZ,
    ALTER COLUMN last_message_at TYPE TIMESTAMPTZ;

ALTER TABLE messages
    ALTER COLUMN created_at TYPE TIMESTAMPTZ;

ALTER TABLE documents
    ALTER COLUMN ingested_at TYPE TIMESTAMPTZ;
