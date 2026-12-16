
package gestiuneit.dao;

import gestiuneit.config.DatabaseConnection;
import gestiuneit.model.Client;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.ArrayList;
import java.util.List;

public class ClientDAO {

    public List<Object[]> obtineClienti() throws SQLException {

        String sql = """
                SELECT c.id_client, c.denumire, c.email, c.telefon,
                       CASE WHEN u.id_utilizator IS NULL
                            THEN 'Fara cont' ELSE 'Creat' END AS cont
                FROM client c
                LEFT JOIN utilizator u ON u.id_client = c.id_client
                ORDER BY c.denumire
                """;

        List<Object[]> clienti = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            // Citim clientii si starea conturilor
            while (result.next()) {

                clienti.add(new Object[]{
                        result.getInt("id_client"),
                        result.getString("denumire"),
                        result.getString("email"),
                        result.getString("telefon") == null
                                ? "-" : result.getString("telefon"),
                        result.getString("cont")
                });
            }
        }

        return clienti;
    }

    public Client obtineClientDupaId(int idClient) throws SQLException {

        String sql = """
                SELECT id_client, denumire, email, telefon, adresa
                FROM client
                WHERE id_client = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, idClient);

            try (ResultSet result = statement.executeQuery()) {

                if (!result.next()) {
                    return null;
                }

                Client client = new Client();

                client.setIdClient(result.getInt("id_client"));
                client.setDenumire(result.getString("denumire"));
                client.setEmail(result.getString("email"));
                client.setTelefon(result.getString("telefon"));
                client.setAdresa(result.getString("adresa"));

                return client;
            }
        }
    }

    public void adaugaClient(Client client) throws SQLException {

        String sql = """
                INSERT INTO client (denumire, email, telefon, adresa)
                VALUES (?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            completeazaDate(statement, client);
            statement.executeUpdate();
        }
    }

    public boolean modificaClient(Client client) throws SQLException {

        String sql = """
                UPDATE client
                SET denumire = ?, email = ?, telefon = ?, adresa = ?
                WHERE id_client = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            completeazaDate(statement, client);
            statement.setInt(5, client.getIdClient());

            return statement.executeUpdate() == 1;
        }
    }

    private void completeazaDate(
            PreparedStatement statement,
            Client client
    ) throws SQLException {

        statement.setString(1, client.getDenumire());
        statement.setString(2, client.getEmail());
        statement.setString(3, client.getTelefon());
        statement.setString(4, client.getAdresa());
    }

    public String motivBlocareStergere(int idClient) throws SQLException {

        String sql = """
                SELECT CASE
                    WHEN EXISTS (
                        SELECT 1 FROM proiect
                        WHERE id_client = ?
                          AND stare IN ('planificat', 'in_lucru')
                    ) THEN 'Clientul are proiecte planificate sau in lucru.'
                    WHEN EXISTS (
                        SELECT 1 FROM proiect WHERE id_client = ?
                    ) THEN 'Clientul are proiecte asociate si nu poate fi sters.'
                    WHEN EXISTS (
                        SELECT 1 FROM problema_tehnica WHERE id_client = ?
                    ) THEN 'Clientul are probleme tehnice asociate.'
                    WHEN EXISTS (
                        SELECT 1 FROM utilizator WHERE id_client = ?
                    ) THEN 'Clientul are un cont. Sterge mai intai contul din Utilizatori.'
                    ELSE NULL
                END AS motiv
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            for (int i = 1; i <= 4; i++) {
                statement.setInt(i, idClient);
            }

            try (ResultSet result = statement.executeQuery()) {
                return result.next()
                        ? result.getString("motiv")
                        : null;
            }
        }
    }

    public boolean stergeClient(int idClient) throws SQLException {

        // Verificam relatiile inainte de stergere
        String sql = """
                DELETE FROM client c
                WHERE c.id_client = ?
                  AND NOT EXISTS (
                      SELECT 1 FROM proiect p
                      WHERE p.id_client = c.id_client
                  )
                  AND NOT EXISTS (
                      SELECT 1 FROM problema_tehnica pt
                      WHERE pt.id_client = c.id_client
                  )
                  AND NOT EXISTS (
                      SELECT 1 FROM utilizator u
                      WHERE u.id_client = c.id_client
                  )
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, idClient);

            return statement.executeUpdate() == 1;
        }
    }

    public void inregistreazaClientNou(
            Client client,
            String username,
            String parolaHash
    ) throws SQLException {

        String sqlVerificaFirma = """
                SELECT 1
                FROM client
                WHERE LOWER(TRIM(denumire)) = LOWER(TRIM(?))
                   OR LOWER(TRIM(email)) = LOWER(TRIM(?))
                LIMIT 1
                """;

        String sqlVerificaUsername = """
                SELECT 1
                FROM utilizator
                WHERE LOWER(username) = LOWER(?)
                LIMIT 1
                """;

        String sqlClient = """
                INSERT INTO client (
                    denumire, email, telefon, adresa
                )
                VALUES (?, ?, ?, ?)
                RETURNING id_client
                """;

        String sqlUtilizator = """
                INSERT INTO utilizator (
                    username, parola_hash, id_rol, id_client
                )
                VALUES (?, ?, 4, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {

            // Incepem tranzactia
            connection.setAutoCommit(false);

            try {

                // Verificam daca firma exista deja
                try (PreparedStatement statement =
                             connection.prepareStatement(sqlVerificaFirma)) {

                    statement.setString(1, client.getDenumire());
                    statement.setString(2, client.getEmail());

                    try (ResultSet result = statement.executeQuery()) {

                        if (result.next()) {

                            throw new IllegalArgumentException(
                                    "Firma sau adresa de email exista deja. "
                                            + "Contacteaza administratorul "
                                            + "pentru crearea contului."
                            );
                        }
                    }
                }

                // Verificam disponibilitatea username-ului
                try (PreparedStatement statement =
                             connection.prepareStatement(sqlVerificaUsername)) {

                    statement.setString(1, username);

                    try (ResultSet result = statement.executeQuery()) {

                        if (result.next()) {

                            throw new IllegalArgumentException(
                                    "Acest username este deja folosit!"
                            );
                        }
                    }
                }

                int idClient;

                // Inregistram firma
                try (PreparedStatement statement =
                             connection.prepareStatement(sqlClient)) {

                    statement.setString(1, client.getDenumire());
                    statement.setString(2, client.getEmail());
                    statement.setString(3, client.getTelefon());
                    statement.setString(4, client.getAdresa());

                    try (ResultSet result = statement.executeQuery()) {

                        if (!result.next()) {

                            throw new SQLException(
                                    "Clientul nu a putut fi creat."
                            );
                        }

                        idClient = result.getInt("id_client");
                    }
                }

                // Cream contul asociat clientului
                try (PreparedStatement statement =
                             connection.prepareStatement(sqlUtilizator)) {

                    statement.setString(1, username);
                    statement.setString(2, parolaHash);
                    statement.setInt(3, idClient);

                    statement.executeUpdate();
                }

                // Confirmam tranzactia
                connection.commit();

            } catch (SQLException | RuntimeException e) {

                // Anulam modificarile in caz de eroare
                try {
                    connection.rollback();
                } catch (SQLException eroareRollback) {
                    e.addSuppressed(eroareRollback);
                }

                throw e;
            }
        }
    }
}