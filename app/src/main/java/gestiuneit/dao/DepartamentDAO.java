
package gestiuneit.dao;

import gestiuneit.config.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DepartamentDAO {

    public List<Object[]> obtineDepartamente() throws SQLException {

        // Selectam departamentele si numarul angajatilor
        String sql = """
                SELECT
                    d.id_departament,
                    d.denumire,
                    COUNT(a.id_angajat) AS nr_angajati
                FROM departament d
                LEFT JOIN angajat a
                    ON a.id_departament = d.id_departament
                GROUP BY d.id_departament, d.denumire
                ORDER BY d.denumire
                """;

        List<Object[]> departamente = new ArrayList<>();

        // Deschidem conexiunea cu baza de date
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            // Citim departamentele
            while (result.next()) {

                Object[] departament = {
                        result.getInt("id_departament"),
                        result.getString("denumire"),
                        result.getInt("nr_angajati")
                };

                departamente.add(departament);
            }
        }

        return departamente;
    }

    public boolean existaDenumire(String denumire, int idExclus)
            throws SQLException {

        // Verificam daca exista deja un departament cu acest nume
        String sql = """
                SELECT COUNT(*)
                FROM departament
                WHERE LOWER(TRIM(denumire)) = LOWER(TRIM(?))
                AND id_departament <> ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, denumire);
            statement.setInt(2, idExclus);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return result.getInt(1) > 0;
                }
            }
        }

        return false;
    }

    public void adaugaDepartament(String denumire) throws SQLException {

        // Pregatim interogarea pentru adaugare
        String sql = """
                INSERT INTO departament (denumire)
                VALUES (?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, denumire);

            // Adaugam departamentul
            statement.executeUpdate();
        }
    }

    public boolean modificaDepartament(int idDepartament, String denumire)
            throws SQLException {

        // Pregatim interogarea pentru modificare
        String sql = """
                UPDATE departament
                SET denumire = ?
                WHERE id_departament = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, denumire);
            statement.setInt(2, idDepartament);

            // Actualizam departamentul
            return statement.executeUpdate() > 0;
        }
    }

    public boolean stergeDepartament(int idDepartament)
            throws SQLException {

        // Stergem doar departamentele fara angajati
        String sql = """
                DELETE FROM departament
                WHERE id_departament = ?
                AND NOT EXISTS (
                    SELECT 1
                    FROM angajat
                    WHERE id_departament = departament.id_departament
                )
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, idDepartament);

            // Returnam daca departamentul a fost sters
            return statement.executeUpdate() > 0;
        }
    }
}