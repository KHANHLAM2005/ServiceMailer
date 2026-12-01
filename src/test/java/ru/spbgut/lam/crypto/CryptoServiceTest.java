package ru.spbgut.lam.crypto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;

import javax.crypto.AEADBadTagException;
import java.security.GeneralSecurityException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для {@link CryptoService}.
 */
@DisplayName("Шифрование AES-256-GCM")
class CryptoServiceTest {
    private static final String MASTER_PASSWORD = "Master-Pass-123";
    private static final String PLAIN_TEXT = "server.sut@yandex.com\nпароль приложения";

    /**
     * После шифрования и расшифрования получается исходный текст.
     *
     * @throws GeneralSecurityException при ошибке шифрования
     */
    @Test
    @DisplayName("Расшифрование возвращает исходный текст")
    void decryptReturnsOriginalText() throws GeneralSecurityException {
        String encrypted = CryptoService.encrypt(PLAIN_TEXT, MASTER_PASSWORD);
        String decrypted = CryptoService.decrypt(encrypted, MASTER_PASSWORD);
        assertEquals(PLAIN_TEXT, decrypted);
    }

    /**
     * Неверный мастер-пароль не позволяет расшифровать данные.
     *
     * @throws GeneralSecurityException при ошибке шифрования
     */
    @Test
    @DisplayName("Неверный мастер-пароль вызывает ошибку")
    void wrongPasswordThrowsException() throws GeneralSecurityException {
        String encrypted = CryptoService.encrypt(PLAIN_TEXT, MASTER_PASSWORD);
        assertThrows(AEADBadTagException.class, () -> CryptoService.decrypt(encrypted, "Wrong-Pass-999"));
    }

    /**
     * Одинаковый текст при повторном шифровании даёт разный результат
     * благодаря случайной соли и вектору инициализации.
     *
     * @throws GeneralSecurityException при ошибке шифрования
     */
    @Test
    @DisplayName("Повторное шифрование даёт разный результат")
    void sameTextEncryptsDifferently() throws GeneralSecurityException {
        String first = CryptoService.encrypt(PLAIN_TEXT, MASTER_PASSWORD);
        String second = CryptoService.encrypt(PLAIN_TEXT, MASTER_PASSWORD);
        assertNotEquals(first, second);
    }

    /**
     * Зашифрованные данные не содержат исходный текст.
     *
     * @throws GeneralSecurityException при ошибке шифрования
     */
    @Test
    @DisplayName("Зашифрованные данные не содержат открытый текст")
    void encryptedTextDoesNotContainPlainText() throws GeneralSecurityException {
        String encrypted = CryptoService.encrypt(PLAIN_TEXT, MASTER_PASSWORD);
        assertFalse(encrypted.contains("server.sut"));
    }

    /**
     * Изменение зашифрованных данных обнаруживается (целостность GCM).
     *
     * @throws GeneralSecurityException при ошибке шифрования
     */
    @Test
    @DisplayName("Изменённые данные не расшифровываются")
    void tamperedDataThrowsException() throws GeneralSecurityException {
        String encrypted = CryptoService.encrypt(PLAIN_TEXT, MASTER_PASSWORD);
        char[] chars = encrypted.toCharArray();
        int middle = chars.length / 2;
        chars[middle] = chars[middle] == 'A' ? 'B' : 'A';
        String tampered = new String(chars);

        assertThrows(GeneralSecurityException.class, () -> CryptoService.decrypt(tampered, MASTER_PASSWORD));
    }

    /**
     * Данные в неверном формате вызывают ошибку, а не аварийное завершение.
     */
    @Test
    @DisplayName("Данные в неверном формате вызывают ошибку")
    void invalidFormatThrowsException() throws GeneralSecurityException {
        assertThrows(GeneralSecurityException.class, ()-> CryptoService.decrypt("это не Base64!", MASTER_PASSWORD));
    }

}