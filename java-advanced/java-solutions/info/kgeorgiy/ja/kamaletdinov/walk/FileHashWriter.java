package info.kgeorgiy.ja.kamaletdinov.walk;

import java.io.*;
import java.nio.file.Path;

class FileHashWriter implements FilePayload<Path> {
    private final Writer writer;
    private final Hasher hasher;

    FileHashWriter(Writer writer, Hasher hasher) {
        this.writer = writer;
        this.hasher = hasher;
    }

    @Override
    public void work(Path path) throws FilePayloadException {
        String hash = hasher.getZero();
        try (InputStream inputStream = new BufferedInputStream(new FileInputStream(path.toFile()))) {
            hash = hasher.get(inputStream);
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
        try {
            writer.write(hash + ' ' + path.toString() + System.lineSeparator());
        } catch (IOException exc) {
            throw new FilePayloadException(exc.getMessage(), path.toString());
        }
    }

    @Override
    public void workOnFail(Path path) throws FilePayloadException {
        workOnInvalidPath(path.toString());
    }

    public void workOnInvalidPath(String invalidPath) throws FilePayloadException {
        try {
            writer.write(hasher.getZero() + ' ' + invalidPath + System.lineSeparator());
        } catch (IOException exc) {
            throw new FilePayloadException(exc.getMessage(), invalidPath);
        }
    }
}

