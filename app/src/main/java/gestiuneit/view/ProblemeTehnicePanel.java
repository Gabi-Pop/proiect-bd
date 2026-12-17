package gestiuneit.view;

import gestiuneit.dao.ProblemaTehnicaDAO;
import gestiuneit.model.ProblemaTehnica;
import gestiuneit.model.Utilizator;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.Window;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class ProblemeTehnicePanel {

    // Componentele create in GUI Designer
    private JPanel problemeTehnicePanel;
    private JLabel labelTitlu;
    private JLabel labelSubtitlu;
    private JPanel filtrePanel;
    private JTextField textCautare;
    private JLabel labelStare;
    private JComboBox<String> comboStare;
    private JPanel actiuniPanel;
    private JButton buttonAdauga;
    private JButton buttonModifica;
    private JButton buttonAtribuie;
    private JButton buttonSterge;
    private JButton buttonDetalii;
    private JButton buttonReimprospatare;
    private JScrollPane scrollProbleme;
    private JTable tabelProbleme;

    private final ProblemaTehnicaDAO problemaDAO = new ProblemaTehnicaDAO();
    private final Utilizator utilizator;
    private final DefaultTableModel model;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final boolean administrator;
    private final boolean manager;
    private final boolean angajat;
    private final boolean client;

    public ProblemeTehnicePanel(Utilizator utilizator) {
        this.utilizator = Objects.requireNonNull(utilizator);
        int rol = utilizator.getIdRol();
        administrator = rol == 1;
        manager = rol == 2;
        angajat = rol == 3;
        client = rol == 4;

        if (!administrator && !manager && !angajat && !client) {
            throw new IllegalArgumentException("Nu ai acces la Probleme Tehnice.");
        }

        model = new DefaultTableModel(new String[]{
                "ID", "Proiect", "Problema", "Client", "Responsabil",
                "Data raportarii", "Stare", "ID responsabil", "Stare proiect", "Descriere"
        }, 0) {
            @Override
            public boolean isCellEditable(int rand, int coloana) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int coloana) {
                return switch (coloana) {
                    case 0, 7 -> Integer.class;
                    case 5 -> LocalDate.class;
                    default -> String.class;
                };
            }
        };

        tabelProbleme.setModel(model);
        tabelProbleme.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelProbleme.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        // Ascundem valorile folosite doar in logica aplicatiei.
        tabelProbleme.removeColumn(tabelProbleme.getColumnModel().getColumn(9));
        tabelProbleme.removeColumn(tabelProbleme.getColumnModel().getColumn(8));
        tabelProbleme.removeColumn(tabelProbleme.getColumnModel().getColumn(7));
        tabelProbleme.removeColumn(tabelProbleme.getColumnModel().getColumn(0));

        sorter = new TableRowSorter<>(model);
        tabelProbleme.setRowSorter(sorter);
        tabelProbleme.getTableHeader().setFont(tabelProbleme.getFont());

        configureazaButoane();
        configureazaFiltre();
        configureazaActiuni();
        incarcaProbleme();
    }

    public JPanel getProblemeTehnicePanel() {
        return problemeTehnicePanel;
    }

    private void configureazaButoane() {
        boolean gestioneaza = administrator || manager;
        buttonAdauga.setVisible(gestioneaza || client);
        buttonModifica.setVisible(gestioneaza || angajat);
        buttonAtribuie.setVisible(gestioneaza);
        buttonSterge.setVisible(administrator);

        if (client) buttonAdauga.setText("Raportează");
        if (angajat) buttonModifica.setText("Stare");
        actualizeazaButoane();
    }

    private void configureazaFiltre() {
        textCautare.putClientProperty(
                "JTextField.placeholderText", "Cauta dupa problema sau proiect...");

        comboStare.removeAllItems();
        comboStare.addItem("Toate starile");
        comboStare.addItem("Deschisa");
        comboStare.addItem("In lucru");
        comboStare.addItem("Rezolvata");
        comboStare.setSelectedIndex(0);
        comboStare.addActionListener(e -> aplicaFiltre());

        textCautare.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { aplicaFiltre(); }

            @Override
            public void removeUpdate(DocumentEvent e) { aplicaFiltre(); }

            @Override
            public void changedUpdate(DocumentEvent e) { aplicaFiltre(); }
        });
    }

    private void configureazaActiuni() {
        tabelProbleme.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) actualizeazaButoane();
        });

        buttonAdauga.addActionListener(e -> deschideFormular(
                ProblemaTehnicaForm.Operatie.CREARE, null));
        buttonModifica.addActionListener(e -> deschideFormularSelectat(
                angajat ? ProblemaTehnicaForm.Operatie.ACTUALIZARE_STARE
                        : ProblemaTehnicaForm.Operatie.MODIFICARE));
        buttonAtribuie.addActionListener(e -> deschideFormularSelectat(
                ProblemaTehnicaForm.Operatie.ATRIBUIRE));
        buttonSterge.addActionListener(e -> stergeProblema());
        buttonDetalii.addActionListener(e -> afiseazaDetalii());
        buttonReimprospatare.addActionListener(e -> incarcaProbleme());
    }

    private void incarcaProbleme() {
        try {
            List<Object[]> probleme = problemaDAO.obtineProbleme(utilizator);
            model.setRowCount(0);
            for (Object[] date : probleme) {
                model.addRow(new Object[]{
                        date[0], date[1], date[2], date[3], date[4],
                        date[5], denumireStare((String) date[6]),
                        date[7], date[8], date[9]
                });
            }
            aplicaFiltre();
            tabelProbleme.clearSelection();
            actualizeazaButoane();
        } catch (SQLException e) {
            afiseazaEroare(e);
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
        }
    }

    private void aplicaFiltre() {
        String cautare = textCautare.getText().trim().toLowerCase(Locale.ROOT);
        String stare = (String) comboStare.getSelectedItem();

        sorter.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends DefaultTableModel,
                    ? extends Integer> rand) {
                String proiect = rand.getStringValue(1).toLowerCase(Locale.ROOT);
                String titlu = rand.getStringValue(2).toLowerCase(Locale.ROOT);
                String client = rand.getStringValue(3).toLowerCase(Locale.ROOT);
                String descriere = rand.getStringValue(9).toLowerCase(Locale.ROOT);
                boolean textCorect = proiect.contains(cautare) || titlu.contains(cautare)
                        || client.contains(cautare) || descriere.contains(cautare);
                boolean stareCorecta = stare == null || "Toate starile".equals(stare)
                        || stare.equals(rand.getStringValue(6));
                return textCorect && stareCorecta;
            }
        });
        actualizeazaButoane();
    }

    private void actualizeazaButoane() {
        int rand = tabelProbleme.getSelectedRow();
        boolean selectat = rand >= 0;
        boolean proiectPermis = false;
        boolean problemaRezolvata = false;

        if (selectat) {
            int randModel = tabelProbleme.convertRowIndexToModel(rand);
            String stareProiect = (String) model.getValueAt(randModel, 8);
            String stareProblema = (String) model.getValueAt(randModel, 6);
            proiectPermis = "planificat".equals(stareProiect)
                    || "in_lucru".equals(stareProiect)
                    || "finalizat".equals(stareProiect);
            problemaRezolvata = "Rezolvata".equals(stareProblema);
        }

        buttonDetalii.setEnabled(selectat);
        buttonModifica.setEnabled(selectat && proiectPermis
                && (administrator || manager || angajat));
        buttonAtribuie.setEnabled(selectat && proiectPermis
                && !problemaRezolvata && (administrator || manager));
        buttonSterge.setEnabled(selectat && administrator);
    }

    private int obtineIdSelectat(boolean afiseazaMesaj) {
        int rand = tabelProbleme.getSelectedRow();
        if (rand < 0 || rand >= tabelProbleme.getRowCount()) {
            if (afiseazaMesaj) avertizare("Selecteaza mai intai o problema.");
            return -1;
        }
        int randModel = tabelProbleme.convertRowIndexToModel(rand);
        return ((Number) model.getValueAt(randModel, 0)).intValue();
    }

    private void deschideFormularSelectat(ProblemaTehnicaForm.Operatie operatie) {
        int id = obtineIdSelectat(true);
        if (id < 0) return;

        try {
            ProblemaTehnica problema = problemaDAO.obtineProblemaDupaId(id, utilizator);
            if (problema == null) {
                avertizare("Problema nu mai este disponibila.");
                incarcaProbleme();
                return;
            }
            if (!esteProiectDisponibil(problema.getStareProiect())) {
                avertizare("Problemele din proiecte anulate sau respinse nu pot fi modificate.");
                incarcaProbleme();
                return;
            }
            if (operatie == ProblemaTehnicaForm.Operatie.ATRIBUIRE
                    && ProblemaTehnica.REZOLVATA.equals(problema.getStare())) {
                avertizare("Redeschide problema inainte de o noua atribuire.");
                return;
            }
            deschideFormular(operatie, problema);
        } catch (SQLException e) {
            afiseazaEroare(e);
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
        }
    }

    private static boolean esteProiectDisponibil(String stare) {
        return "planificat".equals(stare) || "in_lucru".equals(stare)
                || "finalizat".equals(stare);
    }

    private void deschideFormular(ProblemaTehnicaForm.Operatie operatie,
                                  ProblemaTehnica problema) {
        Window parinte = SwingUtilities.getWindowAncestor(problemeTehnicePanel);
        ProblemaTehnicaForm formular =
                new ProblemaTehnicaForm(parinte, utilizator, problema, operatie);
        formular.setVisible(true);
        if (formular.isSalvat()) incarcaProbleme();
    }

    private void stergeProblema() {
        if (!administrator) return;
        int id = obtineIdSelectat(true);
        if (id < 0) return;

        int alegere = JOptionPane.showConfirmDialog(
                problemeTehnicePanel,
                "Sigur doresti sa stergi definitiv problema tehnica selectata?",
                "Confirmare stergere", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (alegere != JOptionPane.YES_OPTION) return;

        try {
            if (problemaDAO.stergeProblema(id, utilizator)) {
                incarcaProbleme();
                mesaj("Problema a fost stearsa.");
            } else {
                incarcaProbleme();
                avertizare("Problema nu mai poate fi stearsa.");
            }
        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private void afiseazaDetalii() {
        int id = obtineIdSelectat(true);
        if (id < 0) return;

        try {
            ProblemaTehnica problema = problemaDAO.obtineProblemaDupaId(id, utilizator);
            if (problema == null) {
                avertizare("Problema nu mai este disponibila.");
                incarcaProbleme();
                return;
            }

            String text = "Proiect: " + problema.getDenumireProiect()
                    + "\nClient: " + problema.getDenumireClient()
                    + "\nTitlu: " + problema.getTitlu()
                    + "\nDescriere: " + problema.getDescriere()
                    + "\nResponsabil: " + problema.getNumeResponsabil()
                    + "\nData raportarii: " + dataSauLiniuta(problema.getDataRaportare())
                    + "\nData rezolvarii: " + dataSauLiniuta(problema.getDataRezolvare())
                    + "\nStare: " + denumireStare(problema.getStare());

            JTextArea zonaText = new JTextArea(text, 12, 45);
            zonaText.setEditable(false);
            zonaText.setLineWrap(true);
            zonaText.setWrapStyleWord(true);
            zonaText.setBackground(UIManager.getColor("Panel.background"));
            zonaText.setFont(UIManager.getFont("Label.font"));
            JOptionPane.showMessageDialog(problemeTehnicePanel,
                    new JScrollPane(zonaText), "Detalii problema",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private static String dataSauLiniuta(LocalDate data) {
        return data == null ? "-" : data.toString();
    }

    private static String denumireStare(String stare) {
        if (stare == null) return "-";
        return switch (stare) {
            case ProblemaTehnica.DESCHISA -> "Deschisa";
            case ProblemaTehnica.IN_LUCRU -> "In lucru";
            case ProblemaTehnica.REZOLVATA -> "Rezolvata";
            default -> stare;
        };
    }

    private void mesaj(String text) {
        JOptionPane.showMessageDialog(problemeTehnicePanel, text);
    }

    private void avertizare(String text) {
        JOptionPane.showMessageDialog(problemeTehnicePanel, text,
                "Atentie", JOptionPane.WARNING_MESSAGE);
    }

    private void afiseazaEroare(SQLException e) {
        JOptionPane.showMessageDialog(problemeTehnicePanel,
                "Eroare la baza de date: " + e.getMessage(),
                "Eroare", JOptionPane.ERROR_MESSAGE);
    }
}