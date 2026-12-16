package gestiuneit.dao;

import gestiuneit.config.DatabaseConnection;
import gestiuneit.model.Utilizator;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import gestiuneit.model.Client;

public class UtilizatorDAO {

    public record Optiune(int id, String denumire) {
        @Override
        public String toString() {
            return denumire;
        }
    }

    public record DetaliiCont(
            int idUtilizator,
            String username,
            int idRol,
            Integer idAngajat,
            Integer idClient,
            String asociatCu
    ) {}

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
                    return new Utilizator(
                            result.getInt("id_utilizator"),
                            result.getString("username"),
                            result.getString("parola_hash"),
                            result.getInt("id_rol"),
                            (Integer) result.getObject("id_angajat"),
                            (Integer) result.getObject("id_client")
                    );
                }
            }
        }

        return null;
    }

    public List<Object[]> obtineUtilizatori() throws SQLException {

        String sql = """
                SELECT
                    u.id_utilizator,
                    u.username,
                    r.denumire AS rol,
                    CASE
                        WHEN u.id_angajat IS NOT NULL THEN 'Angajat'
                        ELSE 'Client'
                    END AS tip_cont,
                    CASE
                        WHEN u.id_angajat IS NOT NULL
                            THEN a.nume || ' ' || a.prenume
                        ELSE c.denumire
                    END AS asociat_cu
                FROM utilizator u
                JOIN rol r ON r.id_rol = u.id_rol
                LEFT JOIN angajat a ON a.id_angajat = u.id_angajat
                LEFT JOIN client c ON c.id_client = u.id_client
                ORDER BY u.username
                """;

        List<Object[]> utilizatori = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            // Citim conturile din baza de date
            while (result.next()) {
                utilizatori.add(new Object[]{
                        result.getInt("id_utilizator"),
                        result.getString("username"),
                        result.getString("rol"),
                        result.getString("tip_cont"),
                        result.getString("asociat_cu")
                });
            }
        }

        return utilizatori;
    }

    public DetaliiCont obtineDetaliiCont(int idUtilizator) throws SQLException {

        String sql = """
                SELECT
                    u.id_utilizator,
                    u.username,
                    u.id_rol,
                    u.id_angajat,
                    u.id_client,
                    CASE
                        WHEN u.id_angajat IS NOT NULL
                            THEN a.nume || ' ' || a.prenume
                        ELSE c.denumire
                    END AS asociat_cu
                FROM utilizator u
                LEFT JOIN angajat a ON a.id_angajat = u.id_angajat
                LEFT JOIN client c ON c.id_client = u.id_client
                WHERE u.id_utilizator = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, idUtilizator);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return new DetaliiCont(
                            result.getInt("id_utilizator"),
                            result.getString("username"),
                            result.getInt("id_rol"),
                            (Integer) result.getObject("id_angajat"),
                            (Integer) result.getObject("id_client"),
                            result.getString("asociat_cu")
                    );
                }
            }
        }

        return null;
    }

    public List<Optiune> obtineAngajatiFaraCont() throws SQLException {

        String sql = """
                SELECT a.id_angajat, a.nume, a.prenume
                FROM angajat a
                WHERE NOT EXISTS (
                    SELECT 1
                    FROM utilizator u
                    WHERE u.id_angajat = a.id_angajat
                )
                ORDER BY a.nume, a.prenume
                """;

        List<Optiune> angajati = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            // Citim angajatii fara cont
            while (result.next()) {
                int id = result.getInt("id_angajat");
                String nume = result.getString("nume") + " "
                        + result.getString("prenume") + " (ID " + id + ")";
                angajati.add(new Optiune(id, nume));
            }
        }

        return angajati;
    }

    public List<Optiune> obtineClientiFaraCont() throws SQLException {

        String sql = """
                SELECT c.id_client, c.denumire
                FROM client c
                WHERE NOT EXISTS (
                    SELECT 1
                    FROM utilizator u
                    WHERE u.id_client = c.id_client
                )
                ORDER BY c.denumire
                """;

        List<Optiune> clienti = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            // Citim clientii fara cont
            while (result.next()) {
                int id = result.getInt("id_client");
                String denumire = result.getString("denumire")
                        + " (ID " + id + ")";
                clienti.add(new Optiune(id, denumire));
            }
        }

        return clienti;
    }

    public List<Optiune> obtineRoluriDisponibile() throws SQLException {

        String sql = """
                SELECT id_rol, denumire
                FROM rol
                WHERE id_rol IN (1, 2, 3, 4)
                ORDER BY id_rol
                """;

        List<Optiune> roluri = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                roluri.add(new Optiune(
                        result.getInt("id_rol"),
                        result.getString("denumire")
                ));
            }
        }

        return roluri;
    }

    public List<Optiune> obtineRoluriAngajat() throws SQLException {
        return obtineRoluri(false);
    }

    public List<Optiune> obtineRoluriClient() throws SQLException {
        return obtineRoluri(true);
    }

    private List<Optiune> obtineRoluri(boolean pentruClient) throws SQLException {

        String sql = """
                SELECT id_rol, denumire
                FROM rol
                WHERE (? = TRUE AND id_rol = 4)
                   OR (? = FALSE AND id_rol IN (1, 2, 3))
                ORDER BY id_rol
                """;

        List<Optiune> roluri = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setBoolean(1, pentruClient);
            statement.setBoolean(2, pentruClient);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    roluri.add(new Optiune(
                            result.getInt("id_rol"),
                            result.getString("denumire")
                    ));
                }
            }
        }

        return roluri;
    }

    public boolean existaUsername(String username) throws SQLException {
        return existaUsernamePentruAltCont(username, -1);
    }

    public boolean existaUsernamePentruAltCont(
            String username, int idExclus
    ) throws SQLException {

        String sql = """
                SELECT 1
                FROM utilizator
                WHERE LOWER(username) = LOWER(?)
                  AND id_utilizator <> ?
                LIMIT 1
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);
            statement.setInt(2, idExclus);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    public void creeazaContAngajat(
            int idAngajat,
            String username,
            int idRol,
            String parolaHash
    ) throws SQLException {

        if (idRol < 1 || idRol > 3) {
            throw new IllegalArgumentException("Rol invalid pentru angajat.");
        }

        String sql = """
                INSERT INTO utilizator (
                    username, parola_hash, id_rol, id_angajat
                )
                VALUES (?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            // Salvam noul cont
            statement.setString(1, username);
            statement.setString(2, parolaHash);
            statement.setInt(3, idRol);
            statement.setInt(4, idAngajat);
            statement.executeUpdate();
        }
    }

    public void creeazaContClient(
            int idClient,
            String username,
            String parolaHash
    ) throws SQLException {

        if (idClient <= 0) {
            throw new IllegalArgumentException("Client invalid.");
        }

        String sql = """
                INSERT INTO utilizator (
                    username, parola_hash, id_rol, id_client
                )
                VALUES (?, ?, 4, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            // Asociem contul cu firma clienta
            statement.setString(1, username);
            statement.setString(2, parolaHash);
            statement.setInt(3, idClient);
            statement.executeUpdate();
        }
    }

    public boolean modificaCont(
            int idUtilizator, String username, int idRol
    ) throws SQLException {

        // Verificam rolul in functie de tipul contului
        DetaliiCont cont = obtineDetaliiCont(idUtilizator);
        if (cont == null) {
            return false;
        }

        boolean esteClient = cont.idClient() != null;
        if ((esteClient && idRol != 4)
                || (!esteClient && (idRol < 1 || idRol > 3))) {
            throw new IllegalArgumentException("Rol invalid pentru acest cont.");
        }

        String sql = """
                UPDATE utilizator
                SET username = ?, id_rol = ?
                WHERE id_utilizator = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);
            statement.setInt(2, idRol);
            statement.setInt(3, idUtilizator);

            // Actualizam username-ul si rolul
            return statement.executeUpdate() > 0;
        }
    }

    public boolean reseteazaParola(
            int idUtilizator, String parolaHash
    ) throws SQLException {

        String sql = """
                UPDATE utilizator
                SET parola_hash = ?
                WHERE id_utilizator = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, parolaHash);
            statement.setInt(2, idUtilizator);
            return statement.executeUpdate() > 0;
        }
    }

    public boolean clientAreProiectePlanificateSauInLucru(
            int idUtilizator
    ) throws SQLException {

        String sql = """
                SELECT EXISTS (
                    SELECT 1
                    FROM utilizator u
                    JOIN proiect p ON p.id_client = u.id_client
                    WHERE u.id_utilizator = ?
                      AND p.stare IN ('planificat', 'in_lucru')
                )
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, idUtilizator);

            try (ResultSet result = statement.executeQuery()) {
                return result.next() && result.getBoolean(1);
            }
        }
    }

    public boolean stergeCont(
            int idUtilizator, int idAdministrator
    ) throws SQLException {

        if (idUtilizator == idAdministrator) {
            return false;
        }

        // Protejam conturile clientilor cu proiecte neinchise
        String sql = """
                DELETE FROM utilizator u
                WHERE u.id_utilizator = ?
                  AND u.id_utilizator <> ?
                  AND (
                      u.id_client IS NULL
                      OR NOT EXISTS (
                          SELECT 1
                          FROM proiect p
                          WHERE p.id_client = u.id_client
                            AND p.stare IN ('planificat', 'in_lucru')
                      )
                  )
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, idUtilizator);
            statement.setInt(2, idAdministrator);
            return statement.executeUpdate() > 0;
        }
    }


    public void inregistreazaClientNou(
            Client client,
            String username,
            String parolaHash
    ) throws SQLException {

        // Verificam daca firma exista deja
        String sqlVerificaFirma = """
            SELECT 1
            FROM client
            WHERE LOWER(TRIM(denumire)) = LOWER(TRIM(?))
               OR LOWER(TRIM(email)) = LOWER(TRIM(?))
            LIMIT 1
            """;

        // Verificam disponibilitatea username-ului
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

                // Evitam inregistrarea unei firme existente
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

                // Verificam username-ul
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

                // Salvam firma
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

                // Cream contul cu rolul Client
                try (PreparedStatement statement =
                             connection.prepareStatement(sqlUtilizator)) {

                    statement.setString(1, username);
                    statement.setString(2, parolaHash);
                    statement.setInt(3, idClient);

                    statement.executeUpdate();
                }

                // Confirmam ambele inserari
                connection.commit();

            } catch (SQLException | RuntimeException e) {

                // Anulam tranzactia in caz de eroare
                connection.rollback();
                throw e;
            }
        }
    }
}
