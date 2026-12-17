package gestiuneit.dao;

import gestiuneit.config.DatabaseConnection;
import gestiuneit.model.ProblemaTehnica;
import gestiuneit.model.Utilizator;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class ProblemaTehnicaDAO {

    public record Optiune(int id, String denumire) {
        @Override
        public String toString() { return denumire; }
    }

    // Problemele sunt vizibile in functie de rol.
    private static final String ACCES_CITIRE = """
            (u.id_rol = 1
             OR (u.id_rol = 2 AND u.id_angajat = p.id_manager)
             OR (u.id_rol = 3 AND u.id_angajat = pt.id_angajat)
             OR (u.id_rol = 4 AND u.id_client = p.id_client))
            """;

    private static final String ACCES_GESTIONARE = """
            (u.id_rol = 1 OR (u.id_rol = 2 AND u.id_angajat = p.id_manager))
            """;

    // Permitem raportarea erorilor si dupa finalizarea proiectului.
    private static final String STARI_PROIECT =
            "('planificat', 'in_lucru', 'finalizat')";

    private static final String SELECT_COMUN = """
            SELECT pt.id_problema, pt.titlu, pt.descriere, pt.stare,
                   pt.data_raportare, pt.data_rezolvare, pt.id_client,
                   pt.id_proiect, pt.id_angajat,
                   p.denumire AS denumire_proiect,
                   p.stare AS stare_proiect,
                   c.denumire AS denumire_client,
                   COALESCE(a.nume || ' ' || a.prenume, '-') AS nume_responsabil
            FROM problema_tehnica pt
            JOIN proiect p ON p.id_proiect = pt.id_proiect
            JOIN client c ON c.id_client = pt.id_client
            LEFT JOIN angajat a ON a.id_angajat = pt.id_angajat
            JOIN utilizator u ON u.id_utilizator = ?
            WHERE """ + ACCES_CITIRE;

    public List<Object[]> obtineProbleme(Utilizator utilizator) throws SQLException {
        List<Object[]> probleme = new ArrayList<>();
        String sql = SELECT_COMUN + " ORDER BY pt.id_problema DESC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilizator(utilizator));
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    ProblemaTehnica p = citesteProblema(result);
                    probleme.add(new Object[]{
                            p.getIdProblema(), p.getDenumireProiect(),
                            p.getTitlu(), p.getDenumireClient(),
                            p.getNumeResponsabil(), p.getDataRaportare(),
                            p.getStare(), p.getIdAngajat(),
                            p.getStareProiect(), p.getDescriere()
                    });
                }
            }
        }
        return probleme;
    }

    public ProblemaTehnica obtineProblemaDupaId(int idProblema, Utilizator utilizator)
            throws SQLException {
        String sql = SELECT_COMUN + " AND pt.id_problema = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilizator(utilizator));
            statement.setInt(2, idProblema);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? citesteProblema(result) : null;
            }
        }
    }

    public List<Optiune> obtineProiecteDisponibile(Utilizator utilizator)
            throws SQLException {
        String sql = """
                SELECT p.id_proiect, p.denumire
                FROM proiect p
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE p.stare IN """ + STARI_PROIECT + """
                  AND (u.id_rol = 1
                       OR (u.id_rol = 2 AND u.id_angajat = p.id_manager)
                       OR (u.id_rol = 4 AND u.id_client = p.id_client))
                ORDER BY p.denumire, p.id_proiect
                """;
        List<Optiune> proiecte = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilizator(utilizator));
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    proiecte.add(new Optiune(result.getInt("id_proiect"),
                            result.getString("denumire")));
                }
            }
        }
        return proiecte;
    }

    public List<Optiune> obtineAngajatiAlocati(int idProiect, Utilizator utilizator)
            throws SQLException {
        String sql = """
                SELECT a.id_angajat,
                       a.nume || ' ' || a.prenume AS nume
                FROM alocare al
                JOIN angajat a ON a.id_angajat = al.id_angajat
                JOIN proiect p ON p.id_proiect = al.id_proiect
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE p.id_proiect = ?
                  AND p.stare IN """ + STARI_PROIECT + """
                  AND """ + ACCES_GESTIONARE + """
                ORDER BY a.nume, a.prenume
                """;
        List<Optiune> angajati = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUtilizator(utilizator));
            statement.setInt(2, idProiect);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    angajati.add(new Optiune(result.getInt("id_angajat"),
                            result.getString("nume")));
                }
            }
        }
        return angajati;
    }

    public int adaugaProblema(ProblemaTehnica problema, Utilizator utilizator)
            throws SQLException {
        verificaDate(problema);

        String sql = """
                INSERT INTO problema_tehnica (
                    titlu, descriere, stare, data_raportare,
                    data_rezolvare, id_client, id_proiect, id_angajat
                )
                SELECT ?, ?, 'deschisa', CURRENT_DATE, NULL,
                       p.id_client, p.id_proiect, ?
                FROM proiect p
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE p.id_proiect = ?
                  AND p.stare IN """ + STARI_PROIECT + """
                  AND (u.id_rol = 1
                       OR (u.id_rol = 2 AND u.id_angajat = p.id_manager)
                       OR (u.id_rol = 4 AND u.id_client = p.id_client))
                  AND ( ? = 0 OR (
                      u.id_rol IN (1, 2) AND EXISTS (
                          SELECT 1 FROM alocare al
                          WHERE al.id_proiect = p.id_proiect
                            AND al.id_angajat = ?
                      )
                  ))
                RETURNING id_problema
                """;

        int idResponsabil = idSauZero(problema.getIdAngajat());
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, problema.getTitlu().trim());
            statement.setString(2, problema.getDescriere().trim());
            seteazaAngajat(statement, 3, problema.getIdAngajat());
            statement.setInt(4, idUtilizator(utilizator));
            statement.setInt(5, problema.getIdProiect());
            statement.setInt(6, idResponsabil);
            statement.setInt(7, idResponsabil);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException(
                            "Nu ai acces la proiect sau responsabilul nu este alocat acestuia.");
                }
                int id = result.getInt(1);
                problema.setIdProblema(id);
                return id;
            }
        }
    }

    public boolean modificaProblema(ProblemaTehnica problema, Utilizator utilizator)
            throws SQLException {
        verificaDate(problema);
        verificaStare(problema.getStare());
        if (problema.getIdProblema() <= 0) {
            throw new IllegalArgumentException("Problema tehnica invalida.");
        }
        if (!ProblemaTehnica.DESCHISA.equals(problema.getStare())
                && idSauZero(problema.getIdAngajat()) == 0) {
            throw new IllegalArgumentException(
                    "Atribuie un responsabil inainte sa schimbi starea problemei.");
        }

        String sql = """
                UPDATE problema_tehnica pt
                SET titlu = ?, descriere = ?, stare = ?, id_angajat = ?,
                    data_rezolvare = CASE
                        WHEN ? = 'rezolvata'
                        THEN COALESCE(pt.data_rezolvare, CURRENT_DATE)
                        ELSE NULL
                    END
                WHERE pt.id_problema = ?
                  AND pt.id_proiect = ?
                  AND EXISTS (
                      SELECT 1 FROM proiect p
                      JOIN utilizator u ON u.id_utilizator = ?
                      WHERE p.id_proiect = pt.id_proiect
                        AND p.stare IN """ + STARI_PROIECT + """
                        AND """ + ACCES_GESTIONARE + """
                        AND ( ? = 0 OR EXISTS (
                            SELECT 1 FROM alocare al
                            WHERE al.id_proiect = p.id_proiect
                              AND al.id_angajat = ?
                        ))
                  )
                """;

        int idResponsabil = idSauZero(problema.getIdAngajat());
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, problema.getTitlu().trim());
            statement.setString(2, problema.getDescriere().trim());
            statement.setString(3, problema.getStare());
            seteazaAngajat(statement, 4, problema.getIdAngajat());
            statement.setString(5, problema.getStare());
            statement.setInt(6, problema.getIdProblema());
            statement.setInt(7, problema.getIdProiect());
            statement.setInt(8, idUtilizator(utilizator));
            statement.setInt(9, idResponsabil);
            statement.setInt(10, idResponsabil);
            return statement.executeUpdate() == 1;
        }
    }

    public boolean atribuieResponsabil(int idProblema, Integer idAngajat,
                                       Utilizator utilizator) throws SQLException {
        String sql = """
                UPDATE problema_tehnica pt
                SET id_angajat = ?
                WHERE pt.id_problema = ?
                  AND EXISTS (
                      SELECT 1 FROM proiect p
                      JOIN utilizator u ON u.id_utilizator = ?
                      WHERE p.id_proiect = pt.id_proiect
                        AND p.stare IN """ + STARI_PROIECT + """
                        AND """ + ACCES_GESTIONARE + """
                        AND ( ? = 0 OR EXISTS (
                            SELECT 1 FROM alocare al
                            WHERE al.id_proiect = p.id_proiect
                              AND al.id_angajat = ?
                        ))
                  )
                  AND ( ? <> 0 OR pt.stare = 'deschisa')
                """;
        int id = idSauZero(idAngajat);
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            seteazaAngajat(statement, 1, idAngajat);
            statement.setInt(2, idProblema);
            statement.setInt(3, idUtilizator(utilizator));
            statement.setInt(4, id);
            statement.setInt(5, id);
            statement.setInt(6, id);
            return statement.executeUpdate() == 1;
        }
    }

    public boolean actualizeazaStare(int idProblema, String stare,
                                     Utilizator utilizator) throws SQLException {
        verificaStare(stare);
        String sql = """
                UPDATE problema_tehnica pt
                SET stare = ?,
                    data_rezolvare = CASE
                        WHEN ? = 'rezolvata'
                        THEN COALESCE(pt.data_rezolvare, CURRENT_DATE)
                        ELSE NULL
                    END
                WHERE pt.id_problema = ?
                  AND EXISTS (
                      SELECT 1 FROM proiect p
                      JOIN utilizator u ON u.id_utilizator = ?
                      JOIN alocare al ON al.id_proiect = p.id_proiect
                                      AND al.id_angajat = u.id_angajat
                      WHERE p.id_proiect = pt.id_proiect
                        AND p.stare IN """ + STARI_PROIECT + """
                        AND u.id_rol = 3
                        AND u.id_angajat = pt.id_angajat
                  )
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, stare);
            statement.setString(2, stare);
            statement.setInt(3, idProblema);
            statement.setInt(4, idUtilizator(utilizator));
            return statement.executeUpdate() == 1;
        }
    }

    public boolean stergeProblema(int idProblema, Utilizator utilizator)
            throws SQLException {
        String sql = """
                DELETE FROM problema_tehnica pt
                WHERE pt.id_problema = ?
                  AND EXISTS (
                      SELECT 1 FROM utilizator u
                      WHERE u.id_utilizator = ? AND u.id_rol = 1
                  )
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idProblema);
            statement.setInt(2, idUtilizator(utilizator));
            return statement.executeUpdate() == 1;
        }
    }

    private static ProblemaTehnica citesteProblema(ResultSet r) throws SQLException {
        ProblemaTehnica p = new ProblemaTehnica();
        p.setIdProblema(r.getInt("id_problema"));
        p.setTitlu(r.getString("titlu"));
        p.setDescriere(r.getString("descriere"));
        p.setStare(r.getString("stare"));
        Date dataRaportare = r.getDate("data_raportare");
        Date dataRezolvare = r.getDate("data_rezolvare");
        p.setDataRaportare(dataRaportare == null ? null : dataRaportare.toLocalDate());
        p.setDataRezolvare(dataRezolvare == null ? null : dataRezolvare.toLocalDate());
        p.setIdClient(r.getInt("id_client"));
        p.setIdProiect(r.getInt("id_proiect"));
        int idAngajat = r.getInt("id_angajat");
        p.setIdAngajat(r.wasNull() ? null : idAngajat);
        p.setDenumireProiect(r.getString("denumire_proiect"));
        p.setDenumireClient(r.getString("denumire_client"));
        p.setNumeResponsabil(r.getString("nume_responsabil"));
        p.setStareProiect(r.getString("stare_proiect"));
        return p;
    }

    private static void verificaDate(ProblemaTehnica problema) {
        if (problema == null || problema.getTitlu() == null
                || problema.getTitlu().isBlank()
                || problema.getTitlu().trim().length() > 100) {
            throw new IllegalArgumentException(
                    "Titlul problemei trebuie sa contina intre 1 si 100 de caractere.");
        }
        if (problema.getDescriere() == null || problema.getDescriere().isBlank()) {
            throw new IllegalArgumentException("Completeaza descrierea problemei.");
        }
        if (problema.getIdProiect() <= 0) {
            throw new IllegalArgumentException("Selecteaza proiectul.");
        }
    }

    private static void verificaStare(String stare) {
        if (!List.of(ProblemaTehnica.DESCHISA, ProblemaTehnica.IN_LUCRU,
                ProblemaTehnica.REZOLVATA).contains(stare)) {
            throw new IllegalArgumentException("Stare invalida.");
        }
    }

    private static void seteazaAngajat(PreparedStatement statement, int pozitie,
                                       Integer idAngajat) throws SQLException {
        if (idAngajat == null || idAngajat <= 0) {
            statement.setNull(pozitie, Types.INTEGER);
        } else {
            statement.setInt(pozitie, idAngajat);
        }
    }

    private static int idSauZero(Integer id) {
        return id == null ? 0 : id;
    }

    private static int idUtilizator(Utilizator utilizator) {
        if (utilizator == null || utilizator.getIdUtilizator() <= 0) {
            throw new IllegalArgumentException("Utilizator invalid.");
        }
        return utilizator.getIdUtilizator();
    }
}