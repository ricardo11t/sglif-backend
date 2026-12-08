package ifce.sglif.backend.shared.application;

public interface NotificacaoPort {

    void notificarUsuarioCadastrado(UsuarioCadastradoEvent event);

    void notificarDocenteVinculado(DocenteVinculadoEvent event);
}
