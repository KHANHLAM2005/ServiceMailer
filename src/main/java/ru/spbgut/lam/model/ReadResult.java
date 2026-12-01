package ru.spbgut.lam.model;

import java.util.List;

/**
 * Результат чтения файла с получателями.
 *
 * @param recipients список корректных получателей
 * @param errors     список сообщений об ошибках для некорректных строк
 */
public record ReadResult(List<Recipient> recipients, List<String> errors) {
}
