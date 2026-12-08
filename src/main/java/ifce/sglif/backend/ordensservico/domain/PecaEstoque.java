package ifce.sglif.backend.ordensservico.domain;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

public class PecaEstoque {

    private final Long id;
    private final String codigoSku;
    private String nomeDescricao;
    private String categoria;
    private int quantidadeDisponivel;
    private int estoqueMinimo;
    private boolean ativo;
    private final Instant dataCadastro;
    private Instant atualizadoEm;
    private Instant excluidoEm;

    private PecaEstoque(
            Long id,
            String codigoSku,
            String nomeDescricao,
            String categoria,
            int quantidadeDisponivel,
            int estoqueMinimo,
            boolean ativo,
            Instant dataCadastro,
            Instant atualizadoEm,
            Instant excluidoEm) {
        this.id = id;
        this.codigoSku = validateSku(codigoSku);
        this.nomeDescricao = validateRequiredText(nomeDescricao, "NOME_PECA_OBRIGATORIO", "Nome/descrição da peça é obrigatório.", 100);
        this.categoria = validateRequiredText(categoria, "CATEGORIA_PECA_OBRIGATORIA", "Categoria da peça é obrigatória.", 50);
        if (quantidadeDisponivel < 0) {
            throw new BusinessRuleException("QUANTIDADE_PECA_INVALIDA", "A quantidade disponível não pode ser negativa.");
        }
        if (estoqueMinimo < 0) {
            throw new BusinessRuleException("ESTOQUE_MINIMO_INVALIDO", "O estoque mínimo não pode ser negativo.");
        }
        this.quantidadeDisponivel = quantidadeDisponivel;
        this.estoqueMinimo = estoqueMinimo;
        this.ativo = ativo;
        this.dataCadastro = Objects.requireNonNull(dataCadastro, "dataCadastro obrigatório");
        this.atualizadoEm = Objects.requireNonNull(atualizadoEm, "atualizadoEm obrigatório");
        this.excluidoEm = excluidoEm;
    }

    public static PecaEstoque criar(
            String codigoSku,
            String nomeDescricao,
            String categoria,
            int quantidadeInicial,
            int estoqueMinimo,
            Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        return new PecaEstoque(
                null,
                codigoSku,
                nomeDescricao,
                categoria,
                quantidadeInicial,
                estoqueMinimo,
                true,
                agora,
                agora,
                null);
    }

    public static PecaEstoque reconstituir(
            Long id,
            String codigoSku,
            String nomeDescricao,
            String categoria,
            int quantidadeDisponivel,
            int estoqueMinimo,
            boolean ativo,
            Instant dataCadastro,
            Instant atualizadoEm,
            Instant excluidoEm) {
        return new PecaEstoque(
                id,
                codigoSku,
                nomeDescricao,
                categoria,
                quantidadeDisponivel,
                estoqueMinimo,
                ativo,
                dataCadastro,
                atualizadoEm,
                excluidoEm);
    }

    public void atualizar(String nomeDescricao, String categoria, int estoqueMinimo, Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        garantirAtiva();
        this.nomeDescricao = validateRequiredText(nomeDescricao, "NOME_PECA_OBRIGATORIO", "Nome/descrição da peça é obrigatório.", 100);
        this.categoria = validateRequiredText(categoria, "CATEGORIA_PECA_OBRIGATORIA", "Categoria da peça é obrigatória.", 50);
        if (estoqueMinimo < 0) {
            throw new BusinessRuleException("ESTOQUE_MINIMO_INVALIDO", "O estoque mínimo não pode ser negativo.");
        }
        this.estoqueMinimo = estoqueMinimo;
        this.atualizadoEm = agora;
    }

    public void adicionarEstoque(int quantidade, Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        garantirAtiva();
        if (quantidade <= 0) {
            throw new BusinessRuleException("QUANTIDADE_REPOSICAO_INVALIDA", "A quantidade de reposição deve ser maior que zero.");
        }
        this.quantidadeDisponivel += quantidade;
        this.atualizadoEm = agora;
    }

    public void baixarEstoque(int quantidade, Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        garantirAtiva();
        if (quantidade <= 0) {
            throw new BusinessRuleException("QUANTIDADE_BAIXA_INVALIDA", "A quantidade da baixa deve ser maior que zero.");
        }
        if (this.quantidadeDisponivel < quantidade) {
            throw new BusinessRuleException(
                    "ESTOQUE_INSUFICIENTE",
                    "Saldo insuficiente no estoque para a peça '"
                            + this.nomeDescricao
                            + "' (disponível: "
                            + this.quantidadeDisponivel
                            + "). Pause a OS em AGUARDANDO_PECA para solicitar reposição.");
        }
        this.quantidadeDisponivel -= quantidade;
        this.atualizadoEm = agora;
    }

    public void inativar(Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (!this.ativo) {
            throw new BusinessRuleException("PECA_JA_INATIVA", "Esta peça já foi inativada anteriormente.");
        }
        this.ativo = false;
        this.excluidoEm = agora;
        this.atualizadoEm = agora;
    }

    private void garantirAtiva() {
        if (!this.ativo) {
            throw new BusinessRuleException("PECA_INATIVA", "Peça inativa não pode ser movimentada no estoque.");
        }
    }

    private static String validateSku(String raw) {
        String sku = validateRequiredText(raw, "SKU_OBRIGATORIO", "Código SKU da peça é obrigatório.", 40);
        return sku.toUpperCase(Locale.ROOT);
    }

    private static String validateRequiredText(String raw, String code, String msg, int maxLen) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new BusinessRuleException(code, msg);
        }
        String trimmed = raw.trim();
        if (trimmed.length() > maxLen) {
            throw new BusinessRuleException(code + "_LIMITE", "O campo excede o limite de " + maxLen + " caracteres.");
        }
        return trimmed;
    }

    public Long getId() {
        return id;
    }

    public String getCodigoSku() {
        return codigoSku;
    }

    public String getNomeDescricao() {
        return nomeDescricao;
    }

    public String getCategoria() {
        return categoria;
    }

    public int getQuantidadeDisponivel() {
        return quantidadeDisponivel;
    }

    public int getEstoqueMinimo() {
        return estoqueMinimo;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public Instant getDataCadastro() {
        return dataCadastro;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public Instant getExcluidoEm() {
        return excluidoEm;
    }
}
