package ifce.sglif.backend.ordensservico.interfaces;

import ifce.sglif.backend.ordensservico.domain.PecaEstoqueView;
import java.time.Instant;

public record PecaEstoqueResponse(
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

    public static PecaEstoqueResponse from(PecaEstoqueView view) {
        return new PecaEstoqueResponse(
                view.id(),
                view.codigoSku(),
                view.nomeDescricao(),
                view.categoria(),
                view.quantidadeDisponivel(),
                view.estoqueMinimo(),
                view.estoqueCritico(),
                view.ativo(),
                view.dataCadastro(),
                view.atualizadoEm(),
                view.excluidoEm());
    }
}
