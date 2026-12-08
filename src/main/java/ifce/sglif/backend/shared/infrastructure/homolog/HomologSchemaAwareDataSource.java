package ifce.sglif.backend.shared.infrastructure.homolog;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.springframework.jdbc.datasource.DelegatingDataSource;

public class HomologSchemaAwareDataSource extends DelegatingDataSource {

    public static final String PUBLIC_SCHEMA = "public";
    public static final String HOMOLOG_SCHEMA = "homolog";

    public HomologSchemaAwareDataSource(DataSource targetDataSource) {
        super(targetDataSource);
    }

    @Override
    public Connection getConnection() throws SQLException {
        Connection connection = super.getConnection();
        applySchema(connection);
        return connection;
    }

    @Override
    public Connection getConnection(String username, String password) throws SQLException {
        Connection connection = super.getConnection(username, password);
        applySchema(connection);
        return connection;
    }

    private void applySchema(Connection connection) throws SQLException {
        String desired = HomologContextHolder.isHomolog() ? HOMOLOG_SCHEMA : PUBLIC_SCHEMA;
        if (!desired.equals(connection.getSchema())) {
            connection.setSchema(desired);
        }
    }
}
