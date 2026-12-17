package gestiuneit.dao;

import gestiuneit.config.DatabaseConnection;
import gestiuneit.model.Sarcina;
import gestiuneit.model.Utilizator;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class SarcinaDAO {

    public record Optiune(int id, String denumire) {
        @Override
        public String toString() {
            return denumire;
        }
    }

    // Fiecare utilizator vede doar sarcinile permise.
    private static final String CONDITIE_ACCES = """
            (u.id_rol = 1
             OR (u.id_rol = 2 AND u.id_angajat = p.id_manager)
             OR (u.id_rol = 3 AND u.id_angajat = s.id_angajat))
            """;

    public List<Object[]> obtineSarcini(Utilizator utilizator) throws SQLException {
        String sql = """
                SELECT s.id_sarcina, p.denumire AS proiect, s.titlu,
                       a.nume || ' ' || a.prenume AS angajat,
                       s.prioritate, s.termen, s.stare,
                       s.id_angajat, p.stare AS stare_proiect
                FROM sarcina s
                JOIN proiect p ON p.id_proiect = s.id_proiect
                JOIN angajat a ON a.id_angajat = s.id_angajat
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE """ + CONDITIE_ACCES + " ORDER BY s.id_sarcina DESC";

        List<Object[]> sarcini = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilizator(utilizator));

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    sarcini.add(new Object[]{
                            result.getInt("id_sarcina"),
                            result.getString("proiect"),
                            result.getString("titlu"),
                            result.getString("angajat"),
                            result.getString("prioritate"),
                            dataSauNull(result, "termen"),
                            result.getString("stare"),
                            result.getInt("id_angajat"),
                            result.getString("stare_proiect")
                    });
                }
            }
        }
        return sarcini;
    }

    public Sarcina obtineSarcinaDupaId(int idSarcina, Utilizator utilizator)
            throws SQLException {
        String sql = """
                SELECT s.*, p.denumire AS nume_proiect,
                       p.stare AS stare_proiect,
                       a.nume || ' ' || a.prenume AS nume_angajat
                FROM sarcina s
                JOIN proiect p ON p.id_proiect = s.id_proiect
                JOIN angajat a ON a.id_angajat = s.id_angajat
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE s.id_sarcina = ? AND """ + CONDITIE_ACCES;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilizator(utilizator));
            statement.setInt(2, idSarcina);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return null;

                Sarcina sarcina = new Sarcina();
                sarcina.setIdSarcina(result.getInt("id_sarcina"));
                sarcina.setTitlu(result.getString("titlu"));
                sarcina.setDescriere(result.getString("descriere"));
                sarcina.setPrioritate(result.getString("prioritate"));
                sarcina.setStare(result.getString("stare"));
                sarcina.setDataCreare(dataSauNull(result, "data_creare"));
                sarcina.setTermen(dataSauNull(result, "termen"));
                sarcina.setDataFinalizare(dataSauNull(result, "data_finalizare"));
                sarcina.setIdProiect(result.getInt("id_proiect"));
                sarcina.setIdAngajat(result.getInt("id_angajat"));
                sarcina.setDenumireProiect(result.getString("nume_proiect"));
                sarcina.setNumeAngajat(result.getString("nume_angajat"));
                sarcina.setStareProiect(result.getString("stare_proiect"));
                return sarcina;
            }
        }
    }

    public List<Optiune> obtineProiecteGestionabile(Utilizator utilizator)
            throws SQLException {
        String sql = """
                SELECT p.id_proiect, p.denumire
                FROM proiect p
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE p.stare IN ('planificat', 'in_lucru')
                  AND (u.id_rol = 1
                       OR (u.id_rol = 2 AND u.id_angajat = p.id_manager))
                ORDER BY p.denumire, p.id_proiect
                """;
        List<Optiune> proiecte = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilizator(utilizator));

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    proiecte.add(new Optiune(
                            result.getInt("id_proiect"),
                            result.getString("denumire")
                    ));
                }
            }
        }
        return proiecte;
    }

    public List<Optiune> obtineAngajatiAlocati(int idProiect, Utilizator utilizator)
            throws SQLException {
        String sql = """
                SELECT a.id_angajat,
                       a.nume || ' ' || a.prenume || ' - ' || a.functie AS nume
                FROM alocare al
                JOIN angajat a ON a.id_angajat = al.id_angajat
                JOIN proiect p ON p.id_proiect = al.id_proiect
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE p.id_proiect = ?
                  AND p.stare IN ('planificat', 'in_lucru')
                  AND (u.id_rol = 1
                       OR (u.id_rol = 2 AND u.id_angajat = p.id_manager))
                ORDER BY a.nume, a.prenume
                """;
        List<Optiune> angajati = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilizator(utilizator));
            statement.setInt(2, idProiect);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    angajati.add(new Optiune(
                            result.getInt("id_angajat"),
                            result.getString("nume")
                    ));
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
                FROM sarcina s
                JOIN proiect p ON p.id_proiect = s.id_proiect
                JOIN angajat a ON a.id_angajat = s.id_angajat
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE """ + CONDITIE_ACCES + " ORDER BY nume, a.id_angajat";

        List<Optiune> angajati = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilizator(utilizator));
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    angajati.add(new Optiune(
                            result.getInt("id_angajat"),
                            result.getString("nume")
                    ));
                }
            }
        }
        return angajati;
    }

    public int adaugaSarcina(Sarcina sarcina, Utilizator utilizator)
            throws SQLException {
        verificaDate(sarcina);
        if (sarcina.getTermen() != null
                && sarcina.getTermen().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Termenul unei sarcini noi nu poate fi in trecut.");
        }

        // Verificam proiectul si alocarea direct in inserare.
        String sql = """
                INSERT INTO sarcina (
                    titlu, descriere, prioritate, stare,
                    termen, id_proiect, id_angajat
                )
                SELECT ?, ?, ?, 'deschisa', ?, ?, ?
                WHERE EXISTS (
                    SELECT 1
                    FROM proiect p
                    JOIN utilizator u ON u.id_utilizator = ?
                    WHERE p.id_proiect = ?
                      AND p.stare IN ('planificat', 'in_lucru')
                      AND (u.id_rol = 1 OR
                           (u.id_rol = 2 AND u.id_angajat = p.id_manager))
                )
                AND EXISTS (
                    SELECT 1 FROM alocare al
                    WHERE al.id_proiect = ? AND al.id_angajat = ?
                )
                RETURNING id_sarcina
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, sarcina.getTitlu().trim());
            statement.setString(2, textSauNull(sarcina.getDescriere()));
            statement.setString(3, sarcina.getPrioritate());
            seteazaData(statement, 4, sarcina.getTermen());
            statement.setInt(5, sarcina.getIdProiect());
            statement.setInt(6, sarcina.getIdAngajat());
            statement.setInt(7, idUtilizator(utilizator));
            statement.setInt(8, sarcina.getIdProiect());
            statement.setInt(9, sarcina.getIdProiect());
            statement.setInt(10, sarcina.getIdAngajat());

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException(
                            "Proiectul nu este activ, nu ai drepturi sau angajatul "
                                    + "nu este alocat proiectului.");
                }
                int id = result.getInt(1);
                sarcina.setIdSarcina(id);
                return id;
            }
        }
    }

    public boolean modificaSarcina(Sarcina sarcina, Utilizator utilizator)
            throws SQLException {
        verificaDate(sarcina);
        if (sarcina.getIdSarcina() <= 0) {
            throw new IllegalArgumentException("Sarcina invalida.");
        }
        if (!List.of(Sarcina.DESCHISA, Sarcina.IN_LUCRU,
                Sarcina.REZOLVATA).contains(sarcina.getStare())) {
            throw new IllegalArgumentException("Starea sarcinii nu este valida.");
        }

        String sql = """
                UPDATE sarcina s
                SET titlu = ?, descriere = ?, prioritate = ?,
                    stare = ?, termen = ?, id_angajat = ?,
                    data_finalizare = CASE
                        WHEN ? = 'rezolvata'
                        THEN COALESCE(s.data_finalizare, CURRENT_DATE)
                        ELSE NULL
                    END
                WHERE s.id_sarcina = ? AND s.id_proiect = ?
                  AND EXISTS (
                      SELECT 1 FROM proiect p
                      JOIN utilizator u ON u.id_utilizator = ?
                      WHERE p.id_proiect = s.id_proiect
                        AND p.stare IN ('planificat', 'in_lucru')
                        AND (u.id_rol = 1 OR
                             (u.id_rol = 2 AND u.id_angajat = p.id_manager))
                  )
                  AND EXISTS (
                      SELECT 1 FROM alocare al
                      WHERE al.id_proiect = s.id_proiect
                        AND al.id_angajat = ?
                  )
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, sarcina.getTitlu().trim());
            statement.setString(2, textSauNull(sarcina.getDescriere()));
            statement.setString(3, sarcina.getPrioritate());
            statement.setString(4, sarcina.getStare());
            seteazaData(statement, 5, sarcina.getTermen());
            statement.setInt(6, sarcina.getIdAngajat());
            statement.setString(7, sarcina.getStare());
            statement.setInt(8, sarcina.getIdSarcina());
            statement.setInt(9, sarcina.getIdProiect());
            statement.setInt(10, idUtilizator(utilizator));
            statement.setInt(11, sarcina.getIdAngajat());
            return statement.executeUpdate() == 1;
        }
    }

    public boolean actualizeazaStare(int idSarcina, String stare,
                                     Utilizator utilizator) throws SQLException {
        if (!List.of(Sarcina.DESCHISA, Sarcina.IN_LUCRU,
                Sarcina.REZOLVATA).contains(stare)) {
            throw new IllegalArgumentException("Stare invalida.");
        }

        String sql = """
                UPDATE sarcina s
                SET stare = ?,
                    data_finalizare = CASE
                        WHEN ? = 'rezolvata'
                        THEN COALESCE(s.data_finalizare, CURRENT_DATE)
                        ELSE NULL
                    END
                WHERE s.id_sarcina = ?
                  AND EXISTS (
                      SELECT 1
                      FROM proiect p
                      JOIN utilizator u ON u.id_utilizator = ?
                      JOIN alocare al ON al.id_proiect = p.id_proiect
                          AND al.id_angajat = u.id_angajat
                      WHERE p.id_proiect = s.id_proiect
                        AND p.stare IN ('planificat', 'in_lucru')
                        AND u.id_rol IN (2, 3)
                        AND u.id_angajat = s.id_angajat
                  )
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, stare);
            statement.setString(2, stare);
            statement.setInt(3, idSarcina);
            statement.setInt(4, idUtilizator(utilizator));
            return statement.executeUpdate() == 1;
        }
    }

    public boolean stergeSarcina(int idSarcina, Utilizator utilizator)
            throws SQLException {
        // Nu stergem sarcinile care au pontaje.
        String sql = """
                DELETE FROM sarcina s
                WHERE s.id_sarcina = ?
                  AND NOT EXISTS (
                      SELECT 1 FROM pontaj po
                      WHERE po.id_sarcina = s.id_sarcina
                  )
                  AND EXISTS (
                      SELECT 1 FROM proiect p
                      JOIN utilizator u ON u.id_utilizator = ?
                      WHERE p.id_proiect = s.id_proiect
                        AND p.stare IN ('planificat', 'in_lucru')
                        AND (u.id_rol = 1 OR
                             (u.id_rol = 2 AND u.id_angajat = p.id_manager))
                  )
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idSarcina);
            statement.setInt(2, idUtilizator(utilizator));
            return statement.executeUpdate() == 1;
        }
    }

    public boolean arePontaje(int idSarcina) throws SQLException {
        String sql = "SELECT EXISTS (SELECT 1 FROM pontaj WHERE id_sarcina = ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idSarcina);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() && result.getBoolean(1);
            }
        }
    }

    private static void verificaDate(Sarcina sarcina) {
        if (sarcina == null || sarcina.getTitlu() == null
                || sarcina.getTitlu().isBlank()
                || sarcina.getTitlu().trim().length() > 100) {
            throw new IllegalArgumentException(
                    "Titlul trebuie sa contina intre 1 si 100 de caractere.");
        }
        if (!List.of(Sarcina.SCAZUTA, Sarcina.MEDIE,
                Sarcina.MARE, Sarcina.URGENTA).contains(sarcina.getPrioritate())) {
            throw new IllegalArgumentException("Prioritate invalida.");
        }
        if (sarcina.getIdProiect() <= 0 || sarcina.getIdAngajat() <= 0) {
            throw new IllegalArgumentException("Selecteaza proiectul si angajatul.");
        }
    }

    private static int idUtilizator(Utilizator utilizator) {
        if (utilizator == null || utilizator.getIdUtilizator() <= 0) {
            throw new IllegalArgumentException("Utilizator invalid.");
        }
        return utilizator.getIdUtilizator();
    }

    private static LocalDate dataSauNull(ResultSet result, String coloana)
            throws SQLException {
        Date data = result.getDate(coloana);
        return data == null ? null : data.toLocalDate();
    }

    private static void seteazaData(PreparedStatement statement, int pozitie,
                                    LocalDate data) throws SQLException {
        if (data == null) {
            statement.setNull(pozitie, Types.DATE);
        } else {
            statement.setDate(pozitie, Date.valueOf(data));
        }
    }

    private static String textSauNull(String text) {
        if (text == null || text.isBlank()) return null;
        return text.trim();
    }
}