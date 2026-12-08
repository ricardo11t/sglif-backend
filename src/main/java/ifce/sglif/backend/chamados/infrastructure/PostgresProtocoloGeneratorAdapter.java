package ifce.sglif.backend.chamados.infrastructure;

import ifce.sglif.backend.chamados.domain.ProtocoloGeneratorPort;
import java.time.LocalDate;
import java.util.Objects;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class PostgresProtocoloGeneratorAdapter implements ProtocoloGeneratorPort {

    private final JdbcClient jdbcClient;

    public PostgresProtocoloGeneratorAdapter(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public String proximoProtocolo(LocalDate dataReferencia) {
        LocalDate data = Objects.requireNonNull(dataReferencia, "dataReferencia obrigatória");
        Integer seq = jdbcClient.sql("""
                INSERT INTO chamado_protocolo_seq (data_referencia, ultimo_numero)
                VALUES (:dataRef, 1)
                ON CONFLICT (data_referencia)
                DO UPDATE SET ultimo_numero = chamado_protocolo_seq.ultimo_numero + 1
                RETURNING ultimo_numero
                """)
                .param("dataRef", data)
                .query(Integer.class)
                .single();
        return String.format(
                "CHM-%04d%02d%02d-%03d",
                data.getYear(),
                data.getMonthValue(),
                data.getDayOfMonth(),
                seq != null ? seq : 1);
    }
}
