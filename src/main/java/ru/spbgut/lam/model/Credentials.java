package ru.spbgut.lam.model;

/**
 * Учётные данные для подключения к почтовому серверу.
 *
 * @param username адрес электронной почты отправителя
 * @param password пароль приложения (не пароль от аккаунта)
 */
public record Credentials(String username, String password) {
    /**
     * Возвращает строковое представление без пароля.
     * <p>
     * Пароль заменяется на {@code ***}, чтобы он не попал в логи и консоль.
     *
     * @return строка с адресом отправителя и скрытым паролем
     */
    @Override
    public String toString() {
        return "Credentials[username=" + username + ", password=***]";
    }
}
