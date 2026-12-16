package gestiuneit.view;

import gestiuneit.dao.UtilizatorDAO;
import org.mindrot.jbcrypt.BCrypt;

import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.Window;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Locale;

public class UtilizatorForm extends JDialog {

    public enum Operatie {
        CREARE, MODIFICARE, RESETARE_PAROLA
    }

    // Componentele din GUI Designer
    private JPanel formularPanel;
    private JLabel labelTitlu;
    private JLabel labelAsociere;

    private JComboBox<UtilizatorDAO.Optiune> comboAsociere;
    private JTextField textUsername;
    private JComboBox<UtilizatorDAO.Optiune> comboRol;

    private JPanel panelParola;
    private JLabel labelParola;
    private JPasswordField textParola;
    private JLabel labelConfirmareParola;
    private JPasswordField textConfirmareParola;

    private JButton buttonSalveaza;
    private JButton buttonAnuleaza;

    private final UtilizatorDAO utilizatorDAO = new UtilizatorDAO();
    private final Operatie operatie;
    private final int idUtilizator;
    private boolean salvat = false;

    public UtilizatorForm(Window fereastraParinte) {
        this(fereastraParinte, -1, Operatie.CREARE);
    }

    public UtilizatorForm(
            Window fereastraParinte, int idUtilizator, Operatie operatie
    ) {
        super(fereastraParinte, titluOperatie(operatie),
                Dialog.ModalityType.APPLICATION_MODAL);

        this.operatie = operatie;
        this.idUtilizator = idUtilizator;

        setContentPane(formularPanel);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setResizable(false);

        // Incarcam datele formularului
        if (operatie == Operatie.CREARE) {
            pregatesteCrearea();
        } else {
            pregatesteContulExistent();
        }

        buttonSalveaza.addActionListener(e -> salveaza());
        buttonAnuleaza.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(buttonSalveaza);

        pack();
        setLocationRelativeTo(fereastraParinte);
    }

    private static String titluOperatie(Operatie operatie) {
        return switch (operatie) {
            case CREARE -> "Creeaza cont";
            case MODIFICARE -> "Modifica cont";
            case RESETARE_PAROLA -> "Reseteaza parola";
        };
    }

    private void pregatesteCrearea() {

        labelTitlu.setText("Creeaza cont");
        labelAsociere.setText("Angajat / Client");
        comboAsociere.setEnabled(false);
        comboAsociere.removeAllItems();

        try {
            // Incarcam rolurile disponibile
            comboRol.removeAllItems();

            for (UtilizatorDAO.Optiune rol :
                    utilizatorDAO.obtineRoluriDisponibile()) {
                comboRol.addItem(rol);
            }

            if (comboRol.getItemCount() == 0) {
                buttonSalveaza.setEnabled(false);
                JOptionPane.showMessageDialog(
                        this, "Nu exista roluri disponibile!",
                        "Atentie", JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            comboRol.setSelectedIndex(-1);

            // Lista asociata depinde de rolul selectat
            comboRol.addActionListener(e -> actualizeazaAsocieri());

        } catch (SQLException e) {
            buttonSalveaza.setEnabled(false);
            afiseazaEroare(e);
        }
    }

    private void actualizeazaAsocieri() {

        UtilizatorDAO.Optiune rol =
                (UtilizatorDAO.Optiune) comboRol.getSelectedItem();

        comboAsociere.removeAllItems();
        comboAsociere.setEnabled(false);
        buttonSalveaza.setEnabled(false);

        if (rol == null) {
            labelAsociere.setText("Angajat / Client");
            return;
        }

        boolean esteClient = rol.id() == 4;
        labelAsociere.setText(esteClient ? "Client" : "Angajat");

        try {
            // Afisam doar inregistrarile fara cont
            java.util.List<UtilizatorDAO.Optiune> optiuni = esteClient
                    ? utilizatorDAO.obtineClientiFaraCont()
                    : utilizatorDAO.obtineAngajatiFaraCont();

            for (UtilizatorDAO.Optiune optiune : optiuni) {
                comboAsociere.addItem(optiune);
            }

            comboAsociere.setSelectedIndex(-1);
            comboAsociere.setEnabled(!optiuni.isEmpty());
            buttonSalveaza.setEnabled(!optiuni.isEmpty());

            if (optiuni.isEmpty()) {
                JOptionPane.showMessageDialog(
                        this,
                        esteClient
                                ? "Nu exista clienti fara cont!"
                                : "Nu exista angajati fara cont!",
                        "Atentie",
                        JOptionPane.WARNING_MESSAGE
                );
            }

        } catch (SQLException e) {
            buttonSalveaza.setEnabled(false);
            afiseazaEroare(e);
        }
    }

    private void pregatesteContulExistent() {
        try {
            UtilizatorDAO.DetaliiCont cont =
                    utilizatorDAO.obtineDetaliiCont(idUtilizator);

            if (cont == null) {
                buttonSalveaza.setEnabled(false);
                JOptionPane.showMessageDialog(
                        this, "Contul nu mai exista!",
                        "Atentie", JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            boolean esteClient = cont.idClient() != null;
            labelTitlu.setText(operatie == Operatie.MODIFICARE
                    ? "Modifica cont" : "Reseteaza parola");

            // Afisam asocierea contului
            if (labelAsociere != null) {
                labelAsociere.setText(esteClient ? "Client" : "Angajat");
            }

            comboAsociere.removeAllItems();
            int idAsociere = esteClient
                    ? cont.idClient() : cont.idAngajat();
            comboAsociere.addItem(new UtilizatorDAO.Optiune(
                    idAsociere, cont.asociatCu()));
            comboAsociere.setEnabled(false);

            textUsername.setText(cont.username());

            // Pastram rolurile permise pentru tipul de cont
            comboRol.removeAllItems();
            for (UtilizatorDAO.Optiune rol : esteClient
                    ? utilizatorDAO.obtineRoluriClient()
                    : utilizatorDAO.obtineRoluriAngajat()) {
                comboRol.addItem(rol);
                if (rol.id() == cont.idRol()) {
                    comboRol.setSelectedItem(rol);
                }
            }

            if (operatie == Operatie.MODIFICARE) {
                // Parola se modifica separat
                ascundeCampurileParola();
                comboRol.setEnabled(!esteClient);

            } else {
                // La resetare se editeaza numai parola
                textUsername.setEditable(false);
                comboRol.setEnabled(false);
            }

        } catch (SQLException e) {
            buttonSalveaza.setEnabled(false);
            afiseazaEroare(e);
        }
    }

    private void ascundeCampurileParola() {
        if (panelParola != null) {
            panelParola.setVisible(false);
        }
        if (labelParola != null) {
            labelParola.setVisible(false);
        }
        if (labelConfirmareParola != null) {
            labelConfirmareParola.setVisible(false);
        }

        // Ascundem etichetele si daca nu au Field name
        ascundeEticheteParola(formularPanel);
        textParola.setVisible(false);
        textConfirmareParola.setVisible(false);
        formularPanel.revalidate();
        formularPanel.repaint();
    }

    private void ascundeEticheteParola(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof JLabel label) {
                String valoare = Normalizer.normalize(
                        label.getText() == null ? "" : label.getText().trim(),
                        Normalizer.Form.NFD
                ).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);

                if (valoare.equals("parola")
                        || valoare.equals("confirmare parola")) {
                    label.setVisible(false);
                }
            }

            if (component instanceof Container interior) {
                ascundeEticheteParola(interior);
            }
        }
    }

    private void salveaza() {
        switch (operatie) {
            case CREARE -> creeazaCont();
            case MODIFICARE -> modificaCont();
            case RESETARE_PAROLA -> reseteazaParola();
        }
    }

    private boolean usernameValid(String username) {
        if (username.matches("[a-zA-Z0-9._-]{3,50}")) {
            return true;
        }

        JOptionPane.showMessageDialog(
                this,
                "Username-ul trebuie sa aiba intre 3 si 50 de caractere "
                        + "si sa contina doar litere, cifre, punct, - sau _.",
                "Username invalid",
                JOptionPane.WARNING_MESSAGE
        );
        return false;
    }

    private void creeazaCont() {

        UtilizatorDAO.Optiune asociere =
                (UtilizatorDAO.Optiune) comboAsociere.getSelectedItem();

        UtilizatorDAO.Optiune rol =
                (UtilizatorDAO.Optiune) comboRol.getSelectedItem();

        String username = textUsername.getText().trim();

        // Verificam rolul si asocierea contului
        if (rol == null || asociere == null) {
            JOptionPane.showMessageDialog(
                    this, "Selecteaza un rol si un angajat sau client!",
                    "Date incomplete", JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        if (!usernameValid(username)) {
            return;
        }

        try {
            if (utilizatorDAO.existaUsername(username)) {
                JOptionPane.showMessageDialog(
                        this, "Acest username este deja folosit!",
                        "Username indisponibil", JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            String parolaHash = obtineHashParola();
            if (parolaHash == null) {
                return;
            }

            // Alegem tipul de cont in functie de rol
            if (rol.id() == 4) {
                utilizatorDAO.creeazaContClient(
                        asociere.id(), username, parolaHash
                );
            } else {
                utilizatorDAO.creeazaContAngajat(
                        asociere.id(), username, rol.id(), parolaHash
                );
            }

            incheieSalvare("Contul a fost creat cu succes!");

        } catch (SQLException e) {
            afiseazaEroareSalvare(e);
        }
    }

    private void modificaCont() {
        UtilizatorDAO.Optiune rol =
                (UtilizatorDAO.Optiune) comboRol.getSelectedItem();
        String username = textUsername.getText().trim();

        if (rol == null || !usernameValid(username)) {
            return;
        }

        try {
            if (utilizatorDAO.existaUsernamePentruAltCont(
                    username, idUtilizator)) {
                JOptionPane.showMessageDialog(
                        this, "Acest username este deja folosit!",
                        "Username indisponibil", JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            // Actualizam username-ul si rolul
            if (utilizatorDAO.modificaCont(
                    idUtilizator, username, rol.id())) {
                incheieSalvare("Contul a fost modificat cu succes!");
            } else {
                JOptionPane.showMessageDialog(
                        this, "Contul nu mai exista!",
                        "Atentie", JOptionPane.WARNING_MESSAGE
                );
            }

        } catch (SQLException e) {
            afiseazaEroareSalvare(e);
        }
    }

    private void reseteazaParola() {
        String parolaHash = obtineHashParola();
        if (parolaHash == null) {
            return;
        }

        try {
            // Inlocuim parola contului selectat
            if (utilizatorDAO.reseteazaParola(idUtilizator, parolaHash)) {
                incheieSalvare("Parola a fost resetata cu succes!");
            } else {
                JOptionPane.showMessageDialog(
                        this, "Contul nu mai exista!",
                        "Atentie", JOptionPane.WARNING_MESSAGE
                );
            }

        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private String obtineHashParola() {
        char[] parola = textParola.getPassword();
        char[] confirmare = textConfirmareParola.getPassword();

        try {
            if (parola.length < 8) {
                JOptionPane.showMessageDialog(
                        this, "Parola trebuie sa aiba minimum 8 caractere!",
                        "Parola invalida", JOptionPane.WARNING_MESSAGE
                );
                return null;
            }

            // Limita tehnica a implementarii BCrypt
            if (new String(parola)
                    .getBytes(StandardCharsets.UTF_8).length > 72) {
                JOptionPane.showMessageDialog(
                        this, "Parola introdusa este prea lunga!",
                        "Parola invalida", JOptionPane.WARNING_MESSAGE
                );
                return null;
            }

            if (!Arrays.equals(parola, confirmare)) {
                JOptionPane.showMessageDialog(
                        this, "Parolele introduse nu coincid!",
                        "Parole diferite", JOptionPane.WARNING_MESSAGE
                );
                return null;
            }

            return BCrypt.hashpw(new String(parola), BCrypt.gensalt(12));

        } finally {
            Arrays.fill(parola, '\0');
            Arrays.fill(confirmare, '\0');
            textParola.setText("");
            textConfirmareParola.setText("");
        }
    }

    private void incheieSalvare(String mesaj) {
        salvat = true;
        JOptionPane.showMessageDialog(this, mesaj);
        dispose();
    }

    private void afiseazaEroareSalvare(SQLException e) {
        if ("23505".equals(e.getSQLState())) {
            JOptionPane.showMessageDialog(
                    this, "Username-ul sau persoana/firma selectata are deja un cont!",
                    "Cont existent", JOptionPane.WARNING_MESSAGE
            );
        } else {
            afiseazaEroare(e);
        }
    }

    private void afiseazaEroare(SQLException e) {
        JOptionPane.showMessageDialog(
                this, "Eroare la baza de date!\n" + e.getMessage(),
                "Eroare", JOptionPane.ERROR_MESSAGE
        );
    }

    public boolean esteSalvat() {
        return salvat;
    }
}