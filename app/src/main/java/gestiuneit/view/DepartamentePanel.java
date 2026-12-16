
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

    // Componentele create in GUI Designer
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

    // Obiectul pentru sortarea si filtrarea tabelului
    private TableRowSorter<DefaultTableModel> sorter;

    // Obiectul pentru accesarea bazei de date
    private final DepartamentDAO departamentDAO = new DepartamentDAO();

    public DepartamentePanel() {

        // Pregatim tabelul cu departamente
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

        // Asociem modelul cu tabelul
        tabelDepartamente.setModel(model);

        // Permitem sortarea si filtrarea departamentelor
        sorter = new TableRowSorter<>(model);
        tabelDepartamente.setRowSorter(sorter);

        // Obtinem coloanele tabelului
        TableColumnModel coloane = tabelDepartamente.getColumnModel();

        // Stabilim latimea coloanei ID
        coloane.getColumn(0).setMinWidth(60);
        coloane.getColumn(0).setMaxWidth(60);
        coloane.getColumn(0).setPreferredWidth(60);

        // Stabilim latimea coloanei Nr. angajati
        coloane.getColumn(2).setMinWidth(140);
        coloane.getColumn(2).setMaxWidth(140);
        coloane.getColumn(2).setPreferredWidth(140);

        // Aliniem valorile ID la stanga
        DefaultTableCellRenderer aliniereStanga =
                new DefaultTableCellRenderer();

        aliniereStanga.setHorizontalAlignment(SwingConstants.LEFT);

        coloane.getColumn(0).setCellRenderer(aliniereStanga);

        // Folosim pentru antet fontul ales in GUI Designer
        tabelDepartamente.getTableHeader().setFont(
                tabelDepartamente.getFont()
        );

        // Permitem selectarea unui singur departament
        tabelDepartamente.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        // Actualizam butoanele la schimbarea selectiei
        tabelDepartamente.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualizeazaButoane();
            }
        });
        actualizeazaButoane();

        // Afisam textul ajutator pentru cautare
        textCautare.putClientProperty(
                "JTextField.placeholderText",
                "Cauta departament..."
        );

        // Actualizam tabelul cand utilizatorul scrie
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

        // Incarcam departamentele din PostgreSQL
        incarcaDepartamente();

        // Actiunea butonului Adauga
        buttonAdauga.addActionListener(e -> adaugaDepartament());

        // Actiunea butonului Modifica
        buttonModifica.addActionListener(e -> modificaDepartament());

        // Actiunea butonului Sterge
        buttonSterge.addActionListener(e -> stergeDepartament());

        // Actiunea butonului Reimprospatare
        buttonReimprospatare.addActionListener(e -> incarcaDepartamente());
    }

    private void actualizeazaButoane() {
        boolean selectat = tabelDepartamente.getSelectedRow() >= 0;
        buttonModifica.setEnabled(selectat);
        buttonSterge.setEnabled(selectat);
    }

    private void aplicaFiltru() {

        // Obtinem textul introdus pentru cautare
        String cautare = textCautare.getText().trim();

        // Afisam toate departamentele daca nu exista cautare
        if (cautare.isEmpty()) {
            sorter.setRowFilter(null);
            actualizeazaButoane();
            return;
        }

        // Filtram departamentele dupa denumire
        sorter.setRowFilter(
                RowFilter.regexFilter(
                        "(?iu)" + Pattern.quote(cautare),
                        1
                )
        );
        actualizeazaButoane();
    }

    private void incarcaDepartamente() {

        try {

            // Obtinem departamentele din PostgreSQL
            List<Object[]> departamente =
                    departamentDAO.obtineDepartamente();

            // Obtinem modelul tabelului
            DefaultTableModel model =
                    (DefaultTableModel) tabelDepartamente.getModel();

            // Eliminam datele afisate anterior
            model.setRowCount(0);

            // Adaugam departamentele in tabel
            for (Object[] departament : departamente) {
                model.addRow(departament);
            }

            // Pastram filtrul de cautare
            aplicaFiltru();
            tabelDepartamente.clearSelection();
            actualizeazaButoane();

        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private void adaugaDepartament() {

        // Solicitam denumirea noului departament
        String denumire = cereDenumire(
                "Adauga departament", ""
        );

        // Verificam daca utilizatorul a anulat
        if (denumire == null) {
            return;
        }

        try {

            // Verificam daca denumirea exista deja
            if (departamentDAO.existaDenumire(denumire, -1)) {

                JOptionPane.showMessageDialog(
                        departamentePanel,
                        "Exista deja un departament cu aceasta denumire!",
                        "Atentie",
                        JOptionPane.WARNING_MESSAGE
                );

                return;
            }

            // Adaugam departamentul in baza de date
            departamentDAO.adaugaDepartament(denumire);

            JOptionPane.showMessageDialog(
                    departamentePanel,
                    "Departamentul a fost adaugat cu succes!"
            );

            // Actualizam tabelul
            incarcaDepartamente();

        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private void modificaDepartament() {

        // Verificam daca exista un departament selectat
        int rand = obtineRandSelectat();

        if (rand == -1) {
            return;
        }

        // Obtinem datele departamentului selectat
        DefaultTableModel model =
                (DefaultTableModel) tabelDepartamente.getModel();

        int idDepartament = (int) model.getValueAt(rand, 0);
        String denumireVeche = model.getValueAt(rand, 1).toString();

        // Solicitam noua denumire
        String denumireNoua = cereDenumire(
                "Modifica departament",
                denumireVeche
        );

        if (denumireNoua == null) {
            return;
        }

        try {

            // Verificam daca denumirea este deja folosita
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

            // Modificam departamentul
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

            // Actualizam tabelul
            incarcaDepartamente();

        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private void stergeDepartament() {

        // Verificam daca exista un departament selectat
        int rand = obtineRandSelectat();

        if (rand == -1) {
            return;
        }

        // Obtinem datele departamentului
        DefaultTableModel model =
                (DefaultTableModel) tabelDepartamente.getModel();

        int idDepartament = (int) model.getValueAt(rand, 0);
        String denumire = model.getValueAt(rand, 1).toString();
        int nrAngajati = (int) model.getValueAt(rand, 2);

        // Nu permitem stergerea departamentelor cu angajati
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

        // Solicitam confirmarea utilizatorului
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

            // Actualizam tabelul
            incarcaDepartamente();

        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private int obtineRandSelectat() {

        // Obtinem randul selectat din tabel
        int rand = tabelDepartamente.getSelectedRow();

        if (rand == -1) {

            JOptionPane.showMessageDialog(
                    departamentePanel,
                    "Selecteaza mai intai un departament!",
                    "Atentie",
                    JOptionPane.WARNING_MESSAGE
            );

            return -1;
        }

        // Convertim randul pentru a obtine datele corecte
        return tabelDepartamente.convertRowIndexToModel(rand);
    }

    private String cereDenumire(String titlu, String valoareInitiala) {

        // Afisam dialogul pentru introducerea denumirii
        String denumire = (String) JOptionPane.showInputDialog(
                departamentePanel,
                "Denumirea departamentului:",
                titlu,
                JOptionPane.PLAIN_MESSAGE,
                null,
                null,
                valoareInitiala
        );

        // Verificam daca utilizatorul a anulat
        if (denumire == null) {
            return null;
        }

        denumire = denumire.trim();

        // Verificam daca denumirea este valida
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

        // Afisam eroarea aparuta la accesarea bazei de date
        JOptionPane.showMessageDialog(
                departamentePanel,
                "A aparut o eroare la baza de date!\n" + e.getMessage(),
                "Eroare",
                JOptionPane.ERROR_MESSAGE
        );
    }

    // Returnam panoul pentru afisarea in MainWindow
    public JPanel getDepartamentePanel() {
        return departamentePanel;
    }
}
