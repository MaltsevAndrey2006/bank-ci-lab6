package andrey.dev.bank.logic.exception;

/** Недопустимая операция: неположительная сумма, перевод на тот же счёт и т.п. */
public class InvalidOperationException extends BankException {

    public InvalidOperationException(String message) {
        super(message);
    }
}
