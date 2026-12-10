package ru.spbgut.lam.io;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.spbgut.lam.model.ReadResult;
import ru.spbgut.lam.model.Recipient;
import ru.spbgut.lam.validation.EmailValidator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Locale;

/**
 * Читает список получателей из CSV-файла.
 * <p>
 * Формат файла: {@code email;имя}, первая строка может быть заголовком.
 * Некорректные строки и повторные адреса не прерывают чтение,
 * а попадают в список ошибок.
 *
 * @author Ле Хань Лам
 */
public class RecipientReader {
    /**
     * Необязательный заголовок первой строки файла получателей.
     */
    private static final String HEADER = "email;name";
    /**
     * Разделитель адреса электронной почты и имени получателя.
     */
    private static final String SEPARATOR = ";";
    /**
     * Журнал событий чтения и обработки файла получателей.
     */
    private static final Logger LOGGER = LogManager.getLogger(RecipientReader.class);

    /**
     * Создаёт объект для чтения и проверки списка получателей.
     */
    public RecipientReader() {
    }

    /**
     * Читает файл получателей в кодировке UTF-8 и формирует результат проверки.
     * <p>
     * Пустые строки пропускаются. Заголовок {@code email;name} пропускается,
     * если находится в первой строке файла; регистр букв заголовка не учитывается.
     * <p>
     * Корректные получатели добавляются в результат. Некорректные строки
     * и повторные адреса записываются в список ошибок с номерами строк,
     * при этом обработка остальных строк продолжается.
     *
     * @param path путь к файлу со строками вида {@code email;имя}
     * @return результат чтения, содержащий список корректных получателей
     *         и сообщения об обнаруженных ошибках
     * @throws IOException если файл не удалось прочитать
     */
    public ReadResult read(Path path) throws IOException {
        LOGGER.info("Чтение получателей из файла {}", path);
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        List<Recipient> recipients = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        Set<String> usedEmails = new HashSet<>();

        for (int i = 0; i < lines.size(); i++) {
            int lineNumber = i + 1;
            String line = lines.get(i).strip();
            if (line.isEmpty()) {
                continue;
            }
            if (i == 0 && line.equalsIgnoreCase(HEADER)) {
                continue;
            }
            try {
                Recipient recipient = parseLine(line);
                if (usedEmails.add(recipient.email().toLowerCase(Locale.ROOT))) {
                    recipients.add(recipient);
                    LOGGER.debug("Строка {}: добавлен получатель {}", lineNumber, recipient.email());
                } else {
                    errors.add("Строка " + lineNumber + ": повторный адрес " + recipient.email() + " — пропущен");
                }
            } catch (IllegalArgumentException e) {
                errors.add("Строка " + lineNumber + ": " + e.getMessage());
            }

        }
        return new ReadResult(recipients, errors);
    }

    /**
     * Разбирает одну строку файла.
     *
     * @param line строка вида {@code email;имя}
     * @return получатель
     * @throws IllegalArgumentException если формат строки, email или имя некорректны
     */
    private Recipient parseLine(String line) {
        String[] parts = line.split(SEPARATOR, -1);
        if (parts.length != 2) {
            throw new IllegalArgumentException("неверный формат, ожидается: email;имя");
        }
        String email = parts[0].strip();
        String name = parts[1].strip();
        if (!EmailValidator.isValid(email)) {
            throw new IllegalArgumentException("некорректный email: " + email);
        }
        if (name.isEmpty()) {
            throw new IllegalArgumentException("не указано имя");
        }
        return new Recipient(email, name);
    }

}
