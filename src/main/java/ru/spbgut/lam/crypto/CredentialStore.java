package ru.spbgut.lam.crypto;

import ru.spbgut.lam.model.Credentials;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;

/**
 * Хранит учётные данные в зашифрованном файле.
 * <p>
 * Логин и пароль приложения не хранятся в открытом виде:
 * они шифруются мастер-паролем с помощью {@link CryptoService}.
 *
 * @author Ле Хань Лам
 */
public class CredentialStore {
    private static final String SEPARATOR = "\n";
    private final Path path;

    /**
     * Создаёт хранилище для указанного файла.
     *
     * @param path путь к файлу учётных данных
     */
    public CredentialStore(Path path) {
        this.path = path;
    }

    /**
     * Проверяет, существует ли файл учётных данных.
     *
     * @return {@code true}, если файл существует
     */
    public boolean exists() {
        return Files.exists(path);
    }

    /**
     * Шифрует учётные данные и сохраняет их в файл.
     * Каталог файла создаётся при необходимости.
     *
     * @param credentials    учётные данные
     * @param masterPassword мастер-пароль
     * @throws IOException              если не удалось записать файл
     * @throws GeneralSecurityException если шифрование не удалось
     */
    public void save(Credentials credentials, String masterPassword) throws IOException, GeneralSecurityException {
        String plainText = credentials.username() + SEPARATOR + credentials.password();
        String encrypted = CryptoService.encrypt(plainText, masterPassword);
        Path directory = path.getParent();
        if (directory != null) {
            Files.createDirectories(directory);
        }
        Files.writeString(path, encrypted, StandardCharsets.UTF_8);
    }

    /**
     * Читает файл и расшифровывает учётные данные.
     *
     * @param masterPassword мастер-пароль
     * @return расшифрованные учётные данные
     * @throws IOException              если не удалось прочитать файл
     * @throws GeneralSecurityException если мастер-пароль неверный или файл повреждён
     */
    public Credentials load(String masterPassword) throws IOException, GeneralSecurityException {
        String encrypted = Files.readString(path, StandardCharsets.UTF_8).trim();
        String plainText = CryptoService.decrypt(encrypted, masterPassword);
        String[] parts = plainText.split(SEPARATOR, 2);
        if (parts.length != 2) {
            throw new GeneralSecurityException("Данные повреждены: неверная структура");

        }
        return new Credentials(parts[0], parts[1]);
    }
}
