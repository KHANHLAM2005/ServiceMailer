package ru.spbgut.lam.gui;

import javafx.application.Application;

/**
 * Точка запуска графического интерфейса.
 * <p>
 * Отдельный класс нужен, чтобы приложение JavaFX запускалось
 * из jar-файла без ошибки «JavaFX runtime components are missing».
 */

public final class GuiLauncher {

    /**
     * Закрытый конструктор: класс содержит только статический метод запуска.
     */
    private GuiLauncher() {
    }

    /**
     * Запускает графический интерфейс.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        Application.launch(MailerApp.class, args);
    }

}
