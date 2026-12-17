
package gestiuneit;

import com.formdev.flatlaf.FlatLightLaf;
import gestiuneit.view.LoginWindow;

import javax.swing.*;

public class Main {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            // Configuram aspectul aplicatiei
            FlatLightLaf.setup();

            UIManager.put("Button.arc", 15);
            UIManager.put("TextComponent.arc", 15);

            // Deschidem fereastra de autentificare
            LoginWindow login = new LoginWindow();
            login.setVisible(true);

        });
    }
}
