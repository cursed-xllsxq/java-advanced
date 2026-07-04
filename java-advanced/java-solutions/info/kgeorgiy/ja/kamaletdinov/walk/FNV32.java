package info.kgeorgiy.ja.kamaletdinov.walk;


public class FNV32 extends AbstractFNV<Integer> {
    static final FNV32 INSTANCE = new FNV32();

    static FNV32 getInstance() {
        return INSTANCE;
    }

    private FNV32() {
    }

    @Override
    protected Integer getStartValue() {
        return 0x811c9dc5;
    }

    @Override
    protected Integer getPrime() {
        return 0x01000193;
    }

    @Override
    protected Integer multiply(Integer a, Integer b) {
        return a * b;
    }

    @Override
    protected Integer xor(Integer a, int b) {
        return a ^ b;
    }

    @Override
    String hashToString(Integer hash) {
        return String.format("%08x", hash);
    }

    @Override
    public String getZero() {
        return String.format("%08x", 0);
    }
}
