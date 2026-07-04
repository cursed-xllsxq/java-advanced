package info.kgeorgiy.ja.kamaletdinov.bank.app;

import info.kgeorgiy.ja.kamaletdinov.bank.src.Account;
import info.kgeorgiy.ja.kamaletdinov.bank.src.Bank;

import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;

public final class Client {
    /**
     * Utility class.
     */
    private Client() {
    }

    public static void main(final String... args) throws RemoteException {
        final Bank bank;
        try {
            bank = (Bank) LocateRegistry.getRegistry().lookup("bank");
        } catch (final NotBoundException e) {
            System.out.println("Bank is not bound");
            return;
        }

        final String accountId = args.length >= 1 ? args[0] : "geo";
        final String passport = "jaflkasjkfhskjafw";
        Account account = bank.getAccount(passport, accountId);
        if (account == null) {
            System.out.println("Creating account");
            account = bank.createAccount(passport, accountId);
        } else {
            System.out.println("Account already exists");
        }
        System.out.println("Account id: " + account.getId());
        System.out.println("Money: " + account.getAmount());
        System.out.println("Adding money");
        account.setAmount(account.getAmount() + 999);
        System.out.println("Money: " + account.getAmount());
    }
}
