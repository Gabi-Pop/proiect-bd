
package gestiuneit.service;

import gestiuneit.dao.UtilizatorDAO;
import gestiuneit.model.Utilizator;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.SQLException;

public class AuthService {

    private final UtilizatorDAO utilizatorDAO;

    public AuthService() {
        utilizatorDAO = new UtilizatorDAO();
    }

    public Utilizator autentificare(String username, String parola)
            throws SQLException {

        if (username == null || username.trim().isEmpty()
                || parola == null || parola.isEmpty()) {
            return null;
        }

        Utilizator utilizator =
                utilizatorDAO.cautaDupaUsername(username.trim());

        if (utilizator == null) {
            return null;
        }

        String parolaHash = utilizator.getParolaHash();

        if (parolaHash == null || !parolaHash.startsWith("$2")) {
            return null;
        }

        try {
            if (BCrypt.checkpw(parola, parolaHash)) {
                return utilizator;
            }
        } catch (IllegalArgumentException e) {
            return null;
        }

        return null;
    }
}
