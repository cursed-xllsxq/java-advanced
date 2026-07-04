package info.kgeorgiy.ja.kamaletdinov.hello;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.stream.Gatherer;

public class HelloUtils {
    public static final Gatherer<Integer, StringBuilder, String> NUMBER_GATHERER = Gatherer.ofSequential(
            StringBuilder::new,
            (sb, el, downstream) -> {
                if (Character.isDigit(el)) {
                    sb.append(Character.getNumericValue(el));
                } else if (!sb.isEmpty()) {
                    downstream.push(sb.toString());
                    sb.setLength(0);
                }
                return true;
            },
            (sb, downstream) -> {
                if (!sb.isEmpty()) {
                    downstream.push(sb.toString());
                }
            }
    );
    public static final int TIMEOUT = 200;
    public static final int CAPACITY = 1 << 16;

    public static boolean isMessageValid(byte[] data, int offset, int length, int id, int count) {
        StringBuilder message = new StringBuilder(new String(
                data,
                offset,
                length,
                StandardCharsets.UTF_8
        ));
        List<String> numsList = message.chars()
                .boxed()
                .gather(HelloUtils.NUMBER_GATHERER).toList();
        return numsList.size() >= 2
                && Objects.equals(numsList.getLast(), String.valueOf(id))
                && Objects.equals(numsList.get(numsList.size() - 2), String.valueOf(count));
    }

    static String getRequest(String prefix, int t, int finalId) {
        return prefix + t + "_" + finalId;
    }
}

interface IResponder {
    void respond() throws IOException;
}
