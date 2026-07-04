package info.kgeorgiy.ja.kamaletdinov.walk;

class FilePayloadException extends RuntimeException {
    public FilePayloadException(String message, String filename) {
        super("Error on file " + filename + ": " + message);
    }
}

