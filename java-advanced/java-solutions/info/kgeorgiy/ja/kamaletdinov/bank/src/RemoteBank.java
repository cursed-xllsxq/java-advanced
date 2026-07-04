package info.kgeorgiy.ja.kamaletdinov.bank.src;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

public class RemoteBank extends UnicastRemoteObject implements Bank {

    private final int port;

    // accountId -> account
    private final ConcurrentMap<String, RemoteAccount> accounts =
            new ConcurrentHashMap<>();

    // passport -> remote person
    private final ConcurrentMap<String, RemotePerson> persons =
            new ConcurrentHashMap<>();

    // passport -> account ids
    private final ConcurrentMap<String, Set<String>> personAccounts =
            new ConcurrentHashMap<>();

    public RemoteBank(final int port) throws RemoteException {
        super(port);
        this.port = port;
    }

    @Override
    public synchronized Account createAccount(final String passport, final String subId)
            throws RemoteException {
        String id = getId(passport, subId);
        System.out.println("Creating account " + id);

        RemoteAccount account = accounts.get(id);

        if (account != null) {
            return account;
        }
        account = new RemoteAccount(id);
        UnicastRemoteObject.exportObject(account, port);
        accounts.put(id, account);
        personAccounts.computeIfAbsent(
                passport,
                _ -> ConcurrentHashMap.newKeySet()).add(id);

        return account;
    }


    @Override
    public synchronized Person createPerson(final String firstName, final String lastName, final String passport
    ) throws RemoteException {
        System.out.println("Creating person " + passport);
        RemotePerson person = getRemotePerson(passport);
        if (person != null) {
            return person;
        }
        person = new RemotePerson(firstName, lastName, passport, this
        );

        UnicastRemoteObject.exportObject(person, port);
        persons.put(passport, person);
        personAccounts.computeIfAbsent(
                passport,
                _ -> ConcurrentHashMap.newKeySet()
        );

        return person;
    }


    @Override
    public Person getPerson(final String passport, PersonType type) throws RemoteException {
        return switch (type) {
            case REMOTE -> getRemotePerson(passport);
            case LOCAL -> getLocalPerson(passport);
        };
    }

    private RemotePerson getRemotePerson(String passport) {
        System.out.println("Retrieving remote person " + passport);
        return persons.get(passport);
    }

    private Person getLocalPerson(final String passport)
            throws RemoteException {
        System.out.println("Retrieving local person " + passport);
        final RemotePerson person = getRemotePerson(passport);
        if (person == null) {
            return null;
        }

        class UncheckedRemoteException extends RuntimeException {
            final RemoteException exception;

            UncheckedRemoteException(RemoteException exception) {
                this.exception = exception;
            }

            public RemoteException getRemoteException() {
                return exception;
            }
        }
        try {
            final Map<String, Account> localAccounts =
                    getPersonAccounts(passport)
                            .entrySet()
                            .stream()
                            .collect(Collectors.toMap(
                                    Map.Entry::getKey,
                                    entry -> {
                                        try {
                                            return new LocalAccount(
                                                    entry.getValue().getId(),
                                                    entry.getValue().getAmount()
                                            );
                                        } catch (RemoteException e) {
                                            throw new UncheckedRemoteException(e);
                                        }
                                    }
                            ));
            return new LocalPerson(
                    person.firstName(),
                    person.lastName(),
                    person.passport(),
                    localAccounts
            );
        } catch (UncheckedRemoteException e) {
            throw e.getRemoteException();
        }
    }

    @Override
    public Account getAccount(String passport, String subId) throws RemoteException {
        String id = getId(passport, subId);
        System.out.println("Retrieving account " + id);
        return accounts.get(id);
    }

    private static String getId(String passport, String subId) {
        return passport + ":" + subId;
    }


    @Override
    public Map<String, Account> getPersonAccounts(
            final String passport
    ) {
        System.out.println("Retrieving person (passport = `" + passport + "`) accounts");
        final Set<String> ids = personAccounts.get(passport);
        if (ids == null) {
            return Map.of();
        }
        return ids.stream()
                .collect(Collectors.toMap(
                        id -> id.substring(passport.length() + 1),
                        accounts::get
                ));
    }
}