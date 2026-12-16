package gestiuneit.dao;

import gestiuneit.config.DatabaseConnection;
import gestiuneit.model.Proiect;
import gestiuneit.model.Utilizator;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ProiectDAO {

    public record Optiune(int id, String denumire) {
        @Override
        public String toString() {
            return denumire;
        }
    }

    private record Context(int rol, Integer idAngajat, Integer idClient) {}

    // Regula de vizibilitate pentru fiecare rol
    private static final String SELECT_COMUN = """
            FROM proiect p
            JOIN client c ON c.id_client = p.id_client
            LEFT JOIN angajat a ON a.id_angajat = p.id_manager
            JOIN utilizator u ON u.id_utilizator = ?
            WHERE (
                u.id_rol = 1
                OR (u.id_rol = 2 AND u.id_angajat = p.id_manager
                    AND p.stare NOT IN ('in_asteptare', 'respins'))
                OR (u.id_rol = 3
                    AND p.stare NOT IN ('in_asteptare', 'respins')
                    AND EXISTS (
                        SELECT 1 FROM alocare al
                        WHERE al.id_proiect = p.id_proiect
                          AND al.id_angajat = u.id_angajat
                    ))
                OR (u.id_rol = 4 AND u.id_client = p.id_client)
            )
            """;

    public List<Object[]> obtineProiecte(Utilizator utilizator) throws SQLException {

        String sql = """
                SELECT p.id_proiect, p.denumire, c.denumire AS client,
                       COALESCE(a.nume || ' ' || a.prenume, '-') AS manager,
                       p.data_inceput, p.data_final, p.buget, p.stare
                """ + SELECT_COMUN + " ORDER BY p.id_proiect DESC";

        List<Object[]> proiecte = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, idUtilizator(utilizator));

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    proiecte.add(new Object[]{
                            result.getInt("id_proiect"),
                            result.getString("denumire"),
                            result.getString("client"),
                            result.getString("manager"),
                            dataDinRezultat(result, "data_inceput"),
                            dataDinRezultat(result, "data_final"),
                            result.getBigDecimal("buget"),
                            result.getString("stare")
                    });
                }
            }
        }

        return proiecte;
    }

    public Proiect obtineProiectDupaId(int idProiect, Utilizator utilizator)
            throws SQLException {

        String sql = """
                SELECT p.*, c.denumire AS nume_client,
                       COALESCE(a.nume || ' ' || a.prenume, '-') AS nume_manager
                """ + SELECT_COMUN + " AND p.id_proiect = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, idUtilizator(utilizator));
            statement.setInt(2, idProiect);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }

                Proiect proiect = new Proiect();
                proiect.setIdProiect(result.getInt("id_proiect"));
                proiect.setDenumire(result.getString("denumire"));
                proiect.setDescriere(result.getString("descriere"));
                proiect.setDataInceput(dataDinRezultat(result, "data_inceput"));
                proiect.setDataFinal(dataDinRezultat(result, "data_final"));
                proiect.setBuget(result.getBigDecimal("buget"));
                proiect.setStare(result.getString("stare"));
                proiect.setIdClient(result.getInt("id_client"));
                proiect.setIdManager(result.getObject("id_manager", Integer.class));
                proiect.setDenumireClient(result.getString("nume_client"));
                proiect.setNumeManager(result.getString("nume_manager"));
                proiect.setMotivRespingere(result.getString("motiv_respingere"));

                var solicitare = result.getTimestamp("data_solicitare");
                proiect.setDataSolicitare(solicitare == null
                        ? null : solicitare.toLocalDateTime());

                return proiect;
            }
        }
    }

    public List<Optiune> obtineClienti() throws SQLException {
        String sql = "SELECT id_client, denumire FROM client ORDER BY denumire";
        List<Optiune> clienti = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                clienti.add(new Optiune(
                        result.getInt("id_client"), result.getString("denumire")));
            }
        }
        return clienti;
    }

    public List<Optiune> obtineManageri() throws SQLException {
        String sql = """
                SELECT a.id_angajat, a.nume || ' ' || a.prenume AS nume
                FROM angajat a
                JOIN utilizator u ON u.id_angajat = a.id_angajat
                WHERE u.id_rol = 2
                ORDER BY a.nume, a.prenume
                """;
        List<Optiune> manageri = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                manageri.add(new Optiune(
                        result.getInt("id_angajat"), result.getString("nume")));
            }
        }
        return manageri;
    }

    public int trimiteCerere(Proiect proiect, Utilizator utilizator)
            throws SQLException {

        verificaDate(proiect);
        String sql = """
                INSERT INTO proiect (
                    denumire, descriere, data_inceput, data_final, buget,
                    stare, data_solicitare, motiv_respingere, id_client, id_manager
                )
                VALUES (?, ?, ?, ?, ?, 'in_asteptare', CURRENT_TIMESTAMP, NULL, ?, NULL)
                RETURNING id_proiect
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            Context context = obtineContext(connection, utilizator);
            if (context.rol() != 4 || context.idClient() == null) {
                throw new IllegalArgumentException("Doar clientii pot trimite cereri.");
            }

            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                completeazaDate(statement, proiect);
                statement.setInt(6, context.idClient());

                try (ResultSet result = statement.executeQuery()) {
                    result.next();
                    int id = result.getInt(1);
                    proiect.setIdProiect(id);
                    return id;
                }
            }
        }
    }

    public int creeazaProiectDirect(Proiect proiect, Utilizator utilizator)
            throws SQLException {

        verificaDate(proiect);
        if (proiect.getIdClient() <= 0) {
            throw new IllegalArgumentException("Selecteaza un client.");
        }

        String sql = """
                INSERT INTO proiect (
                    denumire, descriere, data_inceput, data_final, buget,
                    stare, data_solicitare, motiv_respingere, id_client, id_manager
                )
                VALUES (?, ?, ?, ?, ?, 'planificat', NULL, NULL, ?, ?)
                RETURNING id_proiect
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            verificaAdministrator(connection, utilizator);
            verificaManager(connection, proiect.getIdManager());

            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                completeazaDate(statement, proiect);
                statement.setInt(6, proiect.getIdClient());
                statement.setInt(7, proiect.getIdManager());

                try (ResultSet result = statement.executeQuery()) {
                    result.next();
                    int id = result.getInt(1);
                    proiect.setIdProiect(id);
                    return id;
                }
            }
        }
    }

    public boolean aprobaCerere(Proiect proiect, Utilizator utilizator)
            throws SQLException {

        verificaDate(proiect);
        String sql = """
                UPDATE proiect
                SET denumire = ?, descriere = ?, data_inceput = ?,
                    data_final = ?, buget = ?, id_manager = ?,
                    stare = 'planificat', motiv_respingere = NULL
                WHERE id_proiect = ? AND stare = 'in_asteptare'
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            verificaAdministrator(connection, utilizator);
            verificaManager(connection, proiect.getIdManager());

            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                completeazaDate(statement, proiect);
                statement.setInt(6, proiect.getIdManager());
                statement.setInt(7, proiect.getIdProiect());
                return statement.executeUpdate() == 1;
            }
        }
    }

    public boolean respingeCerere(int idProiect, String motiv, Utilizator utilizator)
            throws SQLException {

        String sql = """
                UPDATE proiect
                SET stare = 'respins', motiv_respingere = ?
                WHERE id_proiect = ? AND stare = 'in_asteptare'
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            verificaAdministrator(connection, utilizator);

            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, textSauNull(motiv));
                statement.setInt(2, idProiect);
                return statement.executeUpdate() == 1;
            }
        }
    }

    public boolean anuleazaProiect(int idProiect, Utilizator utilizator)
            throws SQLException {

        String sql = """
                UPDATE proiect SET stare = 'anulat'
                WHERE id_proiect = ? AND stare IN ('planificat', 'in_lucru')
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            verificaAdministrator(connection, utilizator);

            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, idProiect);
                return statement.executeUpdate() == 1;
            }
        }
    }

    public boolean modificaProiect(Proiect proiect, Utilizator utilizator)
            throws SQLException {

        verificaDate(proiect);
        if (!List.of(Proiect.PLANIFICAT, Proiect.IN_LUCRU, Proiect.FINALIZAT)
                .contains(proiect.getStare())) {
            throw new IllegalArgumentException("Stare invalida pentru modificare.");
        }

        String sqlAdmin = """
                UPDATE proiect
                SET denumire = ?, descriere = ?, data_inceput = ?,
                    data_final = ?, buget = ?, stare = ?,
                    id_client = ?, id_manager = ?
                WHERE id_proiect = ? AND stare IN ('planificat', 'in_lucru')
                """;
        String sqlManager = """
                UPDATE proiect
                SET denumire = ?, descriere = ?, data_inceput = ?,
                    data_final = ?, buget = ?, stare = ?
                WHERE id_proiect = ? AND id_manager = ?
                  AND stare IN ('planificat', 'in_lucru')
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            Context context = obtineContext(connection, utilizator);
            if (context.rol() != 1 && context.rol() != 2) {
                throw new IllegalArgumentException("Nu ai dreptul sa modifici proiecte.");
            }

            boolean admin = context.rol() == 1;
            if (admin) {
                if (proiect.getIdClient() <= 0) {
                    throw new IllegalArgumentException("Selecteaza un client.");
                }
                verificaManager(connection, proiect.getIdManager());
            }

            try (PreparedStatement statement = connection.prepareStatement(
                    admin ? sqlAdmin : sqlManager)) {
                completeazaDate(statement, proiect);
                statement.setString(6, proiect.getStare());

                if (admin) {
                    statement.setInt(7, proiect.getIdClient());
                    statement.setInt(8, proiect.getIdManager());
                    statement.setInt(9, proiect.getIdProiect());
                } else {
                    statement.setInt(7, proiect.getIdProiect());
                    statement.setInt(8, context.idAngajat());
                }
                return statement.executeUpdate() == 1;
            }
        }
    }

    private Context obtineContext(Connection connection, Utilizator utilizator)
            throws SQLException {

        String sql = """
                SELECT id_rol, id_angajat, id_client
                FROM utilizator WHERE id_utilizator = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilizator(utilizator));

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException("Contul nu mai exista.");
                }
                return new Context(
                        result.getInt("id_rol"),
                        result.getObject("id_angajat", Integer.class),
                        result.getObject("id_client", Integer.class)
                );
            }
        }
    }

    private void verificaAdministrator(Connection connection, Utilizator utilizator)
            throws SQLException {
        if (obtineContext(connection, utilizator).rol() != 1) {
            throw new IllegalArgumentException("Operatie permisa doar administratorului.");
        }
    }

    private void verificaManager(Connection connection, Integer idManager)
            throws SQLException {

        if (idManager == null || idManager <= 0) {
            throw new IllegalArgumentException("Selecteaza un manager de proiect.");
        }

        String sql = """
                SELECT 1 FROM utilizator
                WHERE id_angajat = ? AND id_rol = 2
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idManager);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException(
                            "Angajatul selectat nu are rol de Project Manager.");
                }
            }
        }
    }

    private void verificaDate(Proiect proiect) {
        if (proiect == null || proiect.getDenumire() == null
                || proiect.getDenumire().isBlank()
                || proiect.getDenumire().trim().length() > 100) {
            throw new IllegalArgumentException("Denumirea trebuie sa aiba 1-100 caractere.");
        }

        LocalDate inceput = proiect.getDataInceput();
        LocalDate finalizare = proiect.getDataFinal();
        if (inceput != null && finalizare != null && finalizare.isBefore(inceput)) {
            throw new IllegalArgumentException("Data finala este inaintea datei de inceput.");
        }

        BigDecimal buget = proiect.getBuget();
        if (buget != null && (buget.signum() < 0
                || buget.compareTo(new BigDecimal("9999999999.99")) > 0
                || buget.stripTrailingZeros().scale() > 2)) {
            throw new IllegalArgumentException("Bugetul trebuie sa fie pozitiv, cu maximum 2 zecimale.");
        }
    }

    private void completeazaDate(PreparedStatement statement, Proiect proiect)
            throws SQLException {
        statement.setString(1, proiect.getDenumire().trim());
        statement.setString(2, textSauNull(proiect.getDescriere()));
        setData(statement, 3, proiect.getDataInceput());
        setData(statement, 4, proiect.getDataFinal());
        if (proiect.getBuget() == null) {
            statement.setNull(5, Types.DECIMAL);
        } else {
            statement.setBigDecimal(5, proiect.getBuget());
        }
    }

    private void setData(PreparedStatement statement, int index, LocalDate data)
            throws SQLException {
        if (data == null) {
            statement.setNull(index, Types.DATE);
        } else {
            statement.setDate(index, Date.valueOf(data));
        }
    }

    private static LocalDate dataDinRezultat(ResultSet result, String coloana)
            throws SQLException {
        Date data = result.getDate(coloana);
        return data == null ? null : data.toLocalDate();
    }

    private static String textSauNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }

    private static int idUtilizator(Utilizator utilizator) {
        if (utilizator == null || utilizator.getIdUtilizator() <= 0) {
            throw new IllegalArgumentException("Utilizator invalid.");
        }
        return utilizator.getIdUtilizator();
    }
}
