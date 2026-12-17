package gestiuneit.dao;

import gestiuneit.config.DatabaseConnection;
import gestiuneit.model.Pontaj;
import gestiuneit.model.Utilizator;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PontajDAO {

    public record Optiune(int id, String denumire) {
        @Override
        public String toString() {
            return denumire;
        }
    }

    private static final BigDecimal MAX_ORE_ZI = new BigDecimal("24.00");

    // Fiecare rol vede numai pontajele permise.
    private static final String CONDITIE_ACCES = """
            (u.id_rol = 1
             OR (u.id_rol = 2 AND u.id_angajat = p.id_manager)
             OR (u.id_rol = 3 AND u.id_angajat = po.id_angajat))
            """;

    public List<Object[]> obtinePontaje(Utilizator utilizator) throws SQLException {
        String sql = """
                SELECT po.id_pontaj, a.nume || ' ' || a.prenume AS angajat,
                       p.denumire AS proiect, s.titlu AS sarcina,
                       po.data_lucru, po.ore_lucrate, po.descriere,
                       po.id_angajat, p.stare AS stare_proiect
                FROM pontaj po
                JOIN sarcina s ON s.id_sarcina = po.id_sarcina
                JOIN proiect p ON p.id_proiect = s.id_proiect
                JOIN angajat a ON a.id_angajat = po.id_angajat
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE """ + CONDITIE_ACCES +
                " ORDER BY po.data_lucru DESC, po.id_pontaj DESC";

        List<Object[]> pontaje = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilizator(utilizator));

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    pontaje.add(new Object[]{
                            result.getInt("id_pontaj"),
                            result.getString("angajat"),
                            result.getString("proiect"),
                            result.getString("sarcina"),
                            result.getDate("data_lucru").toLocalDate(),
                            result.getBigDecimal("ore_lucrate"),
                            result.getString("descriere"),
                            result.getInt("id_angajat"),
                            result.getString("stare_proiect")
                    });
                }
            }
        }
        return pontaje;
    }

    public Pontaj obtinePontajDupaId(int idPontaj, Utilizator utilizator)
            throws SQLException {
        String sql = """
                SELECT po.*, a.nume || ' ' || a.prenume AS nume_angajat,
                       p.denumire AS proiect, s.titlu AS sarcina,
                       p.stare AS stare_proiect
                FROM pontaj po
                JOIN sarcina s ON s.id_sarcina = po.id_sarcina
                JOIN proiect p ON p.id_proiect = s.id_proiect
                JOIN angajat a ON a.id_angajat = po.id_angajat
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE po.id_pontaj = ? AND """ + CONDITIE_ACCES;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilizator(utilizator));
            statement.setInt(2, idPontaj);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return null;

                Pontaj pontaj = new Pontaj();
                pontaj.setIdPontaj(result.getInt("id_pontaj"));
                pontaj.setDataLucru(result.getDate("data_lucru").toLocalDate());
                pontaj.setOreLucrate(result.getBigDecimal("ore_lucrate"));
                pontaj.setDescriere(result.getString("descriere"));
                pontaj.setIdSarcina(result.getInt("id_sarcina"));
                pontaj.setIdAngajat(result.getInt("id_angajat"));
                pontaj.setNumeAngajat(result.getString("nume_angajat"));
                pontaj.setDenumireProiect(result.getString("proiect"));
                pontaj.setTitluSarcina(result.getString("sarcina"));
                pontaj.setStareProiect(result.getString("stare_proiect"));
                return pontaj;
            }
        }
    }

    public List<Optiune> obtineAngajatiPentruPontaj(Utilizator utilizator)
            throws SQLException {
        String sql = """
                SELECT DISTINCT a.id_angajat,
                       a.nume || ' ' || a.prenume AS nume
                FROM angajat a
                JOIN sarcina s ON s.id_angajat = a.id_angajat
                JOIN proiect p ON p.id_proiect = s.id_proiect
                JOIN alocare al ON al.id_proiect = p.id_proiect
                               AND al.id_angajat = a.id_angajat
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE p.stare IN ('planificat', 'in_lucru')
                  AND (u.id_rol = 1
                       OR (u.id_rol = 2 AND u.id_angajat = p.id_manager)
                       OR (u.id_rol = 3 AND u.id_angajat = a.id_angajat))
                ORDER BY nume, a.id_angajat
                """;

        List<Optiune> angajati = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilizator(utilizator));
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    angajati.add(new Optiune(
                            result.getInt("id_angajat"), result.getString("nume")));
                }
            }
        }
        return angajati;
    }

    public List<Optiune> obtineAngajatiFiltru(Utilizator utilizator)
            throws SQLException {
        String sql = """
                SELECT DISTINCT a.id_angajat,
                       a.nume || ' ' || a.prenume AS nume
                FROM pontaj po
                JOIN angajat a ON a.id_angajat = po.id_angajat
                JOIN sarcina s ON s.id_sarcina = po.id_sarcina
                JOIN proiect p ON p.id_proiect = s.id_proiect
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE """ + CONDITIE_ACCES + " ORDER BY nume, a.id_angajat";

        List<Optiune> angajati = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilizator(utilizator));
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    angajati.add(new Optiune(
                            result.getInt("id_angajat"), result.getString("nume")));
                }
            }
        }
        return angajati;
    }

    public int obtineIdAngajatAutentificat(Utilizator utilizator)
            throws SQLException {
        String sql = """
                SELECT id_angajat FROM utilizator
                WHERE id_utilizator = ? AND id_rol = 3
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilizator(utilizator));
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || result.getObject(1) == null) {
                    throw new IllegalArgumentException(
                            "Contul nu este asociat unui angajat valid.");
                }
                return result.getInt(1);
            }
        }
    }

    public List<Optiune> obtineSarciniPentruAngajat(int idAngajat,
                                                    Utilizator utilizator)
            throws SQLException {
        String sql = """
                SELECT s.id_sarcina,
                       p.denumire || ' - ' || s.titlu AS denumire
                FROM sarcina s
                JOIN proiect p ON p.id_proiect = s.id_proiect
                JOIN alocare al ON al.id_proiect = p.id_proiect
                               AND al.id_angajat = s.id_angajat
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE s.id_angajat = ?
                  AND p.stare IN ('planificat', 'in_lucru')
                  AND (u.id_rol = 1
                       OR (u.id_rol = 2 AND u.id_angajat = p.id_manager)
                       OR (u.id_rol = 3 AND u.id_angajat = s.id_angajat))
                ORDER BY p.denumire, s.titlu, s.id_sarcina
                """;

        List<Optiune> sarcini = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilizator(utilizator));
            statement.setInt(2, idAngajat);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    sarcini.add(new Optiune(
                            result.getInt("id_sarcina"),
                            result.getString("denumire")));
                }
            }
        }
        return sarcini;
    }

    public int adaugaPontaj(Pontaj pontaj, Utilizator utilizator)
            throws SQLException {
        verificaDate(pontaj);

        String sql = """
                INSERT INTO pontaj (data_lucru, ore_lucrate, descriere,
                                    id_sarcina, id_angajat)
                SELECT ?, ?, ?, s.id_sarcina, s.id_angajat
                FROM sarcina s
                JOIN proiect p ON p.id_proiect = s.id_proiect
                JOIN alocare al ON al.id_proiect = p.id_proiect
                               AND al.id_angajat = s.id_angajat
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE s.id_sarcina = ? AND s.id_angajat = ?
                  AND p.stare IN ('planificat', 'in_lucru')
                  AND (u.id_rol = 1
                       OR (u.id_rol = 2 AND u.id_angajat = p.id_manager)
                       OR (u.id_rol = 3 AND u.id_angajat = s.id_angajat))
                RETURNING id_pontaj
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                // Blocam angajatul ca sa calculam corect orele pe zi.
                blocheazaAngajat(connection, pontaj.getIdAngajat());
                verificaLimitaZi(connection, pontaj, 0);

                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setDate(1, Date.valueOf(pontaj.getDataLucru()));
                    statement.setBigDecimal(2, pontaj.getOreLucrate());
                    statement.setString(3, textSauNull(pontaj.getDescriere()));
                    statement.setInt(4, idUtilizator(utilizator));
                    statement.setInt(5, pontaj.getIdSarcina());
                    statement.setInt(6, pontaj.getIdAngajat());

                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            throw new IllegalArgumentException(
                                    "Nu ai dreptul sa pontezi aceasta sarcina, "
                                            + "sau proiectul nu mai este activ.");
                        }
                        int id = result.getInt(1);
                        connection.commit();
                        pontaj.setIdPontaj(id);
                        return id;
                    }
                }
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public boolean modificaPontaj(Pontaj pontaj, Utilizator utilizator)
            throws SQLException {
        verificaDate(pontaj);
        if (pontaj.getIdPontaj() <= 0) {
            throw new IllegalArgumentException("Pontaj invalid.");
        }

        String verifica = """
                SELECT po.id_angajat, po.id_sarcina
                FROM pontaj po
                JOIN sarcina s ON s.id_sarcina = po.id_sarcina
                JOIN proiect p ON p.id_proiect = s.id_proiect
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE po.id_pontaj = ?
                  AND p.stare IN ('planificat', 'in_lucru')
                  AND """ + CONDITIE_ACCES + " FOR UPDATE OF po";

        String update = """
                UPDATE pontaj
                SET data_lucru = ?, ore_lucrate = ?, descriere = ?
                WHERE id_pontaj = ? AND id_angajat = ? AND id_sarcina = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                // Pastram angajatul si sarcina initiala a pontajului.
                try (PreparedStatement statement = connection.prepareStatement(verifica)) {
                    statement.setInt(1, idUtilizator(utilizator));
                    statement.setInt(2, pontaj.getIdPontaj());
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            connection.rollback();
                            return false;
                        }
                        if (pontaj.getIdAngajat() != result.getInt("id_angajat")
                                || pontaj.getIdSarcina() != result.getInt("id_sarcina")) {
                            throw new IllegalArgumentException(
                                    "Angajatul si sarcina nu pot fi schimbate la modificare.");
                        }
                    }
                }

                blocheazaAngajat(connection, pontaj.getIdAngajat());
                verificaLimitaZi(connection, pontaj, pontaj.getIdPontaj());

                int actualizate;
                try (PreparedStatement statement = connection.prepareStatement(update)) {
                    statement.setDate(1, Date.valueOf(pontaj.getDataLucru()));
                    statement.setBigDecimal(2, pontaj.getOreLucrate());
                    statement.setString(3, textSauNull(pontaj.getDescriere()));
                    statement.setInt(4, pontaj.getIdPontaj());
                    statement.setInt(5, pontaj.getIdAngajat());
                    statement.setInt(6, pontaj.getIdSarcina());
                    actualizate = statement.executeUpdate();
                }
                connection.commit();
                return actualizate == 1;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public boolean stergePontaj(int idPontaj, Utilizator utilizator)
            throws SQLException {
        String sql = """
                DELETE FROM pontaj po
                WHERE po.id_pontaj = ?
                  AND EXISTS (
                      SELECT 1 FROM sarcina s
                      JOIN proiect p ON p.id_proiect = s.id_proiect
                      JOIN utilizator u ON u.id_utilizator = ?
                      WHERE s.id_sarcina = po.id_sarcina
                        AND p.stare IN ('planificat', 'in_lucru')
                        AND (u.id_rol = 1
                             OR (u.id_rol = 2 AND u.id_angajat = p.id_manager)
                             OR (u.id_rol = 3 AND u.id_angajat = po.id_angajat))
                  )
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idPontaj);
            statement.setInt(2, idUtilizator(utilizator));
            return statement.executeUpdate() == 1;
        }
    }

    private static void verificaDate(Pontaj pontaj) {
        if (pontaj == null || pontaj.getIdAngajat() <= 0
                || pontaj.getIdSarcina() <= 0) {
            throw new IllegalArgumentException("Selecteaza angajatul si sarcina.");
        }
        if (pontaj.getDataLucru() == null
                || pontaj.getDataLucru().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Data lucrata trebuie sa fie valida si sa nu fie in viitor.");
        }
        BigDecimal ore = pontaj.getOreLucrate();
        if (ore == null || ore.signum() <= 0 || ore.compareTo(MAX_ORE_ZI) > 0
                || ore.scale() > 2) {
            throw new IllegalArgumentException(
                    "Introdu un numar de ore intre 0.01 si 24, cu cel mult 2 zecimale.");
        }
        if (pontaj.getDescriere() != null
                && pontaj.getDescriere().trim().length() > 200) {
            throw new IllegalArgumentException(
                    "Descrierea poate avea maximum 200 de caractere.");
        }
    }

    private static void blocheazaAngajat(Connection connection, int idAngajat)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id_angajat FROM angajat WHERE id_angajat = ? FOR UPDATE")) {
            statement.setInt(1, idAngajat);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException("Angajatul nu mai exista.");
                }
            }
        }
    }

    private static void verificaLimitaZi(Connection connection, Pontaj pontaj,
                                         int idDeExclus) throws SQLException {
        String sql = """
                SELECT COALESCE(SUM(ore_lucrate), 0) AS total
                FROM pontaj
                WHERE id_angajat = ? AND data_lucru = ? AND id_pontaj <> ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, pontaj.getIdAngajat());
            statement.setDate(2, Date.valueOf(pontaj.getDataLucru()));
            statement.setInt(3, idDeExclus);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    BigDecimal total = result.getBigDecimal("total");
                    if (total.add(pontaj.getOreLucrate()).compareTo(MAX_ORE_ZI) > 0) {
                        throw new IllegalArgumentException(
                                "Angajatul ar depasi 24 de ore cumulate in ziua selectata. "
                                        + "Total existent: " + total + " ore.");
                    }
                }
            }
        }
    }

    private static int idUtilizator(Utilizator utilizator) {
        if (utilizator == null || utilizator.getIdUtilizator() <= 0) {
            throw new IllegalArgumentException("Utilizator invalid.");
        }
        return utilizator.getIdUtilizator();
    }

    private static String textSauNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}