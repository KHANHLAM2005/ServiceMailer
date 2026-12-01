package ru.spbgut.lam.gui;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import ru.spbgut.lam.model.Recipient;
/**
 * Строка таблицы получателей: получатель и изменяемый статус отправки.
 */
public class RecipientRow {

    private final Recipient recipient;
    private final StringProperty status = new SimpleStringProperty("Ожидает отправки");

    /**
     * Создаёт строку таблицы для получателя.
     *
     * @param recipient получатель
     */
    public RecipientRow(Recipient recipient){
        this.recipient = recipient;
    }

    /**
     * Возвращает получателя.
     *
     * @return получатель
     */
    public Recipient getRecipient(){
        return recipient;
    }

    /**
     * Возвращает адрес электронной почты получателя.
     *
     * @return адрес электронной почты
     */
    public String getEmail(){
        return recipient.email();
    }

    /**
     * Возвращает имя получателя.
     *
     * @return имя
     */

    public String getName(){
        return recipient.name();
    }


    /**
     * Возвращает свойство статуса отправки, связанное с таблицей.
     *
     * @return свойство статуса
     */
    public StringProperty statusProperty(){
        return status;
    }
}
