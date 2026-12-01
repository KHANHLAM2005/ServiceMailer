package ru.spbgut.lam.gui;

import javafx.application.Application;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import ru.spbgut.lam.io.RecipientReader;
import ru.spbgut.lam.model.ReadResult;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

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
    private final ObservableList<RecipientRow> rows = FXCollections.observableArrayList();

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
        Button loadButton = new Button("Загрузить получателей");
        loadButton.setOnAction(event -> onLoad());

        Button sendButton = new Button("Отправить");
        sendButton.setOnAction(event -> onSend());
        HBox buttons = new HBox(10, loadButton, sendButton);

        TableView<RecipientRow> table = createTable();
        VBox root = new VBox(15, title, createForm(), buttons, table, statusLabel);
        VBox.setVgrow(table, Priority.ALWAYS);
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
     * Создаёт таблицу получателей со столбцами адреса, имени и статуса.
     *
     * @return таблица получателей
     */
    private TableView<RecipientRow> createTable() {
        TableView<RecipientRow> table = new TableView<>(rows);
        TableColumn<RecipientRow, String> emailColumn = new TableColumn<>("Email");
        emailColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getEmail()));

        TableColumn<RecipientRow, String> nameColumn = new TableColumn<>("Имя");
        nameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getName()));

        TableColumn<RecipientRow, String> statusColumn = new TableColumn<>("Статус");
        statusColumn.setCellValueFactory(cell -> cell.getValue().statusProperty());

        table.getColumns().addAll(List.of(emailColumn, nameColumn, statusColumn));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Нажмите «Загрузить получателей»"));
        return table;
    }

    /**
     * Читает файл получателей и показывает корректных получателей в таблице.
     */
    private void onLoad() {
        try {
            ReadResult result = new RecipientReader().read(Path.of(recipientsField.getText()));
            rows.setAll(result.recipients().stream().map(RecipientRow::new).toList());
            statusLabel.setText("Корректных получателей: " + result.recipients().size() + ", ошибок: " + result.errors().size());
        } catch (IOException e) {
            rows.clear();
            statusLabel.setText("Ошибка чтения файла: " + e.getMessage());
        }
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
