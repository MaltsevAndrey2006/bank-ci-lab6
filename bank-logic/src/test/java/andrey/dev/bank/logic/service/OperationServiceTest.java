package andrey.dev.bank.logic.service;

import andrey.dev.bank.logic.Account;
import andrey.dev.bank.logic.AccountType;
import andrey.dev.bank.logic.Customer;
import andrey.dev.bank.logic.exception.AccountNotFoundException;
import andrey.dev.bank.logic.exception.BankException;
import andrey.dev.bank.logic.exception.InsufficientFundsException;
import andrey.dev.bank.logic.exception.InvalidOperationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Модульные тесты OperationService: зависимости заменены mock-объектами Mockito. */
class OperationServiceTest {

    private AccountRepository repository;
    private NotificationSender sender;
    private OperationService service;
    private Account first;
    private Account second;

    @BeforeEach
    void setUp() {
        repository = mock(AccountRepository.class);
        sender = mock(NotificationSender.class);
        service = new OperationService(repository, sender);

        Customer ivan = new Customer(1, "Иван", "Петров", 34, "+375291112233", "ivan@mail.by");
        Customer anna = new Customer(2, "Анна", "Сидорова", 27, "+375294445566", "anna@mail.by");
        first = new Account(1, "111", AccountType.DEBIT, 1000, 0, ivan);
        second = new Account(2, "222", AccountType.DEBIT, 100, 0, anna);

        when(repository.findByNumber("111")).thenReturn(Optional.of(first));
        when(repository.findByNumber("222")).thenReturn(Optional.of(second));
        when(repository.findByNumber("999")).thenReturn(Optional.empty());
    }

    @Test
    @DisplayName("Пополнение увеличивает баланс")
    void depositIncreasesBalance() throws BankException {
        service.deposit("111", 250);
        assertEquals(1250, first.getBalance());
    }

    @Test
    @DisplayName("Снятие уменьшает баланс и уведомляет владельца")
    void withdrawDecreasesBalanceAndNotifiesOwner() throws BankException {
        service.withdraw("111", 300);

        assertEquals(700, first.getBalance());
        ArgumentCaptor<String> message = ArgumentCaptor.forClass(String.class);
        verify(sender).send(org.mockito.ArgumentMatchers.eq("ivan@mail.by"), message.capture());
        assertTrue(message.getValue().contains("300"));
    }

    @Test
    @DisplayName("Недостаточно средств: исключение, баланс не меняется, уведомления нет")
    void withdrawMoreThanBalanceThrows() {
        InsufficientFundsException e = assertThrows(InsufficientFundsException.class,
                () -> service.withdraw("111", 5000));

        assertEquals(1000, e.getBalance());
        assertEquals(5000, e.getRequested());
        assertEquals(1000, first.getBalance());
        verify(sender, never()).send(anyString(), anyString());
    }

    @Test
    @DisplayName("Несуществующий счёт: AccountNotFoundException")
    void unknownAccountThrows() {
        AccountNotFoundException e = assertThrows(AccountNotFoundException.class,
                () -> service.deposit("999", 10));
        assertEquals("999", e.getAccountNumber());
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1, -500})
    @DisplayName("Неположительная сумма: InvalidOperationException до обращения к репозиторию")
    void nonPositiveAmountThrows(long amount) {
        assertThrows(InvalidOperationException.class, () -> service.deposit("111", amount));
        verify(repository, never()).findByNumber(anyString());
    }

    @Test
    @DisplayName("Перевод меняет оба баланса и отправляет два уведомления")
    void transferMovesMoney() throws BankException {
        service.transfer("111", "222", 400);

        assertEquals(600, first.getBalance());
        assertEquals(500, second.getBalance());
        verify(sender, times(2)).send(anyString(), anyString());
    }

    @Test
    @DisplayName("Перевод на тот же счёт запрещён")
    void transferToSameAccountThrows() {
        assertThrows(InvalidOperationException.class, () -> service.transfer("111", "111", 10));
        assertEquals(1000, first.getBalance());
    }

    @Test
    @DisplayName("Перевод при нехватке средств не меняет балансы")
    void transferWithoutFundsKeepsBalances() {
        assertThrows(InsufficientFundsException.class, () -> service.transfer("222", "111", 500));
        assertEquals(100, second.getBalance());
        assertEquals(1000, first.getBalance());
    }

    @Test
    @DisplayName("Сбой отправки уведомления не отменяет снятие")
    void notificationFailureDoesNotRollbackOperation() throws BankException {
        doThrow(new RuntimeException("smtp down")).when(sender).send(anyString(), anyString());

        service.withdraw("111", 100);

        assertEquals(900, first.getBalance());
    }

    @Test
    @DisplayName("Общий предок BankException ловит любую ошибку банка")
    void commonAncestorCatchesAll() {
        assertThrows(BankException.class, () -> service.withdraw("999", 1));
        assertThrows(BankException.class, () -> service.withdraw("111", 99999));
        assertThrows(BankException.class, () -> service.deposit("111", -1));
    }
}
