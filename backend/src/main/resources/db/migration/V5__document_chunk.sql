-- Fragmentos (chunks) del texto de cada documento con su embedding. company_id se duplica a propósito
-- para filtrar la búsqueda vectorial por empresa sin un JOIN (SPEC 06).
CREATE TABLE document_chunk (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id  uuid    NOT NULL REFERENCES company(id),
  document_id uuid    NOT NULL REFERENCES document(id) ON DELETE CASCADE,
  chunk_index integer NOT NULL,
  content     text    NOT NULL,
  page_number integer,                 -- null en DOCX y TXT
  token_count integer NOT NULL,
  embedding   vector(768) NOT NULL,
  created_at  timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT ux_chunk_document_index UNIQUE (document_id, chunk_index)
);
CREATE INDEX ix_chunk_company ON document_chunk (company_id);
CREATE INDEX ix_chunk_embedding_hnsw ON document_chunk USING hnsw (embedding vector_cosine_ops);
