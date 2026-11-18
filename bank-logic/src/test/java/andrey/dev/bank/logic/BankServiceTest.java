package andrey.dev.bank.logic;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Модульные тесты бизнес-логики банка (запускаются плагином maven-surefire-plugin). */
class BankServiceTest {

    private BankService service;
    private List<Account> all;

    @BeforeEach
    void setUp() {
        service = new BankService();
        all = service.search(null, null, null);
    }

    @Test
    void loadsCustomersAndAccountsFromXml() {
        assertEquals(5, service.getCustomers().size());
        assertEquals(8, all.size());
    }

    @Test
    void findsCustomerById() {
        assertEquals("Олег Ковалев", service.findCustomerById(3).orElseThrow().getFullName());
        assertTrue(service.findCustomerById(99).isEmpty());
    }

    @Test
    void totalAndAverageBalance() {
        assertEquals(32745L, service.getTotalBalance(all));
        assertEquals(4093.125, service.getAverageBalance(all), 0.0001);
        assertEquals(15000L, service.getMaxBalance(all));
    }

    @Test
    void searchByCustomerNameIsCaseInsensitive() {
        assertEquals(3, service.search("КОВАЛЕВ", null, null).size());
    }

    @Test
    void searchByAccountNumber() {
        List<Account> found = service.search("9015228003", null, null);
        assertEquals(1, found.size());
        assertEquals(15000L, found.get(0).getBalance());
    }

    @Test
    void filterByType() {
        List<Account> saving = service.search(null, "SAVING", null);
        assertEquals(4, saving.size());
        assertTrue(saving.stream().allMatch(a -> a.getType() == AccountType.SAVING));
    }

    @Test
    void unknownTypeMeansNoFilter() {
        assertEquals(8, service.search(null, "UNKNOWN", null).size());
    }

    @Test
    void sortByBalanceDescending() {
        List<Account> sorted = service.search(null, null, "balance");
        assertEquals(15000L, sorted.get(0).getBalance());
        assertEquals(75L, sorted.get(sorted.size() - 1).getBalance());
    }

    @Test
    void expectedInterestSkipsSmallBalances() {
        // 8000*5% + 15000*6% + 5200*5%; счёт с балансом 90 (< 100) не учитывается
        assertEquals(1560L, service.getTotalExpectedInterest(all));
    }

    @Test
    void typeReportCountsAndSums() {
        Map<AccountType, long[]> report = service.getTypeReport(all);
        assertEquals(4L, report.get(AccountType.DEBIT)[0]);
        assertEquals(4455L, report.get(AccountType.DEBIT)[1]);
        assertEquals(4L, report.get(AccountType.SAVING)[0]);
        assertEquals(28290L, report.get(AccountType.SAVING)[1]);
    }

    @Test
    void topAccountsAreSortedByBalance() {
        List<Account> top = service.getTopAccounts(3);
        assertEquals(3, top.size());
        assertEquals(15000L, top.get(0).getBalance());
        assertEquals(8000L, top.get(1).getBalance());
        assertEquals(5200L, top.get(2).getBalance());
    }
}
