package ru.spbgut.lam.gui;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Графический интерфейс приложения ServiceMailer на JavaFX.
 *
 * @author Ле Хань Лам
 */
public class MailerApp extends Application {
    private static final String TITLE = "ServiceMailer";
    private static final double WIDTH = 800;
    private static final double HEIGHT = 600;

    /**
     * Создаёт и показывает главное окно приложения.
     *
     * @param stage главное окно, созданное JavaFX
     */
    @Override
    public void start(Stage stage){
        Label title = new Label("Информационная рассылка сервисных писем");
        VBox root = new VBox(10, title);
        root.setPadding(new Insets(20));

        Scene scene = new Scene(root, WIDTH, HEIGHT );
        stage.setTitle(TITLE);
        stage.setScene(scene);
        stage.show();
    }
}
