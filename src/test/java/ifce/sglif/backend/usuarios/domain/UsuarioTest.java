package ifce.sglif.backend.usuarios.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class UsuarioTest {

    private static final Instant T0 = Instant.parse("2026-12-07T10:00:00Z");
    private static final Instant T1 = Instant.parse("2026-12-07T11:00:00Z");
    private static final Instant T2 = Instant.parse("2026-12-07T12:00:00Z");
    private static final List<String> DOMAINS = List.of("ifce.edu.br", "aluno.ifce.edu.br");

    @Test
    void criarIniciaAtivoComTokenVersionZeroEExecutaCicloDe04() {
        Usuario usuario = Usuario.criar(
                new NomeCompleto("  Maria   da Silva  "),
                new MatriculaSiape(" SIAPE123 "),
                EmailInstitucional.of(" MARIA.SILVA@IFCE.EDU.BR ", DOMAINS),
                "$2a$12$hashedpassword",
                PerfilAcesso.DOCENTE,
                T0);

        assertThat(usuario.estaAtivo()).isTrue();
        assertThat(usuario.getStatusConta()).isEqualTo(StatusConta.ATIVO);
        assertThat(usuario.getTokenVersion()).isZero();
        assertThat(usuario.getExcluidoEm()).isNull();
        assertThat(usuario.getNomeCompleto().valor()).isEqualTo("Maria da Silva");
        assertThat(usuario.getMatriculaSiape().valor()).isEqualTo("SIAPE123");
        assertThat(usuario.getEmailInstitucional().valor()).isEqualTo("maria.silva@ifce.edu.br");

        usuario.inativar(T1);
        assertThat(usuario.estaAtivo()).isFalse();
        assertThat(usuario.getStatusConta()).isEqualTo(StatusConta.INATIVO);
        assertThat(usuario.getExcluidoEm()).isEqualTo(T1);
        assertThat(usuario.getTokenVersion()).isEqualTo(1L);

        usuario.ativar(T2);
        assertThat(usuario.estaAtivo()).isTrue();
        assertThat(usuario.getStatusConta()).isEqualTo(StatusConta.ATIVO);
        assertThat(usuario.getExcluidoEm()).isNull();
        assertThat(usuario.getAtualizadoEm()).isEqualTo(T2);
    }

    @Test
    void alterarSenhaHashIncrementaTokenVersionERejeitaHashVazio() {
        Usuario usuario = Usuario.criar(
                new NomeCompleto("João Técnico"),
                new MatriculaSiape("TEC001"),
                EmailInstitucional.of("joao.tec@campus.ifce.edu.br", DOMAINS),
                "$2a$12$hash1",
                PerfilAcesso.TECNICO,
                T0);

        usuario.alterarSenhaHash("$2a$12$hash2", T1);
        assertThat(usuario.getSenhaHash()).isEqualTo("$2a$12$hash2");
        assertThat(usuario.getTokenVersion()).isEqualTo(1L);

        assertThatThrownBy(() -> usuario.alterarSenhaHash("  ", T2))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("code")
                .isEqualTo("INVALID_PASSWORD");
    }

    @Test
    void valueObjectsValidamDominioMatriculaENome() {
        assertThatThrownBy(() -> EmailInstitucional.of("user@gmail.com", DOMAINS))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("code")
                .isEqualTo("INVALID_EMAIL_DOMAIN");

        assertThatThrownBy(() -> EmailInstitucional.of("invalido", DOMAINS))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("code")
                .isEqualTo("INVALID_EMAIL");

        assertThatThrownBy(() -> new MatriculaSiape("AB"))
                .isInstanceOf(BusinessRuleException.class);

        assertThatThrownBy(() -> new MatriculaSiape("123 456"))
                .isInstanceOf(BusinessRuleException.class);

        assertThatThrownBy(() -> new NomeCompleto("A"))
                .isInstanceOf(BusinessRuleException.class);
    }
}
