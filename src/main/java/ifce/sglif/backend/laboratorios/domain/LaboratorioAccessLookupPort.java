package ifce.sglif.backend.laboratorios.domain;

import java.util.Optional;

/**
 * Cross-module lookup port exposing laboratory availability metadata to downstream Bounded Contexts.
 */
public interface LaboratorioAccessLookupPort {

    Optional<LaboratorioInfo> buscarPorId(Long idLaboratorio);

    record LaboratorioInfo(
            Long id,
            String nomeIdentificacao,
            String bloco,
            String sala,
            StatusLaboratorio statusLaboratorio) {

        public boolean isAtivo() {
            return statusLaboratorio == StatusLaboratorio.ATIVO;
        }

        public boolean isInativo() {
            return statusLaboratorio == StatusLaboratorio.INATIVO;
        }
    }
}
