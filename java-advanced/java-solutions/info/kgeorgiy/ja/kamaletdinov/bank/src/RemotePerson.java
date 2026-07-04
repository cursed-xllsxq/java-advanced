package info.kgeorgiy.ja.kamaletdinov.bank.src;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.Map;

public class RemotePerson implements Remote, Person {

    private final String firstName;
    private final String lastName;
    private final String passport;
    private final Bank bank;

    public RemotePerson(String firstName, String lastName, String passport, Bank bank) throws RemoteException {
        this.firstName = firstName;
        this.lastName = lastName;
        this.passport = passport;
        this.bank = bank;
    }

    @Override
    public String firstName() {
        return firstName;
    }

    @Override
    public String lastName() {
        return lastName;
    }

    @Override
    public String passport() {
        return passport;
    }

    @Override
    public Account getAccount(String subId) throws RemoteException {
        return bank.getAccount(passport, subId);
    }

    @Override
    public Map<String, Account> accounts() throws RemoteException {
        return bank.getPersonAccounts(passport);
    }
}