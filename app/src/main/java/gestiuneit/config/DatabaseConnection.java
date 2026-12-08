package gestiuneit.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class DatabaseConnection {

    private static final Properties properties = new Properties();

    static {
        try (FileInputStream input = new FileInputStream("app/db.properties")) {
            properties.load(input);
        } catch (IOException e) {
            throw new RuntimeException(
                    "Nu s-a putut incarca fisierul db.properties!", e
            );
        }
    }

    public static Connection getConnection() throws SQLException {

        String url = properties.getProperty("db.url");
        String user = properties.getProperty("db.user");
        String password = properties.getProperty("db.password");

        return DriverManager.getConnection(url, user, password);
    }
}