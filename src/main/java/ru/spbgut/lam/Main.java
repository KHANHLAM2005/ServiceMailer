package ru.spbgut.lam;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.spbgut.lam.crypto.CredentialStore;
import ru.spbgut.lam.io.RecipientReader;
import ru.spbgut.lam.mail.MailConfig;
import ru.spbgut.lam.mail.MailSender;
import ru.spbgut.lam.mail.MailingService;
import ru.spbgut.lam.mail.MessageTemplate;
import ru.spbgut.lam.model.Credentials;
import ru.spbgut.lam.model.ReadResult;
import ru.spbgut.lam.model.SendResult;
import ru.spbgut.lam.validation.EmailValidator;

import javax.crypto.AEADBadTagException;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.List;
import java.util.Scanner;

/**
 * Точка входа приложения ServiceMailer для информационной рассылки
 * сервисных почтовых сообщений.
 * <p>
 * Режимы запуска:
 * <ul>
 *     <li>без параметров — рассылка писем получателям из файла;</li>
 *     <li>{@code --init} — настройка: ввод и шифрование учётных данных.</li>
 * </ul>
 *
 * @author Ле Хань Лам
 */
public class Main {
    private static final String RECIPIENTS_FILE = "data/recipients.csv";
    private static final String MESSAGE_FILE = "data/message.txt";
    private static final String SUBJECT = "Плановые технические работы";
    private static final String SMTP_HOST = "smtp.yandex.com";
    private static final int PORT = 465;
    private static final String CREDENTIALS_FILE = "config/credentials.enc";
    private static final String INIT_ARGUMENT = "--init";
    private static final int MIN_MASTER_PASSWORD_LENGTH = 8;
    private static final Logger LOGGER = LogManager.getLogger(Main.class);

    /**
     * Запускает приложение.
     * <p>
     * Непредвиденные ошибки перехватываются, чтобы приложение не завершалось аварийно.
     *
     * @param args аргументы командной строки; {@code --init} запускает настройку
     */
    public static void main(String[] args) {
        System.out.println("ServiceMailer started");
        LOGGER.info("Программа запущена");
        try {
            if (args.length > 0 && args[0].equals(INIT_ARGUMENT)) {
                runSetup();
            } else {
                runMailing();
            }
        } catch (RuntimeException e) {
            System.out.println("Непредвиденная ошибка: " + e.getMessage());
            LOGGER.error("Непредвиденная ошибка", e);
        }
    }

    /**
     * Выполняет рассылку: загружает учётные данные, читает получателей
     * и отправляет письма.
     */
    private static void runMailing() {
        Credentials credentials = loadCredentials();
        if (credentials == null) {
            return;
        }
        try {
            ReadResult readResult = new RecipientReader().read(Path.of(RECIPIENTS_FILE));
            printReadResult(readResult);
            if (readResult.recipients().isEmpty()) {
                System.out.println("Нет корректных получателей — рассылка отменена");
                LOGGER.warn("Нет корректных получателей — рассылка отменена");
                return;
            }
            MailingService mailingService = createMailingService(credentials);
            List<SendResult> sendResults = mailingService.sendAll(readResult.recipients());
            printSendResults(sendResults);
        } catch (IOException | IllegalArgumentException e) {
            String message = describeFileError(e);
            System.out.println("Ошибка чтения файла: " + message);
            LOGGER.error("Ошибка чтения файла: {}", message);
        }
    }

    /**
     * Выводит количество корректных получателей и список ошибок чтения файла.
     *
     * @param readResult результат чтения файла с получателями
     */
    private static void printReadResult(ReadResult readResult) {
        System.out.println("Корректных получателей: " + readResult.recipients().size());
        System.out.println("Ошибок: " + readResult.errors().size());
        LOGGER.info("Прочитано: {} корректных, {} ошибок", readResult.recipients().size(), readResult.errors().size());
        readResult.errors().forEach(error -> {
            System.out.println(error);
            LOGGER.warn(error);
        });
    }

    /**
     * Создаёт сервис рассылки с настройками SMTP-сервера и шаблоном письма.
     *
     * @param credentials учётные данные отправителя
     * @return готовый к работе сервис рассылки
     * @throws IOException если не удалось прочитать файл с текстом письма
     */
    private static MailingService createMailingService(Credentials credentials) throws IOException {
        MailConfig mailConfig = new MailConfig(SMTP_HOST, PORT, credentials.username(), credentials.password());
        MailSender mailSender = new MailSender(mailConfig);
        MessageTemplate messageTemplate = MessageTemplate.fromFile(Path.of(MESSAGE_FILE));
        return new MailingService(mailSender, messageTemplate, SUBJECT);
    }

    /**
     * Выводит результат отправки для каждого получателя и итоговую статистику.
     *
     * @param sendResults результаты отправки писем
     */
    private static void printSendResults(List<SendResult> sendResults) {
        sendResults.stream().map(Main::formatSendResult).forEach(System.out::println);
        long sentCount = sendResults.stream().filter(SendResult::sent).count();
        System.out.println("Отправлено " + sentCount + " из " + sendResults.size());
        LOGGER.info("Отправлено {} из {}", sentCount, sendResults.size());
    }

    /**
     * Формирует строку с результатом отправки одному получателю.
     *
     * @param sendResult результат отправки
     * @return строка вида «адрес - отправлено» или «адрес - ошибка: текст»
     */
    private static String formatSendResult(SendResult sendResult) {
        String email = sendResult.receiver().email();
        if (sendResult.sent()) {
            return email + " - отправлено";
        }
        return email + " - ошибка: " + sendResult.errorSent();
    }

    /**
     * Запрашивает у пользователя учётные данные и мастер-пароль,
     * проверяет их и сохраняет в зашифрованном виде.
     */
    private static void runSetup() {
        System.out.println("=== Настройка ServiceMailer ===");
        Scanner scanner = new Scanner(System.in);
        String username = ask(scanner, "Email отправителя: ").strip();
        String password = ask(scanner, "Пароль приложения: ").strip();
        String masterPassword = ask(scanner, "Мастер-пароль: ");
        String repeatPassword = ask(scanner, "Повторите мастер-пароль: ");
        String error = validateSetupInput(username, password, masterPassword, repeatPassword);

        if (error != null) {
            System.out.println("Ошибка: " + error);
            LOGGER.warn("Настройка отклонена: {}", error);
            return;
        }

        saveCredentials(new Credentials(username, password), masterPassword);
    }

    /**
     * Выводит приглашение и считывает одну строку, введённую пользователем.
     *
     * @param scanner источник ввода
     * @param prompt  текст приглашения
     * @return введённая строка
     */
    private static String ask(Scanner scanner, String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            return "";
        }
        return scanner.nextLine();
    }

    /**
     * Проверяет данные, введённые при настройке.
     *
     * @param username       адрес электронной почты отправителя
     * @param password       пароль приложения
     * @param masterPassword мастер-пароль
     * @param repeatPassword повтор мастер-пароля
     * @return описание первой найденной ошибки или {@code null}, если данные корректны
     */
    private static String validateSetupInput(String username, String password, String masterPassword, String repeatPassword) {
        if (!EmailValidator.isValid(username)) {
            return "некорректный email";
        }
        if (password.isEmpty()) {
            return "пароль приложения не может быть пустым";
        }
        if (masterPassword.length() < MIN_MASTER_PASSWORD_LENGTH) {
            return "мастер-пароль должен содержать не менее " + MIN_MASTER_PASSWORD_LENGTH + " символов";
        }
        if (!masterPassword.equals(repeatPassword)) {
            return "мастер-пароли не совпадают";
        }
        return null;
    }

    /**
     * Шифрует учётные данные мастер-паролем и сохраняет их в файл.
     *
     * @param credentials    учётные данные
     * @param masterPassword мастер-пароль
     */
    private static void saveCredentials(Credentials credentials, String masterPassword) {
        CredentialStore store = new CredentialStore(Path.of(CREDENTIALS_FILE));
        try {
            store.save(credentials, masterPassword);
            System.out.println("Данные сохранены в " + CREDENTIALS_FILE);
            LOGGER.info("Учётные данные сохранены в {}", CREDENTIALS_FILE);
        } catch (IOException | GeneralSecurityException e) {
            System.out.println("Ошибка сохранения: " + e.getMessage());
            LOGGER.error("Ошибка сохранения: {}", e.getMessage());
        }
    }

    /**
     * Запрашивает мастер-пароль и расшифровывает учётные данные.
     *
     * @return учётные данные или {@code null}, если файл не найден
     * или мастер-пароль неверный
     */
    private static Credentials loadCredentials() {
        CredentialStore store = new CredentialStore(Path.of(CREDENTIALS_FILE));
        if (!store.exists()) {
            System.out.println("Файл " + CREDENTIALS_FILE + " не найден. "
                    + "Сначала выполните настройку с параметром " + INIT_ARGUMENT);
            LOGGER.error("Файл {} не найден", CREDENTIALS_FILE);
            return null;
        }
        Scanner scanner = new Scanner(System.in);
        String masterPassword = ask(scanner, "Мастер-пароль: ");

        try {
            return store.load(masterPassword);
        } catch (AEADBadTagException e) {
            System.out.println("Ошибка: неверный мастер-пароль или файл повреждён");
            LOGGER.warn("Неверный мастер-пароль или файл повреждён");
        } catch (IOException | GeneralSecurityException e) {
            System.out.println("Ошибка чтения учётных данных: " + e.getMessage());
            LOGGER.error("Ошибка чтения учётных данных: {}", e.getMessage());
        }
        return null;
    }

    /**
     * Формирует понятное пользователю описание ошибки чтения файла.
     *
     * @param e исключение, возникшее при чтении файла
     * @return текст ошибки для вывода пользователю
     */
    private static String describeFileError(Exception e) {
        if (e instanceof NoSuchFileException) {
            return "файл не найден: " + e.getMessage();
        }
        if (e instanceof CharacterCodingException) {
            return "файл должен быть сохранён в кодировке UTF-8";
        }
        return e.getMessage();
    }
}