package ifce.sglif.backend.ordensservico.domain;

import java.time.Instant;

public record PecaEstoqueView(
        Long id,
        String codigoSku,
        String nomeDescricao,
        String categoria,
        int quantidadeDisponivel,
        int estoqueMinimo,
        boolean estoqueCritico,
        boolean ativo,
        Instant dataCadastro,
        Instant atualizadoEm,
        Instant excluidoEm) {
}
