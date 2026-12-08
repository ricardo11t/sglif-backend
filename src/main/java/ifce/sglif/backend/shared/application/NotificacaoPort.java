package ifce.sglif.backend.shared.application;

public interface NotificacaoPort {

    void notificarUsuarioCadastrado(UsuarioCadastradoEvent event);

    void notificarDocenteVinculado(DocenteVinculadoEvent event);

    void notificarDocenteChamadoAberto(ChamadoAbertoComDocenteEvent event);

    void notificarAdminFaltaPeca(OrdemServicoAguardandoPecaEvent event);

    void notificarSolicitacaoAcesso(SolicitacaoAcessoCriadaEvent event);

    void notificarDecisaoSolicitacaoAcesso(SolicitacaoAcessoDecididaEvent event);
}
