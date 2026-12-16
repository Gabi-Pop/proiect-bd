package gestiuneit.view;

import gestiuneit.dao.UtilizatorDAO;
import gestiuneit.model.Utilizator;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.Window;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class UtilizatoriPanel {

    // Componentele din GUI Designer
    private JPanel utilizatoriPanel;
    private JPanel filtrePanel;
    private JPanel actiuniPanel;
    private JLabel labelTitlu;
    private JLabel labelSubtitlu;
    private JTextField textCautare;
    private JComboBox<String> comboRol;
    private JButton buttonCreeazaCont;
    private JButton buttonModifica;
    private JButton buttonReseteazaParola;
    private JButton buttonSterge;
    private JButton buttonReimprospatare;
    private JScrollPane scrollUtilizatori;
    private JTable tabelUtilizatori;

    private final UtilizatorDAO utilizatorDAO = new UtilizatorDAO();
    private final int idAdministrator;
    private DefaultTableModel model;
    private TableRowSorter<DefaultTableModel> sorter;

    public UtilizatoriPanel(Utilizator utilizatorAutentificat) {
        if (utilizatorAutentificat.getIdRol() != 1) {
            throw new IllegalArgumentException("Acces permis doar administratorului.");
        }
        idAdministrator = utilizatorAutentificat.getIdUtilizator();

        // Configuram tabelul
        model = new DefaultTableModel(
                new String[]{"ID", "Username", "Rol", "Tip cont", "Asociat cu"},
                0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return columnIndex == 0 ? Integer.class : String.class;
            }
        };

        tabelUtilizatori.setModel(model);

        // ID-ul ramane disponibil doar in model
        tabelUtilizatori.getColumnModel().removeColumn(
                tabelUtilizatori.getColumnModel().getColumn(0)
        );

        tabelUtilizatori.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        sorter = new TableRowSorter<>(model);
        tabelUtilizatori.setRowSorter(sorter);
        tabelUtilizatori.getTableHeader().setFont(tabelUtilizatori.getFont());

        // Actualizam butoanele la schimbarea selectiei
        tabelUtilizatori.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualizeazaButoane();
            }
        });
        actualizeazaButoane();

        textCautare.putClientProperty(
                "JTextField.placeholderText", "Cauta dupa username..."
        );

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

        comboRol.addActionListener(e -> aplicaFiltre());

        // Actiunile butoanelor
        buttonCreeazaCont.addActionListener(e -> deschideFormularCreare());
        buttonModifica.addActionListener(e -> modificaCont());
        buttonReseteazaParola.addActionListener(e -> reseteazaParola());
        buttonSterge.addActionListener(e -> stergeCont());
        buttonReimprospatare.addActionListener(e -> incarcaUtilizatori());

        incarcaUtilizatori();
    }

    private void actualizeazaButoane() {
        int rand = tabelUtilizatori.getSelectedRow();
        boolean selectat = rand >= 0;
        boolean contPropriu = false;

        if (selectat) {
            int randModel = tabelUtilizatori.convertRowIndexToModel(rand);
            int id = ((Number) model.getValueAt(randModel, 0)).intValue();
            contPropriu = id == idAdministrator;
        }

        buttonModifica.setEnabled(selectat && !contPropriu);
        buttonReseteazaParola.setEnabled(selectat);
        buttonSterge.setEnabled(selectat && !contPropriu);
    }

    private void incarcaUtilizatori() {
        try {
            List<Object[]> utilizatori = utilizatorDAO.obtineUtilizatori();
            String rolAnterior = (String) comboRol.getSelectedItem();
            Set<String> roluri = new LinkedHashSet<>();

            model.setRowCount(0);
            for (Object[] utilizator : utilizatori) {
                model.addRow(utilizator);
                if (utilizator[2] != null) {
                    roluri.add(utilizator[2].toString());
                }
            }

            // Refacem lista de roluri fara sa pierdem filtrul
            comboRol.removeAllItems();
            comboRol.addItem("Toate rolurile");
            for (String rol : roluri) {
                comboRol.addItem(rol);
            }
            if (rolAnterior != null && roluri.contains(rolAnterior)) {
                comboRol.setSelectedItem(rolAnterior);
            } else {
                comboRol.setSelectedItem("Toate rolurile");
            }

            aplicaFiltre();
            tabelUtilizatori.clearSelection();
            actualizeazaButoane();

        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private void aplicaFiltre() {
        String cautare = textCautare.getText().trim().toLowerCase();
        String rolSelectat = (String) comboRol.getSelectedItem();

        sorter.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            @Override
            public boolean include(
                    Entry<? extends DefaultTableModel, ? extends Integer> entry
            ) {
                String username = entry.getStringValue(1).toLowerCase();
                String rol = entry.getStringValue(2);

                boolean corespundeCautarii = username.contains(cautare);
                boolean corespundeRolului = rolSelectat == null
                        || rolSelectat.equals("Toate rolurile")
                        || rol.equalsIgnoreCase(rolSelectat);

                return corespundeCautarii && corespundeRolului;
            }
        });
    }

    private int obtineIdContSelectat() {
        int randVizibil = tabelUtilizatori.getSelectedRow();
        if (randVizibil == -1) {
            JOptionPane.showMessageDialog(
                    utilizatoriPanel, "Selecteaza mai intai un utilizator!",
                    "Atentie", JOptionPane.WARNING_MESSAGE
            );
            return -1;
        }

        // Convertim randul dupa sortare sau filtrare
        int randModel = tabelUtilizatori.convertRowIndexToModel(randVizibil);
        return (int) model.getValueAt(randModel, 0);
    }

    private String obtineUsernameSelectat() {
        int randModel = tabelUtilizatori.convertRowIndexToModel(
                tabelUtilizatori.getSelectedRow());
        return model.getValueAt(randModel, 1).toString();
    }

    private void deschideFormularCreare() {
        Window parinte = SwingUtilities.getWindowAncestor(utilizatoriPanel);
        UtilizatorForm formular = new UtilizatorForm(parinte);
        formular.setVisible(true);

        if (formular.esteSalvat()) {
            incarcaUtilizatori();
        }
    }

    private void modificaCont() {
        int idCont = obtineIdContSelectat();
        if (idCont == -1) {
            return;
        }

        // Propriul cont de administrator nu poate fi modificat aici
        if (idCont == idAdministrator) {
            JOptionPane.showMessageDialog(
                    utilizatoriPanel,
                    "Nu poti modifica propriul cont din aceasta sectiune!",
                    "Operatie indisponibila", JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        deschideFormular(idCont, UtilizatorForm.Operatie.MODIFICARE);
    }

    private void reseteazaParola() {
        int idCont = obtineIdContSelectat();
        if (idCont == -1) {
            return;
        }

        deschideFormular(idCont, UtilizatorForm.Operatie.RESETARE_PAROLA);
    }

    private void deschideFormular(int idCont, UtilizatorForm.Operatie operatie) {
        Window parinte = SwingUtilities.getWindowAncestor(utilizatoriPanel);
        UtilizatorForm formular = new UtilizatorForm(parinte, idCont, operatie);
        formular.setVisible(true);

        if (formular.esteSalvat()) {
            incarcaUtilizatori();
        }
    }

    private void stergeCont() {
        int idCont = obtineIdContSelectat();
        if (idCont == -1) {
            return;
        }

        // Blocam stergerea propriului cont
        if (idCont == idAdministrator) {
            JOptionPane.showMessageDialog(
                    utilizatoriPanel,
                    "Nu iti poti sterge propriul cont!",
                    "Stergere imposibila",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        try {
            // Verificam proiectele clientului
            if (utilizatorDAO.clientAreProiectePlanificateSauInLucru(idCont)) {
                afiseazaBlocareProiecte();
                return;
            }

            String username = obtineUsernameSelectat();
            int alegere = JOptionPane.showConfirmDialog(
                    utilizatoriPanel,
                    "Sigur doresti sa stergi contul \"" + username + "\"?\n"
                            + "Angajatul sau clientul asociat nu va fi sters.",
                    "Confirmare stergere",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );

            if (alegere != JOptionPane.YES_OPTION) {
                return;
            }

            // Stergerea este verificata si in interogarea SQL
            if (utilizatorDAO.stergeCont(idCont, idAdministrator)) {
                JOptionPane.showMessageDialog(
                        utilizatoriPanel,
                        "Contul a fost sters cu succes!"
                );
            } else if (utilizatorDAO.clientAreProiectePlanificateSauInLucru(idCont)) {
                afiseazaBlocareProiecte();
            } else {
                JOptionPane.showMessageDialog(
                        utilizatoriPanel,
                        "Contul nu a putut fi sters!",
                        "Atentie",
                        JOptionPane.WARNING_MESSAGE
                );
            }

            incarcaUtilizatori();

        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private void afiseazaBlocareProiecte() {
        JOptionPane.showMessageDialog(
                utilizatoriPanel,
                "Contul nu poate fi sters deoarece clientul are "
                        + "unul sau mai multe proiecte planificate sau in lucru!",
                "Stergere imposibila",
                JOptionPane.WARNING_MESSAGE
        );
    }

    private void afiseazaEroare(SQLException e) {
        JOptionPane.showMessageDialog(
                utilizatoriPanel, "Eroare la baza de date!\n" + e.getMessage(),
                "Eroare", JOptionPane.ERROR_MESSAGE
        );
    }

    public JPanel getUtilizatoriPanel() {
        return utilizatoriPanel;
    }
}
