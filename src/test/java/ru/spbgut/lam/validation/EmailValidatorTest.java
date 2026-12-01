package ru.spbgut.lam.validation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты для {@link EmailValidator}.
 */
@DisplayName("Проверка адресов электронной почты")
class EmailValidatorTest {
    /**
     * Корректный адрес должен приниматься.
     */
    @Test
    @DisplayName("Корректный адрес принимается")
    void validEmailIsAccepted() {
        String email = "server.sut@yandex.com";
        boolean result = EmailValidator.isValid(email);
        assertTrue(result);
    }

    /**
     * Адрес с плюсом (plus-адресация) должен приниматься.
     */
    @Test
    @DisplayName("Адрес с символом + принимается")
    void emailWithPlusIsAccepted() {
        assertTrue(EmailValidator.isValid("server.sut+test@yandex.com"));
    }

    /**
     * Некорректные адреса должны отклоняться.
     *
     * @param email проверяемый некорректный адрес
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "server.sut.yandex.com",
            "server.sut@",
            "@yandex.com",
            "server.sut@@yandex.com",
            "server.sut@yandex",
            "server sut@yandex.com",
            "server.sut@yandex.c",
            ""
    })
    @DisplayName("Некорректный адрес отклоняется")
    void invalidEmailIsRejected(String email) {
        assertFalse(EmailValidator.isValid(email));
    }

    /**
     * Значение null должно отклоняться без исключения.
     */
    @Test
    @DisplayName("Значение null отклоняется")
    void nullIsRejected() {
        assertFalse(EmailValidator.isValid(null));
    }


}