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
    /**
     * Разделитель логина и пароля приложения перед шифрованием.
     */
    private static final String SEPARATOR = "\n";
    /**
     * Путь к файлу с зашифрованными учётными данными отправителя.
     */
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
     * Шифрует учётные данные отправителя и сохраняет их в файл.
     * <p>
     * Логин и пароль приложения объединяются с помощью разделителя,
     * после чего шифруются средствами {@link CryptoService}.
     * Зашифрованные данные записываются в кодировке UTF-8.
     * <p>
     * Родительские каталоги создаются при необходимости.
     * Если файл уже существует, его содержимое заменяется.
     *
     * @param credentials    учётные данные отправителя:
     *                       логин и пароль приложения
     * @param masterPassword мастер-пароль для шифрования данных
     * @throws IOException              если не удалось создать родительские каталоги
     *                                  или записать файл
     * @throws GeneralSecurityException если не удалось получить ключ
     *                                  или зашифровать данные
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
     * Читает зашифрованные данные из файла в кодировке UTF-8
     * и расшифровывает их с помощью мастер-пароля.
     * <p>
     * После расшифрования данные разделяются на логин и пароль приложения.
     * Отсутствие разделителя либо пустой логин или пароль считаются ошибкой структуры данных.
     *
     * @param masterPassword мастер-пароль, использованный при сохранении данных
     * @return расшифрованные учётные данные отправителя
     * @throws IOException                      если файл не удалось прочитать
     * @throws javax.crypto.AEADBadTagException если проверка тега аутентификации
     *                                          завершилась неудачно, например
     *                                          из-за неверного мастер-пароля
     *                                          или изменения данных
     * @throws GeneralSecurityException         если формат или структура данных
     *                                          некорректны либо произошла другая
     *                                          ошибка расшифрования
     */
    public Credentials load(String masterPassword) throws IOException, GeneralSecurityException {
        String encrypted = Files.readString(path, StandardCharsets.UTF_8).trim();
        String plainText = CryptoService.decrypt(encrypted, masterPassword);
        String[] parts = plainText.split(SEPARATOR, 2);
        if (parts.length != 2 || parts[0].isBlank() || parts[1].isEmpty()) {
            throw new GeneralSecurityException("Данные повреждены: неверная структура");
        }
        return new Credentials(parts[0], parts[1]);
    }
}
