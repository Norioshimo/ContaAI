-- Documentos cargados por cada empresa. El archivo vive fuera de la base (FileStorage);
-- aquí se guardan sus datos y la clave de almacenamiento.
CREATE TABLE document (
  id                    uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id            uuid NOT NULL REFERENCES company(id),
  uploaded_by           uuid NOT NULL REFERENCES app_user(id),
  filename              varchar(255) NOT NULL,          -- nombre original, sanitizado
  file_type             varchar(10)  NOT NULL CHECK (file_type IN ('PDF','DOCX','TXT')),
  mime_type             varchar(100) NOT NULL,
  file_size             bigint       NOT NULL,
  checksum_sha256       char(64)     NOT NULL,
  storage_key           varchar(500) NOT NULL,
  status                varchar(20)  NOT NULL DEFAULT 'PENDING'
                          CHECK (status IN ('PENDING','PROCESSING','COMPLETED','FAILED')),
  total_chunks          integer,
  error_message         text,
  attempts              integer      NOT NULL DEFAULT 0,
  processing_started_at timestamptz,
  processed_at          timestamptz,
  created_at            timestamptz  NOT NULL DEFAULT now(),
  updated_at            timestamptz  NOT NULL DEFAULT now(),
  CONSTRAINT ux_document_company_checksum UNIQUE (company_id, checksum_sha256)
);
CREATE INDEX ix_document_company_created ON document (company_id, created_at DESC);
CREATE INDEX ix_document_status ON document (status);
