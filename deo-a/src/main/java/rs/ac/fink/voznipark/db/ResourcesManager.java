package rs.ac.fink.voznipark.db;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import rs.ac.fink.voznipark.config.Config;
import rs.ac.fink.voznipark.exception.DataAccessException;

import java.sql.Connection;
import java.sql.SQLException;

// mesto gde se dobija konekcija ka bazi (pul konekcija HikariCP)
/*
 * pravilo dela A: jedna poslovna operacija = jedna konekcija = jedna transakcija
 * Konekciju otvara SERVISNI sloj i prosledjuje je svim DAO metodama te operacije,
 * pa svi upiti jedne operacije idu kroz istu transakciju (commit ili rollback zajedno)
 */
public final class ResourcesManager {

    private static final HikariDataSource DATA_SOURCE = createDataSource();

    private ResourcesManager() {
    }

    public static Connection getConnection() throws SQLException {
        return DATA_SOURCE.getConnection();
    }

    // proverava da li je baza odgovarajuca
    public static void checkConnection() {
        try (Connection con = getConnection()) {
            System.out.println("Baza: " + con.getMetaData().getDatabaseProductName()
                    + " " + con.getMetaData().getDatabaseProductVersion());
        } catch (SQLException e) {
            throw new DataAccessException("Ne mogu da se povezem na bazu: " + e.getMessage(), e);
        }
    }

    public static void close() {
        DATA_SOURCE.close();
    }

    private static HikariDataSource createDataSource() {
        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl(Config.get("db.url"));
        cfg.setUsername(Config.get("db.user"));
        cfg.setPassword(Config.get("db.password"));
        cfg.setMaximumPoolSize(Integer.parseInt(Config.get("db.pool.size")));
        cfg.setPoolName("vozni-park-pool");
        return new HikariDataSource(cfg);
    }
}
