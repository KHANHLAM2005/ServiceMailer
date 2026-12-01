package ru.spbgut.lam.mail;

import ru.spbgut.lam.model.Recipient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Шаблон письма: приветствие с именем получателя и общий текст.
 *
 * @author Ле Хань Лам
 */
public class MessageTemplate {
    private static final String NAME_PLACEHOLDER = "{name}";
    private static final String GREETING = "Добрый день, " + NAME_PLACEHOLDER + "!";
    private final String body;

    /**
     * Создаёт шаблон с заданным текстом письма.
     *
     * @param body основной текст письма (без приветствия)
     */
    public MessageTemplate(String body) {
        this.body = body;
    }

    /**
     * Формирует текст письма для конкретного получателя.
     * <p>
     * Письмо начинается со строки «Добрый день, имя!».
     *
     * @param recipient получатель письма
     * @return готовый текст письма
     */
    public String buildFor(Recipient recipient) {
        String greeting = GREETING.replace(NAME_PLACEHOLDER, recipient.name());
        return greeting + "\n\n" + body;
    }

    /**
     * Загружает текст письма из файла.
     *
     * @param path путь к файлу с текстом письма
     * @return шаблон письма
     * @throws IOException              если файл не удалось прочитать
     * @throws IllegalArgumentException если файл пустой
     */
    public static MessageTemplate fromFile(Path path) throws IOException {
        String body = Files.readString(path, StandardCharsets.UTF_8).trim();
        if (body.isEmpty()) {
            throw new IllegalArgumentException("файл с текстом письма пуст");
        }
        return new MessageTemplate(body);
    }
}
