package ru.spbgut.lam.gui;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;

/**
 * Графический интерфейс приложения ServiceMailer на JavaFX.
 *
 * @author Ле Хань Лам
 */
public class MailerApp extends Application {
    private static final String TITLE = "ServiceMailer";
    private static final double WIDTH = 800;
    private static final double HEIGHT = 600;
    private final TextField recipientsField = new TextField("data/recipients.csv");
    private final TextField messageField = new TextField("data/message.txt");
    private final PasswordField masterPasswordField = new PasswordField();
    private final Label statusLabel = new Label("Выберите файлы и введите мастер-пароль");
    private Stage stage;

    /**
     * Создаёт и показывает главное окно приложения.
     *
     * @param stage главное окно, созданное JavaFX
     */
    @Override
    public void start(Stage stage) {
        this.stage = stage;
        Label title = new Label("Информационная рассылка сервисных писем");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        Button sendButton = new Button("Отправить");
        sendButton.setOnAction(event -> onSend());

        VBox root = new VBox(15, title, createForm(), sendButton, statusLabel);
        root.setPadding(new Insets(20));

        stage.setTitle(TITLE);
        stage.setScene(new Scene(root, WIDTH, HEIGHT));
        stage.show();
    }


    /**
     * Создаёт форму с полями выбора файлов и мастер-пароля.
     *
     * @return сетка с элементами формы
     */
    private GridPane createForm() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Файл получателей:"), recipientsField, createBrowseButton(recipientsField));
        grid.addRow(1, new Label("Текст письма:"), messageField, createBrowseButton(messageField));
        grid.addRow(2, new Label("Мастер-пароль:"), masterPasswordField);
        GridPane.setHgrow(recipientsField, Priority.ALWAYS);
        GridPane.setHgrow(messageField, Priority.ALWAYS);
        return grid;
    }

    /**
     * Создаёт кнопку выбора файла для указанного поля.
     *
     * @param target поле, в которое записывается путь к выбранному файлу
     * @return кнопка «Выбрать…»
     */
    private Button createBrowseButton(TextField target) {
        Button button = new Button("Выбрать…");
        button.setOnAction(event -> chooseFile(target));
        return button;
    }

    /**
     * Открывает диалог выбора файла и записывает путь в поле.
     *
     * @param target поле для пути к файлу
     */
    private void chooseFile(TextField target) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Выбор файла");
        chooser.setInitialDirectory(new File(System.getProperty("user.dir")));
        File file = chooser.showOpenDialog(stage);
        if (file != null) {
            target.setText(file.getPath());
        }
    }

    /**
     * Обрабатывает нажатие кнопки «Отправить».
     */
    private void onSend() {
        if (masterPasswordField.getText().isEmpty()) {
            statusLabel.setText("Введите мастер-пароль");
            return;
        }
        statusLabel.setText("Данные введены. Отправка будет добавлена на следующем шаге");
    }
}
