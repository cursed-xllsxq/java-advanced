package info.kgeorgiy.ja.kamaletdinov.bank.app;

import info.kgeorgiy.ja.kamaletdinov.bank.src.Bank;
import info.kgeorgiy.ja.kamaletdinov.bank.src.RemoteBank;

import java.rmi.*;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public final class Server {
    private final static int DEFAULT_PORT = 8888;

    public static void main(final String... args) {
        final int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;

        final Bank bank;
        try {
            Registry registry = LocateRegistry.createRegistry(Registry.REGISTRY_PORT);
            bank = new RemoteBank(port);

            registry.rebind("bank", bank);
            System.out.println("Server started");
        } catch (final RemoteException e) {
            System.out.println("Cannot export object: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }


}
