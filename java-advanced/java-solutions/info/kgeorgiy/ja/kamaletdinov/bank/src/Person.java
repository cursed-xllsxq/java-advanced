package info.kgeorgiy.ja.kamaletdinov.bank.src;

import java.rmi.RemoteException;
import java.util.Map;

public interface Person {
    /**
     * Returns first name.
     */
    String firstName();

    /**
     * Returns last name.
     */
    String lastName();

    /**
     * Returns passport id.
     */
    String passport();

    /**
     * Returns account by subId.
     *
     * @param subId account id relative to person
     * @return account or null if absent
     */
    Account getAccount(String subId) throws RemoteException;

    /**
     * Returns all person accounts.
     *
     * @return map subId -> account
     */
    Map<String, Account> accounts() throws RemoteException;
}
