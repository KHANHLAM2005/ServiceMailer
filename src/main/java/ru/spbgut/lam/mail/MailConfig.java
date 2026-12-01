package ru.spbgut.lam.mail;

/**
 * Параметры подключения к SMTP-серверу.
 *
 * @param host     адрес SMTP-сервера
 * @param port     порт SMTP-сервера (465 — SSL)
 * @param username адрес электронной почты отправителя
 * @param password пароль приложения
 */
public record MailConfig(String host, int port, String username, String password) {
    /**
     * Возвращает строковое представление без пароля.
     *
     * @return строка с параметрами подключения и скрытым паролем
     */
    @Override
    public String toString() {
        return "MailConfig[host = " + host + ", port = " + port + ", username = " + username + ", password = ***]";
    }

}
