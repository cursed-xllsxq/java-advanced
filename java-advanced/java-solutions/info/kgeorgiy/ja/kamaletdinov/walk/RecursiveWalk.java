package info.kgeorgiy.ja.kamaletdinov.walk;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Map;
import java.util.stream.Stream;


public class RecursiveWalk {

    private static final Map<String, Hasher> hashers = Map.of("fnv-64", FNV64.getInstance(), "fnv-32", FNV32.getInstance());

    private static Path prepareOutputFile(String filename) throws IOException {
        Path outputPath = Paths.get(filename);
        Path parent = outputPath.getParent();
        if (parent != null) Files.createDirectories(parent);


        return outputPath;
    }

    public static void main(String[] args) {
        calculateHashAndWrite(args, true);
    }

    public static void calculateHashAndWrite(String[] args, boolean recursive) {

        if (args == null || !(args.length == 2 ||
                args.length == 3) || args[0] == null ||
                args[1] == null || (args.length == 3 && args[2] == null)) {
            System.err.println("Usage: <input path> <output path> [hash type]");
            return;
        }
        Hasher hasher = FNV32.getInstance();
        if (args.length == 3) { // :NOTE: scaling
            hasher = hashers.get(args[args.length - 1]);
        }

        try (Stream<String> PathsStream = Files.lines(Paths.get(args[0]), StandardCharsets.UTF_8);
                 Writer writer = Files.newBufferedWriter(prepareOutputFile(args[1]))) { // :NOTE: docs
            FileHashWriter hashWriter = new FileHashWriter(writer, hasher);
            FileVisitor<Path> visitor = new CustomFileVisitor<>(hashWriter, recursive);
            PathsStream.forEach(element -> {
                try {
                    Path path = Paths.get(element);
                    Files.walkFileTree(path, visitor);
                } catch (InvalidPathException | IOException exc) {
                    System.err.println(exc.getMessage());
                    try {
                        hashWriter.workOnInvalidPath(element);
                    } catch (FilePayloadException e) {
                        System.err.println(e.getMessage());
                    }
                }

            });
        } catch (UncheckedIOException | IOException | InvalidPathException e) { // :NOTE: split I and O
            System.err.println(e.getMessage());
        }
    }
}
