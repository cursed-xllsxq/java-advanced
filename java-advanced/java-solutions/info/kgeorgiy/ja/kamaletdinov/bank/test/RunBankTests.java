package info.kgeorgiy.ja.kamaletdinov.bank.test;

import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;

import java.io.PrintWriter;

public enum RunBankTests {
    ;
    public static void main(String... args) {
        Launcher launcher = LauncherFactory.create();
        SummaryGeneratingListener listener = new SummaryGeneratingListener();
        launcher.registerTestExecutionListeners(listener);
        launcher.execute(LauncherDiscoveryRequestBuilder
                .request()
                .selectors(DiscoverySelectors.selectClass(BankOperationsTests.class)).build());
        listener.getSummary().printTo(
                new PrintWriter(System.out)
        );
        if (listener.getSummary().getFailures().isEmpty()) {
            System.exit(0);
        } else {
            System.exit(1);
        }
    }
}