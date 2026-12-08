package ifce.sglif.backend.usuarios.domain;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import java.util.Objects;

/**
 * Rich domain aggregate representing a SGLIF user and encapsulating state machine DE-04.
 */
public class Usuario {

    private final Long id;
    private NomeCompleto nomeCompleto;
    private MatriculaSiape matriculaSiape;
    private EmailInstitucional emailInstitucional;
    private String senhaHash;
    private PerfilAcesso perfilAcesso;
    private StatusConta statusConta;
    private final Instant dataCadastro;
    private Instant atualizadoEm;
    private Instant excluidoEm;
    private long tokenVersion;

    private Usuario(
            Long id,
            NomeCompleto nomeCompleto,
            MatriculaSiape matriculaSiape,
            EmailInstitucional emailInstitucional,
            String senhaHash,
            PerfilAcesso perfilAcesso,
            StatusConta statusConta,
            Instant dataCadastro,
            Instant atualizadoEm,
            Instant excluidoEm,
            long tokenVersion) {
        this.id = id;
        this.nomeCompleto = Objects.requireNonNull(nomeCompleto);
        this.matriculaSiape = Objects.requireNonNull(matriculaSiape);
        this.emailInstitucional = Objects.requireNonNull(emailInstitucional);
        this.senhaHash = Objects.requireNonNull(senhaHash);
        this.perfilAcesso = Objects.requireNonNull(perfilAcesso);
        this.statusConta = Objects.requireNonNull(statusConta);
        this.dataCadastro = Objects.requireNonNull(dataCadastro);
        this.atualizadoEm = Objects.requireNonNull(atualizadoEm);
        this.excluidoEm = excluidoEm;
        this.tokenVersion = tokenVersion;
    }

    public static Usuario criar(
            NomeCompleto nomeCompleto,
            MatriculaSiape matriculaSiape,
            EmailInstitucional emailInstitucional,
            String senhaHash,
            PerfilAcesso perfilAcesso,
            Instant agora) {
        if (senhaHash == null || senhaHash.isBlank()) {
            throw new BusinessRuleException("INVALID_PASSWORD", "Hash de senha não pode ser vazio.");
        }
        Objects.requireNonNull(agora, "agora obrigatório");
        return new Usuario(
                null,
                nomeCompleto,
                matriculaSiape,
                emailInstitucional,
                senhaHash,
                perfilAcesso,
                StatusConta.ATIVO,
                agora,
                agora,
                null,
                0L);
    }

    public static Usuario reconstituir(
            Long id,
            NomeCompleto nomeCompleto,
            MatriculaSiape matriculaSiape,
            EmailInstitucional emailInstitucional,
            String senhaHash,
            PerfilAcesso perfilAcesso,
            StatusConta statusConta,
            Instant dataCadastro,
            Instant atualizadoEm,
            Instant excluidoEm,
            long tokenVersion) {
        return new Usuario(
                id,
                nomeCompleto,
                matriculaSiape,
                emailInstitucional,
                senhaHash,
                perfilAcesso,
                statusConta,
                dataCadastro,
                atualizadoEm,
                excluidoEm,
                tokenVersion);
    }

    public void atualizarDados(
            NomeCompleto nomeCompleto,
            MatriculaSiape matriculaSiape,
            EmailInstitucional emailInstitucional,
            PerfilAcesso perfilAcesso,
            Instant agora) {
        this.nomeCompleto = Objects.requireNonNull(nomeCompleto);
        this.matriculaSiape = Objects.requireNonNull(matriculaSiape);
        this.emailInstitucional = Objects.requireNonNull(emailInstitucional);
        this.perfilAcesso = Objects.requireNonNull(perfilAcesso);
        this.atualizadoEm = Objects.requireNonNull(agora);
    }

    public void ativar(Instant agora) {
        Objects.requireNonNull(agora);
        this.statusConta = StatusConta.ATIVO;
        this.excluidoEm = null;
        this.atualizadoEm = agora;
    }

    public void inativar(Instant agora) {
        Objects.requireNonNull(agora);
        this.statusConta = StatusConta.INATIVO;
        this.excluidoEm = agora;
        this.atualizadoEm = agora;
        this.tokenVersion++;
    }

    public void alterarSenhaHash(String novaSenhaHash, Instant agora) {
        if (novaSenhaHash == null || novaSenhaHash.isBlank()) {
            throw new BusinessRuleException("INVALID_PASSWORD", "Nova senha inválida.");
        }
        this.senhaHash = novaSenhaHash;
        this.atualizadoEm = Objects.requireNonNull(agora);
        this.tokenVersion++;
    }

    public boolean estaAtivo() {
        return this.statusConta == StatusConta.ATIVO;
    }

    public Long getId() {
        return id;
    }

    public NomeCompleto getNomeCompleto() {
        return nomeCompleto;
    }

    public MatriculaSiape getMatriculaSiape() {
        return matriculaSiape;
    }

    public EmailInstitucional getEmailInstitucional() {
        return emailInstitucional;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public PerfilAcesso getPerfilAcesso() {
        return perfilAcesso;
    }

    public StatusConta getStatusConta() {
        return statusConta;
    }

    public Instant getDataCadastro() {
        return dataCadastro;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public Instant getExcluidoEm() {
        return excluidoEm;
    }

    public long getTokenVersion() {
        return tokenVersion;
    }
}
