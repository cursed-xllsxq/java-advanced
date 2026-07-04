package info.kgeorgiy.ja.kamaletdinov.bank.src;


import java.io.Serializable;
import java.util.Map;

public record LocalPerson(String firstName, String lastName, String passport,
                          Map<String, Account> accounts) implements Person, Serializable {

    @Override
    public Account getAccount(String subId) {
        return accounts.get(subId);
    }
}