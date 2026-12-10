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
    /**
     * Маркер для подстановки имени получателя в приветствие.
     */
    private static final String NAME_PLACEHOLDER = "{name}";
    /**
     * Шаблон приветствия с маркером имени получателя.
     */
    private static final String GREETING = "Добрый день, " + NAME_PLACEHOLDER + "!";
    /**
     * Общий текст письма без персонализированного приветствия.
     */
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
     * Формирует персонализированный текст письма для указанного получателя.
     * <p>
     * В приветствии маркер имени заменяется именем получателя.
     * Приветствие и общий текст письма разделяются пустой строкой.
     *
     * @param recipient получатель, имя которого используется в приветствии
     * @return текст письма с персонализированным приветствием
     *         и общим содержимым
     */
    public String buildFor(Recipient recipient) {
        String greeting = GREETING.replace(NAME_PLACEHOLDER, recipient.name());
        return greeting + "\n\n" + body;
    }

    /**
     * Загружает основной текст письма из файла в кодировке UTF-8.
     * <p>
     * Прочитанный текст обрабатывается методом {@link String#trim()}.
     * Если после обработки текст пуст, создание шаблона отклоняется.
     *
     * @param path путь к файлу с основным текстом письма
     * @return шаблон с загруженным и обработанным текстом письма
     * @throws IOException если файл не удалось прочитать
     * @throws IllegalArgumentException если после обработки
     *                                  методом {@code trim()} текст пуст
     */
    public static MessageTemplate fromFile(Path path) throws IOException {
        String body = Files.readString(path, StandardCharsets.UTF_8).trim();
        if (body.isEmpty()) {
            throw new IllegalArgumentException("файл с текстом письма пуст");
        }
        return new MessageTemplate(body);
    }
}
