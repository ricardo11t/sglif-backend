package ifce.sglif.backend.usuarios.application;

import ifce.sglif.backend.auditoria.application.RegistrarAuditoriaUseCase;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.shared.application.AuthenticatedActor;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.application.UsuarioCadastradoEvent;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.ImportacaoValidationException;
import ifce.sglif.backend.shared.domain.ImportacaoValidationException.ErroImportacao;
import ifce.sglif.backend.shared.infrastructure.ClientIpResolver;
import ifce.sglif.backend.usuarios.application.ImportacaoUsuariosParser.ParsedSpreadsheet;
import ifce.sglif.backend.usuarios.application.ImportacaoUsuariosParser.RawRow;
import ifce.sglif.backend.usuarios.domain.EmailInstitucional;
import ifce.sglif.backend.usuarios.domain.MatriculaSiape;
import ifce.sglif.backend.usuarios.domain.NomeCompleto;
import ifce.sglif.backend.usuarios.domain.PerfilAcesso;
import ifce.sglif.backend.usuarios.domain.Usuario;
import ifce.sglif.backend.usuarios.domain.UsuarioRepository;
import ifce.sglif.backend.usuarios.domain.UsuarioResumo;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ImportarUsuariosLoteUseCase {

    private static final int MAX_ROWS = 5000;
    private static final List<String> REQUIRED_HEADERS = List.of(
            "nome_completo",
            "matricula_siape",
            "email_institucional",
            "perfil_acesso");
    private static final String TEMP_PASS_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789@#!";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ImportacaoUsuariosParser parser;
    private final UsuarioRepository usuarioRepository;
    private final UsuariosProperties usuariosProperties;
    private final PasswordEncoder passwordEncoder;
    private final CurrentActorProvider currentActorProvider;
    private final ClientIpResolver clientIpResolver;
    private final RegistrarAuditoriaUseCase registrarAuditoriaUseCase;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public ImportarUsuariosLoteUseCase(
            ImportacaoUsuariosParser parser,
            UsuarioRepository usuarioRepository,
            UsuariosProperties usuariosProperties,
            PasswordEncoder passwordEncoder,
            CurrentActorProvider currentActorProvider,
            ClientIpResolver clientIpResolver,
            RegistrarAuditoriaUseCase registrarAuditoriaUseCase,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.parser = parser;
        this.usuarioRepository = usuarioRepository;
        this.usuariosProperties = usuariosProperties;
        this.passwordEncoder = passwordEncoder;
        this.currentActorProvider = currentActorProvider;
        this.clientIpResolver = clientIpResolver;
        this.registrarAuditoriaUseCase = registrarAuditoriaUseCase;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public ResultadoImportacao executar(String filename, byte[] fileContent) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();
        if (fileContent == null || fileContent.length == 0) {
            throw new ImportacaoValidationException(0, List.of(
                    new ErroImportacao(1, "arquivo", "", "Arquivo enviado está vazio.")));
        }

        ParsedSpreadsheet sheet = parser.parse(filename, fileContent);
        List<ErroImportacao> erros = new ArrayList<>();

        validateHeaders(sheet.headers(), erros);
        if (!erros.isEmpty()) {
            throw new ImportacaoValidationException(sheet.rows().size(), erros);
        }

        if (sheet.rows().isEmpty()) {
            erros.add(new ErroImportacao(1, "arquivo", "", "A planilha não contém registros para importação."));
            throw new ImportacaoValidationException(0, erros);
        }
        if (sheet.rows().size() > MAX_ROWS) {
            erros.add(new ErroImportacao(MAX_ROWS + 1, "arquivo", String.valueOf(sheet.rows().size()),
                    "A planilha excede o limite máximo de " + MAX_ROWS + " linhas por importação."));
            throw new ImportacaoValidationException(sheet.rows().size(), erros);
        }

        List<ValidatedRow> validRows = new ArrayList<>();
        Map<String, Integer> seenEmails = new HashMap<>();
        Map<String, Integer> seenMatriculas = new HashMap<>();

        for (RawRow row : sheet.rows()) {
            validateRow(row, validRows, seenEmails, seenMatriculas, erros);
        }

        if (!seenEmails.isEmpty() || !seenMatriculas.isEmpty()) {
            Set<String> existingEmails = seenEmails.isEmpty()
                    ? Set.of()
                    : usuarioRepository.buscarEmailsExistentes(seenEmails.keySet());
            Set<String> existingMatriculas = seenMatriculas.isEmpty()
                    ? Set.of()
                    : usuarioRepository.buscarMatriculasExistentes(seenMatriculas.keySet());

            for (ValidatedRow candidate : validRows) {
                if (existingEmails.contains(candidate.email().valor())) {
                    erros.add(new ErroImportacao(
                            candidate.lineNumber(),
                            "email_institucional",
                            candidate.email().valor(),
                            "E-mail institucional já cadastrado no sistema."));
                }
                if (existingMatriculas.contains(candidate.matricula().valor())) {
                    erros.add(new ErroImportacao(
                            candidate.lineNumber(),
                            "matricula_siape",
                            candidate.matricula().valor(),
                            "Matrícula/SIAPE já cadastrada no sistema."));
                }
            }
        }

        if (!erros.isEmpty()) {
            throw new ImportacaoValidationException(sheet.rows().size(), erros);
        }

        Instant agora = Instant.now(clock);
        List<Usuario> entities = new ArrayList<>(validRows.size());
        for (ValidatedRow row : validRows) {
            String rawPassword = (row.rawPassword() == null || row.rawPassword().isBlank())
                    ? generateTemporaryPassword()
                    : row.rawPassword();
            entities.add(Usuario.criar(
                    row.nome(),
                    row.matricula(),
                    row.email(),
                    passwordEncoder.encode(rawPassword),
                    row.perfil(),
                    agora));
        }

        List<Usuario> salvos = usuarioRepository.salvarTodos(entities);
        List<UsuarioResumo> resumos = salvos.stream().map(UsuarioResumo::from).toList();

        registrarAuditoriaUseCase.registrar(
                actor.idUsuario(),
                AcaoAuditoria.IMPORT_BATCH,
                "USUARIO",
                salvos.getFirst().getId(),
                Map.of("totalImportados", salvos.size(), "arquivo", filename == null ? "upload" : filename),
                clientIpResolver.resolveCurrentIp());

        for (Usuario u : salvos) {
            eventPublisher.publishEvent(new UsuarioCadastradoEvent(
                    u.getId(),
                    u.getNomeCompleto().valor(),
                    u.getEmailInstitucional().valor(),
                    u.getPerfilAcesso().name(),
                    true));
        }

        return new ResultadoImportacao(resumos.size(), resumos);
    }

    private void validateHeaders(List<String> headers, List<ErroImportacao> erros) {
        List<String> normalized = headers.stream()
                .map(h -> h == null ? "" : h.trim().toLowerCase(Locale.ROOT))
                .toList();
        for (String required : REQUIRED_HEADERS) {
            if (!normalized.contains(required)) {
                erros.add(new ErroImportacao(1, required, "", "Cabeçalho obrigatório ausente: " + required));
            }
        }
    }

    private void validateRow(
            RawRow row,
            List<ValidatedRow> validRows,
            Map<String, Integer> seenEmails,
            Map<String, Integer> seenMatriculas,
            List<ErroImportacao> erros) {
        boolean rowOk = true;
        NomeCompleto nome = null;
        MatriculaSiape matricula = null;
        EmailInstitucional email = null;
        PerfilAcesso perfil = null;

        try {
            nome = new NomeCompleto(row.nomeCompleto());
        } catch (BusinessRuleException ex) {
            erros.add(new ErroImportacao(row.lineNumber(), "nome_completo", safeVal(row.nomeCompleto()), ex.getMessage()));
            rowOk = false;
        }

        try {
            matricula = new MatriculaSiape(row.matriculaSiape());
            Integer firstLine = seenMatriculas.putIfAbsent(matricula.valor(), row.lineNumber());
            if (firstLine != null) {
                erros.add(new ErroImportacao(row.lineNumber(), "matricula_siape", matricula.valor(),
                        "Matrícula duplicada na planilha (já informada na linha " + firstLine + ")."));
                rowOk = false;
            }
        } catch (BusinessRuleException ex) {
            erros.add(new ErroImportacao(row.lineNumber(), "matricula_siape", safeVal(row.matriculaSiape()), ex.getMessage()));
            rowOk = false;
        }

        try {
            email = EmailInstitucional.of(row.emailInstitucional(), usuariosProperties.allowedEmailDomains());
            Integer firstLine = seenEmails.putIfAbsent(email.valor(), row.lineNumber());
            if (firstLine != null) {
                erros.add(new ErroImportacao(row.lineNumber(), "email_institucional", email.valor(),
                        "E-mail duplicado na planilha (já informado na linha " + firstLine + ")."));
                rowOk = false;
            }
        } catch (BusinessRuleException ex) {
            erros.add(new ErroImportacao(row.lineNumber(), "email_institucional", safeVal(row.emailInstitucional()), ex.getMessage()));
            rowOk = false;
        }

        String rawPerfil = row.perfilAcesso() == null ? "" : row.perfilAcesso().trim().toUpperCase(Locale.ROOT);
        if (rawPerfil.isEmpty()) {
            erros.add(new ErroImportacao(row.lineNumber(), "perfil_acesso", "", "Perfil de acesso é obrigatório."));
            rowOk = false;
        } else {
            try {
                perfil = PerfilAcesso.valueOf(rawPerfil);
                if (perfil == PerfilAcesso.ADMINISTRADOR) {
                    erros.add(new ErroImportacao(row.lineNumber(), "perfil_acesso", rawPerfil,
                            "Importação em lote permite apenas ALUNO, DOCENTE ou TECNICO."));
                    rowOk = false;
                }
            } catch (IllegalArgumentException ex) {
                erros.add(new ErroImportacao(row.lineNumber(), "perfil_acesso", rawPerfil,
                        "Perfil inválido. Valores aceitos: ALUNO, DOCENTE, TECNICO."));
                rowOk = false;
            }
        }

        if (row.senha() != null && !row.senha().isBlank() && row.senha().trim().length() < 8) {
            erros.add(new ErroImportacao(row.lineNumber(), "senha", "***",
                    "Quando informada, a senha deve possuir no mínimo 8 caracteres."));
            rowOk = false;
        }

        if (rowOk) {
            validRows.add(new ValidatedRow(
                    row.lineNumber(),
                    nome,
                    matricula,
                    email,
                    perfil,
                    row.senha() == null ? null : row.senha().trim()));
        }
    }

    private String safeVal(String value) {
        return value == null ? "" : value.trim();
    }

    private String generateTemporaryPassword() {
        StringBuilder sb = new StringBuilder(12);
        for (int i = 0; i < 12; i++) {
            sb.append(TEMP_PASS_CHARS.charAt(RANDOM.nextInt(TEMP_PASS_CHARS.length())));
        }
        return sb.toString();
    }

    private record ValidatedRow(
            int lineNumber,
            NomeCompleto nome,
            MatriculaSiape matricula,
            EmailInstitucional email,
            PerfilAcesso perfil,
            String rawPassword) {
    }

    public record ResultadoImportacao(int totalImportados, List<UsuarioResumo> usuarios) {
    }
}
