package ru.spbgut.lam.mail;

import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.MessagingException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.spbgut.lam.model.Credentials;
import ru.spbgut.lam.model.Recipient;
import ru.spbgut.lam.model.SendResult;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;


/**
 * Выполняет последовательную рассылку персонализированных писем.
 * <p>
 * Для каждого получателя формируется отдельное сообщение.
 * Между отправками предусмотрена пауза. Обычная ошибка отправки
 * сохраняется в результате и не останавливает обработку списка.
 * При ошибке SMTP-аутентификации рассылка прекращается,
 * а текущий и оставшиеся получатели отмечаются как неотправленные.
 *
 * @author Ле Хань Лам
 */
public class MailingService {
    private final MailSender mailSender;
    private final MessageTemplate messageTemplate;
    private final String subject;
    private static final long DELAY_BETWEEN_MAIL_MS = 2000;
    private static final Logger LOGGER = LogManager.getLogger(MailingService.class);
    private static final String SMTP_HOST = "smtp.yandex.com";
    private static final int SMTP_PORT = 465;
    private static final String SUBJECT = "Плановые технические работы";
    private static final String AUTH_ERROR = "неверный логин или пароль приложения";

    /**
     * Создаёт сервис рассылки.
     *
     * @param mailSender      объект для отправки писем
     * @param messageTemplate шаблон письма
     * @param subject         тема письма
     */
    public MailingService(MailSender mailSender, MessageTemplate messageTemplate, String subject) {
        this.mailSender = mailSender;
        this.messageTemplate = messageTemplate;
        this.subject = subject;
    }

    /**
     * Создаёт сервис рассылки через SMTP-сервер Yandex.
     *
     * @param credentials учётные данные почтового ящика
     * @param messageFile файл с текстом письма
     * @return сервис рассылки
     * @throws IOException если файл с текстом письма не удалось прочитать
     */
    public static MailingService create(Credentials credentials, Path messageFile) throws IOException {
        MailConfig mailConfig = new MailConfig(SMTP_HOST, SMTP_PORT, credentials.username(), credentials.password());
        MessageTemplate messageTemplate = MessageTemplate.fromFile(messageFile);
        return new MailingService(new MailSender(mailConfig), messageTemplate, SUBJECT);
    }

    /**
     * Отправляет письмо каждому получателю из списка.
     *
     * @param recipients список получателей
     * @return результаты отправки для каждого получателя
     */
    public List<SendResult> sendAll(List<Recipient> recipients) {
        return sendAll(recipients, result -> {
        });
    }

    /**
     * Отправляет письмо каждому получателю и сообщает о результате сразу после каждой отправки.
     *
     * @param recipients список получателей
     * @param listener   получатель результата каждой отправки
     * @return результаты отправки для каждого получателя
     */
    public List<SendResult> sendAll(List<Recipient> recipients, Consumer<SendResult> listener) {
        LOGGER.info("Начало рассылки: {} получателей", recipients.size());
        List<SendResult> results = new ArrayList<>();
        try {
            for (int i = 0; i < recipients.size(); i++) {
                SendResult result = sendOne(recipients.get(i));
                results.add(result);
                listener.accept(result);
                if (i < recipients.size() - 1) {
                    pause();
                }
            }
        } catch (AuthenticationFailedException e) {
            LOGGER.error("Ошибка авторизации, рассылка остановлена: {}", e.getMessage());
            failRemaining(recipients, results, listener);
        }
        return results;
    }

    /**
     * Отмечает неотправленными всех получателей, которым письмо ещё не отправлялось.
     *
     * @param recipients список всех получателей
     * @param results    уже полученные результаты, дополняются этим методом
     * @param listener   получатель результата каждой отправки
     */
    private void failRemaining(List<Recipient> recipients, List<SendResult> results, Consumer<SendResult> listener) {
        recipients.subList(results.size(), recipients.size()).stream()
                .map(recipient -> new SendResult(recipient, false, AUTH_ERROR))
                .forEach(result -> {
                    results.add(result);
                    listener.accept(result);
                });
    }


    /**
     * Отправляет письмо одному получателю.
     *
     * @param recipient получатель
     * @return результат отправки
     * @throws AuthenticationFailedException если сервер отклонил логин или пароль приложения
     */
    private SendResult sendOne(Recipient recipient) throws AuthenticationFailedException {
        String text = messageTemplate.buildFor(recipient);
        try {
            LOGGER.debug("Отправка письма: {}", recipient.email());
            mailSender.send(recipient.email(), subject, text);
            LOGGER.info("Письмо отправлено: {}", recipient.email());
            return new SendResult(recipient, true, null);
        } catch (AuthenticationFailedException e) {
            throw e;
        } catch (MessagingException e) {
            LOGGER.error("Ошибка отправки {}: {}", recipient.email(), e.getMessage());
            return new SendResult(recipient, false, e.getMessage());
        }
    }

    /**
     * Делает паузу между письмами.
     */
    private void pause() {
        try {
            Thread.sleep(DELAY_BETWEEN_MAIL_MS);
        } catch (InterruptedException e) {
            LOGGER.warn("Пауза между письмами прервана");
            Thread.currentThread().interrupt();
        }
    }
}
