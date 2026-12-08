package ifce.sglif.backend.auth.interfaces;

import ifce.sglif.backend.auth.application.PrimeiroAcessoUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth/primeiro-acesso")
public class PrimeiroAcessoController {

    private final PrimeiroAcessoUseCase primeiroAcessoUseCase;

    public PrimeiroAcessoController(PrimeiroAcessoUseCase primeiroAcessoUseCase) {
        this.primeiroAcessoUseCase = primeiroAcessoUseCase;
    }

    @PostMapping("/solicitar")
    public ResponseEntity<SolicitarCodigoResponse> solicitar(@Valid @RequestBody SolicitarCodigoRequest request) {
        PrimeiroAcessoUseCase.SolicitarCodigoResult result = primeiroAcessoUseCase.solicitarCodigo(
                request.emailInstitucional(),
                request.matriculaSiape());
        return ResponseEntity.ok(new SolicitarCodigoResponse(
                result.mensagem(),
                result.validadeMinutos(),
                result.codigoPreviewHomolog()));
    }

    @PostMapping("/validar-codigo")
    public ResponseEntity<ValidarCodigoResponse> validarCodigo(@Valid @RequestBody ValidarCodigoRequest request) {
        primeiroAcessoUseCase.validarCodigo(
                request.emailInstitucional(),
                request.matriculaSiape(),
                request.codigo());
        return ResponseEntity.ok(new ValidarCodigoResponse(true, "Código confirmado. Defina sua nova senha."));
    }

    @PostMapping("/ativar")
    public ResponseEntity<AtivarContaResponse> ativar(@Valid @RequestBody AtivarContaRequest request) {
        primeiroAcessoUseCase.ativarConta(
                request.emailInstitucional(),
                request.matriculaSiape(),
                request.codigo(),
                request.novaSenha());
        return ResponseEntity.ok(new AtivarContaResponse(
                true,
                "Conta ativada com sucesso. Você já pode acessar o SGLIF com sua nova senha."));
    }

    public record SolicitarCodigoRequest(
            @NotBlank(message = "E-mail institucional é obrigatório.") String emailInstitucional,
            @NotBlank(message = "Matrícula/SIAPE é obrigatória.") String matriculaSiape) {
    }

    public record SolicitarCodigoResponse(
            String mensagem,
            int validadeMinutos,
            String codigoPreviewHomolog) {
    }

    public record ValidarCodigoRequest(
            @NotBlank(message = "E-mail institucional é obrigatório.") String emailInstitucional,
            @NotBlank(message = "Matrícula/SIAPE é obrigatória.") String matriculaSiape,
            @NotBlank(message = "Código de confirmação é obrigatório.") String codigo) {
    }

    public record ValidarCodigoResponse(boolean valido, String mensagem) {
    }

    public record AtivarContaRequest(
            @NotBlank(message = "E-mail institucional é obrigatório.") String emailInstitucional,
            @NotBlank(message = "Matrícula/SIAPE é obrigatória.") String matriculaSiape,
            @NotBlank(message = "Código de confirmação é obrigatório.") String codigo,
            @NotBlank(message = "Nova senha é obrigatória.")
            @Size(min = 8, message = "A senha deve possuir no mínimo 8 caracteres.") String novaSenha) {
    }

    public record AtivarContaResponse(boolean ativada, String mensagem) {
    }
}
