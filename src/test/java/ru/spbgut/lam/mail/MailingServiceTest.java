package ru.spbgut.lam.mail;

import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.MessagingException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.spbgut.lam.model.Recipient;
import ru.spbgut.lam.model.SendResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты для {@link MailingService}.
 */
@DisplayName("Сервис рассылки")
class MailingServiceTest {
    private static final List<Recipient> RECIPIENTS = List.of(
            new Recipient("server.sut+anna@yandex.com", "Анна"),
            new Recipient("server.sut+boris@yandex.com", "Борис"),
            new Recipient("server.sut+vera@yandex.com", "Вера"));
    /**
     * Заглушка отправителя, которая всегда отклоняет авторизацию и считает попытки.
     */
    private static class RejectingSender extends MailSender {
        private int attempts;

        /**
         * Создаёт заглушку с тестовыми параметрами подключения.
         */
        RejectingSender() {
            super(new MailConfig("localhost", 465, "test", "test"));
        }
        /**
         * Имитирует отказ сервера в авторизации.
         *
         * @param to      адрес получателя
         * @param subject тема письма
         * @param text    текст письма
         * @throws MessagingException всегда — ошибка авторизации
         */
        @Override
        public void send(String to, String subject, String text) throws MessagingException {
            attempts++;
            throw new AuthenticationFailedException("535 Authentication failed");
        }
    }
    /**
     * После ошибки авторизации рассылка останавливается,
     * а остальные получатели отмечаются как неотправленные.
     */
    @Test
    @DisplayName("Ошибка авторизации останавливает рассылку после первой попытки")
    void stopsAfterAuthenticationFailure() {
        RejectingSender sender = new RejectingSender();
        MailingService service = new MailingService(sender, new MessageTemplate("Текст"), "Тема");

        List<SendResult> results = service.sendAll(RECIPIENTS);

        assertEquals(1, sender.attempts);
        assertEquals(3, results.size());
        assertTrue(results.stream().noneMatch(SendResult::sent));
    }
}
