package ru.spbgut.lam.mail;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.spbgut.lam.model.Recipient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Тесты для {@link MessageTemplate}.
 */
@DisplayName("Шаблон письма")
class MessageTemplateTest {
    /**
     * Временный каталог, создаётся JUnit перед каждым тестом.
     */
    @TempDir
    Path tempDir;

    /**
     * Письмо должно начинаться с приветствия с именем получателя.
     */
    @Test
    @DisplayName("Письмо начинается с приветствия «Добрый день, имя!»")
    void buildForStartsWithGreeting() {
        MessageTemplate template = new MessageTemplate("Текст письма");
        Recipient recipient = new Recipient("server.sut@yandex.com", "Лам");
        String text = template.buildFor(recipient);
        assertEquals("Добрый день, Лам!\n\nТекст письма", text);
    }

    /**
     * Текст письма должен читаться из файла без лишних пробелов по краям.
     *
     * @throws IOException если не удалось создать временный файл
     */
    @Test
    @DisplayName("Текст письма читается из файла")
    void fromFileReadsText() throws IOException {
        Path file = tempDir.resolve("message.txt");
        Files.writeString(file, "  Текст из файла  \n", StandardCharsets.UTF_8);

        MessageTemplate template = MessageTemplate.fromFile(file);
        String text = template.buildFor(new Recipient("a@b", "Анна"));
        assertEquals("Добрый день, Анна!\n\nТекст из файла", text);
    }

    /**
     * Пустой файл должен приводить к исключению.
     *
     * @throws IOException если не удалось создать временный файл
     */
    @Test
    @DisplayName("Пустой файл вызывает ошибку")
    void emptyFileThrowsException() throws IOException {
        Path file = tempDir.resolve("empty.txt");
        Files.writeString(file, "   \n", StandardCharsets.UTF_8);
        assertThrows(IllegalArgumentException.class, () -> MessageTemplate.fromFile(file));
    }

    /**
     * Отсутствующий файл должен приводить к исключению.
     */
    @Test
    @DisplayName("Отсутствующий файл вызывает ошибку")
    void missingFileThrowsException() {
        Path file = tempDir.resolve("missing.txt");
        assertThrows(NoSuchFileException.class, () -> MessageTemplate.fromFile(file));
    }

}