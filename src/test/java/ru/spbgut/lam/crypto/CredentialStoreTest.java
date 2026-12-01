package ru.spbgut.lam.crypto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.spbgut.lam.model.Credentials;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для {@link CredentialStore}.
 */
@DisplayName("Хранилище учётных данных")
class CredentialStoreTest {
    private static final String MASTER_PASSWORD = "Master-Pass-123";
    private static final Credentials CREDENTIALS =
            new Credentials("server.sut@yandex.com", "app-password-16ch");

    /**
     * Временный каталог для файла учётных данных.
     */
    @TempDir
    Path tempDir;

    /**
     * Сохранённые данные читаются без изменений.
     *
     * @throws IOException              при ошибке работы с файлом
     * @throws GeneralSecurityException при ошибке шифрования
     */
    @Test
    @DisplayName("Сохранённые данные читаются без изменений")
    void saveThenLoadReturnsSameCredentials() throws IOException, GeneralSecurityException {
        CredentialStore store = new CredentialStore(tempDir.resolve("credentials.enc"));
        store.save(CREDENTIALS, MASTER_PASSWORD);
        Credentials loaded = store.load(MASTER_PASSWORD);
        assertEquals(CREDENTIALS, loaded);
    }

    /**
     * Файл на диске не содержит пароль в открытом виде.
     *
     * @throws IOException              при ошибке работы с файлом
     * @throws GeneralSecurityException при ошибке шифрования
     */
    @Test
    @DisplayName("Файл не содержит пароль в открытом виде")
    void fileDoesNotContainPlainPassword() throws IOException, GeneralSecurityException {
        Path file = tempDir.resolve("credentials.enc");
        new CredentialStore(file).save(CREDENTIALS, MASTER_PASSWORD);

        String content = Files.readString(file, StandardCharsets.UTF_8);

        assertFalse(content.contains(CREDENTIALS.password()));
        assertFalse(content.contains(CREDENTIALS.username()));
    }

    /**
     * Метод exists() отражает наличие файла.
     *
     * @throws IOException              при ошибке работы с файлом
     * @throws GeneralSecurityException при ошибке шифрования
     */
    @Test
    @DisplayName("exists() показывает наличие файла")
    void existsReflectsFileState() throws IOException, GeneralSecurityException {
        CredentialStore store = new CredentialStore(tempDir.resolve("credentials.enc"));
        assertFalse(store.exists());
        store.save(CREDENTIALS, MASTER_PASSWORD);
        assertTrue(store.exists());
    }

    /**
     * Отсутствующий каталог создаётся при сохранении.
     *
     * @throws IOException              при ошибке работы с файлом
     * @throws GeneralSecurityException при ошибке шифрования
     */
    @Test
    @DisplayName("Каталог для файла создаётся автоматически")
    void saveCreatesMissingDirectory() throws IOException, GeneralSecurityException {
        Path file = tempDir.resolve("config").resolve("credentials.enc");

        new CredentialStore(file).save(CREDENTIALS, MASTER_PASSWORD);
        assertTrue(Files.exists(file));
    }

}