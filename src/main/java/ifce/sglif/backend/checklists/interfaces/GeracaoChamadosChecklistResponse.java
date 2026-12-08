package ifce.sglif.backend.checklists.interfaces;

import ifce.sglif.backend.checklists.application.GeracaoChamadosChecklistResult;
import ifce.sglif.backend.checklists.application.GeracaoChamadosChecklistResult.ChamadoGeradoResumo;
import java.util.List;

public record GeracaoChamadosChecklistResponse(
        Long checklistId,
        List<ChamadoGeradoItemResponse> chamadosCriados,
        List<Long> equipamentosIgnoradosJaAbertos) {

    public static GeracaoChamadosChecklistResponse from(GeracaoChamadosChecklistResult result) {
        return new GeracaoChamadosChecklistResponse(
                result.checklistId(),
                result.chamadosCriados().stream().map(ChamadoGeradoItemResponse::from).toList(),
                result.equipamentosIgnoradosJaAbertos());
    }

    public record ChamadoGeradoItemResponse(
            Long idChamado,
            String protocolo,
            Long idEquipamento,
            String identificacaoEquipamento) {

        public static ChamadoGeradoItemResponse from(ChamadoGeradoResumo item) {
            return new ChamadoGeradoItemResponse(
                    item.idChamado(),
                    item.protocolo(),
                    item.idEquipamento(),
                    item.identificacaoEquipamento());
        }
    }
}
