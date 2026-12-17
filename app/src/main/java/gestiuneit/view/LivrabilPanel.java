package gestiuneit.view;

import gestiuneit.dao.LivrabilDAO;
import gestiuneit.model.Livrabil;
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

public class LivrabilPanel {

    // Componentele create in GUI Designer
    private JPanel livrabilPanel;
    private JLabel labelTitlu;
    private JLabel labelSubtitlu;
    private JPanel filtrePanel;
    private JTextField textCautare;
    private JLabel labelStare;
    private JComboBox<String> comboStare;
    private JPanel actiuniPanel;
    private JButton buttonAdauga;
    private JButton buttonModifica;
    private JButton buttonSterge;
    private JButton buttonDetalii;
    private JButton buttonReimprospatare;
    private JScrollPane scrollLivrabile;
    private JTable tabelLivrabile;

    private final LivrabilDAO livrabilDAO = new LivrabilDAO();
    private final Utilizator utilizator;
    private final DefaultTableModel model;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final boolean administrator;
    private final boolean manager;
    private final boolean client;

    public LivrabilPanel(Utilizator utilizator) {
        this.utilizator = Objects.requireNonNull(utilizator);
        int rol = utilizator.getIdRol();
        administrator = rol == 1;
        manager = rol == 2;
        client = rol == 4;

        if (!administrator && !manager && !client) {
            throw new IllegalArgumentException("Nu ai acces la sectiunea Livrabile.");
        }

        model = new DefaultTableModel(new String[]{
                "ID", "Proiect", "Livrabil", "Termen",
                "Data predarii", "Stare", "Stare proiect"
        }, 0) {
            @Override
            public boolean isCellEditable(int rand, int coloana) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int coloana) {
                return switch (coloana) {
                    case 0 -> Integer.class;
                    case 3, 4 -> LocalDate.class;
                    default -> String.class;
                };
            }
        };

        tabelLivrabile.setModel(model);
        tabelLivrabile.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelLivrabile.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        // Ascundem campurile folosite doar in logica aplicatiei.
        tabelLivrabile.removeColumn(tabelLivrabile.getColumnModel().getColumn(6));
        tabelLivrabile.removeColumn(tabelLivrabile.getColumnModel().getColumn(0));

        sorter = new TableRowSorter<>(model);
        tabelLivrabile.setRowSorter(sorter);
        tabelLivrabile.getTableHeader().setFont(tabelLivrabile.getFont());

        configureazaButoane();
        configureazaFiltre();
        configureazaActiuni();
        incarcaLivrabile();
    }

    private void configureazaButoane() {
        boolean gestioneaza = administrator || manager;
        buttonAdauga.setVisible(gestioneaza);
        buttonModifica.setVisible(gestioneaza);
        buttonSterge.setVisible(gestioneaza);
        actualizeazaButoane();
    }

    private void configureazaFiltre() {
        textCautare.putClientProperty(
                "JTextField.placeholderText", "Cauta dupa livrabil sau proiect...");

        comboStare.removeAllItems();
        comboStare.addItem("Toate starile");
        comboStare.addItem("In pregatire");
        comboStare.addItem("Predat");
        comboStare.addItem("Respins");
        comboStare.setSelectedIndex(0);
        comboStare.addActionListener(e -> aplicaFiltre());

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
        tabelLivrabile.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualizeazaButoane();
            }
        });

        buttonAdauga.addActionListener(e -> {
            if (administrator || manager) deschideFormular(null);
        });
        buttonModifica.addActionListener(e -> modificaLivrabil());
        buttonSterge.addActionListener(e -> stergeLivrabil());
        buttonDetalii.addActionListener(e -> afiseazaDetalii());
        buttonReimprospatare.addActionListener(e -> incarcaLivrabile());
    }

    private void incarcaLivrabile() {
        try {
            List<Object[]> livrabile = livrabilDAO.obtineLivrabile(utilizator);
            model.setRowCount(0);
            for (Object[] date : livrabile) {
                model.addRow(new Object[]{
                        date[0], date[1], date[2], date[3], date[4],
                        denumireStare((String) date[5]), date[6]
                });
            }

            aplicaFiltre();
            tabelLivrabile.clearSelection();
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
                String denumire = rand.getStringValue(2).toLowerCase(Locale.ROOT);
                boolean cautareCorecta = proiect.contains(cautare)
                        || denumire.contains(cautare);
                boolean stareCorecta = stare == null
                        || "Toate starile".equals(stare)
                        || stare.equals(rand.getStringValue(5));
                return cautareCorecta && stareCorecta;
            }
        });
        actualizeazaButoane();
    }

    private void actualizeazaButoane() {
        boolean selectat = obtineIdSelectat(false) > 0;
        boolean proiectActiv = false;

        if (selectat) {
            int randModel = tabelLivrabile.convertRowIndexToModel(
                    tabelLivrabile.getSelectedRow());
            String stareProiect = (String) model.getValueAt(randModel, 6);
            proiectActiv = "planificat".equals(stareProiect)
                    || "in_lucru".equals(stareProiect);
        }

        buttonDetalii.setEnabled(selectat);
        buttonModifica.setEnabled(selectat && proiectActiv
                && (administrator || manager));
        buttonSterge.setEnabled(selectat && proiectActiv
                && (administrator || manager));
    }

    private int obtineIdSelectat(boolean afiseazaMesaj) {
        int rand = tabelLivrabile.getSelectedRow();
        if (rand < 0 || rand >= tabelLivrabile.getRowCount()) {
            if (afiseazaMesaj) avertizare("Selecteaza mai intai un livrabil.");
            return -1;
        }
        int randModel = tabelLivrabile.convertRowIndexToModel(rand);
        if (randModel < 0 || randModel >= model.getRowCount()) return -1;
        return ((Number) model.getValueAt(randModel, 0)).intValue();
    }

    private void modificaLivrabil() {
        if (!administrator && !manager) return;
        int id = obtineIdSelectat(true);
        if (id < 0) return;

        try {
            Livrabil livrabil = livrabilDAO.obtineLivrabilDupaId(id, utilizator);
            if (livrabil == null) {
                avertizare("Livrabilul nu mai este disponibil.");
                incarcaLivrabile();
                return;
            }
            if (!"planificat".equals(livrabil.getStareProiect())
                    && !"in_lucru".equals(livrabil.getStareProiect())) {
                avertizare("Nu poti modifica livrabile din proiecte inchise.");
                incarcaLivrabile();
                return;
            }
            deschideFormular(livrabil);
        } catch (SQLException e) {
            afiseazaEroare(e);
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
        }
    }

    private void deschideFormular(Livrabil livrabil) {
        Window parinte = SwingUtilities.getWindowAncestor(livrabilPanel);
        LivrabilForm formular = new LivrabilForm(parinte, utilizator, livrabil);
        formular.setVisible(true);
        if (formular.isSalvat()) incarcaLivrabile();
    }

    private void stergeLivrabil() {
        if (!administrator && !manager) return;
        int id = obtineIdSelectat(true);
        if (id < 0) return;

        int alegere = JOptionPane.showConfirmDialog(
                livrabilPanel, "Sigur doresti sa stergi livrabilul selectat?",
                "Confirmare stergere", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (alegere != JOptionPane.YES_OPTION) return;

        try {
            if (livrabilDAO.stergeLivrabil(id, utilizator)) {
                incarcaLivrabile();
                mesaj("Livrabilul a fost sters.");
            } else {
                incarcaLivrabile();
                avertizare("Livrabilul nu mai poate fi sters sau proiectul este inchis.");
            }
        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private void afiseazaDetalii() {
        int id = obtineIdSelectat(true);
        if (id < 0) return;

        try {
            Livrabil livrabil = livrabilDAO.obtineLivrabilDupaId(id, utilizator);
            if (livrabil == null) {
                avertizare("Livrabilul nu mai este disponibil.");
                incarcaLivrabile();
                return;
            }

            String detalii = "ID: " + livrabil.getIdLivrabil()
                    + "\nProiect: " + livrabil.getDenumireProiect()
                    + "\nDenumire: " + livrabil.getDenumire()
                    + "\nTermen de predare: " + textSauLiniuta(livrabil.getTermenPredare())
                    + "\nData predarii: " + textSauLiniuta(livrabil.getDataPredare())
                    + "\nStare: " + denumireStare(livrabil.getStare());

            JTextArea zonaText = new JTextArea(detalii, 7, 42);
            zonaText.setEditable(false);
            zonaText.setLineWrap(true);
            zonaText.setWrapStyleWord(true);
            zonaText.setBackground(UIManager.getColor("Panel.background"));
            zonaText.setFont(UIManager.getFont("Label.font"));
            JOptionPane.showMessageDialog(livrabilPanel, new JScrollPane(zonaText),
                    "Detalii livrabil", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private static String textSauLiniuta(Object valoare) {
        return valoare == null || valoare.toString().isBlank()
                ? "-" : valoare.toString();
    }

    private static String denumireStare(String stare) {
        if (stare == null) return "-";
        return switch (stare) {
            case Livrabil.IN_PREGATIRE -> "In pregatire";
            case Livrabil.PREDAT -> "Predat";
            case Livrabil.RESPINS -> "Respins";
            default -> stare;
        };
    }

    private void mesaj(String text) {
        JOptionPane.showMessageDialog(livrabilPanel, text);
    }

    private void avertizare(String text) {
        JOptionPane.showMessageDialog(livrabilPanel, text,
                "Atentie", JOptionPane.WARNING_MESSAGE);
    }

    private void afiseazaEroare(SQLException e) {
        JOptionPane.showMessageDialog(livrabilPanel,
                "Operatia nu a putut fi efectuata.\n" + e.getMessage(),
                "Eroare baza de date", JOptionPane.ERROR_MESSAGE);
    }

    public JPanel getLivrabilPanel() {
        return livrabilPanel;
    }
}