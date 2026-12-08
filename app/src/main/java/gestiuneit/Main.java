package gestiuneit;

import gestiuneit.config.DatabaseConnection;
import java.sql.Connection;
import java.sql.SQLException;

public class Main {

    public static void main(String[] args) {

        try (Connection connection = DatabaseConnection.getConnection()) {

            System.out.println("Conexiune realizata cu succes!");
            System.out.println("Baza de date: " +
                    connection.getCatalog());

        } catch (SQLException e) {

            System.out.println("Eroare la conectarea cu baza de date!");
            e.printStackTrace();

        }
    }
}