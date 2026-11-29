package com.gestionstock.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Database {
    private static final Logger LOG = LoggerFactory.getLogger(Database.class);
    private static final HikariDataSource SOURCE = createSource();
    private Database() {}
    private static HikariDataSource createSource() {
        var config = new HikariConfig();
        String host = AppConfig.get("DB_HOST", "localhost");
        String port = AppConfig.get("MSSQL_PORT", "1440");
        String database = AppConfig.get("DB_NAME", "GestionStock");
        String username = AppConfig.get("DB_USER", AppConfig.get("APP_DB_USER", "gestionstock_app"));
        String password = AppConfig.get("DB_PASSWORD", AppConfig.get("APP_DB_PASSWORD", ""));
        config.setJdbcUrl("jdbc:sqlserver://" + host + ":" + port + ";databaseName=" + database + ";encrypt=true;trustServerCertificate=true;loginTimeout=5");
        config.setUsername(username);
        config.setPassword(password);
        config.setMaximumPoolSize(Integer.parseInt(AppConfig.get("DB_POOL_SIZE", "8")));
        config.setMinimumIdle(1); config.setPoolName("GestionStockPool");
        LOG.info("Connexion SQL Server configurée vers {}:{}/{} avec l'utilisateur {}", host, port, database, username);
        return new HikariDataSource(config);
    }
    public static Connection connection() throws SQLException { return SOURCE.getConnection(); }
    public static void close() { SOURCE.close(); }
}
