package ifce.sglif.backend.usuarios.interfaces;

import ifce.sglif.backend.shared.domain.ImportacaoValidationException;
import ifce.sglif.backend.shared.domain.ImportacaoValidationException.ErroImportacao;
import ifce.sglif.backend.shared.interfaces.PageResponse;
import ifce.sglif.backend.usuarios.application.AlterarStatusUsuarioUseCase;
import ifce.sglif.backend.usuarios.application.AtualizarUsuarioUseCase;
import ifce.sglif.backend.usuarios.application.BuscarUsuarioPorIdUseCase;
import ifce.sglif.backend.usuarios.application.CriarUsuarioUseCase;
import ifce.sglif.backend.usuarios.application.ImportarUsuariosLoteUseCase;
import ifce.sglif.backend.usuarios.application.ListarDocentesAtivosUseCase;
import ifce.sglif.backend.usuarios.application.ListarTecnicosAtivosUseCase;
import ifce.sglif.backend.usuarios.application.ListarUsuariosUseCase;
import ifce.sglif.backend.usuarios.domain.PerfilAcesso;
import ifce.sglif.backend.usuarios.domain.StatusConta;
import jakarta.validation.Valid;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/usuarios")
public class UsuarioController {

    private final ListarUsuariosUseCase listarUsuariosUseCase;
    private final ListarDocentesAtivosUseCase listarDocentesAtivosUseCase;
    private final ListarTecnicosAtivosUseCase listarTecnicosAtivosUseCase;
    private final BuscarUsuarioPorIdUseCase buscarUsuarioPorIdUseCase;
    private final CriarUsuarioUseCase criarUsuarioUseCase;
    private final AtualizarUsuarioUseCase atualizarUsuarioUseCase;
    private final AlterarStatusUsuarioUseCase alterarStatusUsuarioUseCase;
    private final ImportarUsuariosLoteUseCase importarUsuariosLoteUseCase;

    public UsuarioController(
            ListarUsuariosUseCase listarUsuariosUseCase,
            ListarDocentesAtivosUseCase listarDocentesAtivosUseCase,
            ListarTecnicosAtivosUseCase listarTecnicosAtivosUseCase,
            BuscarUsuarioPorIdUseCase buscarUsuarioPorIdUseCase,
            CriarUsuarioUseCase criarUsuarioUseCase,
            AtualizarUsuarioUseCase atualizarUsuarioUseCase,
            AlterarStatusUsuarioUseCase alterarStatusUsuarioUseCase,
            ImportarUsuariosLoteUseCase importarUsuariosLoteUseCase) {
        this.listarUsuariosUseCase = listarUsuariosUseCase;
        this.listarDocentesAtivosUseCase = listarDocentesAtivosUseCase;
        this.listarTecnicosAtivosUseCase = listarTecnicosAtivosUseCase;
        this.buscarUsuarioPorIdUseCase = buscarUsuarioPorIdUseCase;
        this.criarUsuarioUseCase = criarUsuarioUseCase;
        this.atualizarUsuarioUseCase = atualizarUsuarioUseCase;
        this.alterarStatusUsuarioUseCase = alterarStatusUsuarioUseCase;
        this.importarUsuariosLoteUseCase = importarUsuariosLoteUseCase;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public PageResponse<UsuarioResponse> listar(
            @RequestParam(required = false) String busca,
            @RequestParam(required = false) PerfilAcesso perfil,
            @RequestParam(required = false) StatusConta status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = listarUsuariosUseCase.executar(busca, perfil, status, page, size);
        return new PageResponse<>(
                result.content().stream().map(UsuarioResponse::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages());
    }

    @GetMapping("/docentes-ativos")
    @PreAuthorize("isAuthenticated()")
    public List<DocenteOptionResponse> listarDocentesAtivos(
            @RequestParam(required = false) String busca) {
        return listarDocentesAtivosUseCase.executar(busca).stream()
                .map(DocenteOptionResponse::from)
                .toList();
    }

    @GetMapping("/tecnicos-ativos")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO')")
    public List<TecnicoOptionResponse> listarTecnicosAtivos(
            @RequestParam(required = false) String busca) {
        return listarTecnicosAtivosUseCase.executar(busca).stream()
                .map(TecnicoOptionResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public UsuarioResponse buscarPorId(@PathVariable Long id) {
        return UsuarioResponse.from(buscarUsuarioPorIdUseCase.executar(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<UsuarioResponse> criar(@Valid @RequestBody CriarUsuarioRequest request) {
        var result = criarUsuarioUseCase.executar(new CriarUsuarioUseCase.Command(
                request.nomeCompleto(),
                request.matriculaSiape(),
                request.emailInstitucional(),
                request.perfilAcesso(),
                request.senha()));
        UsuarioResponse body = UsuarioResponse.from(result.usuario());
        return ResponseEntity.created(URI.create("/api/v1/usuarios/" + body.id())).body(body);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public UsuarioResponse atualizar(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarUsuarioRequest request) {
        var result = atualizarUsuarioUseCase.executar(id, new AtualizarUsuarioUseCase.Command(
                request.nomeCompleto(),
                request.matriculaSiape(),
                request.emailInstitucional(),
                request.perfilAcesso()));
        return UsuarioResponse.from(result.usuario());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public UsuarioResponse alterarStatus(
            @PathVariable Long id,
            @Valid @RequestBody AlterarStatusUsuarioRequest request) {
        var result = alterarStatusUsuarioUseCase.executar(id, request.statusConta());
        return UsuarioResponse.from(result.usuario());
    }

    @PostMapping(value = "/importacao", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<ResultadoImportacaoResponse> importarLote(
            @RequestParam("file") MultipartFile file) {
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException ex) {
            throw new ImportacaoValidationException(0, List.of(
                    new ErroImportacao(1, "arquivo", file.getOriginalFilename(),
                            "Não foi possível ler o arquivo enviado.")));
        }
        var resultado = importarUsuariosLoteUseCase.executar(file.getOriginalFilename(), content);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ResultadoImportacaoResponse.from(resultado));
    }
}
