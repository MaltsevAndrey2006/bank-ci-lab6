package andrey.dev.bank.logic.service;

import andrey.dev.bank.logic.Account;
import andrey.dev.bank.logic.BankService;

import java.util.List;
import java.util.Optional;

/** Реализация репозитория поверх XML-данных (bank.xml из модуля bank-data). */
public class XmlAccountRepository implements AccountRepository {

    private final List<Account> accounts = new BankService().getAllAccounts();

    @Override
    public Optional<Account> findByNumber(String number) {
        return accounts.stream().filter(a -> a.getNumber().equals(number)).findFirst();
    }

    @Override
    public List<Account> findAll() {
        return accounts;
    }
}
