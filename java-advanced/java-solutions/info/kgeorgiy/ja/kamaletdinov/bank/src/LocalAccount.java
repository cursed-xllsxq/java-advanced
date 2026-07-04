package info.kgeorgiy.ja.kamaletdinov.bank.src;


import java.io.Serializable;

public class LocalAccount implements Account, Serializable {

    private final String id;
    private int amount;

    public LocalAccount(String id, int amount) {
        this.id = id;
        this.amount = amount;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public int getAmount() {
        return amount;
    }

    @Override
    public void setAmount(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Negative balance");
        }
        this.amount = amount;
    }
}