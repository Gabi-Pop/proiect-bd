
package gestiuneit.view;

import gestiuneit.dao.AngajatDAO;
import gestiuneit.model.Angajat;

import javax.swing.*;
import java.awt.Dialog;
import java.awt.Window;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class AngajatForm extends JDialog {

    // Componentele din GUI Designer
    private JPanel formularPanel;
    private JLabel labelTitlu;

    private JTextField textNume;
    private JTextField textPrenume;
    private JTextField textEmail;
    private JTextField textTelefon;
    private JTextField textFunctie;
    private JTextField textDataAngajarii;

    private JComboBox<AngajatDAO.DepartamentOptiune> comboDepartament;

    private JButton buttonSalveaza;
    private JButton buttonAnuleaza;

    private final int idAngajat;
    private Angajat angajatSalvat;

    public AngajatForm(
            Window fereastraParinte,
            List<AngajatDAO.DepartamentOptiune> departamente,
            Angajat angajatExistent
    ) {

        super(
                fereastraParinte,
                angajatExistent == null
                        ? "Adauga angajat"
                        : "Modifica angajat",
                Dialog.ModalityType.APPLICATION_MODAL
        );

        setContentPane(formularPanel);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setResizable(false);

        // Incarcam departamentele
        DefaultComboBoxModel<AngajatDAO.DepartamentOptiune> model =
                new DefaultComboBoxModel<>();

        for (AngajatDAO.DepartamentOptiune departament : departamente) {
            model.addElement(departament);
        }

        comboDepartament.setModel(model);

        if (angajatExistent == null) {

            // Pregatim formularul pentru adaugare
            idAngajat = 0;
            textDataAngajarii.setText(LocalDate.now().toString());

            if (labelTitlu != null) {
                labelTitlu.setText("Adauga angajat");
            }

        } else {

            // Incarcam datele angajatului
            idAngajat = angajatExistent.getIdAngajat();

            textNume.setText(angajatExistent.getNume());
            textPrenume.setText(angajatExistent.getPrenume());
            textEmail.setText(angajatExistent.getEmail());

            textTelefon.setText(
                    angajatExistent.getTelefon() == null
                            ? ""
                            : angajatExistent.getTelefon()
            );

            textFunctie.setText(angajatExistent.getFunctie());

            textDataAngajarii.setText(
                    angajatExistent.getDataAngajarii().toString()
            );

            if (labelTitlu != null) {
                labelTitlu.setText("Modifica angajat");
            }

            // Selectam departamentul existent
            for (int i = 0; i < model.getSize(); i++) {

                if (model.getElementAt(i).getIdDepartament()
                        == angajatExistent.getIdDepartament()) {

                    comboDepartament.setSelectedIndex(i);
                    break;
                }
            }
        }

        // Actiunile butoanelor
        buttonSalveaza.addActionListener(e -> salveaza());
        buttonAnuleaza.addActionListener(e -> dispose());

        getRootPane().setDefaultButton(buttonSalveaza);

        pack();
        setLocationRelativeTo(fereastraParinte);
    }

    private void salveaza() {

        try {

            // Validam si retinem datele introduse
            angajatSalvat = citesteDate();

            dispose();

        } catch (IllegalArgumentException e) {

            JOptionPane.showMessageDialog(
                    this,
                    e.getMessage(),
                    "Date invalide",
                    JOptionPane.WARNING_MESSAGE
            );
        }
    }

    public Angajat citesteDate() {

        String nume = textNume.getText().trim();
        String prenume = textPrenume.getText().trim();
        String email = textEmail.getText().trim();
        String telefon = textTelefon.getText().trim();
        String functie = textFunctie.getText().trim();
        String textData = textDataAngajarii.getText().trim();

        // Verificam campurile obligatorii
        if (nume.isEmpty()
                || prenume.isEmpty()
                || email.isEmpty()
                || functie.isEmpty()
                || textData.isEmpty()) {

            throw new IllegalArgumentException(
                    "Completeaza numele, prenumele, emailul, "
                            + "functia si data angajarii."
            );
        }

        // Verificam lungimea campurilor
        if (nume.length() > 50
                || prenume.length() > 50
                || functie.length() > 50
                || email.length() > 100
                || telefon.length() > 20) {

            throw new IllegalArgumentException(
                    "Un camp depaseste lungimea permisa "
                            + "(50, 100 sau 20 caractere)."
            );
        }

        // Validam adresa de email
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            throw new IllegalArgumentException(
                    "Adresa de email nu este valida."
            );
        }

        // Validam data angajarii
        LocalDate dataAngajarii;

        try {

            dataAngajarii = LocalDate.parse(textData);

        } catch (DateTimeParseException e) {

            throw new IllegalArgumentException(
                    "Data angajarii trebuie introdusa "
                            + "in formatul AAAA-LL-ZZ."
            );
        }

        AngajatDAO.DepartamentOptiune departament =
                (AngajatDAO.DepartamentOptiune)
                        comboDepartament.getSelectedItem();

        if (departament == null) {

            throw new IllegalArgumentException(
                    "Selecteaza un departament."
            );
        }

        // Construim obiectul Angajat
        Angajat angajat = new Angajat();

        angajat.setIdAngajat(idAngajat);
        angajat.setNume(nume);
        angajat.setPrenume(prenume);
        angajat.setEmail(email);

        angajat.setTelefon(
                telefon.isEmpty() ? null : telefon
        );

        angajat.setFunctie(functie);
        angajat.setDataAngajarii(dataAngajarii);
        angajat.setIdDepartament(departament.getIdDepartament());

        return angajat;
    }

    public Angajat getAngajatSalvat() {
        return angajatSalvat;
    }
}
