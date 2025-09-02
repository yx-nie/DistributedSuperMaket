package dal;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

public class DBCPDataSource {
    private static DataSource dataSource;
    private static final String DB_HOSTNAME = System.getProperty("DB_HOSTNAME");
    private static final String PORT = System.getProperty("DB_PORT");
    private static final String DATABASE = "SuperMarketDatabase";
    private static final String DB_USERNAME = "alicia";
    private static final String DB_PASSWORD = "199103123220nyx";
    private static final String DB_URL = "jdbc:mysql://127.0.0.1:3306/SuperMarketDatabase";

    public static DataSource createPool() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
        }
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(String.format(DB_URL+"?serverTimezone=America/Toronto&enabledTLSProtocols=TLSv1.2"));
        config.setUsername(DB_USERNAME);
        config.setPassword(DB_PASSWORD);
        config.addDataSourceProperty("cachePrepStms", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmsCacheSqlLimit", "2048");
        config.setMaximumPoolSize(15);

        config.setMaxLifetime(25200000); // 7 hours in milliseconds
        config.setIdleTimeout(25200000);
        try{
            dataSource = new HikariDataSource(config);
        } catch (Exception e) {
            e.printStackTrace();
        }

        return dataSource;
    }

    private DBCPDataSource(){}
    public static Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }
}

