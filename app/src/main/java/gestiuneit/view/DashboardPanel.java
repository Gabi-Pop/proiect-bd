
package gestiuneit.view;

import gestiuneit.dao.DashboardDAO;
import gestiuneit.model.Utilizator;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import java.sql.SQLException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import javax.swing.table.TableColumnModel;

import javax.swing.table.TableRowSorter;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class DashboardPanel {

    // Panourile create in GUI Designer
    private JPanel dashboardPanel;
    private JPanel statisticiPanel;
    private JPanel card1;
    private JPanel card2;
    private JPanel card3;
    private JPanel card4;

    // Etichetele din partea de sus
    private JLabel labelDashboard;
    private JLabel labelBunVenit;

    // Etichetele pentru statistici
    private JLabel labelStat1;
    private JLabel labelStat2;
    private JLabel labelStat3;
    private JLabel labelStat4;

    // Valorile statisticilor
    private JLabel labelValoare1;
    private JLabel labelValoare2;
    private JLabel labelValoare3;
    private JLabel labelValoare4;

    // Tabelul cu activitatile recente
    private JScrollPane scrollActivitati;
    private JTable tabelActivitati;

    public DashboardPanel(Utilizator utilizator) {

        // Afisam mesajul pentru utilizatorul autentificat
        labelBunVenit.setText(
                "Bun venit, " + utilizator.getUsername() + "!"
        );

        // Configuram statisticile in functie de rol
        configureazaStatistici(utilizator.getIdRol());

        // Initializam valorile statisticilor
        labelValoare1.setText("-");
        labelValoare2.setText("-");
        labelValoare3.setText("-");
        labelValoare4.setText("-");

        // Pregatim tabelul pentru activitatile recente
        DefaultTableModel model = new DefaultTableModel(
                new String[]{"Activitate", "Stare", "Data"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabelActivitati.setModel(model);

        // Permitem sortarea activitatilor dupa fiecare coloana
        tabelActivitati.setAutoCreateRowSorter(true);

        // Obtinem obiectul responsabil pentru sortare
        TableRowSorter<?> sorter =
                (TableRowSorter<?>) tabelActivitati.getRowSorter();

        // Stabilim formatul datei
        DateTimeFormatter formatData =
                DateTimeFormatter.ofPattern("dd.MM.yyyy");

        // Sortam datele cronologic, nu alfabetic
        sorter.setComparator(2, (data1, data2) -> {

            LocalDate primaData = LocalDate.parse(
                    data1.toString(), formatData
            );

            LocalDate aDouaData = LocalDate.parse(
                    data2.toString(), formatData
            );

            return primaData.compareTo(aDouaData);
        });

        // Obtinem coloanele tabelului
        TableColumnModel coloane = tabelActivitati.getColumnModel();

        // Stabilim latimea coloanei Stare
        coloane.getColumn(1).setMinWidth(140);
        coloane.getColumn(1).setMaxWidth(140);
        coloane.getColumn(1).setPreferredWidth(140);

        // Stabilim latimea coloanei Data
        coloane.getColumn(2).setMinWidth(125);
        coloane.getColumn(2).setMaxWidth(125);
        coloane.getColumn(2).setPreferredWidth(125);

        // Folosim acelasi font pentru antet si continut
        tabelActivitati.getTableHeader().setFont(
                tabelActivitati.getFont()
        );

        // Incarcam statisticile din baza de date
        incarcaStatistici(utilizator);

        // Incarcam activitatile recente
        incarcaActivitati(utilizator);
    }

    private void configureazaStatistici(int idRol) {

        // Verificam rolul utilizatorului
        switch (idRol) {

            case 1: // Administrator
                labelStat1.setText("Proiecte active");
                labelStat2.setText("Angajati");
                labelStat3.setText("Sarcini nerezolvate");
                labelStat4.setText("Probleme active");
                break;

            case 2: // Project Manager
                labelStat1.setText("Proiecte coordonate");
                labelStat2.setText("Angajati alocati");
                labelStat3.setText("Sarcini nerezolvate");
                labelStat4.setText("Probleme active");
                break;

            case 3: // Angajat
                labelStat1.setText("Proiectele mele");
                labelStat2.setText("Sarcini nerezolvate");
                labelStat3.setText("Ore pontate");
                labelStat4.setText("Probleme atribuite");
                break;

            case 4: // Client
                labelStat1.setText("Proiectele mele");
                labelStat2.setText("Proiecte in lucru");
                labelStat3.setText("Livrabile predate");
                labelStat4.setText("Probleme active");
                break;

            default:
                labelStat1.setText("Proiecte");
                labelStat2.setText("Sarcini");
                labelStat3.setText("Livrabile");
                labelStat4.setText("Probleme");
                break;
        }
    }

    private void incarcaStatistici(Utilizator utilizator) {

        // Cream obiectul pentru accesarea bazei de date
        DashboardDAO dashboardDAO = new DashboardDAO();

        try {

            // Obtinem statisticile pentru utilizatorul autentificat
            String[] statistici = dashboardDAO.obtineStatistici(utilizator);

            // Actualizam valorile statisticilor
            labelValoare1.setText(statistici[0]);
            labelValoare2.setText(statistici[1]);
            labelValoare4.setText(statistici[3]);

            // Afisam orele si minutele pentru angajat
            if (utilizator.getIdRol() == 3) {
                labelValoare3.setText(formateazaOre(statistici[2]));
            } else {
                labelValoare3.setText(statistici[2]);
            }

        } catch (SQLException | IllegalArgumentException e) {

            // Afisam un mesaj daca statisticile nu pot fi incarcate
            JOptionPane.showMessageDialog(
                    dashboardPanel,
                    "Nu s-au putut incarca statisticile!\n" + e.getMessage(),
                    "Eroare",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private String formateazaOre(String oreZecimale) {

        // Transformam orele zecimale in minute
        BigDecimal totalMinuteDecimal = new BigDecimal(oreZecimale)
                .multiply(BigDecimal.valueOf(60))
                .setScale(0, RoundingMode.HALF_UP);

        long totalMinute = totalMinuteDecimal.longValue();

        // Calculam orele si minutele
        long ore = totalMinute / 60;
        long minute = totalMinute % 60;

        // Returnam timpul intr-un format usor de citit
        return ore + " h " + minute + " min";
    }

    private void incarcaActivitati(Utilizator utilizator) {

        // Cream obiectul pentru accesarea bazei de date
        DashboardDAO dashboardDAO = new DashboardDAO();

        try {

            // Obtinem activitatile utilizatorului autentificat
            List<String[]> activitati =
                    dashboardDAO.obtineActivitatiRecente(utilizator);

            // Obtinem modelul tabelului
            DefaultTableModel model =
                    (DefaultTableModel) tabelActivitati.getModel();

            // Eliminam datele afisate anterior
            model.setRowCount(0);

            // Adaugam activitatile in tabel
            for (String[] activitate : activitati) {
                model.addRow(activitate);
            }

        } catch (SQLException | IllegalArgumentException e) {

            // Afisam un mesaj daca activitatile nu pot fi incarcate
            JOptionPane.showMessageDialog(
                    dashboardPanel,
                    "Nu s-au putut incarca activitatile!\n" + e.getMessage(),
                    "Eroare",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // Returnam panoul pentru a-l afisa in MainWindow
    public JPanel getDashboardPanel() {
        return dashboardPanel;
    }
}