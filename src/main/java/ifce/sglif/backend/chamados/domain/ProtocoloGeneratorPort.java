package ifce.sglif.backend.chamados.domain;

import java.time.LocalDate;

public interface ProtocoloGeneratorPort {

    String proximoProtocolo(LocalDate dataReferencia);
}
