package ru.spbgut.lam.mail;

import jakarta.mail.MessagingException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.spbgut.lam.model.Recipient;
import ru.spbgut.lam.model.SendResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Выполняет рассылку писем списку получателей.
 * <p>
 * Между письмами делается пауза, чтобы почтовый сервер не посчитал
 * рассылку спамом (ограничение на массовую рассылку).
 * Ошибка отправки одному получателю не останавливает рассылку.
 *
 * @author Ле Хань Лам
 */
public class MailingService {
    private final MailSender mailSender;
    private final MessageTemplate messageTemplate;
    private final String subject;
    private static final long DELAY_BETWEEN_MAIL_MS = 2000;
    private static final Logger LOGGER = LogManager.getLogger(MailingService.class);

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
     * Отправляет письмо каждому получателю из списка.
     *
     * @param recipients список получателей
     * @return результаты отправки для каждого получателя
     */
    public List<SendResult> sendAll(List<Recipient> recipients) {
        LOGGER.info("Начало рассылки: {} получателей", recipients.size());
        List<SendResult> results = new ArrayList<>();
        for (int i = 0; i < recipients.size(); i++) {
            Recipient recipient = recipients.get(i);
            String text = messageTemplate.buildFor(recipient);
            try {
                LOGGER.debug("Отправка письма: {}", recipient.email());
                mailSender.send(recipient.email(), subject, text);
                results.add(new SendResult(recipient, true, null));
                LOGGER.info("Письмо отправлено: {}", recipient.email());
            } catch (MessagingException e) {
                results.add(new SendResult(recipient, false, e.getMessage()));
                LOGGER.error("Ошибка отправки {}: {}", recipient.email(), e.getMessage());
            }
            if (i < recipients.size() - 1) {
                pause();
            }
        }
        return results;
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
