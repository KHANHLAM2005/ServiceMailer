package ru.spbgut.lam.model;

/**
 * Получатель информационной рассылки.
 *
 * @param email адрес электронной почты получателя
 * @param name  имя получателя, подставляется в приветствие письма
 */
public record Recipient(String email, String name) {
}
