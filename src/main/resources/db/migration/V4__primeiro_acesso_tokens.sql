-- =============================================================================
-- SGLIF - Migration V2: Tokens de Primeiro Acesso (Ativação de Conta)
-- =============================================================================

CREATE TABLE token_primeiro_acesso (
    id_token    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_usuario  BIGINT         NOT NULL REFERENCES usuario(id_usuario),
    codigo_hash VARCHAR(64)    NOT NULL,
    tentativas  SMALLINT       NOT NULL DEFAULT 0 CHECK (tentativas >= 0),
    expira_em   TIMESTAMPTZ(3) NOT NULL,
    usado_em    TIMESTAMPTZ(3) NULL,
    revogado_em TIMESTAMPTZ(3) NULL,
    criado_em   TIMESTAMPTZ(3) NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_token_primeiro_acesso_usuario_criado
    ON token_primeiro_acesso (id_usuario, criado_em DESC);

CREATE INDEX idx_token_primeiro_acesso_pendente
    ON token_primeiro_acesso (id_usuario)
    WHERE usado_em IS NULL AND revogado_em IS NULL;
