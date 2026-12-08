
package gestiuneit.view;

import javax.swing.*;
import java.awt.*;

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

            String utilizator = textNumeUtilizator.getText();
            String parola = new String(textParola.getPassword());

            if (utilizator.trim().isEmpty() || parola.isEmpty()) {

                JOptionPane.showMessageDialog(
                        this,
                        "Completati toate campurile!",
                        "Atentie",
                        JOptionPane.WARNING_MESSAGE
                );

                return;
            }

            JOptionPane.showMessageDialog(
                    this,
                    "Functionalitatea de autentificare va fi implementata ulterior."
            );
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
