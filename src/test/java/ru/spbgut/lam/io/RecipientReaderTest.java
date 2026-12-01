package ru.spbgut.lam.io;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.spbgut.lam.model.ReadResult;
import ru.spbgut.lam.model.Recipient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для {@link RecipientReader}.
 */
@DisplayName("Чтение файла получателей")
class RecipientReaderTest {
    /**
     * Временный каталог для тестовых файлов.
     */
    @TempDir
    Path tempDir;

    /**
     * Проверяемый объект.
     */
    private final RecipientReader reader = new RecipientReader();

    /**
     * Создаёт временный CSV-файл с заданным содержимым.
     *
     * @param content содержимое файла
     * @return путь к созданному файлу
     * @throws IOException если не удалось записать файл
     */
    private Path createFile(String content) throws IOException {
        Path file = tempDir.resolve("recipients.csv");
        Files.writeString(file, content, StandardCharsets.UTF_8);
        return file;
    }

    /**
     * Корректные строки читаются, строка заголовка пропускается.
     *
     * @throws IOException если не удалось создать файл
     */
    @Test
    @DisplayName("Корректные строки читаются, заголовок пропускается")
    void readsValidRecipientsAndSkipsHeader() throws IOException {
        Path file = createFile("""
                email;name
                server.sut@yandex.com;Лам
                server.sut+lam@yandex.com;Lam
                """);
        ReadResult result = reader.read(file);

        assertEquals(2, result.recipients().size());
        assertTrue(result.errors().isEmpty());
        assertEquals(new Recipient("server.sut@yandex.com", "Лам"), result.recipients().getFirst());
    }

    /**
     * Некорректные строки попадают в список ошибок с номером строки.
     *
     * @throws IOException если не удалось создать файл
     */
    @Test
    @DisplayName("Некорректные строки попадают в список ошибок")
    void invalidLinesGoToErrors() throws IOException {
        Path file = createFile("""
                email;name
                server.sut@yandex.com;Лам
                bad-email;Иван
                user@mail.ru;
                только текст
                """);
        ReadResult result = reader.read(file);
        assertEquals(1, result.recipients().size());
        assertEquals(3, result.errors().size());
        assertTrue(result.errors().getFirst().startsWith("Строка 3"));
    }

    /**
     * Повторный адрес (без учёта регистра) пропускается.
     *
     * @throws IOException если не удалось создать файл
     */
    @Test
    @DisplayName("Повторный адрес пропускается без учёта регистра")
    void duplicateEmailIsSkipped() throws IOException {
        Path file = createFile("""
                email;name
                Server.Sut@yandex.com;Лам
                server.sut@yandex.com;Лам 2
                """);
        ReadResult result = reader.read(file);

        assertEquals(1, result.recipients().size());
        assertEquals(1, result.errors().size());
        assertTrue(result.errors().getFirst().contains("повторный адрес"));

    }

    /**
     * Пустые строки игнорируются и не считаются ошибками.
     *
     * @throws IOException если не удалось создать файл
     */
    @Test
    @DisplayName("Пустые строки игнорируются")
    void emptyLinesAreIgnored() throws IOException {
        Path file = createFile("""
                email;name
                
                server.sut@yandex.com;Лам
                
                server.sut+lam@yandex.com;Lam
                """);

        ReadResult result = reader.read(file);

        assertEquals(2, result.recipients().size());
        assertEquals(0, result.errors().size());
    }

    /**
     * Отсутствующий файл приводит к исключению.
     */
    @Test
    @DisplayName("Отсутствующий файл вызывает ошибку")
    void missingFileThrowsException() {
        Path file = tempDir.resolve("missing.csv");

        assertThrows(NoSuchFileException.class, () -> reader.read(file));
    }


}