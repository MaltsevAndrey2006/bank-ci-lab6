package andrey.dev.bank.logic.service;

/** Отправка уведомлений клиенту (внешняя зависимость, которую мокаем в тестах). */
public interface NotificationSender {

    void send(String email, String message);
}
