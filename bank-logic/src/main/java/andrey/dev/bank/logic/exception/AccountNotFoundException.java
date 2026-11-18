package andrey.dev.bank.logic.exception;

/** Счёт с указанным номером не найден. */
public class AccountNotFoundException extends BankException {

    private final String accountNumber;

    public AccountNotFoundException(String accountNumber) {
        super("Счёт не найден: " + accountNumber);
        this.accountNumber = accountNumber;
    }

    public String getAccountNumber() {
        return accountNumber;
    }
}
