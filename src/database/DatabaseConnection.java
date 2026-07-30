package database;

import java.sql.Connection;
import java.sql.DriverManager;

public class DatabaseConnection {

    public static Connection connect() {

        try {

            Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/gestion_magasin",
                    "root",
                    ""
            );

            System.out.println("Connexion réussie !");
            return con;

        } catch (Exception e) {

            System.out.println("Erreur de connexion");
            e.printStackTrace();
            return null;
        }
    }
}