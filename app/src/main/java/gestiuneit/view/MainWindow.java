
package gestiuneit.view;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import java.awt.*;

public class MainWindow extends JFrame {

    // Panourile create in GUI Designer
    private JPanel mainPanel;
    private JPanel headerPanel;
    private JPanel menuPanel;
    private JPanel contentPanel;

    // Etichetele din header
    private JLabel labelTitlu;
    private JLabel labelUtilizator;
    private JLabel labelRol;

    // Butoanele din meniul lateral
    private JButton buttonDashboard;
    private JButton buttonAngajati;
    private JButton buttonDepartamente;
    private JButton buttonUtilizatori;
    private JButton buttonClienti;
    private JButton buttonProiecte;
    private JButton buttonSarcini;
    private JButton buttonPontaj;
    private JButton buttonLivrabile;
    private JButton buttonProbleme;
    private JButton buttonRapoarte;
    private JButton buttonDeconectare;

    public MainWindow() {

        // Configurarea ferestrei
        setTitle("Gestiune Firma IT");

        // Panoul principal realizat in GUI Designer
        setContentPane(mainPanel);

        // Inchiderea aplicatiei
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Dimensiunea fixa a ferestrei
        setSize(1100, 750);

        // Impiedica marirea sau micsorarea ferestrei
        setResizable(false);

        // Pozitionarea in centrul ecranului
        setLocationRelativeTo(null);

        // Informatii temporare despre utilizator
        labelTitlu.setText("Gestiune Firma IT");
        labelUtilizator.setText("Utilizator: admin");
        labelRol.setText("Rol: Administrator");

        // Configurarea butoanelor
        JButton[] butoane = {
                buttonDashboard,
                buttonAngajati,
                buttonDepartamente,
                buttonUtilizatori,
                buttonClienti,
                buttonProiecte,
                buttonSarcini,
                buttonPontaj,
                buttonLivrabile,
                buttonProbleme,
                buttonRapoarte,
                buttonDeconectare
        };

        for (JButton buton : butoane) {

            // Eliminarea conturului de focus
            buton.setFocusPainted(false);

            // Cursor de tip mana
            buton.setCursor(
                    Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            );
        }

        // Configurarea zonei de continut
        // Evitam eroarea GridConstraints
        contentPanel.setLayout(new BorderLayout());

        // Mesaj temporar afisat in zona centrala
        JLabel mesaj = new JLabel(
                "Bine ai venit in aplicatia Gestiune Firma IT!",
                SwingConstants.CENTER
        );

        mesaj.setFont(new Font("Arial", Font.BOLD, 20));

        contentPanel.add(mesaj, BorderLayout.CENTER);

        // Actiune pentru butonul Deconectare
        buttonDeconectare.addActionListener(e -> {

            int alegere = JOptionPane.showConfirmDialog(
                    this,
                    "Sigur doresti sa te deconectezi?",
                    "Confirmare deconectare",
                    JOptionPane.YES_NO_OPTION
            );

            if (alegere == JOptionPane.YES_OPTION) {

                // Inchidem fereastra principala
                dispose();

                // Revenim la fereastra de autentificare
                new LoginWindow().setVisible(true);
            }
        });
    }

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            try {

                // Activarea temei FlatLaf
                UIManager.setLookAndFeel(new FlatLightLaf());

                // Rotunjirea butoanelor
                UIManager.put("Button.arc", 15);

                // Rotunjirea componentelor
                UIManager.put("Component.arc", 15);

                // Rotunjirea campurilor de text
                UIManager.put("TextComponent.arc", 15);

            } catch (Exception e) {
                e.printStackTrace();
            }

            // Deschiderea ferestrei principale
            MainWindow window = new MainWindow();
            window.setVisible(true);
        });
    }
}
