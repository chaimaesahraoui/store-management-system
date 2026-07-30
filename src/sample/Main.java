package sample;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import views.LoginView;

public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {
        LoginView loginView = new LoginView();
        Scene scene = new Scene(loginView, 1060, 680);
        primaryStage.setTitle("StoreOS — Connexion");
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.centerOnScreen();
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}