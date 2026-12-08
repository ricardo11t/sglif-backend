package ifce.sglif.backend.chamados.interfaces;

import ifce.sglif.backend.chamados.domain.ChamadoInteracaoView;
import ifce.sglif.backend.chamados.domain.TipoInteracaoChamado;
import java.time.Instant;

public record ChamadoInteracaoResponse(
        Long id,
        Long idChamado,
        Long idAutor,
        String autorNome,
        String autorPerfil,
        TipoInteracaoChamado tipoInteracao,
        String mensagem,
        Instant dataHora) {

    public static ChamadoInteracaoResponse from(ChamadoInteracaoView view) {
        return new ChamadoInteracaoResponse(
                view.id(),
                view.idChamado(),
                view.idAutor(),
                view.autorNome(),
                view.autorPerfil(),
                view.tipoInteracao(),
                view.mensagem(),
                view.dataHora());
    }
}
