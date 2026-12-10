
package gestiuneit.dao;

import gestiuneit.config.DatabaseConnection;
import gestiuneit.model.Utilizator;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UtilizatorDAO {

    public Utilizator cautaDupaUsername(String username) throws SQLException {

        String sql = """
                SELECT id_utilizator, username, parola_hash,
                       id_rol, id_angajat, id_client
                FROM utilizator
                WHERE username = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    Integer idAngajat = (Integer) result.getObject("id_angajat");
                    Integer idClient = (Integer) result.getObject("id_client");

                    return new Utilizator(
                            result.getInt("id_utilizator"),
                            result.getString("username"),
                            result.getString("parola_hash"),
                            result.getInt("id_rol"),
                            idAngajat,
                            idClient
                    );
                }
            }
        }

        return null;
    }
}
