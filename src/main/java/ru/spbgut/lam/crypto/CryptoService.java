package ru.spbgut.lam.crypto;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/**
 * Шифрование и расшифрование строк алгоритмом AES-256 в режиме GCM.
 * <p>
 * Ключ шифрования получается из мастер-пароля функцией PBKDF2WithHmacSHA256
 * (600 000 итераций, случайная соль 16 байт). Для каждого шифрования
 * генерируется новый вектор инициализации (IV) длиной 12 байт.
 * Формат результата: Base64(соль | IV | шифртекст с тегом).
 *
 * @author Ле Хань Лам
 */
public class CryptoService {
    /**
     * Алгоритм получения ключа шифрования из мастер-пароля и соли.
     */
    private static final String KEY_ALGORITHM = "PBKDF2WithHmacSHA256";
    /**
     * Алгоритм шифрования AES в режиме GCM без дополнительного заполнения.
     */
    private static final String CIPHER_ALGORITHM = "AES/GCM/NoPadding";
    /**
     * Длина случайной соли в байтах.
     */
    private static final int SALT_LENGTH = 16;
    /**
     * Длина вектора инициализации GCM в байтах.
     */
    private static final int IV_LENGTH = 12;
    /**
     * Количество итераций PBKDF2 при получении ключа из мастер-пароля.
     */
    private static final int ITERATION = 600_000;
    /**
     * Длина ключа AES в битах.
     */
    private static final int KEY_LENGTH_BITS = 32 * 8;
    /**
     * Длина тега аутентификации GCM в битах.
     */
    private static final int TAG_LENGTH_BITS = 16 * 8;
    /**
     * Генератор криптографически стойких случайных чисел
     * для создания соли и вектора инициализации.
     */
    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * Закрытый конструктор: класс содержит только статические методы,
     * поэтому создание его экземпляров запрещено.
     */
    private CryptoService() {
    }

    /**
     * Генерирует массив криптографически стойких случайных байтов.
     *
     * @param length длина массива в байтах
     * @return массив случайных байтов
     */
    private static byte[] randomBytes(int length) {
        byte[] bytes = new byte[length];
        RANDOM.nextBytes(bytes);
        return bytes;
    }

    /**
     * Получает ключ AES-256 из мастер-пароля и соли
     * с помощью PBKDF2WithHmacSHA256.
     *
     * @param masterPassword мастер-пароль для получения ключа
     * @param salt           случайная соль
     * @return ключ AES длиной 256 бит
     * @throws GeneralSecurityException если алгоритм получения ключа
     *                                  недоступен или ключ не удалось сформировать
     */
    private static SecretKey deriveKey(String masterPassword, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(masterPassword.toCharArray(), salt, ITERATION, KEY_LENGTH_BITS);
        byte[] keyBytes = null;
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(KEY_ALGORITHM);
            keyBytes = factory.generateSecret(spec).getEncoded();
            return new SecretKeySpec(keyBytes, "AES");
        } finally {
            spec.clearPassword();
            if (keyBytes != null) {
                Arrays.fill(keyBytes, (byte) 0);
            }
        }
    }

    /**
     * Шифрует строку мастер-паролем.
     *
     * @param plainText      исходный текст
     * @param masterPassword мастер-пароль
     * @return зашифрованные данные в кодировке Base64
     * @throws GeneralSecurityException если шифрование не удалось
     */
    public static String encrypt(String plainText, String masterPassword) throws GeneralSecurityException {
        byte[] salt = randomBytes(SALT_LENGTH);
        byte[] iv = randomBytes(IV_LENGTH);
        SecretKey key = deriveKey(masterPassword, salt);
        Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
        byte[] cipherText = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
        byte[] result = ByteBuffer.allocate(salt.length + iv.length + cipherText.length)
                .put(salt).put(iv).put(cipherText).array();
        return Base64.getEncoder().encodeToString(result);
    }

    /**
     * Расшифровывает данные, полученные методом
     * {@link #encrypt(String, String)}, и проверяет их целостность.
     * <p>
     * Входная строка должна содержать данные в кодировке Base64:
     * соль, вектор инициализации и шифртекст с тегом аутентификации GCM.
     * Расшифрованные байты преобразуются в строку в кодировке UTF-8.
     *
     * @param encrypted      зашифрованные данные в кодировке Base64
     * @param masterPassword мастер-пароль, использованный при шифровании
     * @return расшифрованный исходный текст
     * @throws javax.crypto.AEADBadTagException если проверка тега аутентификации
     *                                          завершилась неудачно, например
     *                                          из-за неверного мастер-пароля
     *                                          или изменения данных
     * @throws GeneralSecurityException         если формат данных некорректен,
     *                                          данные слишком короткие, необходимый
     *                                          алгоритм недоступен или произошла
     *                                          другая ошибка расшифрования
     */
    public static String decrypt(String encrypted, String masterPassword) throws GeneralSecurityException {
        byte[] all;
        try {
            all = Base64.getDecoder().decode(encrypted);
        } catch (IllegalArgumentException e) {
            throw new GeneralSecurityException("Данные повреждены: неверный формат");
        }
        if (all.length < SALT_LENGTH + IV_LENGTH + TAG_LENGTH_BITS / 8) {
            throw new GeneralSecurityException("Данные повреждены: слишком короткие");
        }
        byte[] salt = Arrays.copyOfRange(all, 0, SALT_LENGTH);
        byte[] iv = Arrays.copyOfRange(all, SALT_LENGTH, SALT_LENGTH + IV_LENGTH);
        byte[] cipherText = Arrays.copyOfRange(all, SALT_LENGTH + IV_LENGTH, all.length);
        SecretKey key = deriveKey(masterPassword, salt);
        Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
        byte[] plainBytes = cipher.doFinal(cipherText);
        return new String(plainBytes, StandardCharsets.UTF_8);
    }
}
