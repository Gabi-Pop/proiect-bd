package gestiuneit.view;

import gestiuneit.dao.PontajDAO;
import gestiuneit.model.Pontaj;
import gestiuneit.model.Utilizator;

import javax.swing.*;
import java.awt.Dialog;
import java.awt.Window;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;

public class PontajForm extends JDialog {

    // Componentele create in GUI Designer
    private JPanel formularPanel;
    private JLabel labelTitlu;
    private JLabel labelSubtitlu;
    private JLabel labelAngajat;
    private JComboBox<PontajDAO.Optiune> comboAngajat;
    private JLabel labelSarcina;
    private JComboBox<PontajDAO.Optiune> comboSarcina;
    private JLabel labelDataLucru;
    private JLabel labelDataLucrata;
    private JTextField textDataLucru;
    private JTextField texDataLucru;
    private JTextField textDataLucrata;
    private JLabel labelOreLucrate;
    private JTextField textOreLucrate;
    private JLabel labelDescriere;
    private JScrollPane scrollDescriere;
    private JTextArea textDescriere;
    private JButton buttonSalveaza;
    private JButton buttonAnuleaza;

    private final PontajDAO pontajDAO = new PontajDAO();
    private final Utilizator utilizator;
    private final Pontaj pontajExistent;
    private final boolean angajat;
    private boolean salvat;

    public PontajForm(Window parinte, Utilizator utilizator, Pontaj pontajExistent) {
        super(parinte, pontajExistent == null ? "Adauga pontaj" : "Modifica pontaj",
                Dialog.ModalityType.APPLICATION_MODAL);

        this.utilizator = Objects.requireNonNull(utilizator);
        this.pontajExistent = pontajExistent;
        int rol = utilizator.getIdRol();
        angajat = rol == 3;

        if (rol != 1 && rol != 2 && rol != 3) {
            throw new IllegalArgumentException("Nu ai dreptul sa gestionezi pontaje.");
        }

        setContentPane(formularPanel);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setResizable(false);

        labelTitlu.setText(pontajExistent == null ? "Adauga pontaj" : "Modifica pontaj");
        campData().putClientProperty("JTextField.placeholderText", "yyyy-MM-dd");
        textDescriere.setLineWrap(true);
        textDescriere.setWrapStyleWord(true);

        if (angajat) {
            // Identitatea angajatului vine din contul autentificat.
            labelAngajat.setVisible(false);
            comboAngajat.setVisible(false);
        }

        if (pontajExistent == null) {
            pregatesteCrearea();
        } else {
            pregatesteModificarea();
        }

        buttonSalveaza.addActionListener(e -> salveaza());
        buttonAnuleaza.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(buttonSalveaza);

        pack();
        setLocationRelativeTo(parinte);
    }

    private JTextField campData() {
        // Acceptam si numele folosite anterior in GUI Designer.
        JTextField camp = textDataLucru != null ? textDataLucru
                : texDataLucru != null ? texDataLucru : textDataLucrata;
        if (camp == null) {
            throw new IllegalStateException(
                    "Lipseste campul textDataLucru din PontajForm.form.");
        }
        return camp;
    }

    private void pregatesteCrearea() {
        campData().setText(LocalDate.now().toString());
        comboSarcina.removeAllItems();
        comboSarcina.addItem(new PontajDAO.Optiune(0, "- Selecteaza sarcina -"));

        try {
            if (angajat) {
                int idAngajat = pontajDAO.obtineIdAngajatAutentificat(utilizator);
                comboAngajat.removeAllItems();
                comboAngajat.addItem(new PontajDAO.Optiune(idAngajat, "Contul meu"));
                incarcaSarcini(idAngajat);
            } else {
                comboAngajat.removeAllItems();
                comboAngajat.addItem(
                        new PontajDAO.Optiune(0, "- Selecteaza angajatul -"));
                for (PontajDAO.Optiune optiune :
                        pontajDAO.obtineAngajatiPentruPontaj(utilizator)) {
                    comboAngajat.addItem(optiune);
                }
                comboAngajat.addActionListener(e -> {
                    PontajDAO.Optiune selectie =
                            (PontajDAO.Optiune) comboAngajat.getSelectedItem();
                    incarcaSarcini(selectie == null ? 0 : selectie.id());
                });
            }
        } catch (SQLException e) {
            afiseazaEroare(e);
            buttonSalveaza.setEnabled(false);
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
            buttonSalveaza.setEnabled(false);
        }
    }

    private void pregatesteModificarea() {
        // La modificare pastram angajatul si sarcina initiala.
        comboAngajat.removeAllItems();
        comboAngajat.addItem(new PontajDAO.Optiune(
                pontajExistent.getIdAngajat(), pontajExistent.getNumeAngajat()));
        comboAngajat.setEnabled(false);

        comboSarcina.removeAllItems();
        comboSarcina.addItem(new PontajDAO.Optiune(
                pontajExistent.getIdSarcina(),
                pontajExistent.getDenumireProiect() + " - "
                        + pontajExistent.getTitluSarcina()));
        comboSarcina.setEnabled(false);

        campData().setText(pontajExistent.getDataLucru().toString());
        textOreLucrate.setText(pontajExistent.getOreLucrate().toPlainString());
        textDescriere.setText(pontajExistent.getDescriere() == null
                ? "" : pontajExistent.getDescriere());
    }

    private void incarcaSarcini(int idAngajat) {
        comboSarcina.removeAllItems();
        comboSarcina.addItem(new PontajDAO.Optiune(0, "- Selecteaza sarcina -"));
        if (idAngajat <= 0) return;

        try {
            for (PontajDAO.Optiune optiune :
                    pontajDAO.obtineSarciniPentruAngajat(idAngajat, utilizator)) {
                comboSarcina.addItem(optiune);
            }
        } catch (SQLException e) {
            afiseazaEroare(e);
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
        }
    }

    private void salveaza() {
        try {
            Pontaj pontaj = citesteDate();

            if (pontajExistent == null) {
                pontajDAO.adaugaPontaj(pontaj, utilizator);
            } else if (!pontajDAO.modificaPontaj(pontaj, utilizator)) {
                avertizare("Pontajul nu mai poate fi modificat. "
                        + "Verifica daca proiectul mai este activ.");
                return;
            }

            salvat = true;
            dispose();
        } catch (DateTimeParseException e) {
            avertizare("Data trebuie introdusa in formatul yyyy-MM-dd.");
        } catch (NumberFormatException e) {
            avertizare("Introdu un numar valid de ore, de exemplu 2.5 sau 2,5.");
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private Pontaj citesteDate() {
        PontajDAO.Optiune optiuneAngajat =
                (PontajDAO.Optiune) comboAngajat.getSelectedItem();
        PontajDAO.Optiune optiuneSarcina =
                (PontajDAO.Optiune) comboSarcina.getSelectedItem();

        if (optiuneAngajat == null || optiuneAngajat.id() <= 0
                || optiuneSarcina == null || optiuneSarcina.id() <= 0) {
            throw new IllegalArgumentException("Selecteaza angajatul si sarcina.");
        }

        String dataText = campData().getText().trim();
        LocalDate data = LocalDate.parse(dataText);
        if (data.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Nu poti ponta pentru o zi din viitor.");
        }

        String oreText = textOreLucrate.getText().trim().replace(',', '.');
        BigDecimal ore = new BigDecimal(oreText);
        if (ore.scale() > 2 || ore.signum() <= 0
                || ore.compareTo(new BigDecimal("24.00")) > 0) {
            throw new IllegalArgumentException(
                    "Orele trebuie sa fie intre 0.01 si 24, cu cel mult 2 zecimale.");
        }
        ore = ore.setScale(2, RoundingMode.UNNECESSARY);

        String descriere = textDescriere.getText().trim();
        if (descriere.length() > 200) {
            throw new IllegalArgumentException(
                    "Descrierea poate avea maximum 200 de caractere.");
        }

        Pontaj pontaj = new Pontaj();
        pontaj.setIdPontaj(pontajExistent == null ? 0 : pontajExistent.getIdPontaj());
        pontaj.setIdAngajat(optiuneAngajat.id());
        pontaj.setIdSarcina(optiuneSarcina.id());
        pontaj.setDataLucru(data);
        pontaj.setOreLucrate(ore);
        pontaj.setDescriere(descriere.isBlank() ? null : descriere);
        return pontaj;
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