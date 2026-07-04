package info.kgeorgiy.ja.kamaletdinov.bank.src;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.Map;


public interface Bank extends Remote {

    /**
     * Returns account by passport and subId.
     *
     * @param passport owner passport
     * @param subId account id relative to person
     * @return account or null if absent
     */
    Account getAccount(final String passport, final String subId) throws RemoteException;

    /**
     * Creates account for person.
     * Returns existing account if already created.
     *
     * @param passport owner passport
     * @param subId account id relative to person
     * @return created or existing account
     */
    Account createAccount(final String passport, final String subId) throws RemoteException;
    /**
     * Returns all accounts of person.
     *
     * @param passport person passport
     * @return map subId -> account
     */
    Map<String, Account> getPersonAccounts(final String passport) throws RemoteException;


    /**
     * Creates person.
     * Returns existing person if already created.
     *
     * @param name first name
     * @param surName last name
     * @param passport passport id
     * @return created or existing person
     */
    Person createPerson(final String name, final String surName, final String passport) throws RemoteException;
    /**
     * Returns person representation.
     *
     * @param passport person passport
     * @param type local or remote representation
     * @return person or null if absent
     */
    Person getPerson(final String passport, final PersonType type) throws RemoteException;
}
