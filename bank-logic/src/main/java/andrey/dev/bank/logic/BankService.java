package andrey.dev.bank.logic;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** Бизнес-логика: загрузка данных из XML, поиск, фильтрация, статистика, отчёт. */
public class BankService {

    private final List<Customer> customers = new ArrayList<>();
    private final List<Account> accounts = new ArrayList<>();

    /** Загружает bank.xml из classpath (лежит в модуле bank-data). */
    public BankService() {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("bank.xml")) {
            if (is == null) {
                throw new IllegalStateException("bank.xml not found in classpath");
            }
            load(is);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot load bank data", e);
        }
    }

    public BankService(InputStream xml) throws Exception {
        load(xml);
    }

    private void load(InputStream is) throws Exception {
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(is);
        doc.getDocumentElement().normalize();

        NodeList customerNodes = doc.getElementsByTagName("customer");
        for (int i = 0; i < customerNodes.getLength(); i++) {
            Element ce = (Element) customerNodes.item(i);
            Customer customer = new Customer(
                    Long.parseLong(ce.getAttribute("id")),
                    text(ce, "firstName"),
                    text(ce, "lastName"),
                    Integer.parseInt(text(ce, "age")),
                    text(ce, "phone"),
                    text(ce, "email"));
            customers.add(customer);

            NodeList accountNodes = ce.getElementsByTagName("account");
            for (int j = 0; j < accountNodes.getLength(); j++) {
                Element ae = (Element) accountNodes.item(j);
                Account account = new Account(
                        Long.parseLong(ae.getAttribute("id")),
                        ae.getAttribute("number"),
                        AccountType.valueOf(ae.getAttribute("type")),
                        Long.parseLong(ae.getAttribute("balance")),
                        Long.parseLong(ae.getAttribute("interestRate")),
                        customer);
                customer.getAccounts().add(account);
                accounts.add(account);
            }
        }
    }

    private static String text(Element parent, String tag) {
        return parent.getElementsByTagName(tag).item(0).getTextContent().trim();
    }

    public List<Customer> getCustomers() {
        return customers;
    }

    /** Ищет клиента по идентификатору. */
    public Optional<Customer> findCustomerById(long id) {
        return customers.stream().filter(c -> c.getId() == id).findFirst();
    }

    public List<Account> getAllAccounts() {
        return accounts;
    }

    /**
     * Поиск по имени/фамилии клиента или номеру счёта с фильтром по типу счёта.
     * Пустой запрос и пустой/неизвестный тип означают «без ограничений».
     */
    public List<Account> search(String query, String type, String sortBy) {
        String q = query == null ? "" : query.trim().toLowerCase();
        AccountType accountType = parseType(type);

        List<Account> result = accounts.stream()
                .filter(a -> accountType == null || a.getType() == accountType)
                .filter(a -> q.isEmpty()
                        || a.getOwner().getFullName().toLowerCase().contains(q)
                        || a.getNumber().contains(q))
                .collect(Collectors.toList());

        if ("balance".equals(sortBy)) {
            result.sort(Comparator.comparingLong(Account::getBalance).reversed());
        } else if ("owner".equals(sortBy)) {
            result.sort(Comparator.comparing(a -> a.getOwner().getLastName()));
        }
        return result;
    }

    private static AccountType parseType(String type) {
        if (type == null || type.isBlank()) {
            return null;
        }
        try {
            return AccountType.valueOf(type);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // ---------- статистика ----------

    public long getTotalBalance(List<Account> list) {
        return list.stream().mapToLong(Account::getBalance).sum();
    }

    public double getAverageBalance(List<Account> list) {
        return list.stream().mapToLong(Account::getBalance).average().orElse(0);
    }

    public long getMaxBalance(List<Account> list) {
        return list.stream().mapToLong(Account::getBalance).max().orElse(0);
    }

    /** Ожидаемый процентный доход по сберегательным счетам (баланс >= 100, как в лабе 1). */
    public long getTotalExpectedInterest(List<Account> list) {
        return list.stream()
                .filter(a -> a.getBalance() >= 100)
                .mapToLong(Account::getExpectedInterest)
                .sum();
    }

    /** Отчёт по типам счетов: тип -> {количество, суммарный баланс}. */
    public Map<AccountType, long[]> getTypeReport(List<Account> list) {
        Map<AccountType, long[]> report = new EnumMap<>(AccountType.class);
        for (AccountType t : AccountType.values()) {
            report.put(t, new long[]{0, 0});
        }
        for (Account a : list) {
            long[] row = report.get(a.getType());
            row[0]++;
            row[1] += a.getBalance();
        }
        return report;
    }

    /** Возвращает n счетов с наибольшим балансом. */
    public List<Account> getTopAccounts(int n) {
        return accounts.stream()
                .sorted(Comparator.comparingLong(Account::getBalance).reversed())
                .limit(n)
                .collect(Collectors.toList());
    }
}
