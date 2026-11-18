package andrey.dev.bank.logic.exception;

/** Базовое проверяемое исключение банка: общий предок всех бизнес-ошибок. */
public class BankException extends Exception {

    public BankException(String message) {
        super(message);
    }

    public BankException(String message, Throwable cause) {
        super(message, cause);
    }
}
