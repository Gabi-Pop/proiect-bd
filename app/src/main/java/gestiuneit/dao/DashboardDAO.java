
package gestiuneit.dao;

import gestiuneit.config.DatabaseConnection;
import gestiuneit.model.Utilizator;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class DashboardDAO {

    public String[] obtineStatistici(Utilizator utilizator)
            throws SQLException {

        // Retinem cele patru valori pentru Dashboard
        String[] statistici = new String[4];

        // Deschidem conexiunea cu baza de date
        try (Connection connection = DatabaseConnection.getConnection()) {

            // Verificam rolul utilizatorului
            switch (utilizator.getIdRol()) {

                case 1: // Administrator

                    // Numarul proiectelor aflate in lucru
                    statistici[0] = executaInterogare(connection,
                            "SELECT COUNT(*) FROM proiect WHERE stare = 'in_lucru'",
                            null);

                    // Numarul total de angajati
                    statistici[1] = executaInterogare(connection,
                            "SELECT COUNT(*) FROM angajat",
                            null);

                    // Numarul sarcinilor nerezolvate
                    statistici[2] = executaInterogare(connection,
                            "SELECT COUNT(*) FROM sarcina WHERE stare <> 'rezolvata'",
                            null);

                    // Numarul problemelor tehnice active
                    statistici[3] = executaInterogare(connection,
                            "SELECT COUNT(*) FROM problema_tehnica WHERE stare <> 'rezolvata'",
                            null);
                    break;

                case 2: // Project Manager

                    Integer idManager = utilizator.getIdAngajat();

                    // Verificam daca utilizatorul este asociat unui angajat
                    if (idManager == null) {
                        throw new IllegalArgumentException(
                                "Managerul nu este asociat unui angajat!"
                        );
                    }

                    // Numarul proiectelor coordonate
                    statistici[0] = executaInterogare(connection,
                            "SELECT COUNT(*) FROM proiect WHERE id_manager = ?",
                            idManager);

                    // Numarul angajatilor din proiectele coordonate
                    statistici[1] = executaInterogare(connection, """
                            SELECT COUNT(DISTINCT a.id_angajat)
                            FROM alocare a
                            JOIN proiect p ON p.id_proiect = a.id_proiect
                            WHERE p.id_manager = ?
                            """, idManager);

                    // Numarul sarcinilor nerezolvate din proiectele coordonate
                    statistici[2] = executaInterogare(connection, """
                            SELECT COUNT(*)
                            FROM sarcina s
                            JOIN proiect p ON p.id_proiect = s.id_proiect
                            WHERE p.id_manager = ?
                            AND s.stare <> 'rezolvata'
                            """, idManager);

                    // Numarul problemelor active din proiectele coordonate
                    statistici[3] = executaInterogare(connection, """
                            SELECT COUNT(*)
                            FROM problema_tehnica pt
                            JOIN proiect p ON p.id_proiect = pt.id_proiect
                            WHERE p.id_manager = ?
                            AND pt.stare <> 'rezolvata'
                            """, idManager);
                    break;

                case 3: // Angajat

                    Integer idAngajat = utilizator.getIdAngajat();

                    // Verificam daca utilizatorul este asociat unui angajat
                    if (idAngajat == null) {
                        throw new IllegalArgumentException(
                                "Utilizatorul nu este asociat unui angajat!"
                        );
                    }

                    // Numarul proiectelor la care este alocat
                    statistici[0] = executaInterogare(connection,
                            "SELECT COUNT(*) FROM alocare WHERE id_angajat = ?",
                            idAngajat);

                    // Numarul sarcinilor nerezolvate ale angajatului
                    statistici[1] = executaInterogare(connection, """
                            SELECT COUNT(*)
                            FROM sarcina
                            WHERE id_angajat = ?
                            AND (stare IS NULL OR stare <> 'rezolvata')
                            """, idAngajat);

                    // Numarul total de ore pontate
                    statistici[2] = executaInterogare(connection, """
                            SELECT COALESCE(SUM(ore_lucrate), 0)
                            FROM pontaj
                            WHERE id_angajat = ?
                            """, idAngajat);

                    // Numarul problemelor tehnice atribuite
                    statistici[3] = executaInterogare(connection, """
                            SELECT COUNT(*)
                            FROM problema_tehnica
                            WHERE id_angajat = ?
                            """, idAngajat);
                    break;

                case 4: // Client

                    Integer idClient = utilizator.getIdClient();

                    // Verificam daca utilizatorul este asociat unui client
                    if (idClient == null) {
                        throw new IllegalArgumentException(
                                "Utilizatorul nu este asociat unui client!"
                        );
                    }

                    // Numarul proiectelor clientului
                    statistici[0] = executaInterogare(connection,
                            "SELECT COUNT(*) FROM proiect WHERE id_client = ?",
                            idClient);

                    // Numarul proiectelor aflate in lucru
                    statistici[1] = executaInterogare(connection, """
                            SELECT COUNT(*)
                            FROM proiect
                            WHERE id_client = ?
                            AND stare = 'in_lucru'
                            """, idClient);

                    // Numarul livrabilelor predate
                    statistici[2] = executaInterogare(connection, """
                            SELECT COUNT(*)
                            FROM livrabil l
                            JOIN proiect p ON p.id_proiect = l.id_proiect
                            WHERE p.id_client = ?
                            AND l.stare = 'predat'
                            """, idClient);

                    // Numarul problemelor active ale clientului
                    statistici[3] = executaInterogare(connection, """
                            SELECT COUNT(*)
                            FROM problema_tehnica
                            WHERE id_client = ?
                            AND (stare IS NULL OR stare <> 'rezolvata')
                            """, idClient);
                    break;

                default:
                    throw new IllegalArgumentException(
                            "Rolul utilizatorului este invalid!"
                    );
            }
        }

        return statistici;
    }

    private String executaInterogare(Connection connection,
                                     String sql, Integer id)
            throws SQLException {

        // Pregatim interogarea SQL
        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            // Setam identificatorul daca interogarea are parametru
            if (id != null) {
                statement.setInt(1, id);
            }

            // Executam interogarea si citim rezultatul
            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    BigDecimal valoare = result.getBigDecimal(1);

                    if (valoare != null) {
                        return valoare.stripTrailingZeros().toPlainString();
                    }
                }
            }
        }

        return "0";
    }

    public List<String[]> obtineActivitatiRecente(Utilizator utilizator)
            throws SQLException {

        // Pregatim interogarea pentru sarcini
        String sqlSarcini = """
                SELECT
                    CASE
                        WHEN s.data_finalizare IS NOT NULL
                        THEN 'Sarcina finalizata: ' || s.titlu
                        ELSE 'Sarcina creata: ' || s.titlu
                    END AS activitate,
                    COALESCE(s.stare, '-') AS stare,
                    COALESCE(s.data_finalizare, s.data_creare) AS data_activitate,
                    1 AS tip,
                    s.id_sarcina AS id_activitate
                FROM sarcina s
                JOIN proiect p ON p.id_proiect = s.id_proiect
                """;

        // Pregatim interogarea pentru probleme tehnice
        String sqlProbleme = """
                SELECT
                    CASE
                        WHEN pt.data_rezolvare IS NOT NULL
                        THEN 'Problema rezolvata: ' || pt.titlu
                        ELSE 'Problema raportata: ' || pt.titlu
                    END AS activitate,
                    COALESCE(pt.stare, '-') AS stare,
                    COALESCE(pt.data_rezolvare, pt.data_raportare) AS data_activitate,
                    2 AS tip,
                    pt.id_problema AS id_activitate
                FROM problema_tehnica pt
                JOIN proiect p ON p.id_proiect = pt.id_proiect
                """;

        // Pregatim interogarea pentru livrabilele predate
        String sqlLivrabile = """
                SELECT
                    'Livrabil predat: ' || l.denumire AS activitate,
                    COALESCE(l.stare, '-') AS stare,
                    l.data_predare AS data_activitate,
                    3 AS tip,
                    l.id_livrabil AS id_activitate
                FROM livrabil l
                JOIN proiect p ON p.id_proiect = l.id_proiect
                """;

        // Retinem interogarile si parametrii necesari
        List<String> interogari = new ArrayList<>();
        List<Integer> parametri = new ArrayList<>();

        // Verificam rolul utilizatorului
        switch (utilizator.getIdRol()) {

            case 1: // Administrator

                // Afisam activitatile din intreaga firma
                interogari.add(sqlSarcini);
                interogari.add(sqlProbleme);
                break;

            case 2: // Project Manager

                Integer idManager = utilizator.getIdAngajat();

                if (idManager == null) {
                    throw new IllegalArgumentException(
                            "Managerul nu este asociat unui angajat!"
                    );
                }

                // Selectam sarcinile din proiectele coordonate
                interogari.add(
                        sqlSarcini + " WHERE p.id_manager = ?"
                );
                parametri.add(idManager);

                // Selectam problemele din proiectele coordonate
                interogari.add(
                        sqlProbleme + " WHERE p.id_manager = ?"
                );
                parametri.add(idManager);
                break;

            case 3: // Angajat

                Integer idAngajat = utilizator.getIdAngajat();

                if (idAngajat == null) {
                    throw new IllegalArgumentException(
                            "Utilizatorul nu este asociat unui angajat!"
                    );
                }

                // Selectam sarcinile atribuite angajatului
                interogari.add(
                        sqlSarcini + " WHERE s.id_angajat = ?"
                );
                parametri.add(idAngajat);

                // Selectam problemele atribuite angajatului
                interogari.add(
                        sqlProbleme + " WHERE pt.id_angajat = ?"
                );
                parametri.add(idAngajat);
                break;

            case 4: // Client

                Integer idClient = utilizator.getIdClient();

                if (idClient == null) {
                    throw new IllegalArgumentException(
                            "Utilizatorul nu este asociat unui client!"
                    );
                }

                // Selectam problemele raportate pentru proiectele clientului
                interogari.add(
                        sqlProbleme +
                                " WHERE pt.id_client = ? AND p.id_client = ?"
                );
                parametri.add(idClient);
                parametri.add(idClient);

                // Selectam livrabilele predate clientului
                interogari.add(
                        sqlLivrabile +
                                " WHERE p.id_client = ? AND l.data_predare IS NOT NULL"
                );
                parametri.add(idClient);
                break;

            default:
                throw new IllegalArgumentException(
                        "Rolul utilizatorului este invalid!"
                );
        }

        // Combinam activitatile si selectam ultimele 10
        String sql = """
                SELECT activitate, stare, data_activitate
                FROM (
                """ +
                String.join("\nUNION ALL\n", interogari) +
                """
                
                ) AS activitati
                WHERE data_activitate IS NOT NULL
                ORDER BY data_activitate DESC, tip DESC, id_activitate DESC
                LIMIT 10
                """;

        List<String[]> activitati = new ArrayList<>();

        // Stabilim formatul datei
        DateTimeFormatter formatData =
                DateTimeFormatter.ofPattern("dd.MM.yyyy");

        // Deschidem conexiunea cu baza de date
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            // Setam parametrii interogarii
            for (int i = 0; i < parametri.size(); i++) {
                statement.setInt(i + 1, parametri.get(i));
            }

            // Executam interogarea
            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    // Citim activitatea si starea
                    String activitate = result.getString("activitate");
                    String stare = result.getString("stare");

                    // Formatam starea pentru afisare
                    stare = stare.replace("_", " ");

                    // Formatam data activitatii
                    String data = result.getDate("data_activitate")
                            .toLocalDate()
                            .format(formatData);

                    // Adaugam activitatea in lista
                    activitati.add(new String[]{
                            activitate,
                            stare,
                            data
                    });
                }
            }
        }

        return activitati;
    }
}