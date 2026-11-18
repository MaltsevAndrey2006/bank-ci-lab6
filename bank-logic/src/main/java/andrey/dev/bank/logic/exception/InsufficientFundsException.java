package andrey.dev.bank.logic.exception;

/** На счёте недостаточно средств для выполнения операции. */
public class InsufficientFundsException extends BankException {

    private final long balance;
    private final long requested;

    public InsufficientFundsException(String accountNumber, long balance, long requested) {
        super("Недостаточно средств на счёте " + accountNumber
                + ": баланс " + balance + ", требуется " + requested);
        this.balance = balance;
        this.requested = requested;
    }

    public long getBalance() {
        return balance;
    }

    public long getRequested() {
        return requested;
    }
}
