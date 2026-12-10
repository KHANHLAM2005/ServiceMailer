package ru.spbgut.lam.mail;

import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.util.Properties;

/**
 * Отправляет письма через SMTP-сервер с использованием Jakarta Mail.
 *
 * @author Ле Хань Лам
 */
public class MailSender {
    /**
     * Параметры SMTP-сервера и учётные данные отправителя.
     */
    private final MailConfig config;
    /**
     * Сессия Jakarta Mail с настройками SMTP-соединения.
     */
    private final Session session;

    /**
     * Создаёт отправителя и настраивает сессию Jakarta Mail.
     * <p>
     * Включает SSL/TLS с проверкой имени хоста сервера и SMTP-аутентификацию,
     * задаёт адрес и порт сервера, а также тайм-ауты подключения, чтения и записи по 10 секунд.
     * Соединение с сервером устанавливается при отправке письма.
     *
     * @param config параметры SMTP-сервера и учётные данные отправителя
     */
    public MailSender(MailConfig config) {
        this.config = config;
        Properties props = new Properties();
        props.put("mail.smtp.host", config.host());
        props.put("mail.smtp.port", String.valueOf(config.port()));
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.ssl.enable", "true");
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.ssl.checkserveridentity", "true");
        props.put("mail.smtp.writetimeout", "10000");
        this.session = Session.getInstance(props);
    }

    /**
     * Формирует текстовое письмо и передаёт его SMTP-серверу
     * для одного получателя.
     * <p>
     * Адрес отправителя берётся из настроек подключения.
     * Тема и текст письма задаются в кодировке UTF-8.
     * Для SMTP-аутентификации используются логин и пароль приложения
     * из настроек отправителя.
     *
     * @param to      адрес электронной почты получателя
     * @param subject тема письма
     * @param text    текст письма
     * @throws jakarta.mail.AuthenticationFailedException если сервер
     *                                                    отклонил учётные данные отправителя
     * @throws MessagingException                         если не удалось сформировать письмо,
     *                                                    подключиться к серверу или выполнить отправку
     */
    public void send(String to, String subject, String text) throws MessagingException {
        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(config.username()));
        message.setRecipient(Message.RecipientType.TO, new InternetAddress(to));
        message.setSubject(subject, "UTF-8");
        message.setText(text, "UTF-8");

        Transport.send(message, config.username(), config.password());
    }
}
