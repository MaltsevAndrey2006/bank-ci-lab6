package andrey.dev.bank.logic.service;

import andrey.dev.bank.logic.logging.BankLogging;

/** «Отправка» уведомления: запись в бизнес-лог. */
public class ConsoleNotificationSender implements NotificationSender {

    @Override
    public void send(String email, String message) {
        BankLogging.business().info("Уведомление для " + email + ": " + message);
    }
}
