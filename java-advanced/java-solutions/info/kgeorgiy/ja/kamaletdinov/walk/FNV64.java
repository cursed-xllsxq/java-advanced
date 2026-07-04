package info.kgeorgiy.ja.kamaletdinov.walk;

public class FNV64 extends AbstractFNV<Long> {
    private static final FNV64 INSTANCE = new FNV64();

    public static FNV64 getInstance() {
        return INSTANCE;
    }

    private FNV64() {
    }

    @Override
    public String getZero() {
        return String.format("%016x", 0);
    }

    @Override
    protected Long getStartValue() {
        return 0xcbf29ce484222325L;
    }

    @Override
    protected Long getPrime() {
        return 0x00000100000001b3L;
    }

    @Override
    protected Long multiply(Long a, Long b) {
        return a * b;
    }

    @Override
    protected Long xor(Long a, int b) {
        return a ^ b;
    }

    @Override
    String hashToString(Long hash) {
        return String.format("%016x", hash);
    }
}
