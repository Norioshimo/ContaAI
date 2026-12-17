CREATE TABLE company (
  id             uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  name           varchar(150) NOT NULL,
  legal_name     varchar(200),
  tax_identifier varchar(30) UNIQUE,
  status         varchar(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','SUSPENDED')),
  created_at     timestamptz NOT NULL DEFAULT now(),
  updated_at     timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE app_user (
  id                   uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id           uuid REFERENCES company(id),
  name                 varchar(150) NOT NULL,
  email                varchar(254) NOT NULL,
  password_hash        varchar(100) NOT NULL,
  role                 varchar(20) NOT NULL CHECK (role IN ('SUPER_ADMIN','ADMIN','MANAGER','USER')),
  status               varchar(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','DISABLED')),
  must_change_password boolean NOT NULL DEFAULT true,
  created_at           timestamptz NOT NULL DEFAULT now(),
  updated_at           timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT chk_app_user_role_company CHECK ((role = 'SUPER_ADMIN') = (company_id IS NULL))
);
CREATE UNIQUE INDEX ux_app_user_email ON app_user (lower(email));
CREATE INDEX ix_app_user_company ON app_user (company_id);

CREATE TABLE refresh_token (
  id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id    uuid NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
  token_hash char(64) NOT NULL UNIQUE,      -- SHA-256 hex del token opaco
  expires_at timestamptz NOT NULL,
  revoked_at timestamptz,
  created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ix_refresh_token_user ON refresh_token (user_id);
