package andrey.dev.bank.logic.service;

import andrey.dev.bank.logic.Account;
import andrey.dev.bank.logic.exception.AccountNotFoundException;
import andrey.dev.bank.logic.exception.InsufficientFundsException;
import andrey.dev.bank.logic.exception.InvalidOperationException;
import andrey.dev.bank.logic.logging.BankLogging;

import java.util.logging.Logger;

/**
 * Банковские операции: пополнение, снятие, перевод.
 * Бизнес-ошибки сообщаются проверяемыми исключениями и логируются:
 * успешные события - INFO, отказы - WARNING (бизнес-лог), сбои - SEVERE (технический лог).
 */
public class OperationService {

    private static final Logger BUSINESS = BankLogging.business();
    private static final Logger TECHNICAL = BankLogging.technical();

    private final AccountRepository repository;
    private final NotificationSender sender;

    public OperationService(AccountRepository repository, NotificationSender sender) {
        this.repository = repository;
        this.sender = sender;
    }

    public void deposit(String number, long amount) throws AccountNotFoundException, InvalidOperationException {
        checkAmount(amount);
        Account account = find(number);
        account.deposit(amount);
        BUSINESS.info("Пополнение счёта " + number + " на " + amount + ", баланс " + account.getBalance());
    }

    public void withdraw(String number, long amount)
            throws AccountNotFoundException, InvalidOperationException, InsufficientFundsException {
        checkAmount(amount);
        Account account = find(number);
        checkFunds(account, amount);
        account.withdraw(amount);
        BUSINESS.info("Снятие со счёта " + number + " " + amount + ", баланс " + account.getBalance());
        notifyOwner(account, "Со счёта " + number + " снято " + amount);
    }

    public void transfer(String fromNumber, String toNumber, long amount)
            throws AccountNotFoundException, InvalidOperationException, InsufficientFundsException {
        checkAmount(amount);
        if (fromNumber.equals(toNumber)) {
            BUSINESS.warning("Перевод на тот же счёт отклонён: " + fromNumber);
            throw new InvalidOperationException("Нельзя переводить деньги на тот же счёт");
        }
        Account from = find(fromNumber);
        Account to = find(toNumber);
        checkFunds(from, amount);
        from.withdraw(amount);
        to.deposit(amount);
        BUSINESS.info("Перевод " + amount + " со счёта " + fromNumber + " на счёт " + toNumber);
        notifyOwner(from, "Перевод " + amount + " на счёт " + toNumber + " выполнен");
        notifyOwner(to, "На счёт " + toNumber + " поступило " + amount);
    }

    private Account find(String number) throws AccountNotFoundException {
        TECHNICAL.fine("Поиск счёта " + number);
        return repository.findByNumber(number).orElseThrow(() -> {
            BUSINESS.warning("Счёт не найден: " + number);
            return new AccountNotFoundException(number);
        });
    }

    private void checkAmount(long amount) throws InvalidOperationException {
        if (amount <= 0) {
            BUSINESS.warning("Недопустимая сумма операции: " + amount);
            throw new InvalidOperationException("Сумма должна быть положительной: " + amount);
        }
    }

    private void checkFunds(Account account, long amount) throws InsufficientFundsException {
        if (account.getBalance() < amount) {
            BUSINESS.warning("Недостаточно средств на счёте " + account.getNumber());
            throw new InsufficientFundsException(account.getNumber(), account.getBalance(), amount);
        }
    }

    /** Сбой отправки уведомления не должен отменять уже выполненную операцию. */
    private void notifyOwner(Account account, String message) {
        try {
            sender.send(account.getOwner().getEmail(), message);
        } catch (RuntimeException e) {
            TECHNICAL.log(java.util.logging.Level.SEVERE, "Не удалось отправить уведомление", e);
        }
    }
}
