package info.kgeorgiy.ja.kamaletdinov.implementor;
/**
 * Thrown when compilation fails.
 */
public class CompilerException extends RuntimeException {
    /**
     * Constructs a new exception with the specified detail message.
     *
     * @param message the detail message
     */
    CompilerException(String message) {
        super(message);
    }
}
