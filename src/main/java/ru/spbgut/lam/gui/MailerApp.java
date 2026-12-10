package ru.spbgut.lam.gui;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import ru.spbgut.lam.Main;
import ru.spbgut.lam.crypto.CredentialStore;
import ru.spbgut.lam.io.FileErrors;
import ru.spbgut.lam.io.RecipientReader;
import ru.spbgut.lam.mail.MailingService;
import ru.spbgut.lam.model.Credentials;
import ru.spbgut.lam.model.ReadResult;
import ru.spbgut.lam.model.Recipient;
import ru.spbgut.lam.model.SendResult;

import javax.crypto.AEADBadTagException;
import java.io.File;
import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.List;

/**
 * Графический интерфейс приложения ServiceMailer на JavaFX.
 *
 * @author Ле Хань Лам
 */
public class MailerApp extends Application {
    /**
     * Заголовок главного окна приложения.
     */
    private static final String TITLE = "ServiceMailer";
    /**
     * Начальная ширина главного окна.
     */
    private static final double WIDTH = 800;
    /**
     * Начальная высота главного окна.
     */
    private static final double HEIGHT = 600;
    /**
     * Поле ввода пути к файлу со списком получателей.
     */
    private final TextField recipientsField = new TextField("data/recipients.csv");
    /**
     * Поле ввода пути к файлу с основным текстом письма.
     */
    private final TextField messageField = new TextField("data/message.txt");
    /**
     * Поле скрытого ввода мастер-пароля для расшифрования учётных данных.
     */
    private final PasswordField masterPasswordField = new PasswordField();
    /**
     * Метка для сообщений о состоянии приложения и возникших ошибках.
     */
    private final Label statusLabel = new Label("Выберите файлы и введите мастер-пароль");
    /**
     * Главное окно приложения, переданное платформой JavaFX.
     */
    private Stage stage;
    /**
     * Наблюдаемый список строк таблицы с получателями и статусами отправки.
     */
    private final ObservableList<RecipientRow> rows = FXCollections.observableArrayList();
    /**
     * Кнопка загрузки получателей из выбранного файла.
     */
    private final Button loadButton = new Button("Загрузить получателей");
    /**
     * Кнопка запуска рассылки загруженным получателям.
     */
    private final Button sendButton = new Button("Отправить");
    /**
     * Индикатор прогресса обработки получателей во время рассылки.
     */
    private final ProgressBar progressBar = new ProgressBar(0);

    /**
     * Создаёт экземпляр графического приложения ServiceMailer.
     * Публичный конструктор без параметров используется платформой JavaFX.
     */
    public MailerApp() {
    }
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
        loadButton.setOnAction(event -> onLoad());
        sendButton.setOnAction(event -> onSend());
        HBox buttons = new HBox(10, loadButton, sendButton);

        TableView<RecipientRow> table = createTable();
        progressBar.setMaxWidth(Double.MAX_VALUE);
        VBox root = new VBox(15, title, createForm(), buttons, table, progressBar, statusLabel);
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

        table.setPrefHeight(200);
        return table;
    }

    /**
     * Читает файл получателей и показывает корректных получателей в таблице.
     */
    private void onLoad() {
        progressBar.progressProperty().unbind();
        progressBar.setProgress(0);
        try {
            ReadResult result = new RecipientReader().read(Path.of(recipientsField.getText()));
            rows.setAll(result.recipients().stream().map(RecipientRow::new).toList());
            statusLabel.setText("Корректных получателей: " + result.recipients().size() + ", ошибок: " + result.errors().size());
        } catch (IOException | InvalidPathException e) {

            rows.clear();
            statusLabel.setText("Ошибка чтения файла: " + FileErrors.describe(e));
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
     * Обрабатывает нажатие кнопки «Отправить»: проверяет данные и запускает рассылку.
     */
    private void onSend() {
        if (rows.isEmpty()) {
            statusLabel.setText("Сначала загрузите получателей");
            return;
        }
        Credentials credentials = loadCredentials();
        if (credentials == null) {
            return;
        }
        try {
            MailingService service = MailingService.create(credentials, Path.of(messageField.getText()));
            startMailing(service);
        } catch (IOException | IllegalArgumentException e) {
            statusLabel.setText("Ошибка чтения файла письма: " + FileErrors.describe(e));
        }

    }

    /**
     * Проверяет наличие мастер-пароля и файла с учётными данными,
     * затем расшифровывает данные отправителя.
     * <p>
     * После попытки чтения и расшифрования поле мастер-пароля очищается.
     * Сообщения об ошибках отображаются в интерфейсе.
     *
     * @return учётные данные отправителя или {@code null}, если мастер-пароль
     *         не введён, файл отсутствует либо произошла ошибка чтения
     *         или расшифрования данных
     */
    private Credentials loadCredentials() {
        if (masterPasswordField.getText().isEmpty()) {
            statusLabel.setText("Введите мастер-пароль");
            return null;
        }
        CredentialStore store = new CredentialStore(Path.of(Main.CREDENTIALS_FILE));
        if (!store.exists()) {
            statusLabel.setText("Файл " + Main.CREDENTIALS_FILE + " не найден. Выполните настройку с параметром --init");
            return null;
        }
        try {
            return store.load(masterPasswordField.getText());
        } catch (AEADBadTagException e) {
            statusLabel.setText("Неверный мастер-пароль");
        } catch (IOException | GeneralSecurityException e) {
            statusLabel.setText("Ошибка чтения учётных данных: " + e.getMessage());
        } finally {
            masterPasswordField.clear();
        }
        return null;
    }

    /**
     * Запускает рассылку в фоновом потоке, чтобы окно не зависало.
     *
     * @param service сервис рассылки
     */
    private void startMailing(MailingService service) {
        List<RecipientRow> rowsToSend = List.copyOf(rows);
        rowsToSend.forEach(row -> row.statusProperty().set("Ожидает отправки"));
        Task<List<SendResult>> task = createMailingTask(service, rowsToSend);
        progressBar.progressProperty().bind(task.progressProperty());
        task.setOnSucceeded(event -> onMailingFinished(task.getValue()));
        task.setOnFailed(event -> onMailingFailed(task.getException()));
        setControlsDisabled(true);
        statusLabel.setText("Идёт рассылка…");
        Thread thread = new Thread(task, "mailing");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Создаёт фоновую задачу рассылки, которая обновляет статус строк и прогресс.
     *
     * @param service    сервис рассылки
     * @param rowsToSend строки таблицы с получателями
     * @return задача рассылки
     */
    private Task<List<SendResult>> createMailingTask(MailingService service, List<RecipientRow> rowsToSend) {
        List<Recipient> recipients = rowsToSend.stream().map(RecipientRow::getRecipient).toList();
        return new Task<>() {
            /**
             * Количество получателей, для которых получен результат обработки.
             */
            private int processed;

            /**
             * Выполняет рассылку в фоновом потоке.
             * <p>
             * При получении каждого результата обновляет счётчик обработанных
             * получателей и прогресс. Изменение статуса строки таблицы
             * передаётся в поток JavaFX через {@code Platform.runLater}.
             *
             * @return результаты обработки получателей, включая ошибки отправки
             */
            @Override
            protected List<SendResult> call() {
                return service.sendAll(recipients, result -> {
                    RecipientRow row = rowsToSend.get(processed);
                    processed++;
                    updateProgress(processed, recipients.size());
                    Platform.runLater(() -> row.statusProperty().set(formatStatus(result)));
                });
            }
        };
    }

    /**
     * Формирует текст статуса для результата отправки.
     *
     * @param result результат отправки
     * @return текст статуса
     */
    private String formatStatus(SendResult result) {
        if (result.sent()) {
            return "Отправлено";
        }
        return "Ошибка: " + result.errorSent();
    }

    /**
     * Показывает итог рассылки и разблокирует элементы управления.
     *
     * @param results результаты отправки
     */
    private void onMailingFinished(List<SendResult> results) {
        progressBar.progressProperty().unbind();
        long sentCount = results.stream().filter(SendResult::sent).count();
        statusLabel.setText("Отправлено " + sentCount + " из " + results.size());
        setControlsDisabled(false);
    }

    /**
     * Сообщает о непредвиденной ошибке рассылки и разблокирует элементы управления.
     *
     * @param error возникшая ошибка
     */
    private void onMailingFailed(Throwable error) {
        statusLabel.setText("Непредвиденная ошибка: " + error.getMessage());
        setControlsDisabled(false);
    }

    /**
     * Блокирует или разблокирует кнопки на время рассылки.
     *
     * @param disabled {@code true}, чтобы заблокировать кнопки
     */
    private void setControlsDisabled(boolean disabled) {
        loadButton.setDisable(disabled);
        sendButton.setDisable(disabled);
    }


}
