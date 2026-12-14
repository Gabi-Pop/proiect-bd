package gestiuneit.dao;

import gestiuneit.config.DatabaseConnection;
import gestiuneit.model.Angajat;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class AngajatDAO {

    // Reprezentam un departament in lista de selectie
    public static class DepartamentOptiune {
        private final int idDepartament;
        private final String denumire;

        public DepartamentOptiune(int idDepartament, String denumire) {
            this.idDepartament = idDepartament;
            this.denumire = denumire;
        }

        public int getIdDepartament() {
            return idDepartament;
        }

        @Override
        public String toString() {
            return denumire;
        }
    }

    public List<Object[]> obtineAngajati() throws SQLException {

        String sql = """
                SELECT a.id_angajat, a.nume, a.prenume, a.functie,
                       d.denumire AS departament, a.email,
                       CASE WHEN u.id_utilizator IS NOT NULL
                            THEN 'Creat' ELSE 'Fara cont' END AS cont
                FROM angajat a
                JOIN departament d ON d.id_departament = a.id_departament
                LEFT JOIN utilizator u ON u.id_angajat = a.id_angajat
                ORDER BY a.nume, a.prenume
                """;

        List<Object[]> angajati = new ArrayList<>();

        // Citim angajatii impreuna cu departamentele si conturile
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                angajati.add(new Object[]{
                        result.getInt("id_angajat"),
                        result.getString("nume"),
                        result.getString("prenume"),
                        result.getString("functie"),
                        result.getString("departament"),
                        result.getString("email"),
                        result.getString("cont")
                });
            }
        }

        return angajati;
    }

    public List<DepartamentOptiune> obtineDepartamente() throws SQLException {

        String sql = "SELECT id_departament, denumire FROM departament ORDER BY denumire";
        List<DepartamentOptiune> departamente = new ArrayList<>();

        // Incarcam toate departamentele, inclusiv cele fara angajati
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                departamente.add(new DepartamentOptiune(
                        result.getInt("id_departament"),
                        result.getString("denumire")
                ));
            }
        }

        return departamente;
    }

    public Angajat obtineAngajatDupaId(int idAngajat) throws SQLException {

        String sql = """
                SELECT id_angajat, nume, prenume, email, telefon,
                       functie, data_angajarii, id_departament
                FROM angajat
                WHERE id_angajat = ?
                """;

        // Cautam un singur angajat dupa identificator
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, idAngajat);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    Angajat angajat = new Angajat();
                    angajat.setIdAngajat(result.getInt("id_angajat"));
                    angajat.setNume(result.getString("nume"));
                    angajat.setPrenume(result.getString("prenume"));
                    angajat.setEmail(result.getString("email"));
                    angajat.setTelefon(result.getString("telefon"));
                    angajat.setFunctie(result.getString("functie"));
                    angajat.setDataAngajarii(
                            result.getDate("data_angajarii").toLocalDate()
                    );
                    angajat.setIdDepartament(result.getInt("id_departament"));
                    return angajat;
                }
            }
        }

        return null;
    }

    public void adaugaAngajat(Angajat angajat) throws SQLException {

        String sql = """
                INSERT INTO angajat
                    (nume, prenume, email, telefon, functie, data_angajarii, id_departament)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        // Salvam noul angajat in baza de date
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            seteazaDateAngajat(statement, angajat);
            statement.executeUpdate();
        }
    }

    public boolean modificaAngajat(Angajat angajat) throws SQLException {

        String sql = """
                UPDATE angajat
                SET nume = ?, prenume = ?, email = ?, telefon = ?,
                    functie = ?, data_angajarii = ?, id_departament = ?
                WHERE id_angajat = ?
                """;

        // Actualizam angajatul selectat
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            seteazaDateAngajat(statement, angajat);
            statement.setInt(8, angajat.getIdAngajat());
            return statement.executeUpdate() == 1;
        }
    }

    public boolean stergeAngajat(int idAngajat) throws SQLException {

        String sql = """
                DELETE FROM angajat a
                WHERE a.id_angajat = ?
                  AND NOT EXISTS (SELECT 1 FROM utilizator u
                                  WHERE u.id_angajat = a.id_angajat)
                  AND NOT EXISTS (SELECT 1 FROM proiect p
                                  WHERE p.id_manager = a.id_angajat)
                  AND NOT EXISTS (SELECT 1 FROM alocare al
                                  WHERE al.id_angajat = a.id_angajat)
                  AND NOT EXISTS (SELECT 1 FROM sarcina s
                                  WHERE s.id_angajat = a.id_angajat)
                  AND NOT EXISTS (SELECT 1 FROM pontaj po
                                  WHERE po.id_angajat = a.id_angajat)
                  AND NOT EXISTS (SELECT 1 FROM problema_tehnica pt
                                  WHERE pt.id_angajat = a.id_angajat)
                """;

        // Nu stergem angajatii care au conturi sau activitati asociate
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, idAngajat);
            return statement.executeUpdate() == 1;
        }
    }

    private void seteazaDateAngajat(PreparedStatement statement, Angajat angajat)
            throws SQLException {

        // Pregatim valorile folosite de INSERT si UPDATE
        statement.setString(1, angajat.getNume());
        statement.setString(2, angajat.getPrenume());
        statement.setString(3, angajat.getEmail());

        if (angajat.getTelefon() == null || angajat.getTelefon().isBlank()) {
            statement.setNull(4, Types.VARCHAR);
        } else {
            statement.setString(4, angajat.getTelefon());
        }

        statement.setString(5, angajat.getFunctie());
        statement.setDate(6, Date.valueOf(angajat.getDataAngajarii()));
        statement.setInt(7, angajat.getIdDepartament());
    }
}