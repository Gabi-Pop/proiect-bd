package gestiuneit.dao;

import gestiuneit.config.DatabaseConnection;
import gestiuneit.model.Utilizator;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class RaportDAO {

    public enum TipRaport {
        PROIECTE("Proiecte"),
        PONTAJ("Pontaj"),
        LIVRABILE("Livrabile"),
        PROBLEME("Probleme tehnice");

        private final String denumire;

        TipRaport(String denumire) {
            this.denumire = denumire;
        }

        @Override
        public String toString() {
            return denumire;
        }
    }

    public record Optiune(int id, String denumire) {
        @Override
        public String toString() {
            return denumire;
        }
    }

    public record Stare(String cod, String denumire) {
        @Override
        public String toString() {
            return denumire;
        }
    }

    public record Filtre(int idProiect, int idAngajat, String stare,
                         LocalDate dataStart, LocalDate dataSfarsit) {
    }

    public record Rezumat(String titlu1, String valoare1,
                          String titlu2, String valoare2,
                          String titlu3, String valoare3) {
    }

    public record Rezultat(String[] coloane, Class<?>[] tipuri,
                           List<Object[]> randuri, Rezumat rezumat) {
    }

    private static final String ACCES = """
            (u.id_rol = 1 OR (u.id_rol = 2 AND u.id_angajat = p.id_manager))
            """;

    public List<Optiune> obtineProiecte(Utilizator utilizator) throws SQLException {
        verificaUtilizator(utilizator);
        String sql = """
                SELECT p.id_proiect, p.denumire
                FROM proiect p
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE """ + ACCES + " ORDER BY p.denumire, p.id_proiect";

        List<Optiune> proiecte = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, utilizator.getIdUtilizator());
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    proiecte.add(new Optiune(rs.getInt(1), rs.getString(2)));
                }
            }
        }
        return proiecte;
    }

    public List<Optiune> obtineAngajatiPontaj(Utilizator utilizator)
            throws SQLException {
        verificaUtilizator(utilizator);
        String sql = """
                SELECT DISTINCT a.id_angajat, a.nume || ' ' || a.prenume AS nume
                FROM pontaj po
                JOIN angajat a ON a.id_angajat = po.id_angajat
                JOIN sarcina s ON s.id_sarcina = po.id_sarcina
                JOIN proiect p ON p.id_proiect = s.id_proiect
                JOIN utilizator u ON u.id_utilizator = ?
                WHERE """ + ACCES + " ORDER BY nume, a.id_angajat";

        List<Optiune> angajati = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, utilizator.getIdUtilizator());
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    angajati.add(new Optiune(rs.getInt(1), rs.getString(2)));
                }
            }
        }
        return angajati;
    }

    public static List<Stare> obtineStari(TipRaport tip) {
        return switch (tip) {
            case PROIECTE -> List.of(
                    new Stare("in_asteptare", "In asteptare"),
                    new Stare("planificat", "Planificat"),
                    new Stare("in_lucru", "In lucru"),
                    new Stare("finalizat", "Finalizat"),
                    new Stare("anulat", "Anulat"),
                    new Stare("respins", "Respins"));
            case LIVRABILE -> List.of(
                    new Stare("in_pregatire", "In pregatire"),
                    new Stare("predat", "Predat"),
                    new Stare("respins", "Respins"));
            case PROBLEME -> List.of(
                    new Stare("deschisa", "Deschisa"),
                    new Stare("in_lucru", "In lucru"),
                    new Stare("rezolvata", "Rezolvata"));
            case PONTAJ -> List.of();
        };
    }

    public static String[] obtineColoane(TipRaport tip) {
        return switch (tip) {
            case PROIECTE -> new String[]{
                    "Proiect", "Client", "Manager", "Stare", "Data inceput",
                    "Termen final", "Buget (RON)"};
            case PONTAJ -> new String[]{
                    "Angajat", "Proiect", "Sarcina", "Data", "Ore", "Descriere"};
            case LIVRABILE -> new String[]{
                    "Proiect", "Livrabil", "Termen", "Data predarii", "Stare"};
            case PROBLEME -> new String[]{
                    "Proiect", "Problema", "Client", "Responsabil",
                    "Data raportarii", "Data rezolvarii", "Stare"};
        };
    }

    public static Class<?>[] obtineTipuri(TipRaport tip) {
        return switch (tip) {
            case PROIECTE -> new Class<?>[]{
                    String.class, String.class, String.class, String.class,
                    LocalDate.class, LocalDate.class, BigDecimal.class};
            case PONTAJ -> new Class<?>[]{
                    String.class, String.class, String.class,
                    LocalDate.class, BigDecimal.class, String.class};
            case LIVRABILE -> new Class<?>[]{
                    String.class, String.class, LocalDate.class,
                    LocalDate.class, String.class};
            case PROBLEME -> new Class<?>[]{
                    String.class, String.class, String.class, String.class,
                    LocalDate.class, LocalDate.class, String.class};
        };
    }

    public Rezultat genereaza(TipRaport tip, Filtre filtre,
                              Utilizator utilizator) throws SQLException {
        verificaUtilizator(utilizator);
        Objects.requireNonNull(tip, "Tip de raport invalid.");
        Objects.requireNonNull(filtre, "Filtre invalide.");

        if (filtre.idProiect() < 0 || filtre.idAngajat() < 0) {
            throw new IllegalArgumentException("Selectie invalida pentru filtre.");
        }
        if (filtre.dataStart() != null && filtre.dataSfarsit() != null
                && filtre.dataStart().isAfter(filtre.dataSfarsit())) {
            throw new IllegalArgumentException(
                    "Data de inceput nu poate fi dupa data de sfarsit.");
        }
        if (filtre.stare() != null && !filtre.stare().isBlank()
                && !obtineStari(tip).stream()
                .anyMatch(s -> s.cod().equals(filtre.stare()))) {
            throw new IllegalArgumentException("Starea selectata este invalida.");
        }
        if (tip != TipRaport.PONTAJ && filtre.idAngajat() != 0) {
            throw new IllegalArgumentException("Filtrul Angajat este disponibil la Pontaj.");
        }

        StringBuilder sql = new StringBuilder(sqlDeBaza(tip));
        List<Object> parametri = new ArrayList<>();
        parametri.add(utilizator.getIdUtilizator());

        if (filtre.idProiect() > 0) {
            sql.append(" AND p.id_proiect = ?");
            parametri.add(filtre.idProiect());
        }
        if (tip == TipRaport.PONTAJ && filtre.idAngajat() > 0) {
            sql.append(" AND po.id_angajat = ?");
            parametri.add(filtre.idAngajat());
        }
        if (tip != TipRaport.PONTAJ
                && filtre.stare() != null && !filtre.stare().isBlank()) {
            sql.append(" AND ").append(coloanaStare(tip)).append(" = ?");
            parametri.add(filtre.stare());
        }

        String coloanaData = coloanaData(tip);
        if (filtre.dataStart() != null) {
            sql.append(" AND ").append(coloanaData).append(" >= ?");
            parametri.add(filtre.dataStart());
        }
        if (filtre.dataSfarsit() != null) {
            sql.append(" AND ").append(coloanaData).append(" <= ?");
            parametri.add(filtre.dataSfarsit());
        }
        sql.append(" ORDER BY ").append(ordine(tip));

        List<Object[]> randuri = new ArrayList<>();
        int finalizate = 0;
        int rezolvate = 0;
        int inPregatire = 0;
        int predate = 0;
        BigDecimal total = BigDecimal.ZERO;
        Set<Integer> angajati = new HashSet<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            seteazaParametri(statement, parametri);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    switch (tip) {
                        case PROIECTE -> {
                            String stare = rs.getString(4);
                            BigDecimal buget = rs.getBigDecimal(7);
                            if (buget != null) total = total.add(buget);
                            if ("finalizat".equals(stare)) finalizate++;
                            randuri.add(new Object[]{
                                    rs.getString(1), rs.getString(2), rs.getString(3),
                                    afiseazaStare(tip, stare), data(rs, 5), data(rs, 6), buget
                            });
                        }
                        case PONTAJ -> {
                            BigDecimal ore = rs.getBigDecimal(5);
                            if (ore != null) total = total.add(ore);
                            angajati.add(rs.getInt(7));
                            randuri.add(new Object[]{
                                    rs.getString(1), rs.getString(2), rs.getString(3),
                                    data(rs, 4), ore, rs.getString(6)
                            });
                        }
                        case LIVRABILE -> {
                            String stare = rs.getString(5);
                            if ("predat".equals(stare)) predate++;
                            if ("in_pregatire".equals(stare)) inPregatire++;
                            randuri.add(new Object[]{
                                    rs.getString(1), rs.getString(2), data(rs, 3),
                                    data(rs, 4), afiseazaStare(tip, stare)
                            });
                        }
                        case PROBLEME -> {
                            String stare = rs.getString(7);
                            if ("rezolvata".equals(stare)) rezolvate++;
                            randuri.add(new Object[]{
                                    rs.getString(1), rs.getString(2), rs.getString(3),
                                    rs.getString(4), data(rs, 5), data(rs, 6),
                                    afiseazaStare(tip, stare)
                            });
                        }
                    }
                }
            }
        }

        int n = randuri.size();
        Rezumat rezumat = switch (tip) {
            case PROIECTE -> new Rezumat(
                    "Proiecte", String.valueOf(n), "Buget total (RON)",
                    total.toPlainString(), "Finalizate", String.valueOf(finalizate));
            case PONTAJ -> new Rezumat(
                    "Inregistrari", String.valueOf(n), "Total ore",
                    total.setScale(2).toPlainString(),
                    "Angajati", String.valueOf(angajati.size()));
            case LIVRABILE -> new Rezumat(
                    "Livrabile", String.valueOf(n), "Predate",
                    String.valueOf(predate), "In pregatire", String.valueOf(inPregatire));
            case PROBLEME -> new Rezumat(
                    "Probleme", String.valueOf(n), "Rezolvate",
                    String.valueOf(rezolvate), "Nerezolvate", String.valueOf(n - rezolvate));
        };
        return new Rezultat(obtineColoane(tip), obtineTipuri(tip), randuri, rezumat);
    }

    private static String sqlDeBaza(TipRaport tip) {
        return switch (tip) {
            case PROIECTE -> """
                    SELECT p.denumire, c.denumire,
                           COALESCE(a.nume || ' ' || a.prenume, '-'),
                           p.stare, p.data_inceput, p.data_final, p.buget
                    FROM proiect p
                    JOIN client c ON c.id_client = p.id_client
                    LEFT JOIN angajat a ON a.id_angajat = p.id_manager
                    JOIN utilizator u ON u.id_utilizator = ?
                    WHERE """ + ACCES;
            case PONTAJ -> """
                    SELECT a.nume || ' ' || a.prenume, p.denumire,
                           s.titlu, po.data_lucru, po.ore_lucrate,
                           po.descriere, po.id_angajat
                    FROM pontaj po
                    JOIN angajat a ON a.id_angajat = po.id_angajat
                    JOIN sarcina s ON s.id_sarcina = po.id_sarcina
                    JOIN proiect p ON p.id_proiect = s.id_proiect
                    JOIN utilizator u ON u.id_utilizator = ?
                    WHERE """ + ACCES;
            case LIVRABILE -> """
                    SELECT p.denumire, l.denumire, l.termen_predare,
                           l.data_predare, l.stare
                    FROM livrabil l
                    JOIN proiect p ON p.id_proiect = l.id_proiect
                    JOIN utilizator u ON u.id_utilizator = ?
                    WHERE """ + ACCES;
            case PROBLEME -> """
                    SELECT p.denumire, pt.titlu, c.denumire,
                           COALESCE(a.nume || ' ' || a.prenume, 'Neatribuit'),
                           pt.data_raportare, pt.data_rezolvare, pt.stare
                    FROM problema_tehnica pt
                    JOIN proiect p ON p.id_proiect = pt.id_proiect
                    JOIN client c ON c.id_client = pt.id_client
                    LEFT JOIN angajat a ON a.id_angajat = pt.id_angajat
                    JOIN utilizator u ON u.id_utilizator = ?
                    WHERE """ + ACCES;
        };
    }

    private static String coloanaStare(TipRaport tip) {
        return switch (tip) {
            case PROIECTE -> "p.stare";
            case LIVRABILE -> "l.stare";
            case PROBLEME -> "pt.stare";
            case PONTAJ -> throw new IllegalArgumentException("Pontajul nu are stare.");
        };
    }

    private static String coloanaData(TipRaport tip) {
        return switch (tip) {
            case PROIECTE -> "p.data_inceput";
            case PONTAJ -> "po.data_lucru";
            case LIVRABILE -> "l.termen_predare";
            case PROBLEME -> "pt.data_raportare";
        };
    }

    private static String ordine(TipRaport tip) {
        return switch (tip) {
            case PROIECTE -> "p.id_proiect DESC";
            case PONTAJ -> "po.data_lucru DESC, po.id_pontaj DESC";
            case LIVRABILE -> "l.id_livrabil DESC";
            case PROBLEME -> "pt.data_raportare DESC, pt.id_problema DESC";
        };
    }

    private static String afiseazaStare(TipRaport tip, String cod) {
        if (cod == null) return "";
        return obtineStari(tip).stream()
                .filter(s -> s.cod().equals(cod))
                .map(Stare::denumire)
                .findFirst().orElse(cod);
    }

    private static LocalDate data(ResultSet rs, int coloana) throws SQLException {
        Date valoare = rs.getDate(coloana);
        return valoare == null ? null : valoare.toLocalDate();
    }

    private static void seteazaParametri(PreparedStatement statement,
                                         List<Object> parametri) throws SQLException {
        for (int i = 0; i < parametri.size(); i++) {
            Object valoare = parametri.get(i);
            int index = i + 1;
            if (valoare instanceof Integer n) {
                statement.setInt(index, n);
            } else if (valoare instanceof LocalDate zi) {
                statement.setDate(index, Date.valueOf(zi));
            } else if (valoare instanceof String s) {
                statement.setString(index, s);
            } else {
                throw new IllegalArgumentException("Parametru de raport invalid.");
            }
        }
    }

    private static void verificaUtilizator(Utilizator utilizator) {
        if (utilizator == null || utilizator.getIdUtilizator() <= 0
                || (utilizator.getIdRol() != 1 && utilizator.getIdRol() != 2)) {
            throw new IllegalArgumentException(
                    "Doar administratorul si managerul pot accesa rapoartele.");
        }
    }
}