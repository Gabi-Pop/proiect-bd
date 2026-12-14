package gestiuneit.view;

import gestiuneit.dao.AngajatDAO;
import gestiuneit.model.Angajat;

import javax.swing.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class AngajatForm {

    // Componentele create in GUI Designer
    private JPanel formularPanel;
    private JTextField textNume;
    private JTextField textPrenume;
    private JTextField textEmail;
    private JTextField textTelefon;
    private JTextField textFunctie;
    private JTextField textDataAngajarii;
    private JComboBox<AngajatDAO.DepartamentOptiune> comboDepartament;

    private final int idAngajat;

    public AngajatForm(List<AngajatDAO.DepartamentOptiune> departamente,
                       Angajat angajatExistent) {

        // Incarcam departamentele in lista
        DefaultComboBoxModel<AngajatDAO.DepartamentOptiune> model =
                new DefaultComboBoxModel<>();

        for (AngajatDAO.DepartamentOptiune departament : departamente) {
            model.addElement(departament);
        }

        comboDepartament.setModel(model);

        if (angajatExistent == null) {
            // La adaugare propunem data de astazi
            idAngajat = 0;
            textDataAngajarii.setText(LocalDate.now().toString());
        } else {
            // La modificare completam campurile cu datele existente
            idAngajat = angajatExistent.getIdAngajat();
            textNume.setText(angajatExistent.getNume());
            textPrenume.setText(angajatExistent.getPrenume());
            textEmail.setText(angajatExistent.getEmail());
            textTelefon.setText(angajatExistent.getTelefon() == null
                    ? "" : angajatExistent.getTelefon());
            textFunctie.setText(angajatExistent.getFunctie());
            textDataAngajarii.setText(
                    angajatExistent.getDataAngajarii().toString()
            );

            // Selectam departamentul angajatului
            for (int i = 0; i < model.getSize(); i++) {
                if (model.getElementAt(i).getIdDepartament()
                        == angajatExistent.getIdDepartament()) {
                    comboDepartament.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    public JPanel getFormularPanel() {
        return formularPanel;
    }

    public Angajat citesteDate() {

        // Citim valorile introduse de utilizator
        String nume = textNume.getText().trim();
        String prenume = textPrenume.getText().trim();
        String email = textEmail.getText().trim();
        String telefon = textTelefon.getText().trim();
        String functie = textFunctie.getText().trim();
        String textData = textDataAngajarii.getText().trim();

        // Verificam campurile obligatorii
        if (nume.isEmpty() || prenume.isEmpty() || email.isEmpty()
                || functie.isEmpty() || textData.isEmpty()) {
            throw new IllegalArgumentException(
                    "Completeaza numele, prenumele, emailul, functia si data angajarii."
            );
        }

        // Verificam limitele din baza de date
        if (nume.length() > 50 || prenume.length() > 50
                || functie.length() > 50 || email.length() > 100
                || telefon.length() > 20) {
            throw new IllegalArgumentException(
                    "Un camp depaseste lungimea permisa (50, 100 sau 20 caractere)."
            );
        }

        // Verificam formatul adresei de email
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("Adresa de email nu este valida.");
        }

        // Verificam formatul datei
        LocalDate dataAngajarii;
        try {
            dataAngajarii = LocalDate.parse(textData);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Data angajarii trebuie introdusa in formatul AAAA-LL-ZZ."
            );
        }

        AngajatDAO.DepartamentOptiune departament =
                (AngajatDAO.DepartamentOptiune) comboDepartament.getSelectedItem();

        if (departament == null) {
            throw new IllegalArgumentException("Selecteaza un departament.");
        }

        // Construim obiectul care va fi salvat
        Angajat angajat = new Angajat();
        angajat.setIdAngajat(idAngajat);
        angajat.setNume(nume);
        angajat.setPrenume(prenume);
        angajat.setEmail(email);
        angajat.setTelefon(telefon.isEmpty() ? null : telefon);
        angajat.setFunctie(functie);
        angajat.setDataAngajarii(dataAngajarii);
        angajat.setIdDepartament(departament.getIdDepartament());

        return angajat;
    }
}