package gestiuneit.view;

import gestiuneit.dao.SarcinaDAO;
import gestiuneit.model.Sarcina;
import gestiuneit.model.Utilizator;

import javax.swing.*;
import java.awt.Dialog;
import java.awt.Window;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;

public class SarcinaForm extends JDialog {

    public enum Operatie {
        CREARE, MODIFICARE, ACTUALIZARE_STARE
    }

    // Componentele create in GUI Designer
    private JPanel formularPanel;
    private JLabel labelTitlu;
    private JPanel detaliiSarcinaPanel;
    private JLabel labelTitluSarcina;
    private JTextField textTitluSarcina;
    private JLabel labelDescriere;
    private JScrollPane scrollDescriere;
    private JTextArea textDescriere;
    private JPanel atribuirePanel;
    private JPanel atribuireLabel;
    private JLabel labelProiect;
    private JComboBox<SarcinaDAO.Optiune> comboProiect;
    private JLabel labelAngajat;
    private JComboBox<SarcinaDAO.Optiune> comboAngajat;
    private JLabel labelPrioritate;
    private JComboBox<OptiuneCod> comboPrioritate;
    private JLabel labelStare;
    private JComboBox<OptiuneCod> comboStare;
    private JLabel labelTermen;
    private JTextField textTermen;
    private JButton buttonSalveaza;
    private JButton buttonAnuleaza;

    private record OptiuneCod(String cod, String denumire) {
        @Override
        public String toString() {
            return denumire;
        }
    }

    private final SarcinaDAO sarcinaDAO = new SarcinaDAO();
    private final Utilizator utilizator;
    private final Sarcina sarcinaExistenta;
    private final Operatie operatie;
    private boolean salvat;

    public SarcinaForm(Window parinte, Utilizator utilizator,
                       Sarcina sarcinaExistenta, Operatie operatie) {
        super(parinte, titluOperatie(operatie), Dialog.ModalityType.APPLICATION_MODAL);

        this.utilizator = Objects.requireNonNull(utilizator);
        this.operatie = Objects.requireNonNull(operatie);
        this.sarcinaExistenta = sarcinaExistenta;

        if (operatie != Operatie.CREARE && sarcinaExistenta == null) {
            throw new IllegalArgumentException("Lipsesc datele sarcinii.");
        }

        setContentPane(formularPanel);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setResizable(false);

        if (comboStare == null) {
            throw new IllegalStateException(
                    "Seteaza Field name = comboStare in SarcinaForm.form.");
        }

        configureazaFormular();
        buttonSalveaza.addActionListener(e -> salveaza());
        buttonAnuleaza.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(buttonSalveaza);

        pack();
        setLocationRelativeTo(parinte);
    }

    private static String titluOperatie(Operatie operatie) {
        return switch (operatie) {
            case CREARE -> "Adauga sarcina";
            case MODIFICARE -> "Modifica sarcina";
            case ACTUALIZARE_STARE -> "Actualizeaza starea";
        };
    }

    private void configureazaFormular() {
        labelTitlu.setText(titluOperatie(operatie));
        textDescriere.setLineWrap(true);
        textDescriere.setWrapStyleWord(true);
        textTermen.putClientProperty("JTextField.placeholderText", "yyyy-MM-dd");

        incarcaPrioritati();
        incarcaStari();

        if (sarcinaExistenta != null) {
            textTitluSarcina.setText(sarcinaExistenta.getTitlu());
            textDescriere.setText(sarcinaExistenta.getDescriere() == null
                    ? "" : sarcinaExistenta.getDescriere());
            textTermen.setText(sarcinaExistenta.getTermen() == null
                    ? "" : sarcinaExistenta.getTermen().toString());
            selecteazaCod(comboPrioritate, sarcinaExistenta.getPrioritate());
            selecteazaCod(comboStare, sarcinaExistenta.getStare());
        } else {
            selecteazaCod(comboPrioritate, Sarcina.MEDIE);
            selecteazaCod(comboStare, Sarcina.DESCHISA);
        }

        if (operatie == Operatie.ACTUALIZARE_STARE) {
            // Angajatul poate modifica numai starea propriei sarcini.
            comboProiect.removeAllItems();
            comboProiect.addItem(new SarcinaDAO.Optiune(
                    sarcinaExistenta.getIdProiect(),
                    sarcinaExistenta.getDenumireProiect()));
            comboAngajat.removeAllItems();
            comboAngajat.addItem(new SarcinaDAO.Optiune(
                    sarcinaExistenta.getIdAngajat(),
                    sarcinaExistenta.getNumeAngajat()));

            textTitluSarcina.setEditable(false);
            textDescriere.setEditable(false);
            textTermen.setEditable(false);
            comboProiect.setEnabled(false);
            comboAngajat.setEnabled(false);
            comboPrioritate.setEnabled(false);
            comboStare.setEnabled(true);
            return;
        }

        comboProiect.removeAllItems();
        try {
            List<SarcinaDAO.Optiune> proiecte =
                    sarcinaDAO.obtineProiecteGestionabile(utilizator);
            for (SarcinaDAO.Optiune proiect : proiecte) {
                comboProiect.addItem(proiect);
            }

            if (sarcinaExistenta != null) {
                selecteazaId(comboProiect, sarcinaExistenta.getIdProiect());
                // Proiectul ramane acelasi dupa crearea sarcinii.
                comboProiect.setEnabled(false);
            }

            comboProiect.addActionListener(e -> incarcaAngajatiAlocati());
            incarcaAngajatiAlocati();

            if (comboProiect.getItemCount() == 0) {
                buttonSalveaza.setEnabled(false);
                avertizare("Nu exista proiecte active pe care le poti gestiona.");
            } else if (comboProiect.getSelectedItem() == null) {
                buttonSalveaza.setEnabled(false);
                avertizare("Proiectul acestei sarcini nu mai este disponibil.");
            }
        } catch (SQLException e) {
            buttonSalveaza.setEnabled(false);
            afiseazaEroare(e);
        }

        if (operatie == Operatie.CREARE) {
            // Sarcinile noi pornesc intotdeauna din starea deschisa.
            comboStare.setEnabled(false);
        }
    }

    private void incarcaPrioritati() {
        comboPrioritate.removeAllItems();
        comboPrioritate.addItem(new OptiuneCod(Sarcina.SCAZUTA, "Scazuta"));
        comboPrioritate.addItem(new OptiuneCod(Sarcina.MEDIE, "Medie"));
        comboPrioritate.addItem(new OptiuneCod(Sarcina.MARE, "Mare"));
        comboPrioritate.addItem(new OptiuneCod(Sarcina.URGENTA, "Urgenta"));
    }

    private void incarcaStari() {
        comboStare.removeAllItems();
        comboStare.addItem(new OptiuneCod(Sarcina.DESCHISA, "Deschisa"));
        comboStare.addItem(new OptiuneCod(Sarcina.IN_LUCRU, "In lucru"));
        comboStare.addItem(new OptiuneCod(Sarcina.REZOLVATA, "Finalizata"));
    }

    private void incarcaAngajatiAlocati() {
        SarcinaDAO.Optiune proiect =
                (SarcinaDAO.Optiune) comboProiect.getSelectedItem();
        comboAngajat.removeAllItems();
        comboAngajat.setEnabled(false);
        buttonSalveaza.setEnabled(false);
        if (proiect == null) return;

        try {
            List<SarcinaDAO.Optiune> angajati =
                    sarcinaDAO.obtineAngajatiAlocati(proiect.id(), utilizator);
            for (SarcinaDAO.Optiune angajat : angajati) {
                comboAngajat.addItem(angajat);
            }

            if (sarcinaExistenta != null) {
                selecteazaId(comboAngajat, sarcinaExistenta.getIdAngajat());
            }

            boolean areAngajati = comboAngajat.getSelectedItem() != null;
            comboAngajat.setEnabled(areAngajati);
            buttonSalveaza.setEnabled(areAngajati);

        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private static void selecteazaId(JComboBox<SarcinaDAO.Optiune> combo, int id) {
        combo.setSelectedIndex(-1);
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).id() == id) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private static void selecteazaCod(JComboBox<OptiuneCod> combo, String cod) {
        combo.setSelectedIndex(-1);
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).cod().equals(cod)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void salveaza() {
        try {
            if (operatie == Operatie.ACTUALIZARE_STARE) {
                OptiuneCod stare = (OptiuneCod) comboStare.getSelectedItem();
                if (stare == null) {
                    throw new IllegalArgumentException("Selecteaza starea sarcinii.");
                }
                if (!sarcinaDAO.actualizeazaStare(
                        sarcinaExistenta.getIdSarcina(), stare.cod(), utilizator)) {
                    avertizare("Starea nu a putut fi modificata. Verifica alocarea "
                            + "si starea proiectului.");
                    return;
                }
            } else {
                Sarcina sarcina = citesteDate();
                if (operatie == Operatie.CREARE) {
                    sarcinaDAO.adaugaSarcina(sarcina, utilizator);
                } else if (!sarcinaDAO.modificaSarcina(sarcina, utilizator)) {
                    avertizare("Sarcina nu mai poate fi modificata. Verifica "
                            + "proiectul si alocarea angajatului.");
                    return;
                }
            }

            salvat = true;
            dispose();
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
        } catch (SQLException e) {
            if ("23514".equals(e.getSQLState())) {
                avertizare("Data termenului sau a finalizarii incalca "
                        + "regulile din baza de date.");
            } else if ("23503".equals(e.getSQLState())) {
                avertizare("Proiectul sau angajatul nu mai exista.");
            } else {
                afiseazaEroare(e);
            }
        }
    }

    private Sarcina citesteDate() {
        String titlu = textTitluSarcina.getText().trim();
        if (titlu.isEmpty() || titlu.length() > 100) {
            throw new IllegalArgumentException(
                    "Titlul trebuie sa contina intre 1 si 100 de caractere.");
        }

        SarcinaDAO.Optiune proiect =
                (SarcinaDAO.Optiune) comboProiect.getSelectedItem();
        SarcinaDAO.Optiune angajat =
                (SarcinaDAO.Optiune) comboAngajat.getSelectedItem();
        OptiuneCod prioritate = (OptiuneCod) comboPrioritate.getSelectedItem();
        OptiuneCod stare = (OptiuneCod) comboStare.getSelectedItem();

        if (proiect == null || angajat == null) {
            throw new IllegalArgumentException(
                    "Selecteaza proiectul si un angajat alocat proiectului.");
        }
        if (prioritate == null || stare == null) {
            throw new IllegalArgumentException("Selecteaza prioritatea si starea.");
        }

        LocalDate termen = null;
        String textData = textTermen.getText().trim();
        if (!textData.isEmpty()) {
            try {
                termen = LocalDate.parse(textData);
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException(
                        "Termenul trebuie sa fie in formatul yyyy-MM-dd.");
            }
        }

        LocalDate dataCreare = sarcinaExistenta == null
                ? LocalDate.now() : sarcinaExistenta.getDataCreare();
        if (termen != null && dataCreare != null && termen.isBefore(dataCreare)) {
            throw new IllegalArgumentException(
                    "Termenul nu poate fi anterior datei de creare: " + dataCreare);
        }

        Sarcina sarcina = new Sarcina();
        sarcina.setIdSarcina(sarcinaExistenta == null
                ? 0 : sarcinaExistenta.getIdSarcina());
        sarcina.setTitlu(titlu);
        sarcina.setDescriere(textDescriere.getText().trim());
        sarcina.setPrioritate(prioritate.cod());
        sarcina.setStare(stare.cod());
        sarcina.setIdProiect(proiect.id());
        sarcina.setIdAngajat(angajat.id());
        sarcina.setTermen(termen);
        return sarcina;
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
