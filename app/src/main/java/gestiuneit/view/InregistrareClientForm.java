
package gestiuneit.view;

import gestiuneit.dao.ClientDAO;
import gestiuneit.model.Client;
import org.mindrot.jbcrypt.BCrypt;

import javax.swing.*;
import java.awt.Dialog;
import java.awt.Window;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Arrays;

public class InregistrareClientForm extends JDialog {

    // Componentele din GUI Designer
    private JPanel formularPanel;
    private JLabel labelTitlu;

    private JTextField textDenumire;
    private JTextField textEmail;
    private JTextField textTelefon;
    private JTextField textAdresa;

    private JTextField textUsername;
    private JPasswordField textParola;
    private JPasswordField textConfirmareParola;

    private JButton buttonCreeazaCont;
    private JButton buttonAnuleaza;

    private final ClientDAO clientDAO = new ClientDAO();

    public InregistrareClientForm(Window fereastraParinte) {

        super(
                fereastraParinte,
                "Inregistrare client",
                Dialog.ModalityType.APPLICATION_MODAL
        );

        setContentPane(formularPanel);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setResizable(false);

        // Actiunile butoanelor
        buttonCreeazaCont.addActionListener(e -> inregistreazaClient());
        buttonAnuleaza.addActionListener(e -> dispose());

        getRootPane().setDefaultButton(buttonCreeazaCont);

        pack();
        setLocationRelativeTo(fereastraParinte);
    }

    private void inregistreazaClient() {

        String denumire = textDenumire.getText().trim();
        String email = textEmail.getText().trim();
        String telefon = textTelefon.getText().trim();
        String adresa = textAdresa.getText().trim();
        String username = textUsername.getText().trim();

        char[] parola = textParola.getPassword();
        char[] confirmare = textConfirmareParola.getPassword();

        try {

            // Validam campurile obligatorii
            if (denumire.isEmpty()
                    || email.isEmpty()
                    || username.isEmpty()
                    || parola.length == 0) {

                afiseazaAtentionare(
                        "Completeaza toate campurile obligatorii!"
                );

                return;
            }

            // Verificam lungimea campurilor
            if (denumire.length() > 100
                    || email.length() > 100
                    || telefon.length() > 20
                    || adresa.length() > 200) {

                afiseazaAtentionare(
                        "Unul dintre campuri depaseste lungimea permisa!"
                );

                return;
            }

            // Validam adresa de email
            if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

                afiseazaAtentionare(
                        "Adresa de email nu este valida!"
                );

                return;
            }

            // Validam username-ul
            if (!username.matches("[a-zA-Z0-9._-]{3,50}")) {

                afiseazaAtentionare(
                        "Username-ul trebuie sa aiba intre 3 si 50 "
                                + "de caractere si sa contina doar "
                                + "litere, cifre, punct, - sau _."
                );

                return;
            }

            // Validam parola
            if (parola.length < 8) {

                afiseazaAtentionare(
                        "Parola trebuie sa aiba minimum 8 caractere!"
                );

                return;
            }

            // Verificam limita BCrypt
            if (new String(parola)
                    .getBytes(StandardCharsets.UTF_8).length > 72) {

                afiseazaAtentionare(
                        "Parola introdusa este prea lunga!"
                );

                return;
            }

            // Verificam confirmarea parolei
            if (!Arrays.equals(parola, confirmare)) {

                afiseazaAtentionare(
                        "Parolele introduse nu coincid!"
                );

                return;
            }

            // Pregatim datele clientului
            Client client = new Client();

            client.setDenumire(denumire);
            client.setEmail(email);
            client.setTelefon(telefon.isEmpty() ? null : telefon);
            client.setAdresa(adresa.isEmpty() ? null : adresa);

            // Generam hash-ul parolei
            String parolaHash = BCrypt.hashpw(
                    new String(parola),
                    BCrypt.gensalt(12)
            );

            // Salvam clientul si contul
            clientDAO.inregistreazaClientNou(
                    client,
                    username,
                    parolaHash
            );

            JOptionPane.showMessageDialog(
                    this,
                    "Contul a fost creat cu succes! "
                            + "Te poti autentifica folosind "
                            + "username-ul si parola.",
                    "Inregistrare finalizata",
                    JOptionPane.INFORMATION_MESSAGE
            );

            dispose();

        } catch (IllegalArgumentException e) {

            afiseazaAtentionare(e.getMessage());

        } catch (SQLException e) {

            if ("23505".equals(e.getSQLState())) {

                afiseazaAtentionare(
                        "Username-ul este deja folosit!"
                );

            } else {

                JOptionPane.showMessageDialog(
                        this,
                        "Inregistrarea nu a putut fi finalizata.\n"
                                + e.getMessage(),
                        "Eroare",
                        JOptionPane.ERROR_MESSAGE
                );
            }

        } finally {

            // Stergem parolele din memorie
            Arrays.fill(parola, '\0');
            Arrays.fill(confirmare, '\0');

            textParola.setText("");
            textConfirmareParola.setText("");
        }
    }

    private void afiseazaAtentionare(String mesaj) {

        JOptionPane.showMessageDialog(
                this,
                mesaj,
                "Atentie",
                JOptionPane.WARNING_MESSAGE
        );
    }
}
