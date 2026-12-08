-- =============================================================================
-- SGLIF - Schema Inicial (V1)
-- Banco alvo: PostgreSQL 17 LTS
-- Governança: RNF-01 (índices), RNF-04 (soft delete + append-only log_auditoria)
-- =============================================================================

-- 1. USUARIO (PDF Tabela 1 | RF-01, RF-02, RF-22, RF-23, RNF-02, RNF-04, DE-04)
CREATE TABLE usuario (
    id_usuario           BIGINT GENERATED ALWAYS AS IDENTITY CONSTRAINT pk_usuario PRIMARY KEY,
    nome_completo        VARCHAR(100) NOT NULL CONSTRAINT ck_usuario_nome_completo CHECK (LENGTH(TRIM(nome_completo)) >= 2),
    matricula_siape      VARCHAR(20)  NOT NULL CONSTRAINT uq_usuario_matricula_siape UNIQUE,
    email_institucional  VARCHAR(100) NOT NULL,
    senha_hash           VARCHAR(255) NOT NULL,
    perfil_acesso        VARCHAR(20)  NOT NULL CONSTRAINT ck_usuario_perfil_acesso CHECK (perfil_acesso IN ('ADMINISTRADOR', 'DOCENTE', 'TECNICO', 'ALUNO')),
    status_conta         VARCHAR(10)  NOT NULL DEFAULT 'ATIVO' CONSTRAINT ck_usuario_status_conta CHECK (status_conta IN ('ATIVO', 'INATIVO')),
    data_cadastro        TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    atualizado_em        TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    excluido_em          TIMESTAMPTZ(3),
    CONSTRAINT ck_usuario_soft_delete CHECK ((status_conta = 'INATIVO') OR (excluido_em IS NULL))
);

CREATE UNIQUE INDEX uq_usuario_email_lower
    ON usuario (LOWER(TRIM(email_institucional)));

CREATE INDEX idx_usuario_perfil_status
    ON usuario (perfil_acesso, status_conta);

-- 2. LABORATORIO (PDF Tabela 2 | RF-04, RF-05, RF-19, RF-22, UC02, UC09, DE-05)
CREATE TABLE laboratorio (
    id_laboratorio       BIGINT GENERATED ALWAYS AS IDENTITY CONSTRAINT pk_laboratorio PRIMARY KEY,
    nome_identificacao   VARCHAR(80)  NOT NULL,
    bloco                VARCHAR(20)  NOT NULL,
    sala                 VARCHAR(20)  NOT NULL,
    curso                VARCHAR(80),
    capacidade_alunos    INTEGER      DEFAULT 0 CONSTRAINT ck_laboratorio_capacidade CHECK (capacidade_alunos IS NULL OR capacidade_alunos >= 0),
    status_laboratorio   VARCHAR(10)  NOT NULL DEFAULT 'ATIVO' CONSTRAINT ck_laboratorio_status CHECK (status_laboratorio IN ('ATIVO', 'INATIVO')),
    previsao_retorno     DATE,
    data_cadastro        TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    atualizado_em        TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    excluido_em          TIMESTAMPTZ(3),
    CONSTRAINT ck_laboratorio_soft_delete CHECK ((status_laboratorio = 'INATIVO') OR (excluido_em IS NULL))
);

CREATE UNIQUE INDEX uq_laboratorio_bloco_sala_ativo
    ON laboratorio (UPPER(TRIM(bloco)), UPPER(TRIM(sala)))
    WHERE status_laboratorio = 'ATIVO';

CREATE INDEX idx_laboratorio_status_bloco_curso
    ON laboratorio (status_laboratorio, bloco, curso);

-- Auxiliar A. DISCIPLINA (Ajuste #7 | RF-03, UC03)
CREATE TABLE disciplina (
    id_disciplina        BIGINT GENERATED ALWAYS AS IDENTITY CONSTRAINT pk_disciplina PRIMARY KEY,
    codigo               VARCHAR(20)  NOT NULL,
    nome                 VARCHAR(120) NOT NULL,
    periodo_letivo       VARCHAR(15)  NOT NULL,
    id_docente           BIGINT       NOT NULL CONSTRAINT fk_disciplina_docente REFERENCES usuario (id_usuario),
    id_laboratorio       BIGINT       NOT NULL CONSTRAINT fk_disciplina_laboratorio REFERENCES laboratorio (id_laboratorio),
    ativo                BOOLEAN      NOT NULL DEFAULT TRUE,
    data_cadastro        TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT uq_disciplina_oferta UNIQUE (codigo, periodo_letivo, id_docente, id_laboratorio)
);

CREATE INDEX idx_disciplina_docente
    ON disciplina (id_docente)
    WHERE ativo = TRUE;

CREATE INDEX idx_disciplina_laboratorio
    ON disciplina (id_laboratorio)
    WHERE ativo = TRUE;

-- 3. DOCENTE_LABORATORIO (PDF Tabela 3 | RF-03, RF-06, RF-07, RF-22, UC03, UC04)
CREATE TABLE docente_laboratorio (
    id_vinculo           BIGINT GENERATED ALWAYS AS IDENTITY CONSTRAINT pk_docente_laboratorio PRIMARY KEY,
    id_docente           BIGINT       NOT NULL CONSTRAINT fk_docente_lab_docente REFERENCES usuario (id_usuario),
    id_laboratorio       BIGINT       NOT NULL CONSTRAINT fk_docente_lab_laboratorio REFERENCES laboratorio (id_laboratorio),
    id_disciplina        BIGINT       CONSTRAINT fk_docente_lab_disciplina REFERENCES disciplina (id_disciplina),
    tipo_vinculo         VARCHAR(30)  NOT NULL CONSTRAINT ck_docente_lab_tipo_vinculo CHECK (tipo_vinculo IN ('RESPONSAVEL_DIRETO', 'DISCIPLINA', 'SOLICITACAO_TEMPORARIA')),
    ativo                BOOLEAN      NOT NULL DEFAULT TRUE,
    data_inicio_acesso   DATE,
    data_fim_acesso      DATE,
    data_vinculo         TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    excluido_em          TIMESTAMPTZ(3),
    CONSTRAINT ck_docente_lab_periodo CHECK (data_fim_acesso IS NULL OR data_inicio_acesso IS NULL OR data_fim_acesso >= data_inicio_acesso),
    CONSTRAINT ck_docente_lab_soft_delete CHECK ((ativo = FALSE) OR (excluido_em IS NULL))
);

CREATE UNIQUE INDEX uq_docente_lab_vinculo_ativo
    ON docente_laboratorio (id_docente, id_laboratorio, tipo_vinculo, COALESCE(id_disciplina, 0))
    WHERE ativo = TRUE;

CREATE INDEX idx_docente_lab_laboratorio
    ON docente_laboratorio (id_laboratorio)
    WHERE ativo = TRUE;

CREATE INDEX idx_docente_lab_disciplina
    ON docente_laboratorio (id_disciplina)
    WHERE id_disciplina IS NOT NULL;

-- 4. EQUIPAMENTO_ATIVO (PDF Tabela 4 | RF-08, RF-09, RNF-04, DE-02)
CREATE TABLE equipamento_ativo (
    id_equipamento       BIGINT GENERATED ALWAYS AS IDENTITY CONSTRAINT pk_equipamento_ativo PRIMARY KEY,
    id_laboratorio       BIGINT       NOT NULL CONSTRAINT fk_equipamento_laboratorio REFERENCES laboratorio (id_laboratorio),
    numero_patrimonio    VARCHAR(50)  CONSTRAINT uq_equipamento_numero_patrimonio UNIQUE,
    tag_interna          VARCHAR(50)  CONSTRAINT uq_equipamento_tag_interna UNIQUE,
    categoria            VARCHAR(40)  NOT NULL,
    fabricante_modelo    VARCHAR(100),
    status_operacional   VARCHAR(25)  NOT NULL DEFAULT 'OPERACIONAL' CONSTRAINT ck_equipamento_status CHECK (status_operacional IN ('OPERACIONAL', 'COM_DEFEITO', 'EM_MANUTENCAO', 'EM_TRANSFERENCIA', 'INATIVO')),
    data_cadastro        TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    atualizado_em        TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    excluido_em          TIMESTAMPTZ(3),
    CONSTRAINT ck_equipamento_identificacao CHECK (NULLIF(TRIM(numero_patrimonio), '') IS NOT NULL OR NULLIF(TRIM(tag_interna), '') IS NOT NULL),
    CONSTRAINT ck_equipamento_soft_delete CHECK ((status_operacional = 'INATIVO') OR (excluido_em IS NULL))
);

CREATE INDEX idx_equipamento_lab_status
    ON equipamento_ativo (id_laboratorio, status_operacional);

-- 5. CHECKLIST_AFERICAO (PDF Tabela 5 | RF-11, RF-12, RF-22, UC05)
CREATE TABLE checklist_afericao (
    id_checklist         BIGINT GENERATED ALWAYS AS IDENTITY CONSTRAINT pk_checklist_afericao PRIMARY KEY,
    id_laboratorio       BIGINT       NOT NULL CONSTRAINT fk_checklist_laboratorio REFERENCES laboratorio (id_laboratorio),
    id_responsavel       BIGINT       NOT NULL CONSTRAINT fk_checklist_responsavel REFERENCES usuario (id_usuario),
    data_hora_checklist  TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    observacoes_gerais   TEXT
);

CREATE INDEX idx_checklist_lab_data
    ON checklist_afericao (id_laboratorio, data_hora_checklist DESC);

CREATE INDEX idx_checklist_responsavel
    ON checklist_afericao (id_responsavel);

-- 6. CHECKLIST_ITEM (PDF Tabela 6 | RF-12, RNF-03, UC05)
CREATE TABLE checklist_item (
    id_item_checklist    BIGINT GENERATED ALWAYS AS IDENTITY CONSTRAINT pk_checklist_item PRIMARY KEY,
    id_checklist         BIGINT       NOT NULL CONSTRAINT fk_checklist_item_checklist REFERENCES checklist_afericao (id_checklist),
    id_equipamento       BIGINT       NOT NULL CONSTRAINT fk_checklist_item_equipamento REFERENCES equipamento_ativo (id_equipamento),
    status_avaliado      VARCHAR(20)  NOT NULL CONSTRAINT ck_checklist_item_status CHECK (status_avaliado IN ('OPERACIONAL', 'COM_DEFEITO', 'AUSENTE')),
    observacao_tecnica   VARCHAR(255),
    CONSTRAINT uq_checklist_item_unico UNIQUE (id_checklist, id_equipamento)
);

CREATE INDEX idx_checklist_item_equipamento
    ON checklist_item (id_equipamento);

-- 7. CHAMADO (PDF Tabela 7 | RF-07, RF-09..RF-11, RF-13, RF-18, RF-21, RF-24, DE-01)
CREATE TABLE chamado (
    id_chamado             BIGINT GENERATED ALWAYS AS IDENTITY CONSTRAINT pk_chamado PRIMARY KEY,
    protocolo              VARCHAR(25)  NOT NULL CONSTRAINT uq_chamado_protocolo UNIQUE,
    categoria_problema     VARCHAR(25)  NOT NULL DEFAULT 'HARDWARE' CONSTRAINT ck_chamado_categoria CHECK (categoria_problema IN ('HARDWARE', 'SOFTWARE', 'REDE_INTERNET', 'ELETRICA_INFRA', 'OUTROS')),
    id_docente_presente    BIGINT       CONSTRAINT fk_chamado_docente_presente REFERENCES usuario (id_usuario),
    id_solicitante         BIGINT       NOT NULL CONSTRAINT fk_chamado_solicitante REFERENCES usuario (id_usuario),
    id_tecnico_atribuido   BIGINT       CONSTRAINT fk_chamado_tecnico_atribuido REFERENCES usuario (id_usuario),
    id_lab_origem          BIGINT       NOT NULL CONSTRAINT fk_chamado_lab_origem REFERENCES laboratorio (id_laboratorio),
    id_lab_destino         BIGINT       CONSTRAINT fk_chamado_lab_destino REFERENCES laboratorio (id_laboratorio),
    id_equipamento         BIGINT       CONSTRAINT fk_chamado_equipamento REFERENCES equipamento_ativo (id_equipamento),
    tipo_chamado           VARCHAR(25)  NOT NULL CONSTRAINT ck_chamado_tipo CHECK (tipo_chamado IN ('MANUTENCAO', 'MOVIMENTACAO', 'SOLICITACAO_ACESSO')),
    prioridade             VARCHAR(15)  NOT NULL DEFAULT 'MEDIA' CONSTRAINT ck_chamado_prioridade CHECK (prioridade IN ('BAIXA', 'MEDIA', 'ALTA', 'CRITICA')),
    status_chamado         VARCHAR(30)  NOT NULL DEFAULT 'ABERTO' CONSTRAINT ck_chamado_status CHECK (status_chamado IN ('ABERTO', 'EM_ATENDIMENTO', 'AGUARDANDO_INFORMACAO', 'CONCLUIDO', 'CANCELADO')),
    descricao_justificativa TEXT        NOT NULL,
    motivo_cancelamento    TEXT,
    periodo_acesso_inicio  DATE,
    periodo_acesso_fim     DATE,
    data_abertura          TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    data_triagem           TIMESTAMPTZ(3),
    data_fechamento        TIMESTAMPTZ(3),
    atualizado_em          TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT ck_chamado_movimentacao CHECK ((tipo_chamado <> 'MOVIMENTACAO') OR (id_lab_destino IS NOT NULL AND id_lab_destino <> id_lab_origem AND id_equipamento IS NOT NULL)),
    CONSTRAINT ck_chamado_cancelamento CHECK ((status_chamado <> 'CANCELADO') OR (NULLIF(TRIM(motivo_cancelamento), '') IS NOT NULL AND data_fechamento IS NOT NULL)),
    CONSTRAINT ck_chamado_conclusao CHECK ((status_chamado <> 'CONCLUIDO') OR (data_fechamento IS NOT NULL)),
    CONSTRAINT ck_chamado_periodo_acesso CHECK (periodo_acesso_fim IS NULL OR periodo_acesso_inicio IS NULL OR periodo_acesso_fim >= periodo_acesso_inicio)
);

CREATE INDEX idx_chamado_status_abertura
    ON chamado (status_chamado, data_abertura DESC);

CREATE INDEX idx_chamado_lab_tipo
    ON chamado (id_lab_origem, tipo_chamado);

CREATE INDEX idx_chamado_solicitante_abertura
    ON chamado (id_solicitante, data_abertura DESC);

CREATE INDEX idx_chamado_equipamento
    ON chamado (id_equipamento)
    WHERE id_equipamento IS NOT NULL;

CREATE INDEX idx_chamado_tecnico
    ON chamado (id_tecnico_atribuido, status_chamado)
    WHERE id_tecnico_atribuido IS NOT NULL;

CREATE INDEX idx_chamado_docente_presente
    ON chamado (id_docente_presente)
    WHERE id_docente_presente IS NOT NULL;

CREATE INDEX idx_chamado_lab_destino
    ON chamado (id_lab_destino)
    WHERE id_lab_destino IS NOT NULL;

CREATE UNIQUE INDEX uq_chamado_acesso_aberto
    ON chamado (id_solicitante, id_lab_origem)
    WHERE tipo_chamado = 'SOLICITACAO_ACESSO'
      AND status_chamado IN ('ABERTO', 'EM_ATENDIMENTO', 'AGUARDANDO_INFORMACAO');

-- Auxiliar B. CHAMADO_PROTOCOLO_SEQ (Geração atômica CHM-AAAAMMDD-NNN)
CREATE TABLE chamado_protocolo_seq (
    data_referencia      DATE    CONSTRAINT pk_chamado_protocolo_seq PRIMARY KEY,
    ultimo_numero        INTEGER NOT NULL DEFAULT 0 CONSTRAINT ck_chamado_protocolo_seq_num CHECK (ultimo_numero >= 0)
);

-- Auxiliar C. CHAMADO_INTERACAO (Ajuste #6 | UC07-E1, DE-01)
CREATE TABLE chamado_interacao (
    id_interacao         BIGINT GENERATED ALWAYS AS IDENTITY CONSTRAINT pk_chamado_interacao PRIMARY KEY,
    id_chamado           BIGINT       NOT NULL CONSTRAINT fk_chamado_interacao_chamado REFERENCES chamado (id_chamado),
    id_autor             BIGINT       NOT NULL CONSTRAINT fk_chamado_interacao_autor REFERENCES usuario (id_usuario),
    tipo_interacao       VARCHAR(30)  NOT NULL CONSTRAINT ck_chamado_interacao_tipo CHECK (tipo_interacao IN ('SOLICITACAO_INFO', 'RESPOSTA_SOLICITANTE', 'COMENTARIO_INTERNO')),
    mensagem             TEXT         NOT NULL,
    data_hora            TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
);

CREATE INDEX idx_chamado_interacao_chamado
    ON chamado_interacao (id_chamado, data_hora ASC);

CREATE INDEX idx_chamado_interacao_autor
    ON chamado_interacao (id_autor);

-- 8. ORDEM_SERVICO (PDF Tabela 8 | RF-14..RF-17, RF-21, UC08, DE-03)
CREATE TABLE ordem_servico (
    id_os                  BIGINT GENERATED ALWAYS AS IDENTITY CONSTRAINT pk_ordem_servico PRIMARY KEY,
    id_chamado             BIGINT       NOT NULL CONSTRAINT uq_ordem_servico_chamado UNIQUE CONSTRAINT fk_ordem_servico_chamado REFERENCES chamado (id_chamado),
    id_tecnico             BIGINT       NOT NULL CONSTRAINT fk_ordem_servico_tecnico REFERENCES usuario (id_usuario),
    diagnostico_tecnico    TEXT,
    status_reparo          VARCHAR(25)  NOT NULL DEFAULT 'EM_REPARO' CONSTRAINT ck_os_status_reparo CHECK (status_reparo IN ('EM_REPARO', 'AGUARDANDO_PECA', 'FINALIZADO')),
    data_inicio            TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    pausa_iniciada_em      TIMESTAMPTZ(3),
    tempo_pausado_segundos BIGINT       NOT NULL DEFAULT 0 CONSTRAINT ck_os_tempo_pausado CHECK (tempo_pausado_segundos >= 0),
    data_fim               TIMESTAMPTZ(3),
    atualizado_em          TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT ck_os_pausa_coerente CHECK ((status_reparo = 'AGUARDANDO_PECA' AND pausa_iniciada_em IS NOT NULL) OR (status_reparo <> 'AGUARDANDO_PECA' AND pausa_iniciada_em IS NULL)),
    CONSTRAINT ck_os_finalizado_diagnostico CHECK ((status_reparo <> 'FINALIZADO') OR (NULLIF(TRIM(diagnostico_tecnico), '') IS NOT NULL AND data_fim IS NOT NULL))
);

CREATE INDEX idx_os_tecnico_status
    ON ordem_servico (id_tecnico, status_reparo);

CREATE INDEX idx_os_status_datas
    ON ordem_servico (status_reparo, data_inicio, data_fim);

-- Auxiliar D. ORDEM_SERVICO_PAUSA (Ajuste #1 | Histórico de pausas de MTTR)
CREATE TABLE ordem_servico_pausa (
    id_pausa             BIGINT GENERATED ALWAYS AS IDENTITY CONSTRAINT pk_ordem_servico_pausa PRIMARY KEY,
    id_os                BIGINT       NOT NULL CONSTRAINT fk_os_pausa_os REFERENCES ordem_servico (id_os),
    motivo               VARCHAR(255) NOT NULL,
    inicio_pausa         TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    fim_pausa            TIMESTAMPTZ(3),
    CONSTRAINT ck_os_pausa_intervalo CHECK (fim_pausa IS NULL OR fim_pausa >= inicio_pausa)
);

CREATE INDEX idx_os_pausa_os
    ON ordem_servico_pausa (id_os, inicio_pausa DESC);

-- Auxiliar E. PECA_ESTOQUE (Ajuste #6 | RF-17, UC08-E1)
CREATE TABLE peca_estoque (
    id_peca               BIGINT GENERATED ALWAYS AS IDENTITY CONSTRAINT pk_peca_estoque PRIMARY KEY,
    codigo_sku            VARCHAR(40)  NOT NULL CONSTRAINT uq_peca_estoque_sku UNIQUE,
    nome_descricao        VARCHAR(100) NOT NULL,
    categoria             VARCHAR(50)  NOT NULL,
    quantidade_disponivel INTEGER      NOT NULL DEFAULT 0 CONSTRAINT ck_peca_quantidade_disponivel CHECK (quantidade_disponivel >= 0),
    estoque_minimo        INTEGER      NOT NULL DEFAULT 0 CONSTRAINT ck_peca_estoque_minimo CHECK (estoque_minimo >= 0),
    ativo                 BOOLEAN      NOT NULL DEFAULT TRUE,
    data_cadastro         TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    atualizado_em         TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    excluido_em           TIMESTAMPTZ(3),
    CONSTRAINT ck_peca_soft_delete CHECK ((ativo = FALSE) OR (excluido_em IS NULL))
);

-- 9. BAIXA_PECA (PDF Tabela 9 | RF-17, UC08, DE-03)
CREATE TABLE baixa_peca (
    id_baixa_peca        BIGINT GENERATED ALWAYS AS IDENTITY CONSTRAINT pk_baixa_peca PRIMARY KEY,
    id_os                BIGINT       NOT NULL CONSTRAINT fk_baixa_peca_os REFERENCES ordem_servico (id_os),
    id_peca              BIGINT       CONSTRAINT fk_baixa_peca_estoque REFERENCES peca_estoque (id_peca),
    descricao_peca       VARCHAR(100) NOT NULL,
    quantidade           INTEGER      NOT NULL DEFAULT 1 CONSTRAINT ck_baixa_peca_quantidade CHECK (quantidade >= 1),
    data_baixa           TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
);

CREATE INDEX idx_baixa_peca_os
    ON baixa_peca (id_os);

CREATE INDEX idx_baixa_peca_estoque
    ON baixa_peca (id_peca)
    WHERE id_peca IS NOT NULL;

-- 10. LOG_AUDITORIA (PDF Tabela 10 | RF-11, RF-22, RNF-04 - Append-Only)
CREATE TABLE log_auditoria (
    id_log               BIGINT GENERATED ALWAYS AS IDENTITY CONSTRAINT pk_log_auditoria PRIMARY KEY,
    id_usuario           BIGINT       NOT NULL CONSTRAINT fk_log_auditoria_usuario REFERENCES usuario (id_usuario),
    acao_realizada       VARCHAR(50)  NOT NULL,
    entidade_afetada     VARCHAR(50)  NOT NULL,
    id_registro_afetado  BIGINT       NOT NULL,
    detalhes_json        JSONB,
    timestamp_exato      TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    ip_origem            VARCHAR(45)
);

CREATE INDEX idx_log_auditoria_entidade
    ON log_auditoria (entidade_afetada, id_registro_afetado, timestamp_exato DESC);

CREATE INDEX idx_log_auditoria_usuario
    ON log_auditoria (id_usuario, timestamp_exato DESC);

-- Imutabilidade estrita de log_auditoria no nível do banco (RNF-04)
CREATE OR REPLACE FUNCTION fn_prevent_log_auditoria_mutation()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'log_auditoria is append-only; % operations are prohibited (RNF-04)', TG_OP
        USING ERRCODE = '42501';
END;
$$;

CREATE TRIGGER trg_log_auditoria_immutable
    BEFORE UPDATE OR DELETE ON log_auditoria
    FOR EACH ROW
    EXECUTE FUNCTION fn_prevent_log_auditoria_mutation();

-- Hardening de privilégios para role runtime sglif_app (RNF-04)
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'sglif_app') THEN
        REVOKE ALL ON ALL TABLES IN SCHEMA public FROM sglif_app;
        GRANT SELECT, INSERT, UPDATE ON
            usuario,
            laboratorio,
            disciplina,
            docente_laboratorio,
            equipamento_ativo,
            checklist_afericao,
            checklist_item,
            chamado,
            chamado_protocolo_seq,
            chamado_interacao,
            ordem_servico,
            ordem_servico_pausa,
            peca_estoque,
            baixa_peca
        TO sglif_app;
        GRANT SELECT, INSERT ON log_auditoria TO sglif_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO sglif_app;
    END IF;
END $$;
