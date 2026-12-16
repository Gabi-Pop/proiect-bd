
package gestiuneit.view;

import gestiuneit.dao.DepartamentDAO;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableRowSorter;

import java.sql.SQLException;
import java.util.List;
import java.util.regex.Pattern;

public class DepartamentePanel {

    // Componentele din GUI Designer
    private JPanel departamentePanel;
    private JLabel labelTitlu;
    private JLabel labelSubtitlu;

    private JPanel filtrePanel;
    private JTextField textCautare;

    private JPanel actiuniPanel;

    private JButton buttonAdauga;
    private JButton buttonModifica;
    private JButton buttonSterge;
    private JButton buttonReimprospatare;

    private JScrollPane scrollDepartamente;
    private JTable tabelDepartamente;

    private TableRowSorter<DefaultTableModel> sorter;
    private final DepartamentDAO departamentDAO = new DepartamentDAO();

    public DepartamentePanel() {

        // Configuram modelul tabelului
        DefaultTableModel model = new DefaultTableModel(
                new String[]{"ID", "Denumire", "Nr. angajati"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return columnIndex == 1 ? String.class : Integer.class;
            }
        };

        tabelDepartamente.setModel(model);

        // Configuram sortarea si filtrarea
        sorter = new TableRowSorter<>(model);
        tabelDepartamente.setRowSorter(sorter);

        // Stabilim dimensiunile coloanelor
        TableColumnModel coloane = tabelDepartamente.getColumnModel();

        coloane.getColumn(0).setMinWidth(60);
        coloane.getColumn(0).setMaxWidth(60);
        coloane.getColumn(0).setPreferredWidth(60);

        coloane.getColumn(2).setMinWidth(140);
        coloane.getColumn(2).setMaxWidth(140);
        coloane.getColumn(2).setPreferredWidth(140);

        // Aliniem ID-ul la stanga
        DefaultTableCellRenderer aliniereStanga =
                new DefaultTableCellRenderer();

        aliniereStanga.setHorizontalAlignment(SwingConstants.LEFT);

        coloane.getColumn(0).setCellRenderer(aliniereStanga);

        // Pastram fontul tabelului si pentru antet
        tabelDepartamente.getTableHeader().setFont(
                tabelDepartamente.getFont()
        );

        // Permitem selectarea unui singur departament
        tabelDepartamente.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        // Configuram campul de cautare
        textCautare.putClientProperty(
                "JTextField.placeholderText",
                "Caută departament..."
        );

        // Filtram tabelul la modificarea textului
        textCautare.getDocument().addDocumentListener(
                new DocumentListener() {

                    @Override
                    public void insertUpdate(DocumentEvent e) {
                        aplicaFiltru();
                    }

                    @Override
                    public void removeUpdate(DocumentEvent e) {
                        aplicaFiltru();
                    }

                    @Override
                    public void changedUpdate(DocumentEvent e) {
                        aplicaFiltru();
                    }
                }
        );

        // Incarcam departamentele
        incarcaDepartamente();

        // Actiunile butoanelor
        buttonAdauga.addActionListener(e -> adaugaDepartament());
        buttonModifica.addActionListener(e -> modificaDepartament());
        buttonSterge.addActionListener(e -> stergeDepartament());
        buttonReimprospatare.addActionListener(e -> incarcaDepartamente());
    }

    private void aplicaFiltru() {

        String cautare = textCautare.getText().trim();

        // Eliminam filtrul daca nu exista text
        if (cautare.isEmpty()) {
            sorter.setRowFilter(null);
            return;
        }

        // Cautam dupa denumirea departamentului
        sorter.setRowFilter(
                RowFilter.regexFilter(
                        "(?iu)" + Pattern.quote(cautare),
                        1
                )
        );
    }

    private void incarcaDepartamente() {

        try {

            // Citim departamentele din baza de date
            List<Object[]> departamente =
                    departamentDAO.obtineDepartamente();

            DefaultTableModel model =
                    (DefaultTableModel) tabelDepartamente.getModel();

            // Golim tabelul
            model.setRowCount(0);

            // Adaugam departamentele
            for (Object[] departament : departamente) {
                model.addRow(departament);
            }

            // Pastram filtrul de cautare
            aplicaFiltru();

        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private void adaugaDepartament() {

        String denumire = cereDenumire(
                "Adauga departament", ""
        );

        // Verificam daca introducerea a fost anulata
        if (denumire == null) {
            return;
        }

        try {

            // Verificam daca denumirea este deja folosita
            if (departamentDAO.existaDenumire(denumire, -1)) {

                JOptionPane.showMessageDialog(
                        departamentePanel,
                        "Exista deja un departament cu aceasta denumire!",
                        "Atentie",
                        JOptionPane.WARNING_MESSAGE
                );

                return;
            }

            // Salvam departamentul
            departamentDAO.adaugaDepartament(denumire);

            JOptionPane.showMessageDialog(
                    departamentePanel,
                    "Departamentul a fost adaugat cu succes!"
            );

            incarcaDepartamente();

        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private void modificaDepartament() {

        int rand = obtineRandSelectat();

        if (rand == -1) {
            return;
        }

        // Citim departamentul selectat
        DefaultTableModel model =
                (DefaultTableModel) tabelDepartamente.getModel();

        int idDepartament = (int) model.getValueAt(rand, 0);
        String denumireVeche = model.getValueAt(rand, 1).toString();

        String denumireNoua = cereDenumire(
                "Modifica departament",
                denumireVeche
        );

        if (denumireNoua == null) {
            return;
        }

        try {

            // Verificam daca noua denumire exista deja
            if (departamentDAO.existaDenumire(
                    denumireNoua, idDepartament)) {

                JOptionPane.showMessageDialog(
                        departamentePanel,
                        "Exista deja un departament cu aceasta denumire!",
                        "Atentie",
                        JOptionPane.WARNING_MESSAGE
                );

                return;
            }

            // Actualizam departamentul
            boolean modificat = departamentDAO.modificaDepartament(
                    idDepartament, denumireNoua
            );

            if (modificat) {

                JOptionPane.showMessageDialog(
                        departamentePanel,
                        "Departamentul a fost modificat cu succes!"
                );

            } else {

                JOptionPane.showMessageDialog(
                        departamentePanel,
                        "Departamentul nu mai exista!",
                        "Atentie",
                        JOptionPane.WARNING_MESSAGE
                );
            }

            incarcaDepartamente();

        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private void stergeDepartament() {

        int rand = obtineRandSelectat();

        if (rand == -1) {
            return;
        }

        // Citim datele departamentului selectat
        DefaultTableModel model =
                (DefaultTableModel) tabelDepartamente.getModel();

        int idDepartament = (int) model.getValueAt(rand, 0);
        String denumire = model.getValueAt(rand, 1).toString();
        int nrAngajati = (int) model.getValueAt(rand, 2);

        // Nu stergem departamentele care au angajati
        if (nrAngajati > 0) {

            JOptionPane.showMessageDialog(
                    departamentePanel,
                    "Departamentul nu poate fi sters deoarece are "
                            + nrAngajati + " angajati asociati!",
                    "Stergere imposibila",
                    JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        // Cerem confirmarea stergerii
        int alegere = JOptionPane.showConfirmDialog(
                departamentePanel,
                "Sigur doresti sa stergi departamentul \"" + denumire + "\"?",
                "Confirmare stergere",
                JOptionPane.YES_NO_OPTION
        );

        if (alegere != JOptionPane.YES_OPTION) {
            return;
        }

        try {

            // Stergem departamentul din baza de date
            boolean sters = departamentDAO.stergeDepartament(idDepartament);

            if (sters) {

                JOptionPane.showMessageDialog(
                        departamentePanel,
                        "Departamentul a fost sters cu succes!"
                );

            } else {

                JOptionPane.showMessageDialog(
                        departamentePanel,
                        "Departamentul nu poate fi sters. "
                                + "Verifica daca are angajati asociati!",
                        "Stergere imposibila",
                        JOptionPane.WARNING_MESSAGE
                );
            }

            incarcaDepartamente();

        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private int obtineRandSelectat() {

        int rand = tabelDepartamente.getSelectedRow();

        // Verificam daca a fost selectat un departament
        if (rand == -1) {

            JOptionPane.showMessageDialog(
                    departamentePanel,
                    "Selecteaza mai intai un departament!",
                    "Atentie",
                    JOptionPane.WARNING_MESSAGE
            );

            return -1;
        }

        // Obtinem pozitia randului din model
        return tabelDepartamente.convertRowIndexToModel(rand);
    }

    private String cereDenumire(String titlu, String valoareInitiala) {

        String denumire = (String) JOptionPane.showInputDialog(
                departamentePanel,
                "Denumirea departamentului:",
                titlu,
                JOptionPane.PLAIN_MESSAGE,
                null,
                null,
                valoareInitiala
        );

        if (denumire == null) {
            return null;
        }

        denumire = denumire.trim();

        // Verificam lungimea denumirii
        if (denumire.isEmpty() || denumire.length() > 100) {

            JOptionPane.showMessageDialog(
                    departamentePanel,
                    "Denumirea trebuie sa contina intre 1 si 100 de caractere!",
                    "Date invalide",
                    JOptionPane.WARNING_MESSAGE
            );

            return null;
        }

        return denumire;
    }

    private void afiseazaEroare(SQLException e) {

        JOptionPane.showMessageDialog(
                departamentePanel,
                "A aparut o eroare la baza de date!\n" + e.getMessage(),
                "Eroare",
                JOptionPane.ERROR_MESSAGE
        );
    }

    public JPanel getDepartamentePanel() {
        return departamentePanel;
    }
}