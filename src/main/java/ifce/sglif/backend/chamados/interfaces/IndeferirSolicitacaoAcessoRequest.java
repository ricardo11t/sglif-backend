package ifce.sglif.backend.chamados.interfaces;

import jakarta.validation.constraints.Size;

public record IndeferirSolicitacaoAcessoRequest(
        @Size(max = 2000, message = "Motivo do indeferimento deve ter no máximo 2000 caracteres.") String motivo) {
}
