package gestiuneit.view;

import gestiuneit.dao.PontajDAO;
import gestiuneit.model.Pontaj;
import gestiuneit.model.Utilizator;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.Window;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class PontajPanel {

    // Componentele create in GUI Designer
    private JPanel pontajPanel;
    private JLabel labelTitlu;
    private JLabel labelSubtitlu;
    private JPanel filtrePanel;
    private JTextField textCautare;
    private JLabel labelAngajat;
    private JComboBox<PontajDAO.Optiune> comboAngajat;
    private JLabel labelPerioada;
    private JComboBox<String> comboPerioada;
    private JPanel actiuniPanel;
    private JButton buttonAdauga;
    private JButton buttonModifica;
    private JButton buttonSterge;
    private JButton buttonDetalii;
    private JButton buttonReimprospatare;
    private JScrollPane scrollPontaj;
    private JTable tabelPontaj;

    private final PontajDAO pontajDAO = new PontajDAO();
    private final Utilizator utilizator;
    private final DefaultTableModel model;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final boolean administrator;
    private final boolean manager;
    private final boolean angajat;
    private boolean actualizezFiltrulAngajati;

    public PontajPanel(Utilizator utilizator) {
        this.utilizator = Objects.requireNonNull(utilizator);
        int rol = utilizator.getIdRol();
        administrator = rol == 1;
        manager = rol == 2;
        angajat = rol == 3;

        if (!administrator && !manager && !angajat) {
            throw new IllegalArgumentException("Nu ai acces la sectiunea Pontaj.");
        }

        model = new DefaultTableModel(new String[]{
                "ID", "Angajat", "Proiect", "Sarcina", "Data",
                "Ore", "Descriere", "ID angajat", "Stare proiect"
        }, 0) {
            @Override
            public boolean isCellEditable(int rand, int coloana) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int coloana) {
                return switch (coloana) {
                    case 0, 7 -> Integer.class;
                    case 4 -> LocalDate.class;
                    case 5 -> BigDecimal.class;
                    default -> String.class;
                };
            }
        };

        tabelPontaj.setModel(model);
        tabelPontaj.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelPontaj.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        // Ascundem ID-urile si starea proiectului.
        tabelPontaj.removeColumn(tabelPontaj.getColumnModel().getColumn(8));
        tabelPontaj.removeColumn(tabelPontaj.getColumnModel().getColumn(7));
        tabelPontaj.removeColumn(tabelPontaj.getColumnModel().getColumn(0));

        sorter = new TableRowSorter<>(model);
        tabelPontaj.setRowSorter(sorter);
        tabelPontaj.getTableHeader().setFont(tabelPontaj.getFont());

        configureazaButoane();
        configureazaFiltre();
        configureazaActiuni();
        incarcaPontaje();
    }

    private void configureazaButoane() {
        buttonAdauga.setVisible(true);
        buttonModifica.setEnabled(false);
        buttonSterge.setEnabled(false);
        buttonDetalii.setEnabled(false);
    }

    private void configureazaFiltre() {
        textCautare.putClientProperty(
                "JTextField.placeholderText", "Cauta dupa proiect, sarcina sau angajat...");

        if (angajat) {
            labelAngajat.setVisible(false);
            comboAngajat.setVisible(false);
        }

        comboAngajat.addActionListener(e -> {
            if (!actualizezFiltrulAngajati) aplicaFiltre();
        });

        comboPerioada.removeAllItems();
        for (String perioada : new String[]{
                "Toate perioadele", "Ultimele 7 zile", "Luna curenta",
                "Luna trecuta", "Anul curent"
        }) {
            comboPerioada.addItem(perioada);
        }
        comboPerioada.setSelectedIndex(0);
        comboPerioada.addActionListener(e -> aplicaFiltre());

        textCautare.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                aplicaFiltre();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                aplicaFiltre();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                aplicaFiltre();
            }
        });
    }

    private void configureazaActiuni() {
        tabelPontaj.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) actualizeazaButoane();
        });

        buttonAdauga.addActionListener(e -> deschideFormular(null));
        buttonModifica.addActionListener(e -> modificaPontaj());
        buttonSterge.addActionListener(e -> stergePontaj());
        buttonDetalii.addActionListener(e -> afiseazaDetalii());
        buttonReimprospatare.addActionListener(e -> incarcaPontaje());
    }

    private void incarcaPontaje() {
        try {
            List<Object[]> pontaje = pontajDAO.obtinePontaje(utilizator);
            model.setRowCount(0);
            for (Object[] date : pontaje) {
                model.addRow(date);
            }

            actualizeazaFiltruAngajati();
            aplicaFiltre();
            tabelPontaj.clearSelection();
            actualizeazaButoane();

        } catch (SQLException e) {
            afiseazaEroare(e);
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
        }
    }

    private void actualizeazaFiltruAngajati() throws SQLException {
        if (angajat) return;

        PontajDAO.Optiune selectat =
                (PontajDAO.Optiune) comboAngajat.getSelectedItem();
        int idSelectat = selectat == null ? 0 : selectat.id();

        actualizezFiltrulAngajati = true;
        try {
            comboAngajat.removeAllItems();
            comboAngajat.addItem(new PontajDAO.Optiune(0, "Toti angajatii"));
            for (PontajDAO.Optiune optiune : pontajDAO.obtineAngajatiFiltru(utilizator)) {
                comboAngajat.addItem(optiune);
                if (optiune.id() == idSelectat) {
                    comboAngajat.setSelectedItem(optiune);
                }
            }
        } finally {
            actualizezFiltrulAngajati = false;
        }
    }

    private void aplicaFiltre() {
        String cautare = textCautare.getText().trim().toLowerCase(Locale.ROOT);
        PontajDAO.Optiune selectieAngajat =
                (PontajDAO.Optiune) comboAngajat.getSelectedItem();
        int idAngajat = angajat || selectieAngajat == null ? 0 : selectieAngajat.id();
        String perioada = (String) comboPerioada.getSelectedItem();
        LocalDate azi = LocalDate.now();

        sorter.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends DefaultTableModel,
                    ? extends Integer> rand) {
                String nume = rand.getStringValue(1).toLowerCase(Locale.ROOT);
                String proiect = rand.getStringValue(2).toLowerCase(Locale.ROOT);
                String sarcina = rand.getStringValue(3).toLowerCase(Locale.ROOT);
                String descriere = rand.getValue(6) == null ? ""
                        : rand.getValue(6).toString().toLowerCase(Locale.ROOT);
                LocalDate data = (LocalDate) rand.getValue(4);
                int idRand = ((Number) rand.getValue(7)).intValue();

                boolean cautareCorecta = nume.contains(cautare)
                        || proiect.contains(cautare) || sarcina.contains(cautare)
                        || descriere.contains(cautare);
                boolean angajatCorect = idAngajat == 0 || idAngajat == idRand;
                boolean perioadaCorecta = verificaPerioada(data, perioada, azi);

                return cautareCorecta && angajatCorect && perioadaCorecta;
            }
        });
        actualizeazaButoane();
    }

    private static boolean verificaPerioada(LocalDate data, String perioada,
                                            LocalDate azi) {
        if (data == null || perioada == null) return true;
        return switch (perioada) {
            case "Ultimele 7 zile" -> !data.isBefore(azi.minusDays(6))
                    && !data.isAfter(azi);
            case "Luna curenta" -> YearMonth.from(data).equals(YearMonth.from(azi));
            case "Luna trecuta" -> YearMonth.from(data)
                    .equals(YearMonth.from(azi).minusMonths(1));
            case "Anul curent" -> data.getYear() == azi.getYear();
            default -> true;
        };
    }

    private int obtineIdSelectat(boolean afiseazaMesaj) {
        int rand = tabelPontaj.getSelectedRow();
        if (rand < 0 || rand >= tabelPontaj.getRowCount()) {
            if (afiseazaMesaj) avertizare("Selecteaza mai intai un pontaj.");
            return -1;
        }
        int randModel = tabelPontaj.convertRowIndexToModel(rand);
        if (randModel < 0 || randModel >= model.getRowCount()) return -1;
        return ((Number) model.getValueAt(randModel, 0)).intValue();
    }

    private boolean proiectSelectatActiv() {
        int rand = tabelPontaj.getSelectedRow();
        if (rand < 0 || rand >= tabelPontaj.getRowCount()) return false;
        int randModel = tabelPontaj.convertRowIndexToModel(rand);
        String stare = (String) model.getValueAt(randModel, 8);
        return "planificat".equals(stare) || "in_lucru".equals(stare);
    }

    private void actualizeazaButoane() {
        boolean selectat = obtineIdSelectat(false) > 0;
        boolean poateModifica = selectat && proiectSelectatActiv();

        buttonDetalii.setEnabled(selectat);
        buttonModifica.setEnabled(poateModifica);
        buttonSterge.setEnabled(poateModifica);
    }

    private void modificaPontaj() {
        int id = obtineIdSelectat(true);
        if (id < 0) return;

        try {
            Pontaj pontaj = pontajDAO.obtinePontajDupaId(id, utilizator);
            if (pontaj == null) {
                avertizare("Pontajul nu mai este disponibil.");
                incarcaPontaje();
                return;
            }
            if (!"planificat".equals(pontaj.getStareProiect())
                    && !"in_lucru".equals(pontaj.getStareProiect())) {
                avertizare("Pontajele proiectelor inchise nu pot fi modificate.");
                incarcaPontaje();
                return;
            }
            deschideFormular(pontaj);
        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private void deschideFormular(Pontaj pontaj) {
        Window parinte = SwingUtilities.getWindowAncestor(pontajPanel);
        PontajForm formular = new PontajForm(parinte, utilizator, pontaj);
        formular.setVisible(true);
        if (formular.isSalvat()) incarcaPontaje();
    }

    private void stergePontaj() {
        int id = obtineIdSelectat(true);
        if (id < 0) return;

        int confirmare = JOptionPane.showConfirmDialog(
                pontajPanel,
                "Sigur doresti sa stergi pontajul selectat?",
                "Confirmare stergere", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (confirmare != JOptionPane.YES_OPTION) return;

        try {
            if (pontajDAO.stergePontaj(id, utilizator)) {
                incarcaPontaje();
                mesaj("Pontajul a fost sters.");
            } else {
                incarcaPontaje();
                avertizare("Pontajul nu mai poate fi sters sau proiectul este inchis.");
            }
        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private void afiseazaDetalii() {
        int id = obtineIdSelectat(true);
        if (id < 0) return;

        try {
            Pontaj pontaj = pontajDAO.obtinePontajDupaId(id, utilizator);
            if (pontaj == null) {
                avertizare("Pontajul nu mai este disponibil.");
                incarcaPontaje();
                return;
            }

            String detalii = "ID: " + pontaj.getIdPontaj()
                    + "\nAngajat: " + pontaj.getNumeAngajat()
                    + "\nProiect: " + pontaj.getDenumireProiect()
                    + "\nSarcina: " + pontaj.getTitluSarcina()
                    + "\nData lucrata: " + pontaj.getDataLucru()
                    + "\nOre lucrate: " + pontaj.getOreLucrate().toPlainString()
                    + "\n\nDescriere:\n" + textSauLiniuta(pontaj.getDescriere());

            JTextArea zonaText = new JTextArea(detalii, 12, 45);
            zonaText.setEditable(false);
            zonaText.setLineWrap(true);
            zonaText.setWrapStyleWord(true);
            zonaText.setBackground(UIManager.getColor("Panel.background"));
            zonaText.setFont(UIManager.getFont("Label.font"));

            JOptionPane.showMessageDialog(pontajPanel, new JScrollPane(zonaText),
                    "Detalii pontaj", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private static String textSauLiniuta(String valoare) {
        return valoare == null || valoare.isBlank() ? "-" : valoare;
    }

    private void mesaj(String text) {
        JOptionPane.showMessageDialog(pontajPanel, text);
    }

    private void avertizare(String text) {
        JOptionPane.showMessageDialog(pontajPanel, text,
                "Atentie", JOptionPane.WARNING_MESSAGE);
    }

    private void afiseazaEroare(SQLException e) {
        JOptionPane.showMessageDialog(pontajPanel,
                "Operatia nu a putut fi efectuata.\n" + e.getMessage(),
                "Eroare baza de date", JOptionPane.ERROR_MESSAGE);
    }

    public JPanel getPontajPanel() {
        return pontajPanel;
    }
}