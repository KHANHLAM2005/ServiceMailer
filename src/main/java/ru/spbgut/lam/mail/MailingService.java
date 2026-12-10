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
    /**
     * Объект для отправки сообщений через SMTP-сервер.
     */
    private final MailSender mailSender;
    /**
     * Шаблон для формирования персонализированного текста письма.
     */
    private final MessageTemplate messageTemplate;
    /**
     * Тема писем, отправляемых данным сервисом.
     */
    private final String subject;
    /**
     * Продолжительность паузы между отправками в миллисекундах.
     */
    private static final long DELAY_BETWEEN_MAIL_MS = 2000;
    /**
     * Журнал событий рассылки и ошибок отправки.
     */
    private static final Logger LOGGER = LogManager.getLogger(MailingService.class);
    /**
     * Адрес SMTP-сервера Yandex, используемый при создании сервиса.
     */
    private static final String SMTP_HOST = "smtp.yandex.com";
    /**
     * Порт SMTP-сервера для соединения с использованием SSL/TLS.
     */
    private static final int SMTP_PORT = 465;
    /**
     * Тема письма по умолчанию.
     */
    private static final String SUBJECT = "Плановые технические работы";
    /**
     * Сообщение для результатов, сформированных после ошибки SMTP-аутентификации.
     */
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
     * Создаёт сервис рассылки через SMTP-сервер Yandex
     * с темой письма по умолчанию.
     * <p>
     * Настройки отправителя формируются из переданных учётных данных,
     * а основной текст письма загружается из указанного файла.
     *
     * @param credentials учётные данные отправителя:
     *                    логин и пароль приложения
     * @param messageFile путь к файлу с основным текстом письма
     * @return настроенный сервис рассылки
     * @throws IOException если файл с текстом письма не удалось прочитать
     * @throws IllegalArgumentException если текст письма пуст
     *                                  после обработки методом {@code trim()}
     */
    public static MailingService create(Credentials credentials, Path messageFile) throws IOException {
        MailConfig mailConfig = new MailConfig(SMTP_HOST, SMTP_PORT, credentials.username(), credentials.password());
        MessageTemplate messageTemplate = MessageTemplate.fromFile(messageFile);
        return new MailingService(new MailSender(mailConfig), messageTemplate, SUBJECT);
    }

    /**
     * Последовательно отправляет персонализированные письма получателям.
     * <p>
     * Обычная ошибка отправки сохраняется в результате,
     * после чего обработка продолжается. При ошибке SMTP-аутентификации
     * дальнейшие отправки прекращаются, а текущий и оставшиеся получатели
     * получают результаты с сообщением об ошибке аутентификации.
     *
     * @param recipients список получателей в порядке обработки
     * @return результаты обработки получателей в исходном порядке;
     *         для пустого списка возвращается пустой список результатов
     */
    public List<SendResult> sendAll(List<Recipient> recipients) {
        return sendAll(recipients, result -> {
        });
    }

    /**
     * Последовательно отправляет персонализированные письма
     * и передаёт каждый результат указанному обработчику.
     * <p>
     * Между отправками выполняется пауза. Обычная ошибка отправки
     * не останавливает обработку остальных получателей.
     * При ошибке SMTP-аутентификации дальнейшие отправки прекращаются.
     * <p>
     * Обработчик вызывается синхронно в потоке, выполняющем рассылку.
     * Он получает как результаты выполненных попыток отправки,
     * так и результаты для получателей, пропущенных после ошибки
     * SMTP-аутентификации.
     *
     * @param recipients список получателей в порядке обработки
     * @param listener обработчик результата для каждого получателя
     * @return результаты обработки получателей в исходном порядке;
     *         для пустого списка возвращается пустой список результатов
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
                    if (Thread.currentThread().isInterrupted()) {
                        break;
                    }
                }
            }
        } catch (AuthenticationFailedException e) {
            LOGGER.error("Ошибка авторизации, рассылка остановлена: {}", e.getMessage());
            failRemaining(recipients, results, listener);
        }
        return results;
    }

    /**
     * Дополняет список результатов после ошибки SMTP-аутентификации.
     * <p>
     * Для текущего получателя, при обработке которого возникла ошибка,
     * и всех оставшихся получателей создаются результаты
     * с признаком неуспешной отправки и сообщением об ошибке аутентификации.
     * Каждый созданный результат передаётся обработчику.
     * Дополнительные попытки отправки не выполняются.
     *
     * @param recipients полный список получателей
     * @param results ранее полученные результаты, дополняемые этим методом
     * @param listener обработчик создаваемых результатов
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
     * Приостанавливает текущий поток на заданное время между отправками.
     * <p>
     * Если ожидание прервано, записывает предупреждение в журнал
     * и восстанавливает флаг прерывания текущего потока.
     * Исключение прерывания вызывающему коду не передаётся.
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
