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
    private final MailConfig config;
    private final Session session;

    /**
     * Создаёт отправителя и настраивает SMTP-сессию
     * (SSL, авторизация, тайм-ауты).
     *
     * @param config параметры подключения к серверу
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

        this.session = Session.getInstance(props);
    }

    /**
     * Отправляет письмо одному получателю.
     *
     * @param to      адрес получателя
     * @param subject тема письма
     * @param text    текст письма
     * @throws MessagingException если не удалось подключиться к серверу или отправить письмо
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
