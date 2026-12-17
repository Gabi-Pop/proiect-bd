package gestiuneit.view;

import gestiuneit.dao.LivrabilDAO;
import gestiuneit.model.Livrabil;
import gestiuneit.model.Utilizator;

import javax.swing.*;
import java.awt.Dialog;
import java.awt.Window;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;

public class LivrabilForm extends JDialog {

    // Componentele create in GUI Designer
    private JPanel formularPanel;
    private JLabel labelTitlu;
    private JLabel labelProiect;
    private JComboBox<LivrabilDAO.Optiune> comboProiect;
    private JTextField textDenumire;
    private JTextField textTermenDePredare;
    private JComboBox<StareOptiune> comboStare;
    private JTextField textDataPredarii;
    private JButton buttonSalveaza;
    private JButton buttonAnuleaza;

    private record StareOptiune(String cod, String denumire) {
        @Override
        public String toString() {
            return denumire;
        }
    }

    private final LivrabilDAO livrabilDAO = new LivrabilDAO();
    private final Utilizator utilizator;
    private final Livrabil livrabilExistent;
    private boolean salvat;

    public LivrabilForm(Window parinte, Utilizator utilizator,
                        Livrabil livrabilExistent) {
        super(parinte, livrabilExistent == null ? "Adauga livrabil" : "Modifica livrabil",
                Dialog.ModalityType.APPLICATION_MODAL);

        this.utilizator = Objects.requireNonNull(utilizator);
        this.livrabilExistent = livrabilExistent;

        if (utilizator.getIdRol() != 1 && utilizator.getIdRol() != 2) {
            throw new IllegalArgumentException("Nu ai dreptul sa gestionezi livrabile.");
        }

        setContentPane(formularPanel);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setResizable(false);

        labelTitlu.setText(livrabilExistent == null ? "Adauga livrabil" : "Modifica livrabil");
        textDataPredarii.setEditable(false);

        configureazaFormular();
        buttonSalveaza.addActionListener(e -> salveaza());
        buttonAnuleaza.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(buttonSalveaza);

        pack();
        setLocationRelativeTo(parinte);
    }

    private void configureazaFormular() {
        comboStare.removeAllItems();
        comboStare.addItem(new StareOptiune(Livrabil.IN_PREGATIRE, "In pregatire"));
        comboStare.addItem(new StareOptiune(Livrabil.PREDAT, "Predat"));
        comboStare.addItem(new StareOptiune(Livrabil.RESPINS, "Respins"));
        comboStare.addActionListener(e -> actualizeazaDataPredarii());

        try {
            comboProiect.removeAllItems();
            for (LivrabilDAO.Optiune optiune :
                    livrabilDAO.obtineProiecteGestionabile(utilizator)) {
                comboProiect.addItem(optiune);
            }
            comboProiect.setSelectedIndex(-1);

            if (livrabilExistent == null) {
                textDenumire.setText("");
                textTermenDePredare.setText("");
                textDataPredarii.setText("");
                comboStare.setSelectedIndex(0);
            } else {
                textDenumire.setText(livrabilExistent.getDenumire());
                textTermenDePredare.setText(dataText(livrabilExistent.getTermenPredare()));
                selecteazaProiect(livrabilExistent.getIdProiect());
                selecteazaStare(livrabilExistent.getStare());
                comboProiect.setEnabled(false);
            }

            if (comboProiect.getItemCount() == 0
                    || (livrabilExistent != null && comboProiect.getSelectedItem() == null)) {
                buttonSalveaza.setEnabled(false);
                avertizare("Nu exista proiecte active disponibile pentru aceasta operatie.");
            }
            actualizeazaDataPredarii();

        } catch (SQLException e) {
            buttonSalveaza.setEnabled(false);
            afiseazaEroare(e);
        }
    }

    private void selecteazaProiect(int idProiect) {
        for (int i = 0; i < comboProiect.getItemCount(); i++) {
            if (comboProiect.getItemAt(i).id() == idProiect) {
                comboProiect.setSelectedIndex(i);
                return;
            }
        }
        comboProiect.setSelectedIndex(-1);
    }

    private void selecteazaStare(String stare) {
        for (int i = 0; i < comboStare.getItemCount(); i++) {
            if (comboStare.getItemAt(i).cod().equals(stare)) {
                comboStare.setSelectedIndex(i);
                return;
            }
        }
        comboStare.setSelectedIndex(0);
    }

    private void actualizeazaDataPredarii() {
        StareOptiune stare = (StareOptiune) comboStare.getSelectedItem();
        if (stare == null || !Livrabil.PREDAT.equals(stare.cod())) {
            textDataPredarii.setText("");
            return;
        }

        // Pastram data primei predari daca livrabilul era deja predat.
        LocalDate data = livrabilExistent != null
                && Livrabil.PREDAT.equals(livrabilExistent.getStare())
                && livrabilExistent.getDataPredare() != null
                ? livrabilExistent.getDataPredare() : LocalDate.now();
        textDataPredarii.setText(data.toString());
    }

    private static String dataText(LocalDate data) {
        return data == null ? "" : data.toString();
    }

    private LocalDate citesteTermen() {
        String text = textTermenDePredare.getText().trim();
        if (text.isEmpty()) return null;
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Termenul de predare trebuie sa fie o data valida in format yyyy-MM-dd.");
        }
    }

    private Livrabil citesteDate() {
        LivrabilDAO.Optiune proiect =
                (LivrabilDAO.Optiune) comboProiect.getSelectedItem();
        StareOptiune stare = (StareOptiune) comboStare.getSelectedItem();
        String denumire = textDenumire.getText().trim();

        if (proiect == null) {
            throw new IllegalArgumentException("Selecteaza proiectul.");
        }
        if (denumire.isEmpty() || denumire.length() > 100) {
            throw new IllegalArgumentException(
                    "Denumirea trebuie sa contina intre 1 si 100 de caractere.");
        }
        if (stare == null) {
            throw new IllegalArgumentException("Selecteaza starea livrabilului.");
        }

        Livrabil livrabil = new Livrabil();
        livrabil.setIdLivrabil(livrabilExistent == null
                ? 0 : livrabilExistent.getIdLivrabil());
        livrabil.setIdProiect(proiect.id());
        livrabil.setDenumire(denumire);
        livrabil.setTermenPredare(citesteTermen());
        livrabil.setStare(stare.cod());
        return livrabil;
    }

    private void salveaza() {
        try {
            Livrabil livrabil = citesteDate();

            if (livrabilExistent == null) {
                livrabilDAO.adaugaLivrabil(livrabil, utilizator);
            } else if (!livrabilDAO.modificaLivrabil(livrabil, utilizator)) {
                avertizare("Livrabilul nu mai poate fi modificat sau proiectul este inchis.");
                return;
            }

            salvat = true;
            dispose();
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
        } catch (SQLException e) {
            afiseazaEroare(e);
        }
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

    public boolean isSalvat() {
        return salvat;
    }
}