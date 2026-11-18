package andrey.dev.bank.logic.service;

import andrey.dev.bank.logic.Account;

import java.util.List;
import java.util.Optional;

/** Источник данных о счетах (в тестах заменяется mock-объектом Mockito). */
public interface AccountRepository {

    Optional<Account> findByNumber(String number);

    List<Account> findAll();
}
