package andrey.dev.bank.logic;

public class Account {
    private final long id;
    private final String number;
    private final AccountType type;
    private long balance;
    private final long interestRate;
    private final Customer owner;

    public Account(long id, String number, AccountType type, long balance,
                   long interestRate, Customer owner) {
        this.id = id;
        this.number = number;
        this.type = type;
        this.balance = balance;
        this.interestRate = interestRate;
        this.owner = owner;
    }

    /** Ожидаемый процентный доход (как в accrueInterest() из лабораторной №1). */
    public long getExpectedInterest() {
        return type == AccountType.SAVING ? balance * interestRate / 100 : 0;
    }

    /** Увеличивает баланс на указанную сумму. */
    public void deposit(long amount) {
        balance += amount;
    }

    /** Уменьшает баланс на указанную сумму (проверка достаточности средств выполняется в сервисе). */
    public void withdraw(long amount) {
        balance -= amount;
    }

    public long getId() { return id; }
    public String getNumber() { return number; }
    public AccountType getType() { return type; }
    public long getBalance() { return balance; }
    public long getInterestRate() { return interestRate; }
    public Customer getOwner() { return owner; }
}
