package ifce.sglif.backend.shared.application;

public interface EmailSenderPort {

    void enviarCodigoPrimeiroAcesso(String destinatarioEmail, String nomeUsuario, String codigoSeisDigitos, int validadeMinutos);
}
