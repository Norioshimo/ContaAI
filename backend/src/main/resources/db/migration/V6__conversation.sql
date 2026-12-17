-- Conversaciones de cada usuario con sus mensajes y las fuentes de cada respuesta (SPEC 07).
CREATE TABLE conversation (
  id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id uuid NOT NULL REFERENCES company(id),
  user_id    uuid NOT NULL REFERENCES app_user(id),
  title      varchar(120),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ix_conversation_user_updated ON conversation (user_id, updated_at DESC);
CREATE INDEX ix_conversation_company ON conversation (company_id);

CREATE TABLE message (
  id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  conversation_id uuid NOT NULL REFERENCES conversation(id) ON DELETE CASCADE,
  role            varchar(20) NOT NULL CHECK (role IN ('USER','ASSISTANT')),
  content         text NOT NULL,
  grounded        boolean,              -- solo en ASSISTANT
  created_at      timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ix_message_conversation_created ON message (conversation_id, created_at);

CREATE TABLE message_source (
  id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  message_id      uuid NOT NULL REFERENCES message(id) ON DELETE CASCADE,
  ref             integer NOT NULL,     -- número [n] citado
  document_id     uuid REFERENCES document(id) ON DELETE SET NULL,
  chunk_id        uuid REFERENCES document_chunk(id) ON DELETE SET NULL,
  filename        varchar(255) NOT NULL, -- copia: sobrevive al borrado del documento
  page_number     integer,
  relevance_score real NOT NULL,
  excerpt         text NOT NULL
);
CREATE INDEX ix_message_source_message ON message_source (message_id);
