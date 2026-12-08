package ifce.sglif.backend.chamados.domain;

import java.time.Instant;

public record ChamadoInteracaoView(
        Long id,
        Long idChamado,
        Long idAutor,
        String autorNome,
        String autorPerfil,
        TipoInteracaoChamado tipoInteracao,
        String mensagem,
        Instant dataHora) {
}
