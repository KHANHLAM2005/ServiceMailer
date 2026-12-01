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
    private static final String HEADER = "email;name";
    private static final String SEPARATOR = ";";
    private static final Logger LOGGER = LogManager.getLogger(RecipientReader.class);

    /**
     * Читает файл и разделяет строки на корректных получателей и ошибки.
     *
     * @param path путь к CSV-файлу с получателями
     * @return результат чтения: корректные получатели и сообщения об ошибках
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
                if (usedEmails.add(recipient.email().toLowerCase())) {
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
