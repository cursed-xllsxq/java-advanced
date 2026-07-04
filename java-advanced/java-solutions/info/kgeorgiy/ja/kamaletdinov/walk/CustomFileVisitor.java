package info.kgeorgiy.ja.kamaletdinov.walk;


import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Objects;

class CustomFileVisitor<T extends Path> extends SimpleFileVisitor<T> {
    private final FilePayload<T> payload;
    private final boolean isSimple;
    public CustomFileVisitor(FilePayload<T> payload, boolean isSimple) {
        super();
        this.payload = payload;
        this.isSimple = isSimple;
    }

    @Override
    public FileVisitResult preVisitDirectory(T dir, BasicFileAttributes attrs) throws IOException {
        if (!isSimple) {
            payload.workOnFail(dir);
            return FileVisitResult.SKIP_SUBTREE;
        }

       return  FileVisitResult.CONTINUE;
    }

    @Override
    public FileVisitResult visitFile(T file, BasicFileAttributes attrs) throws IOException {
        Objects.requireNonNull(file);
        Objects.requireNonNull(attrs);
        try {
            payload.work(file);
        } catch (FilePayloadException e) {
            throw new IOException(e.getMessage());
        }
        return FileVisitResult.CONTINUE;
    }

    @Override
    public FileVisitResult visitFileFailed(T file, IOException exc) throws IOException {
        Objects.requireNonNull(file);
        try {
            payload.workOnFail(file);
        } catch (FilePayloadException e) {
            throw new IOException(e.getMessage());
        }
        return FileVisitResult.CONTINUE;
    }
}

