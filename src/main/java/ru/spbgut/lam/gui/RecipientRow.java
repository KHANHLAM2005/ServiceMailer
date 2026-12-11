package ru.spbgut.lam.gui;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import ru.spbgut.lam.model.Recipient;

/**
 * Строка таблицы получателей в графическом интерфейсе.
 * <p>
 * Содержит данные получателя и наблюдаемое свойство статуса отправки,
 * используемое для обновления соответствующей ячейки таблицы.
 *
 * @author Ле Хань Лам
 */
public class RecipientRow {

    /**
     * Получатель, представленный данной строкой таблицы.
     */
    private final Recipient recipient;

    /**
     * Наблюдаемое свойство статуса отправки письма получателю.
     * Изменение значения свойства обновляет статус
     * в связанной ячейке таблицы JavaFX.
     * Начальное значение — «Ожидает отправки».
     */
    private final StringProperty status =
            new SimpleStringProperty("Ожидает отправки");

    /**
     * Создаёт строку таблицы для указанного получателя
     * с начальным статусом ожидания отправки.
     *
     * @param recipient получатель, представленный строкой таблицы
     */
    public RecipientRow(Recipient recipient) {
        this.recipient = recipient;
    }

    /**
     * Возвращает получателя, представленного строкой таблицы.
     *
     * @return получатель
     */
    public Recipient getRecipient() {
        return recipient;
    }

    /**
     * Возвращает адрес электронной почты получателя.
     *
     * @return адрес электронной почты
     */
    public String getEmail() {
        return recipient.email();
    }

    /**
     * Возвращает имя получателя.
     *
     * @return имя получателя
     */
    public String getName() {
        return recipient.name();
    }

    /*
     * Метод доступа к свойству status по соглашению JavaFX.
     * Документация JavaDoc для него формируется из комментария поля status.
     */
    public StringProperty statusProperty() {
        return status;
    }
}