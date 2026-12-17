package gestiuneit.dao;

import gestiuneit.config.DatabaseConnection;
import gestiuneit.model.Utilizator;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AlocareDAO {

    public record Optiune(int id, String denumire) {
        @Override
        public String toString() {
            return denumire;
        }
    }

    public List<Object[]> obtineAlocari(int idProiect, Utilizator utilizator)
            throws SQLException {

        String sql = """
                SELECT al.id_angajat,
                       a.nume || ' ' || a.prenume AS nume,
                       a.functie, al.rol_in_proiect, al.data_alocare
                FROM alocare al
                JOIN angajat a ON a.id_angajat = al.id_angajat
                WHERE al.id_proiect = ?
                ORDER BY a.nume, a.prenume, al.id_angajat
                """;

        List<Object[]> alocari = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection()) {
            verificaAcces(connection, idProiect, utilizator);

            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, idProiect);

                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        Date data = result.getDate("data_alocare");
                        alocari.add(new Object[]{
                                result.getInt("id_angajat"),
                                result.getString("nume"),
                                result.getString("functie"),
                                result.getString("rol_in_proiect"),
                                data == null ? null : data.toLocalDate()
                        });
                    }
                }
            }
        }
        return alocari;
    }

    public List<Optiune> obtineAngajatiDisponibili(
            int idProiect, Utilizator utilizator) throws SQLException {

        String sql = """
                SELECT a.id_angajat,
                       a.nume || ' ' || a.prenume || ' - ' || a.functie AS descriere
                FROM angajat a
                WHERE NOT EXISTS (
                    SELECT 1 FROM alocare al
                    WHERE al.id_proiect = ?
                      AND al.id_angajat = a.id_angajat
                )
                ORDER BY a.nume, a.prenume, a.id_angajat
                """;

        List<Optiune> angajati = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection()) {
            verificaAcces(connection, idProiect, utilizator);

            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, idProiect);

                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        angajati.add(new Optiune(
                                result.getInt("id_angajat"),
                                result.getString("descriere")
                        ));
                    }
                }
            }
        }
        return angajati;
    }

    public void adaugaAlocare(int idProiect, int idAngajat,
                              String rolProiect, LocalDate dataAlocare,
                              Utilizator utilizator) throws SQLException {

        if (idAngajat <= 0) {
            throw new IllegalArgumentException("Selecteaza un angajat.");
        }
        if (rolProiect == null || rolProiect.isBlank()
                || rolProiect.trim().length() > 50) {
            throw new IllegalArgumentException(
                    "Rolul in proiect trebuie sa contina intre 1 si 50 de caractere.");
        }
        if (dataAlocare == null) {
            throw new IllegalArgumentException("Introdu data alocarii.");
        }

        String sql = """
                INSERT INTO alocare (
                    id_angajat, id_proiect, rol_in_proiect, data_alocare
                ) VALUES (?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            verificaAcces(connection, idProiect, utilizator);

            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, idAngajat);
                statement.setInt(2, idProiect);
                statement.setString(3, rolProiect.trim());
                statement.setDate(4, Date.valueOf(dataAlocare));
                statement.executeUpdate();
            }
        }
    }

    public boolean eliminaAlocare(int idProiect, int idAngajat,
                                  Utilizator utilizator) throws SQLException {

        if (idAngajat <= 0) {
            throw new IllegalArgumentException("Selecteaza un angajat alocat.");
        }

        String sql = """
                DELETE FROM alocare
                WHERE id_proiect = ? AND id_angajat = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            verificaAcces(connection, idProiect, utilizator);

            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, idProiect);
                statement.setInt(2, idAngajat);
                return statement.executeUpdate() == 1;
            }
        }
    }

    private void verificaAcces(Connection connection, int idProiect,
                               Utilizator utilizator) throws SQLException {

        if (idProiect <= 0 || utilizator == null
                || utilizator.getIdUtilizator() <= 0) {
            throw new IllegalArgumentException("Proiect sau utilizator invalid.");
        }

        String sql = """
                SELECT 1
                FROM proiect p
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE p.id_proiect = ?
                  AND p.stare IN ('planificat', 'in_lucru')
                  AND (
                      u.id_rol = 1
                      OR (u.id_rol = 2 AND u.id_angajat = p.id_manager)
                  )
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, utilizator.getIdUtilizator());
            statement.setInt(2, idProiect);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException(
                            "Nu ai dreptul sa gestionezi alocarile acestui proiect "
                                    + "sau proiectul nu mai este activ.");
                }
            }
        }
    }
}