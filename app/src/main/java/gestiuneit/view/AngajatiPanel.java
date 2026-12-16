package gestiuneit.view;

import gestiuneit.dao.AngajatDAO;
import gestiuneit.model.Angajat;
import gestiuneit.model.Utilizator;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class AngajatiPanel {

    // Panourile create in GUI Designer
    private JPanel angajatiPanel;
    private JPanel filtrePanel;
    private JPanel actiuniPanel;

    // Etichetele din partea de sus
    private JLabel labelTitlu;
    private JLabel labelSubtitlu;
    private JLabel labelDepartament;

    // Componentele pentru cautare si filtrare
    private JTextField textCautare;
    private JComboBox<String> comboDepartament;

    // Butoanele pentru gestionarea angajatilor
    private JButton buttonAdauga;
    private JButton buttonModifica;
    private JButton buttonSterge;
    private JButton buttonDetalii;
    private JButton buttonReimprospatare;

    // Tabelul cu angajati
    private JScrollPane scrollAngajati;
    private JTable tabelAngajati;

    private final AngajatDAO angajatDAO = new AngajatDAO();
    private final DefaultTableModel model;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final boolean esteAdministrator;

    public AngajatiPanel(Utilizator utilizator) {

        // Pregatim tabelul cu datele angajatilor
        model = new DefaultTableModel(
                new String[]{"ID", "Nume", "Prenume", "Functie",
                        "Departament", "Email", "Cont"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabelAngajati.setModel(model);
        tabelAngajati.getColumnModel().removeColumn(
                tabelAngajati.getColumnModel().getColumn(0)
        );
        tabelAngajati.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Permitem sortarea si filtrarea tabelului
        sorter = new TableRowSorter<>(model);
        tabelAngajati.setRowSorter(sorter);

        // Doar administratorul poate modifica angajatii
        esteAdministrator = utilizator.getIdRol() == 1;
        buttonAdauga.setVisible(esteAdministrator);
        buttonModifica.setVisible(esteAdministrator);
        buttonSterge.setVisible(esteAdministrator);

        // Adaugam un text ajutator pentru cautare
        textCautare.putClientProperty(
                "JTextField.placeholderText",
                "Caută dupa nume..."
        );
        incarcaAngajati();

        // Cautam dupa nume si prenume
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

        // Filtram angajatii dupa departament
        comboDepartament.addActionListener(e -> aplicaFiltre());

        // Actiunile disponibile doar administratorului
        if (esteAdministrator) {
            buttonAdauga.addActionListener(e -> deschideFormular(null));

            buttonModifica.addActionListener(e -> {
                int id = obtineIdAngajatSelectat();
                if (id == -1) return;

                try {
                    Angajat angajat = angajatDAO.obtineAngajatDupaId(id);
                    if (angajat == null) {
                        afiseazaMesaj("Angajatul nu mai exista. Reimprospateaza lista.");
                        return;
                    }
                    deschideFormular(angajat);
                } catch (SQLException ex) {
                    afiseazaEroare(ex);
                }
            });

            buttonSterge.addActionListener(e -> stergeAngajatSelectat());
        }

        // Actiuni disponibile si Project Managerului
        buttonDetalii.addActionListener(e -> afiseazaDetalii());
        buttonReimprospatare.addActionListener(e -> incarcaAngajati());
    }

    private void incarcaAngajati() {
        try {
            List<Object[]> angajati = angajatDAO.obtineAngajati();
            Set<String> departamente = new LinkedHashSet<>();
            String selectie = (String) comboDepartament.getSelectedItem();

            // Reincarcam randurile din PostgreSQL
            model.setRowCount(0);
            for (Object[] angajat : angajati) {
                model.addRow(angajat);
                if (angajat[4] != null) {
                    departamente.add(angajat[4].toString());
                }
            }

            // Actualizam lista de filtre
            comboDepartament.removeAllItems();
            comboDepartament.addItem("Toate departamentele");
            for (String departament : departamente) {
                comboDepartament.addItem(departament);
            }

            if (selectie != null && departamente.contains(selectie)) {
                comboDepartament.setSelectedItem(selectie);
            } else {
                comboDepartament.setSelectedIndex(0);
            }

            aplicaFiltre();
        } catch (SQLException ex) {
            afiseazaEroare(ex);
        }
    }

    private void aplicaFiltre() {
        String cautare = textCautare.getText().trim().toLowerCase(Locale.ROOT);
        String departament = (String) comboDepartament.getSelectedItem();

        // Afisam doar angajatii care respecta ambele filtre
        sorter.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> entry) {
                String numeComplet = (
                        entry.getStringValue(1) + " " + entry.getStringValue(2)
                ).toLowerCase(Locale.ROOT);
                String dep = entry.getStringValue(4);

                boolean numePotrivit = cautare.isEmpty()
                        || numeComplet.contains(cautare);
                boolean departamentPotrivit = departament == null
                        || departament.equals("Toate departamentele")
                        || departament.equals(dep);

                return numePotrivit && departamentPotrivit;
            }
        });
    }

    private int obtineIdAngajatSelectat() {
        int rand = tabelAngajati.getSelectedRow();

        // Verificam daca a fost selectat un angajat
        if (rand == -1) {
            afiseazaMesaj("Selecteaza mai intai un angajat!");
            return -1;
        }

        int randModel = tabelAngajati.convertRowIndexToModel(rand);
        return ((Number) model.getValueAt(randModel, 0)).intValue();
    }

    private void deschideFormular(Angajat angajatExistent) {
        try {
            List<AngajatDAO.DepartamentOptiune> departamente =
                    angajatDAO.obtineDepartamente();

            if (departamente.isEmpty()) {
                afiseazaMesaj("Adauga mai intai un departament.");
                return;
            }

            AngajatForm formular = new AngajatForm(departamente, angajatExistent);
            String titlu = angajatExistent == null
                    ? "Adauga angajat" : "Modifica angajat";

            while (true) {
                // Afisam formularul construit in GUI Designer
                int alegere = JOptionPane.showConfirmDialog(
                        angajatiPanel,
                        formular.getFormularPanel(),
                        titlu,
                        JOptionPane.OK_CANCEL_OPTION,
                        JOptionPane.PLAIN_MESSAGE
                );

                if (alegere != JOptionPane.OK_OPTION) {
                    return;
                }

                try {
                    // Validam si salvam informatiile introduse
                    Angajat angajat = formular.citesteDate();
                    if (angajatExistent == null) {
                        angajatDAO.adaugaAngajat(angajat);
                    } else if (!angajatDAO.modificaAngajat(angajat)) {
                        afiseazaMesaj("Angajatul nu mai exista in baza de date.");
                        incarcaAngajati();
                        return;
                    }

                    incarcaAngajati();
                    afiseazaMesaj(angajatExistent == null
                            ? "Angajatul a fost adaugat."
                            : "Datele angajatului au fost modificate.");
                    return;
                } catch (IllegalArgumentException ex) {
                    // Permitem corectarea campurilor fara a pierde datele
                    afiseazaMesaj(ex.getMessage());
                }
            }
        } catch (SQLException ex) {
            afiseazaEroare(ex);
        }
    }

    private void stergeAngajatSelectat() {
        int id = obtineIdAngajatSelectat();
        if (id == -1) return;

        // Solicitam confirmarea inainte de stergere
        int alegere = JOptionPane.showConfirmDialog(
                angajatiPanel,
                "Sigur doresti sa stergi angajatul selectat?",
                "Confirmare stergere",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (alegere != JOptionPane.YES_OPTION) return;

        try {
            // Stergem doar angajatii fara cont sau activitati asociate
            if (angajatDAO.stergeAngajat(id)) {
                incarcaAngajati();
                afiseazaMesaj("Angajatul a fost sters.");
            } else {
                afiseazaMesaj(
                        "Angajatul nu poate fi sters: are un cont sau " +
                                "inregistrari asociate (proiecte, sarcini, pontaje etc.). " +
                                "Conturile se gestioneaza din Utilizatori."
                );
            }
        } catch (SQLException ex) {
            afiseazaEroare(ex);
        }
    }

    private void afiseazaDetalii() {
        int id = obtineIdAngajatSelectat();
        if (id == -1) return;

        try {
            // Citim toate datele angajatului selectat
            Angajat angajat = angajatDAO.obtineAngajatDupaId(id);
            if (angajat == null) {
                afiseazaMesaj("Angajatul nu mai exista in baza de date.");
                incarcaAngajati();
                return;
            }

            int randModel = tabelAngajati.convertRowIndexToModel(
                    tabelAngajati.getSelectedRow()
            );
            String departament = model.getValueAt(randModel, 4).toString();
            String cont = model.getValueAt(randModel, 6).toString();
            String telefon = angajat.getTelefon() == null
                    ? "-" : angajat.getTelefon();
            String data = angajat.getDataAngajarii()
                    .format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));

            // Afisam si informatiile care nu apar in tabel
            JOptionPane.showMessageDialog(
                    angajatiPanel,
                    "Nume: " + angajat.getNume() +
                            "\nPrenume: " + angajat.getPrenume() +
                            "\nEmail: " + angajat.getEmail() +
                            "\nTelefon: " + telefon +
                            "\nFunctie: " + angajat.getFunctie() +
                            "\nDepartament: " + departament +
                            "\nData angajarii: " + data +
                            "\nCont: " + cont,
                    "Detalii angajat",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (SQLException ex) {
            afiseazaEroare(ex);
        }
    }

    private void afiseazaMesaj(String mesaj) {
        JOptionPane.showMessageDialog(angajatiPanel, mesaj);
    }

    private void afiseazaEroare(SQLException ex) {
        JOptionPane.showMessageDialog(
                angajatiPanel,
                "Operatia nu a putut fi efectuata.\n" + ex.getMessage(),
                "Eroare baza de date",
                JOptionPane.ERROR_MESSAGE
        );
    }

    // Returnam panoul pentru a-l afisa in MainWindow
    public JPanel getAngajatiPanel() {
        return angajatiPanel;
    }
}