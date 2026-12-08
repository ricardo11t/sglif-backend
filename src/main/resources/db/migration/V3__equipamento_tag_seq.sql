-- =============================================================================
-- SGLIF - Evolucao de Schema Fase 2: Tag Interna e Indice de Chamados Abertos (V3)
-- Fase 2 (RF-08, UC05-E1, UC06, RNF-04)
-- =============================================================================

CREATE SEQUENCE IF NOT EXISTS seq_equipamento_tag_interna
    AS BIGINT
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

CREATE INDEX IF NOT EXISTS idx_chamado_equipamento_aberto
    ON chamado (id_equipamento, tipo_chamado, status_chamado)
    WHERE id_equipamento IS NOT NULL
      AND status_chamado IN ('ABERTO', 'EM_ATENDIMENTO', 'AGUARDANDO_INFORMACAO');

-- Hardening RNF-04: sglif_app recebe apenas USAGE, SELECT na sequence (zero DELETE)
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'sglif_app') THEN
        GRANT USAGE, SELECT ON SEQUENCE seq_equipamento_tag_interna TO sglif_app;
    END IF;
END $$;
