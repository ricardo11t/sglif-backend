package ifce.sglif.backend.inventario.infrastructure;

import ifce.sglif.backend.inventario.domain.TagInternaGeneratorPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class PostgresTagInternaGeneratorAdapter implements TagInternaGeneratorPort {

    private final JdbcClient jdbcClient;

    public PostgresTagInternaGeneratorAdapter(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public String gerarProximaTag() {
        Long nextVal = jdbcClient.sql("SELECT nextval('seq_equipamento_tag_interna')")
                .query(Long.class)
                .single();
        return String.format("SGLIF-TAG-%06d", nextVal != null ? nextVal : 1L);
    }
}
