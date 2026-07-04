package info.kgeorgiy.ja.kamaletdinov.bank.test;

import info.kgeorgiy.ja.kamaletdinov.bank.src.*;
import org.junit.jupiter.api.*;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class BankOperationsTests {

    private static final int PORT = 8888;
    private static final String BANK_NAME = "bank";
    private static Registry registry = null;
    private Bank bank;

    @BeforeAll
    static void createRegistry() throws Exception {
        registry = LocateRegistry.createRegistry(PORT);
    }

    @AfterAll
    static void closeRegistry() throws Exception {
            UnicastRemoteObject.unexportObject(registry, true);

    }

    @BeforeEach
    void setup() throws Exception {
        bank = new RemoteBank(PORT);
        registry.rebind(BANK_NAME, bank);
    }

    @AfterEach
    void unbindBank() throws Exception {
        try {
            registry.unbind("bank");
        } catch (Exception ignored) {
        }
        UnicastRemoteObject.unexportObject(bank, true);
    }

    @Test
    void testCreatePersonAndAccount() throws Exception {
        Person p = bank.createPerson("Ivan", "Petrov", "123");
        assertNotNull(p);
        assertEquals("Ivan", p.firstName());
        assertEquals("Petrov", p.lastName());
        assertEquals("123", p.passport());
        Account acc = bank.createAccount("123", "acc1");
        assertNotNull(acc);
        assertEquals("123:acc1", acc.getId());
        assertEquals(0, acc.getAmount());
    }

    @Test
    void testAccountUpdateThroughRemote() throws Exception {
        bank.createPerson("Ivan", "Petrov", "123");
        Account acc = bank.createAccount("123", "acc1");
        acc.setAmount(100);
        assertEquals(100, acc.getAmount());
    }

    @Test
    void testGetAccountSameInstance() throws Exception {
        bank.createPerson("Ivan", "Petrov", "123");
        Account a1 = bank.createAccount("123", "acc1");
        Account a2 = bank.getAccount("123", "acc1");
        assertSame(a1, a2);
    }

    @Test
    void testMultipleAccountsForPerson() throws Exception {
        bank.createPerson("Ivan", "Petrov", "123");
        bank.createAccount("123", "a1");
        bank.createAccount("123", "a2");
        Map<String, Account> accounts = bank.getPersonAccounts("123");
        assertEquals(2, accounts.size());
        assertTrue(accounts.containsKey("a1"));
        assertTrue(accounts.containsKey("a2"));
    }

    @Test
    void testLocalPersonCopy() throws Exception {
        bank.createPerson("Ivan", "Petrov", "123");
        Account acc = bank.createAccount("123", "a1");
        acc.setAmount(500);
        Person local = bank.getPerson("123", PersonType.LOCAL);
        assertNotNull(local);
        Map<String, Account> accs = local.accounts();
        assertEquals(1, accs.size());
        assertEquals(500, accs.get("a1").getAmount());
    }

    @Test
    void testRemotePersonIdentity() throws Exception {
        Person remote = bank.createPerson("Ivan", "Petrov", "123");
        Person same = bank.getPerson("123", PersonType.REMOTE);
        assertSame(remote, same);
    }

    @Test
    void testAccountIsolationBetweenPersons() throws Exception {
        bank.createPerson("Ivan", "Petrov", "123");
        bank.createPerson("Petr", "Ivanov", "456");
        bank.createAccount("123", "a1");
        bank.createAccount("456", "a2");
        assertEquals(1, bank.getPersonAccounts("123").size());
        assertEquals(1, bank.getPersonAccounts("456").size());
    }

    @Test
    void testNegativeBalanceNotAllowed() throws Exception {
        bank.createPerson("Ivan", "Petrov", "123");
        Account acc = bank.createAccount("123", "a1");
        assertThrows(RuntimeException.class, () -> {
            acc.setAmount(-100);
        });
    }

    @Test
    void testCannotGoNegativeThroughOperations() throws Exception {
        bank.createPerson("Ivan", "Petrov", "123");
        Account acc = bank.createAccount("123", "a1");
        acc.setAmount(50);
        assertThrows(RuntimeException.class, () -> {
            acc.setAmount(-10);
        });
        assertEquals(50, acc.getAmount());
    }

    @Test
    void testInvariantAlwaysNonNegative() throws Exception {
        bank.createPerson("Ivan", "Petrov", "123");
        Account acc = bank.createAccount("123", "a1");
        for (int i = 0; i < 100; i++) {
            int value = acc.getAmount();

            if (value > 0) {
                acc.setAmount(value - 1);
            }
        }
        assertTrue(acc.getAmount() >= 0);
    }


}