package ru.spbgut.lam.io;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.MalformedInputException;
import java.nio.file.NoSuchFileException;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Тесты для {@link FileErrors}.
 */
@DisplayName("Сообщения об ошибках чтения файлов")
class FileErrorsTest {
    /**
     * Для отсутствующего файла выводится сообщение «файл не найден».
     */
    @Test
    @DisplayName("Отсутствующий файл: «файл не найден»")
    void describesMissingFile() {
        String message = FileErrors.describe(new NoSuchFileException("data/abc.csv"));

        assertEquals("файл не найден: data/abc.csv", message);
    }

    /**
     * Для файла в неверной кодировке выводится требование UTF-8.
     */
    @Test
    @DisplayName("Неверная кодировка: требование UTF-8")
    void describesWrongEncoding() {
        String message = FileErrors.describe(new MalformedInputException(1));

        assertEquals("файл должен быть сохранён в кодировке UTF-8", message);
    }

    /**
     * Для остальных ошибок сохраняется исходный текст сообщения.
     */
    @Test
    @DisplayName("Другая ошибка: исходный текст сообщения")
    void keepsOtherMessages() {
        String message = FileErrors.describe(new IllegalArgumentException("файл с текстом письма пуст"));

        assertEquals("файл с текстом письма пуст", message);
    }
}
