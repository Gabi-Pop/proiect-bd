package gestiuneit.view;

import gestiuneit.model.Client;

import javax.swing.*;
import java.awt.Dialog;
import java.awt.Window;

public class ClientForm extends JDialog {

    // Componentele din GUI Designer
    private JPanel formularPanel;
    private JLabel labelTitlu;
    private JTextField textDenumire;
    private JTextField textEmail;
    private JTextField textTelefon;
    private JTextField textAdresa;
    private JButton buttonSalveaza;
    private JButton buttonAnuleaza;

    private final int idClient;
    private Client clientSalvat;

    public ClientForm(Window fereastraParinte, Client clientExistent) {

        super(
                fereastraParinte,
                clientExistent == null ? "Adauga client" : "Modifica client",
                Dialog.ModalityType.APPLICATION_MODAL
        );

        setContentPane(formularPanel);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setResizable(false);

        if (clientExistent == null) {
            idClient = 0;
            if (labelTitlu != null) {
                labelTitlu.setText("Adauga client");
            }
        } else {
            // Incarcam datele clientului
            idClient = clientExistent.getIdClient();
            textDenumire.setText(clientExistent.getDenumire());
            textEmail.setText(clientExistent.getEmail());
            textTelefon.setText(clientExistent.getTelefon() == null
                    ? "" : clientExistent.getTelefon());
            textAdresa.setText(clientExistent.getAdresa() == null
                    ? "" : clientExistent.getAdresa());

            if (labelTitlu != null) {
                labelTitlu.setText("Modifica client");
            }
        }

        buttonSalveaza.addActionListener(e -> salveaza());
        buttonAnuleaza.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(buttonSalveaza);

        pack();
        setLocationRelativeTo(fereastraParinte);
    }

    private void salveaza() {
        try {
            // Validam si retinem datele
            clientSalvat = citesteDate();
            dispose();
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(
                    this, e.getMessage(), "Date invalide",
                    JOptionPane.WARNING_MESSAGE
            );
        }
    }

    private Client citesteDate() {

        String denumire = textDenumire.getText().trim();
        String email = textEmail.getText().trim();
        String telefon = textTelefon.getText().trim();
        String adresa = textAdresa.getText().trim();

        if (denumire.isEmpty() || email.isEmpty()) {
            throw new IllegalArgumentException(
                    "Completeaza denumirea firmei si adresa de email."
            );
        }

        // Verificam limitele din baza de date
        if (denumire.length() > 100 || email.length() > 100
                || telefon.length() > 20 || adresa.length() > 200) {
            throw new IllegalArgumentException(
                    "Un camp depaseste lungimea permisa."
            );
        }

        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException(
                    "Adresa de email nu este valida."
            );
        }

        Client client = new Client();
        client.setIdClient(idClient);
        client.setDenumire(denumire);
        client.setEmail(email);
        client.setTelefon(telefon.isEmpty() ? null : telefon);
        client.setAdresa(adresa.isEmpty() ? null : adresa);
        return client;
    }

    public Client getClientSalvat() {
        return clientSalvat;
    }
}
