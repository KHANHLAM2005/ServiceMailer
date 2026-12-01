package ru.spbgut.lam.model;

/**
 * Результат отправки письма одному получателю.
 *
 * @param receiver  получатель письма
 * @param sent      {@code true}, если письмо успешно отправлено
 * @param errorSent текст ошибки, если отправка не удалась, иначе {@code null}
 */
public record SendResult(Recipient receiver, boolean sent, String errorSent) {
}
