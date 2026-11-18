package andrey.dev.bank.logic;

public enum AccountType {
    DEBIT("Дебетовый"),
    SAVING("Сберегательный");

    private final String title;

    AccountType(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
