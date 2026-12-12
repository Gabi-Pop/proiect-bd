
package gestiuneit.view;

import javax.swing.*;
import java.awt.*;

import gestiuneit.model.Utilizator;
import gestiuneit.service.AuthService;
import java.sql.SQLException;


public class LoginWindow extends JFrame {

    private JPanel myPanel;
    private JLabel titlu;
    private JLabel numeUtilizator;
    private JTextField textNumeUtilizator;
    private JLabel parola;
    private JPasswordField textParola;
    private JButton autentificare;
    private JButton creareCont;

    public LoginWindow() {

        // Titlul ferestrei
        setTitle("Gestiune Firmă IT - Autentificare");

        // Panoul principal creat in GUI Designer
        setContentPane(myPanel);

        // Inchiderea aplicatiei
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Dimensiunea ferestrei
        setSize(400, 340);

        // Impiedica redimensionarea ferestrei
        setResizable(false);

        // Pozitionarea in centrul ecranului
        setLocationRelativeTo(null);

        // Placeholder pentru campuri
        textNumeUtilizator.putClientProperty(
                "JTextField.placeholderText",
                "Introduceti numele de utilizator"
        );

        textParola.putClientProperty(
                "JTextField.placeholderText",
                "Introduceti parola"
        );

        // Eliminarea conturului de focus
        autentificare.setFocusPainted(false);
        creareCont.setFocusPainted(false);

        // Actiunea butonului Autentificare


        autentificare.addActionListener(e -> {

            // Preluam datele introduse de utilizator
            String username = textNumeUtilizator.getText().trim();
            String parola = new String(textParola.getPassword());

            // Verificam daca toate campurile au fost completate
            if (username.isEmpty() || parola.isEmpty()) {

                JOptionPane.showMessageDialog(
                        this,
                        "Completati toate campurile!",
                        "Atentie",
                        JOptionPane.WARNING_MESSAGE
                );

                return;
            }

            try {

                // Verificam datele de autentificare
                AuthService authService = new AuthService();
                Utilizator utilizator = authService.autentificare(username, parola);

                if (utilizator != null) {

                    // Deschidem fereastra principala
                    MainWindow mainWindow = new MainWindow(utilizator);
                    mainWindow.setVisible(true);

                    // Inchidem fereastra de autentificare
                    dispose();

                } else {

                    // Afisam un mesaj daca datele sunt incorecte
                    JOptionPane.showMessageDialog(
                            this,
                            "Nume de utilizator sau parola incorecta!",
                            "Eroare autentificare",
                            JOptionPane.ERROR_MESSAGE
                    );
                }

            } catch (SQLException ex) {

                // Afisam eroarea daca nu ne putem conecta la baza de date
                JOptionPane.showMessageDialog(
                        this,
                        "Eroare la conectarea cu baza de date!",
                        "Eroare",
                        JOptionPane.ERROR_MESSAGE
                );

                ex.printStackTrace();
            }
        });

        // Actiunea butonului Creare cont
        creareCont.addActionListener(e -> {

            JOptionPane.showMessageDialog(
                    this,
                    "Formularul de creare cont va fi implementat ulterior."
            );
        });
    }

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            try {

                // Activarea temei FlatLaf
                UIManager.setLookAndFeel(
                        new com.formdev.flatlaf.FlatLightLaf()
                );

                // Rotunjirea butoanelor
                UIManager.put("Button.arc", 15);

                // Rotunjirea casutelor de text
                UIManager.put("TextComponent.arc", 15);

            } catch (Exception e) {
                e.printStackTrace();
            }

            LoginWindow login = new LoginWindow();
            login.setVisible(true);

        });
    }
}
