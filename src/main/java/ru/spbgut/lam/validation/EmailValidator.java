package ru.spbgut.lam.validation;

import java.util.regex.Pattern;

/**
 * Утилитный класс для проверки формата адресов электронной почты.
 * <p>
 * Проверка выполняется по регулярному выражению.
 * Существование почтового ящика и возможность доставки письма
 * при этом не проверяются.
 *
 * @author Ле Хань Лам
 */
public class EmailValidator {

    /**
     * Регулярное выражение для проверки формата адреса электронной почты.
     */
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    /**
     * Закрытый конструктор утилитного класса,
     * содержащего только статические методы.
     */
    private EmailValidator() {
    }

    /**
     * Проверяет соответствие строки шаблону адреса электронной почты.
     * Перед проверкой пробелы из строки не удаляются.
     *
     * @param email проверяемая строка, может быть {@code null}
     * @return {@code true}, если строка соответствует шаблону;
     *         {@code false}, если строка равна {@code null}
     *         или не соответствует шаблону
     */
    public static boolean isValid(String email) {
        if (email == null) {
            return false;
        }
        return EMAIL_PATTERN.matcher(email).matches();
    }
}