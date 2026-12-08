package ifce.sglif.backend.usuarios.interfaces;

import ifce.sglif.backend.usuarios.application.ImportarUsuariosLoteUseCase.ResultadoImportacao;
import java.util.List;

public record ResultadoImportacaoResponse(
        int totalImportados,
        List<UsuarioResponse> usuarios) {

    public static ResultadoImportacaoResponse from(ResultadoImportacao resultado) {
        return new ResultadoImportacaoResponse(
                resultado.totalImportados(),
                resultado.usuarios().stream().map(UsuarioResponse::from).toList());
    }
}
