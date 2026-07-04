module java.solutions {
    requires info.kgeorgiy.java.advanced.implementor.tools;
    requires info.kgeorgiy.java.advanced.streams;
    requires info.kgeorgiy.java.advanced.student;
    requires java.compiler;
    requires info.kgeorgiy.java.advanced.crawler;
    requires info.kgeorgiy.java.advanced.mapper;
    requires java.rmi;
    requires jdk.httpserver;
    requires info.kgeorgiy.java.advanced.hello;
    requires org.junit.platform.launcher;
    exports info.kgeorgiy.ja.kamaletdinov.bank.test;
    opens info.kgeorgiy.ja.kamaletdinov.bank.test;
    exports info.kgeorgiy.ja.kamaletdinov.hello;
    exports info.kgeorgiy.ja.kamaletdinov.bank.src;
    exports info.kgeorgiy.ja.kamaletdinov.bank.app;
}