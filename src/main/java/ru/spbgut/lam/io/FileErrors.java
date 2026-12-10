package ru.spbgut.lam.io;

import java.nio.charset.CharacterCodingException;
import java.nio.file.NoSuchFileException;

/**
 * Формирует понятные пользователю сообщения об ошибках чтения файлов.
 *
 * @author Ле Хань Лам
 */
public final class FileErrors {
    /**
     * Закрытый конструктор: класс содержит только статические методы.
     */
    private FileErrors() {

    }

    /**
     * Формирует понятное пользователю описание ошибки чтения файла.
     *
     * @param e исключение, возникшее при чтении файла
     * @return текст ошибки для вывода пользователю или {@code null},
     *         если для данного исключения нет специального описания
     *         и его сообщение отсутствует
     */
    public static String describe(Exception e) {
        if (e instanceof NoSuchFileException) {
            return "файл не найден: " + e.getMessage();
        }
        if (e instanceof CharacterCodingException) {
            return "файл должен быть сохранён в кодировке UTF-8";
        }
        return e.getMessage();
    }

}
