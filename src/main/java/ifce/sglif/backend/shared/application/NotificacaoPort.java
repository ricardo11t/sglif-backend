package ifce.sglif.backend.shared.application;

public interface NotificacaoPort {

    void notificarUsuarioCadastrado(UsuarioCadastradoEvent event);

    void notificarDocenteVinculado(DocenteVinculadoEvent event);

    void notificarDocenteChamadoAberto(ChamadoAbertoComDocenteEvent event);

    void notificarAdminFaltaPeca(OrdemServicoAguardandoPecaEvent event);
}
