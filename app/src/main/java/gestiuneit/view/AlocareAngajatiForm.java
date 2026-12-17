package gestiuneit.view;

import gestiuneit.dao.AlocareDAO;
import gestiuneit.model.Proiect;
import gestiuneit.model.Utilizator;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.Dialog;
import java.awt.Window;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;

public class AlocareAngajatiForm extends JDialog {

    // Componentele din GUI Designer
    private JPanel formularPanel;
    private JLabel labelTitlu;
    private JScrollPane scrollAlocari;
    private JTable tabelAlocari;

    private JPanel filtrePanel;
    private JLabel labelClient;
    private JLabel numeProiect;
    private JLabel labelProiect;
    private JLabel labelManager;
    private JLabel numeManager;
    private JLabel labelStare;
    private JLabel stare;
    private JLabel numeClient;

    private JPanel alocarePanel;
    private JLabel labelAngajat;
    private JComboBox<AlocareDAO.Optiune> comboAngajat;
    private JLabel labelDataAlocarii;
    private JTextField textDataAlocare;
    private JLabel labelRol;
    private JTextField textRolProiect;

    private JButton buttonAlocare;
    private JButton buttonEliminare;
    private JButton buttonInchide;

    private final AlocareDAO alocareDAO = new AlocareDAO();
    private final Utilizator utilizator;
    private final int idProiect;
    private final DefaultTableModel model;

    public AlocareAngajatiForm(Window parinte, Utilizator utilizator,
                               Proiect proiect) {
        super(parinte, "Alocare angajati", Dialog.ModalityType.APPLICATION_MODAL);

        this.utilizator = Objects.requireNonNull(utilizator);
        Objects.requireNonNull(proiect);
        this.idProiect = proiect.getIdProiect();

        setContentPane(formularPanel);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setResizable(false);

        labelTitlu.setText("Alocare angajati");
        numeProiect.setText(proiect.getDenumire());
        numeClient.setText(textSauLiniuta(proiect.getDenumireClient()));
        numeManager.setText(textSauLiniuta(proiect.getNumeManager()));
        stare.setText(denumireStare(proiect.getStare()));

        // Pregatim tabelul cu alocari
        model = new DefaultTableModel(new String[]{
                "ID", "Angajat", "Functie", "Rol in proiect", "Data alocarii"
        }, 0) {
            @Override
            public boolean isCellEditable(int rand, int coloana) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int coloana) {
                return switch (coloana) {
                    case 0 -> Integer.class;
                    case 4 -> LocalDate.class;
                    default -> String.class;
                };
            }
        };

        tabelAlocari.setModel(model);
        tabelAlocari.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelAlocari.setRowSorter(new TableRowSorter<>(model));
        tabelAlocari.getColumnModel().removeColumn(
                tabelAlocari.getColumnModel().getColumn(0)
        );
        tabelAlocari.getTableHeader().setFont(tabelAlocari.getFont());

        textDataAlocare.setText(LocalDate.now().toString());

        tabelAlocari.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualizeazaButoane();
            }
        });
        comboAngajat.addActionListener(e -> actualizeazaButoane());
        buttonAlocare.addActionListener(e -> adaugaAlocare());
        buttonEliminare.addActionListener(e -> eliminaAlocare());
        buttonInchide.addActionListener(e -> dispose());

        incarcaDate();
        getRootPane().setDefaultButton(buttonAlocare);
        pack();
        setLocationRelativeTo(parinte);
    }

    private void incarcaDate() {
        try {
            List<Object[]> alocari = alocareDAO.obtineAlocari(idProiect, utilizator);
            List<AlocareDAO.Optiune> angajati =
                    alocareDAO.obtineAngajatiDisponibili(idProiect, utilizator);

            model.setRowCount(0);
            for (Object[] alocare : alocari) {
                model.addRow(alocare);
            }
            tabelAlocari.clearSelection();

            // Afisam doar angajatii nealocati
            comboAngajat.removeAllItems();
            for (AlocareDAO.Optiune angajat : angajati) {
                comboAngajat.addItem(angajat);
            }
            comboAngajat.setSelectedIndex(-1);
            comboAngajat.setEnabled(!angajati.isEmpty());
            actualizeazaButoane();

        } catch (SQLException e) {
            afiseazaEroare(e);
            blocheazaActiuni();
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
            blocheazaActiuni();
        }
    }

    private void actualizeazaButoane() {
        buttonAlocare.setEnabled(comboAngajat.getSelectedItem() != null);
        buttonEliminare.setEnabled(tabelAlocari.getSelectedRow() >= 0);
    }

    private void blocheazaActiuni() {
        comboAngajat.setEnabled(false);
        buttonAlocare.setEnabled(false);
        buttonEliminare.setEnabled(false);
    }

    private void adaugaAlocare() {
        AlocareDAO.Optiune angajat =
                (AlocareDAO.Optiune) comboAngajat.getSelectedItem();
        if (angajat == null) {
            avertizare("Selecteaza un angajat.");
            return;
        }

        String rol = textRolProiect.getText().trim();
        if (rol.isEmpty() || rol.length() > 50) {
            avertizare("Rolul in proiect trebuie sa contina intre 1 si 50 de caractere.");
            return;
        }

        LocalDate data;
        try {
            data = LocalDate.parse(textDataAlocare.getText().trim());
        } catch (DateTimeParseException e) {
            avertizare("Data alocarii trebuie sa fie in formatul yyyy-MM-dd.");
            return;
        }

        try {
            alocareDAO.adaugaAlocare(
                    idProiect, angajat.id(), rol, data, utilizator);
            textRolProiect.setText("");
            incarcaDate();
            mesaj("Angajatul a fost alocat proiectului.");

        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                avertizare("Angajatul este deja alocat acestui proiect.");
                incarcaDate();
            } else if ("23503".equals(e.getSQLState())) {
                avertizare("Angajatul sau proiectul nu mai exista.");
                incarcaDate();
            } else {
                afiseazaEroare(e);
            }
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
            incarcaDate();
        }
    }

    private void eliminaAlocare() {
        int rand = tabelAlocari.getSelectedRow();
        if (rand < 0) {
            avertizare("Selecteaza mai intai un angajat alocat.");
            return;
        }

        int randModel = tabelAlocari.convertRowIndexToModel(rand);
        int idAngajat = ((Number) model.getValueAt(randModel, 0)).intValue();
        String nume = model.getValueAt(randModel, 1).toString();

        int raspuns = JOptionPane.showConfirmDialog(
                this,
                "Sigur doresti sa elimini din proiect angajatul " + nume + "?",
                "Confirmare eliminare",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (raspuns != JOptionPane.YES_OPTION) return;

        try {
            if (alocareDAO.eliminaAlocare(idProiect, idAngajat, utilizator)) {
                incarcaDate();
                mesaj("Alocarea a fost eliminata.");
            } else {
                incarcaDate();
                avertizare("Alocarea nu mai exista. Lista a fost actualizata.");
            }
        } catch (SQLException e) {
            afiseazaEroare(e);
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
            incarcaDate();
        }
    }

    private static String denumireStare(String cod) {
        if (Proiect.PLANIFICAT.equals(cod)) return "Planificat";
        if (Proiect.IN_LUCRU.equals(cod)) return "In lucru";
        return textSauLiniuta(cod);
    }

    private static String textSauLiniuta(String valoare) {
        return valoare == null || valoare.isBlank() ? "-" : valoare;
    }

    private void mesaj(String text) {
        JOptionPane.showMessageDialog(this, text);
    }

    private void avertizare(String text) {
        JOptionPane.showMessageDialog(this, text,
                "Atentie", JOptionPane.WARNING_MESSAGE);
    }

    private void afiseazaEroare(SQLException e) {
        JOptionPane.showMessageDialog(this,
                "Operatia nu a putut fi efectuata.\n" + e.getMessage(),
                "Eroare baza de date", JOptionPane.ERROR_MESSAGE);
    }
}
