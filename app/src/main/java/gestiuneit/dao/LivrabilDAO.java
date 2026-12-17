package gestiuneit.dao;

import gestiuneit.config.DatabaseConnection;
import gestiuneit.model.Livrabil;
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

public class LivrabilDAO {

    public record Optiune(int id, String denumire) {
        @Override
        public String toString() {
            return denumire;
        }
    }

    // Fiecare rol vede doar livrabilele permise.
    private static final String ACCES_CITIRE = """
            (u.id_rol = 1
             OR (u.id_rol = 2 AND u.id_angajat = p.id_manager)
             OR (u.id_rol = 4 AND u.id_client = p.id_client))
            """;

    // Doar administratorul si managerul proiectului pot edita.
    private static final String ACCES_GESTIONARE = """
            (u.id_rol = 1
             OR (u.id_rol = 2 AND u.id_angajat = p.id_manager))
            """;

    public List<Object[]> obtineLivrabile(Utilizator utilizator) throws SQLException {
        String sql = """
                SELECT l.id_livrabil, p.denumire AS proiect,
                       l.denumire, l.termen_predare, l.data_predare,
                       l.stare, p.stare AS stare_proiect
                FROM livrabil l
                JOIN proiect p ON p.id_proiect = l.id_proiect
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE """ + ACCES_CITIRE + " ORDER BY l.id_livrabil DESC";

        List<Object[]> livrabile = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilizator(utilizator));
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    livrabile.add(new Object[]{
                            result.getInt("id_livrabil"),
                            result.getString("proiect"),
                            result.getString("denumire"),
                            citesteData(result, "termen_predare"),
                            citesteData(result, "data_predare"),
                            result.getString("stare"),
                            result.getString("stare_proiect")
                    });
                }
            }
        }
        return livrabile;
    }

    public Livrabil obtineLivrabilDupaId(int idLivrabil, Utilizator utilizator)
            throws SQLException {
        String sql = """
                SELECT l.*, p.denumire AS nume_proiect,
                       p.stare AS stare_proiect
                FROM livrabil l
                JOIN proiect p ON p.id_proiect = l.id_proiect
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE l.id_livrabil = ? AND """ + ACCES_CITIRE;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilizator(utilizator));
            statement.setInt(2, idLivrabil);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return null;

                Livrabil livrabil = new Livrabil();
                livrabil.setIdLivrabil(result.getInt("id_livrabil"));
                livrabil.setDenumire(result.getString("denumire"));
                livrabil.setTermenPredare(citesteData(result, "termen_predare"));
                livrabil.setDataPredare(citesteData(result, "data_predare"));
                livrabil.setStare(result.getString("stare"));
                livrabil.setIdProiect(result.getInt("id_proiect"));
                livrabil.setDenumireProiect(result.getString("nume_proiect"));
                livrabil.setStareProiect(result.getString("stare_proiect"));
                return livrabil;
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
                  AND """ + ACCES_GESTIONARE + " ORDER BY p.denumire, p.id_proiect";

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

    public int adaugaLivrabil(Livrabil livrabil, Utilizator utilizator)
            throws SQLException {
        verificaDate(livrabil);
        String sql = """
                INSERT INTO livrabil (
                    denumire, termen_predare, data_predare, stare, id_proiect
                )
                SELECT ?, ?,
                       CASE WHEN ? = 'predat' THEN CURRENT_DATE ELSE NULL END,
                       ?, ?
                WHERE EXISTS (
                    SELECT 1 FROM proiect p
                    JOIN utilizator u ON u.id_utilizator = ?
                    WHERE p.id_proiect = ?
                      AND p.stare IN ('planificat', 'in_lucru')
                      AND """ + ACCES_GESTIONARE + """
                )
                RETURNING id_livrabil, data_predare
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, livrabil.getDenumire().trim());
            seteazaData(statement, 2, livrabil.getTermenPredare());
            statement.setString(3, livrabil.getStare());
            statement.setString(4, livrabil.getStare());
            statement.setInt(5, livrabil.getIdProiect());
            statement.setInt(6, idUtilizator(utilizator));
            statement.setInt(7, livrabil.getIdProiect());

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException(
                            "Nu ai dreptul sa adaugi livrabile in acest proiect "
                                    + "sau proiectul nu mai este activ.");
                }
                int id = result.getInt("id_livrabil");
                livrabil.setIdLivrabil(id);
                livrabil.setDataPredare(citesteData(result, "data_predare"));
                return id;
            }
        }
    }

    public boolean modificaLivrabil(Livrabil livrabil, Utilizator utilizator)
            throws SQLException {
        verificaDate(livrabil);
        if (livrabil.getIdLivrabil() <= 0) {
            throw new IllegalArgumentException("Livrabil invalid.");
        }

        String sql = """
                UPDATE livrabil l
                SET denumire = ?, termen_predare = ?, stare = ?,
                    data_predare = CASE
                        WHEN ? = 'predat' THEN
                            CASE WHEN l.stare = 'predat'
                                THEN COALESCE(l.data_predare, CURRENT_DATE)
                                ELSE CURRENT_DATE
                            END
                        ELSE NULL
                    END
                WHERE l.id_livrabil = ? AND l.id_proiect = ?
                  AND EXISTS (
                      SELECT 1 FROM proiect p
                      JOIN utilizator u ON u.id_utilizator = ?
                      WHERE p.id_proiect = l.id_proiect
                        AND p.stare IN ('planificat', 'in_lucru')
                        AND """ + ACCES_GESTIONARE + """
                  )
                RETURNING l.data_predare
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, livrabil.getDenumire().trim());
            seteazaData(statement, 2, livrabil.getTermenPredare());
            statement.setString(3, livrabil.getStare());
            statement.setString(4, livrabil.getStare());
            statement.setInt(5, livrabil.getIdLivrabil());
            statement.setInt(6, livrabil.getIdProiect());
            statement.setInt(7, idUtilizator(utilizator));
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return false;
                livrabil.setDataPredare(citesteData(result, "data_predare"));
                return true;
            }
        }
    }

    public boolean stergeLivrabil(int idLivrabil, Utilizator utilizator)
            throws SQLException {
        String sql = """
                DELETE FROM livrabil l
                WHERE l.id_livrabil = ?
                  AND EXISTS (
                      SELECT 1 FROM proiect p
                      JOIN utilizator u ON u.id_utilizator = ?
                      WHERE p.id_proiect = l.id_proiect
                        AND p.stare IN ('planificat', 'in_lucru')
                        AND """ + ACCES_GESTIONARE + """
                  )
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idLivrabil);
            statement.setInt(2, idUtilizator(utilizator));
            return statement.executeUpdate() == 1;
        }
    }

    private static void verificaDate(Livrabil livrabil) {
        if (livrabil == null || livrabil.getDenumire() == null
                || livrabil.getDenumire().isBlank()
                || livrabil.getDenumire().trim().length() > 100) {
            throw new IllegalArgumentException(
                    "Denumirea livrabilului trebuie sa contina intre 1 si 100 de caractere.");
        }
        if (livrabil.getIdProiect() <= 0) {
            throw new IllegalArgumentException("Selecteaza proiectul.");
        }
        if (!List.of(Livrabil.IN_PREGATIRE, Livrabil.PREDAT,
                Livrabil.RESPINS).contains(livrabil.getStare())) {
            throw new IllegalArgumentException("Stare invalida.");
        }
    }

    private static int idUtilizator(Utilizator utilizator) {
        if (utilizator == null || utilizator.getIdUtilizator() <= 0) {
            throw new IllegalArgumentException("Utilizator invalid.");
        }
        return utilizator.getIdUtilizator();
    }

    private static LocalDate citesteData(ResultSet result, String coloana)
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
}