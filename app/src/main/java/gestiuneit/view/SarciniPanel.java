package gestiuneit.view;

import gestiuneit.dao.SarcinaDAO;

import gestiuneit.model.Sarcina;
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

public class SarciniPanel {

    // Componentele din GUI Designer
    private JPanel sarciniPanel;
    private JLabel labelTitlu;
    private JLabel labelSubtitlu;
    private JPanel filtrePanel;
    private JTextField textCautare;
    private JLabel labelStare;
    private JComboBox<String> comboStare;
    private JLabel labelPrioritate;
    private JComboBox<String> comboPrioritate;
    private JLabel labelAngajat;
    private JLabel labelAngajati;
    private JComboBox<SarcinaDAO.Optiune> comboAngajat;
    private JComboBox<SarcinaDAO.Optiune> comboAngajati;
    private JPanel actiuniPanel;
    private JButton buttonAdauga;
    private JButton buttonModifica;
    private JButton buttonSterge;
    private JButton buttonDetalii;
    private JButton buttonReimprospatare;
    private JScrollPane scrollSarcini;
    private JTable tabelSarcini;

    private final SarcinaDAO sarcinaDAO = new SarcinaDAO();
    private final Utilizator utilizator;
    private final DefaultTableModel model;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final boolean administrator;
    private final boolean manager;
    private final boolean angajat;

    public SarciniPanel(Utilizator utilizator) {
        this.utilizator = Objects.requireNonNull(utilizator);
        int rol = utilizator.getIdRol();
        administrator = rol == 1;
        manager = rol == 2;
        angajat = rol == 3;

        model = new DefaultTableModel(new String[]{
                "ID", "Proiect", "Titlu sarcina", "Angajat",
                "Prioritate", "Termen", "Stare", "ID angajat", "Stare proiect"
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

        tabelSarcini.setModel(model);
        tabelSarcini.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelSarcini.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        // Ascundem campurile folosite doar in logica aplicatiei.
        tabelSarcini.removeColumn(tabelSarcini.getColumnModel().getColumn(8));
        tabelSarcini.removeColumn(tabelSarcini.getColumnModel().getColumn(7));
        tabelSarcini.removeColumn(tabelSarcini.getColumnModel().getColumn(0));

        sorter = new TableRowSorter<>(model);
        tabelSarcini.setRowSorter(sorter);
        tabelSarcini.getTableHeader().setFont(tabelSarcini.getFont());

        configureazaButoane();
        configureazaFiltre();
        configureazaFiltruDupaRol();
        configureazaActiuni();
        incarcaSarcini();
    }

    // Acceptam ambele nume folosite in GUI Designer.
    private JComboBox<SarcinaDAO.Optiune> filtruAngajat() {
        JComboBox<SarcinaDAO.Optiune> filtru =
                comboAngajat != null ? comboAngajat : comboAngajati;
        if (filtru == null) {
            throw new IllegalStateException(
                    "Lipseste comboAngajat sau comboAngajati din SarciniPanel.form.");
        }
        return filtru;
    }

    private void configureazaFiltruDupaRol() {
        if (!angajat) return;

        // Angajatul vede doar sarcinile proprii.
        if (labelAngajat != null) labelAngajat.setVisible(false);
        if (labelAngajati != null) labelAngajati.setVisible(false);
        if (comboAngajat != null) comboAngajat.setVisible(false);
        if (comboAngajati != null) comboAngajati.setVisible(false);

        filtrePanel.revalidate();
        filtrePanel.repaint();
    }

    private void configureazaButoane() {
        boolean gestioneaza = administrator || manager;
        buttonAdauga.setVisible(gestioneaza);
        buttonSterge.setVisible(gestioneaza);
        buttonModifica.setVisible(gestioneaza || angajat);

        if (angajat) {
            buttonModifica.setText("Stare");
            buttonModifica.setToolTipText("Actualizeaza starea sarcinii");
        }
        actualizeazaButoane();
    }

    private void configureazaFiltre() {
        textCautare.putClientProperty(
                "JTextField.placeholderText", "Cauta dupa titlu sau proiect...");

        comboStare.removeAllItems();
        for (String stare : new String[]{
                "Toate starile", "Deschisa", "In lucru", "Finalizata"
        }) {
            comboStare.addItem(stare);
        }
        comboStare.setSelectedIndex(0);
        comboStare.addActionListener(e -> aplicaFiltre());

        comboPrioritate.removeAllItems();
        for (String prioritate : new String[]{
                "Toate prioritatile", "Scazuta", "Medie", "Mare", "Urgenta"
        }) {
            comboPrioritate.addItem(prioritate);
        }
        comboPrioritate.setSelectedIndex(0);
        comboPrioritate.addActionListener(e -> aplicaFiltre());

        filtruAngajat().addActionListener(e -> aplicaFiltre());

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
        tabelSarcini.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualizeazaButoane();
            }
        });

        buttonAdauga.addActionListener(e -> {
            if (administrator || manager) {
                deschideFormular(SarcinaForm.Operatie.CREARE, null);
            }
        });

        buttonModifica.addActionListener(e -> {
            if (administrator || manager) {
                deschideFormularSelectat(SarcinaForm.Operatie.MODIFICARE);
            } else if (angajat) {
                deschideFormularSelectat(SarcinaForm.Operatie.ACTUALIZARE_STARE);
            }
        });

        buttonSterge.addActionListener(e -> stergeSarcina());
        buttonDetalii.addActionListener(e -> afiseazaDetalii());
        buttonReimprospatare.addActionListener(e -> incarcaSarcini());
    }

    private void incarcaSarcini() {
        try {
            List<Object[]> sarcini = sarcinaDAO.obtineSarcini(utilizator);
            model.setRowCount(0);

            for (Object[] date : sarcini) {
                model.addRow(new Object[]{
                        date[0], date[1], date[2], date[3],
                        denumirePrioritate((String) date[4]), date[5],
                        denumireStare((String) date[6]), date[7], date[8]
                });
            }

            actualizeazaFiltruAngajati();
            aplicaFiltre();
            tabelSarcini.clearSelection();
            actualizeazaButoane();

        } catch (SQLException e) {
            afiseazaEroare(e);
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
        }
    }

    private void actualizeazaFiltruAngajati() throws SQLException {
        JComboBox<SarcinaDAO.Optiune> combo = filtruAngajat();
        SarcinaDAO.Optiune selectat =
                (SarcinaDAO.Optiune) combo.getSelectedItem();
        int idSelectat = selectat == null ? 0 : selectat.id();

        combo.removeAllItems();
        combo.addItem(new SarcinaDAO.Optiune(0, "Toti angajatii"));

        for (SarcinaDAO.Optiune angajat :
                sarcinaDAO.obtineAngajatiFiltru(utilizator)) {
            combo.addItem(angajat);
            if (angajat.id() == idSelectat) {
                combo.setSelectedItem(angajat);
            }
        }
    }

    private void aplicaFiltre() {
        String cautare = textCautare.getText().trim().toLowerCase(Locale.ROOT);
        String stare = (String) comboStare.getSelectedItem();
        String prioritate = (String) comboPrioritate.getSelectedItem();
        SarcinaDAO.Optiune angajatSelectat =
                (SarcinaDAO.Optiune) filtruAngajat().getSelectedItem();
        int idAngajat = angajat || angajatSelectat == null ? 0 : angajatSelectat.id();

        sorter.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends DefaultTableModel,
                    ? extends Integer> rand) {
                String proiect = rand.getStringValue(1).toLowerCase(Locale.ROOT);
                String titlu = rand.getStringValue(2).toLowerCase(Locale.ROOT);
                boolean cautareCorecta = proiect.contains(cautare) || titlu.contains(cautare);
                boolean stareCorecta = stare == null || "Toate starile".equals(stare)
                        || stare.equals(rand.getStringValue(6));
                boolean prioritateCorecta = prioritate == null
                        || "Toate prioritatile".equals(prioritate)
                        || prioritate.equals(rand.getStringValue(4));
                boolean angajatCorect = idAngajat == 0
                        || ((Number) rand.getValue(7)).intValue() == idAngajat;

                return cautareCorecta && stareCorecta
                        && prioritateCorecta && angajatCorect;
            }
        });
        actualizeazaButoane();
    }

    private void actualizeazaButoane() {
        boolean selectat = obtineIdSelectat(false) > 0;
        boolean proiectActiv = false;

        if (selectat) {
            int randModel = tabelSarcini.convertRowIndexToModel(
                    tabelSarcini.getSelectedRow());
            String stareProiect = (String) model.getValueAt(randModel, 8);
            proiectActiv = "planificat".equals(stareProiect)
                    || "in_lucru".equals(stareProiect);
        }

        buttonDetalii.setEnabled(selectat);
        buttonModifica.setEnabled(selectat && proiectActiv
                && (administrator || manager || angajat));
        buttonSterge.setEnabled(selectat && proiectActiv
                && (administrator || manager));
    }

    private int obtineIdSelectat(boolean afiseazaMesaj) {
        int rand = tabelSarcini.getSelectedRow();
        if (rand < 0 || rand >= tabelSarcini.getRowCount()) {
            if (afiseazaMesaj) {
                avertizare("Selecteaza mai intai o sarcina!");
            }
            return -1;
        }

        int randModel = tabelSarcini.convertRowIndexToModel(rand);
        if (randModel < 0 || randModel >= model.getRowCount()) return -1;
        return ((Number) model.getValueAt(randModel, 0)).intValue();
    }

    private void deschideFormularSelectat(SarcinaForm.Operatie operatie) {
        int id = obtineIdSelectat(true);
        if (id == -1) return;

        try {
            Sarcina sarcina = sarcinaDAO.obtineSarcinaDupaId(id, utilizator);
            if (sarcina == null) {
                avertizare("Sarcina nu mai este disponibila.");
                incarcaSarcini();
                return;
            }
            if (!"planificat".equals(sarcina.getStareProiect())
                    && !"in_lucru".equals(sarcina.getStareProiect())) {
                avertizare("Nu poti modifica sarcini din proiecte inchise.");
                incarcaSarcini();
                return;
            }

            deschideFormular(operatie, sarcina);
        } catch (SQLException e) {
            afiseazaEroare(e);
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
        }
    }

    private void deschideFormular(SarcinaForm.Operatie operatie, Sarcina sarcina) {
        Window parinte = SwingUtilities.getWindowAncestor(sarciniPanel);
        SarcinaForm formular = new SarcinaForm(parinte, utilizator, sarcina, operatie);
        formular.setVisible(true);

        if (formular.isSalvat()) {
            incarcaSarcini();
        }
    }

    private void stergeSarcina() {
        if (!administrator && !manager) return;
        int id = obtineIdSelectat(true);
        if (id == -1) return;

        try {
            if (sarcinaDAO.arePontaje(id)) {
                avertizare("Sarcina are pontaje asociate si nu poate fi stearsa.");
                return;
            }

            int alegere = JOptionPane.showConfirmDialog(
                    sarciniPanel,
                    "Sigur doresti sa stergi sarcina selectata?",
                    "Confirmare stergere",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (alegere != JOptionPane.YES_OPTION) return;

            if (sarcinaDAO.stergeSarcina(id, utilizator)) {
                incarcaSarcini();
                mesaj("Sarcina a fost stearsa.");
            } else {
                incarcaSarcini();
                avertizare("Sarcina nu a putut fi stearsa. Verifica daca are "
                        + "pontaje sau daca proiectul mai este activ.");
            }
        } catch (SQLException e) {
            afiseazaEroare(e);
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
        }
    }

    private void afiseazaDetalii() {
        int id = obtineIdSelectat(true);
        if (id == -1) return;

        try {
            Sarcina sarcina = sarcinaDAO.obtineSarcinaDupaId(id, utilizator);
            if (sarcina == null) {
                avertizare("Sarcina nu mai exista sau nu mai este disponibila.");
                incarcaSarcini();
                return;
            }

            String detalii = "ID: " + sarcina.getIdSarcina()
                    + "\nTitlu: " + sarcina.getTitlu()
                    + "\nProiect: " + sarcina.getDenumireProiect()
                    + "\nAngajat: " + sarcina.getNumeAngajat()
                    + "\nPrioritate: " + denumirePrioritate(sarcina.getPrioritate())
                    + "\nStare: " + denumireStare(sarcina.getStare())
                    + "\nData creare: " + textSauLiniuta(sarcina.getDataCreare())
                    + "\nTermen: " + textSauLiniuta(sarcina.getTermen())
                    + "\nData finalizare: " + textSauLiniuta(sarcina.getDataFinalizare())
                    + "\n\nDescriere:\n" + textSauLiniuta(sarcina.getDescriere());

            JTextArea zonaText = new JTextArea(detalii, 15, 44);
            zonaText.setEditable(false);
            zonaText.setLineWrap(true);
            zonaText.setWrapStyleWord(true);
            zonaText.setBackground(UIManager.getColor("Panel.background"));
            zonaText.setFont(UIManager.getFont("Label.font"));

            JOptionPane.showMessageDialog(sarciniPanel,
                    new JScrollPane(zonaText),
                    "Detalii sarcina", JOptionPane.INFORMATION_MESSAGE);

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
            case Sarcina.DESCHISA -> "Deschisa";
            case Sarcina.IN_LUCRU -> "In lucru";
            case Sarcina.REZOLVATA -> "Finalizata";
            default -> stare;
        };
    }

    private static String denumirePrioritate(String prioritate) {
        if (prioritate == null) return "-";
        return switch (prioritate) {
            case Sarcina.SCAZUTA -> "Scazuta";
            case Sarcina.MEDIE -> "Medie";
            case Sarcina.MARE -> "Mare";
            case Sarcina.URGENTA -> "Urgenta";
            default -> prioritate;
        };
    }

    private void mesaj(String text) {
        JOptionPane.showMessageDialog(sarciniPanel, text);
    }

    private void avertizare(String text) {
        JOptionPane.showMessageDialog(sarciniPanel, text,
                "Atentie", JOptionPane.WARNING_MESSAGE);
    }

    private void afiseazaEroare(SQLException e) {
        JOptionPane.showMessageDialog(sarciniPanel,
                "Operatia nu a putut fi efectuata.\n" + e.getMessage(),
                "Eroare baza de date", JOptionPane.ERROR_MESSAGE);
    }

    public JPanel getSarciniPanel() {
        return sarciniPanel;
    }
}