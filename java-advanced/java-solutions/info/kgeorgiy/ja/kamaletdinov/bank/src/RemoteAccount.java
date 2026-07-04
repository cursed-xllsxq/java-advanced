package info.kgeorgiy.ja.kamaletdinov.bank.src;

import java.rmi.RemoteException;

public class RemoteAccount implements Account {
    private final String id;
    private int amount;

    public RemoteAccount(final String id) {
        this.id = id;
        amount = 0;
    }

    @Override
    public String getId() throws RemoteException {
        return id;
    }

    @Override
    public synchronized int getAmount() throws RemoteException {
        System.out.println("Getting amount of money for account " + id);
        return amount;
    }

    @Override
    public synchronized void setAmount(final int amount) throws RemoteException {
        System.out.println("Setting amount of money for account " + id);
        if (amount < 0) {
            throw new IllegalArgumentException("Negative balance");
        }
        this.amount = amount;
    }

    @Override
    public synchronized void addAmount(int delta) {
        System.out.println("Adding amount of money for account " + id);

        if (amount + delta < 0) {
            throw new IllegalArgumentException("Negative balance");

        }

        amount += delta;
    }
}
