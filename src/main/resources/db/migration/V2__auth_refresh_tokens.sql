-- =============================================================================
-- SGLIF - Evolucao de Schema para Autenticacao JWT e Refresh Tokens (V2)
-- Fase 1 (UC00 / DE-04 / RNF-04)
-- =============================================================================

ALTER TABLE usuario
    ADD COLUMN token_version BIGINT NOT NULL DEFAULT 0,
    ADD CONSTRAINT ck_usuario_token_version CHECK (token_version >= 0);

CREATE TABLE refresh_token (
    id_refresh_token BIGINT GENERATED ALWAYS AS IDENTITY CONSTRAINT pk_refresh_token PRIMARY KEY,
    id_usuario       BIGINT       NOT NULL CONSTRAINT fk_refresh_token_usuario REFERENCES usuario (id_usuario),
    token_hash       VARCHAR(64)  NOT NULL CONSTRAINT uq_refresh_token_hash UNIQUE,
    expira_em        TIMESTAMPTZ(3) NOT NULL,
    revogado_em      TIMESTAMPTZ(3),
    criado_em        TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    ip_origem        VARCHAR(45)
);

CREATE INDEX idx_refresh_token_usuario_ativo
    ON refresh_token (id_usuario)
    WHERE revogado_em IS NULL;

CREATE INDEX idx_refresh_token_expira_ativo
    ON refresh_token (expira_em)
    WHERE revogado_em IS NULL;

-- Hardening RNF-04: sglif_app recebe apenas SELECT, INSERT, UPDATE (zero DELETE)
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'sglif_app') THEN
        REVOKE ALL ON TABLE refresh_token FROM sglif_app;
        GRANT SELECT, INSERT, UPDATE ON TABLE refresh_token TO sglif_app;
        GRANT USAGE, SELECT ON SEQUENCE refresh_token_id_refresh_token_seq TO sglif_app;
    END IF;
END $$;
