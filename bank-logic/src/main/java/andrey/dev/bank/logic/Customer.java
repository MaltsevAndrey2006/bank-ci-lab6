package andrey.dev.bank.logic;

import java.util.ArrayList;
import java.util.List;

public class Customer {
    private final long id;
    private final String firstName;
    private final String lastName;
    private final int age;
    private final String phone;
    private final String email;
    private final List<Account> accounts = new ArrayList<>();

    public Customer(long id, String firstName, String lastName, int age,
                    String phone, String email) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.age = age;
        this.phone = phone;
        this.email = email;
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public long getTotalBalance() {
        return accounts.stream().mapToLong(Account::getBalance).sum();
    }

    public long getId() { return id; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public int getAge() { return age; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public List<Account> getAccounts() { return accounts; }
}
