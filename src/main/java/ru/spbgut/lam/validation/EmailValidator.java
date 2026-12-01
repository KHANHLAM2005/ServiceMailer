package ru.spbgut.lam.validation;

import java.util.regex.Pattern;

/**
 * Утилитный класс для проверки корректности адресов электронной почты.
 * <p>
 * Проверка выполняется с помощью регулярного выражения.
 *
 * @author Ле Хань Лам
 */
public class EmailValidator {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    /**
     * Закрытый конструктор: класс содержит только статические методы,
     * поэтому создание его экземпляров запрещено.
     */
    private EmailValidator() {
    }

    /**
     * Проверяет, является ли строка корректным адресом электронной почты.
     *
     * @param email проверяемая строка, может быть {@code null}
     * @return {@code true}, если адрес корректен, иначе {@code false}
     */
    public static boolean isValid(String email) {
        if (email == null) return false;
        return EMAIL_PATTERN.matcher(email).matches();
    }
}
