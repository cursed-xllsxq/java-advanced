package info.kgeorgiy.ja.kamaletdinov.implementor;



import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import java.io.File;
import java.net.URISyntaxException;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Utility class for programmatic Java compilation.
 */
public enum Compiler {
    ;

    /**
     * Compiles source files with given dependencies and encoding.
     *
     * @param files        source files to compile
     * @param dependencies classes whose locations are added to classpath
     * @param charset      source file encoding
     * @throws CompilerException if compiler unavailable or compilation fails
     */
    public static void compile(
            final List<Path> files,
            final List<Class<?>> dependencies,
            final Charset charset
    ) {
        final JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new CompilerException("Could not find java compiler, include tools.jar to classpath");
        }
        final String classpath = getClassPath(dependencies).stream()
                .map(Path::toString)
                .collect(Collectors.joining(File.pathSeparator));
        final String[] args = Stream.concat(
                Stream.of("-cp", classpath, "-encoding", charset.name()),
                files.stream().map(Path::toString)
        ).toArray(String[]::new);
        final int exitCode = compiler.run(null, null, null, args);
        if (exitCode != 0) {
            throw new CompilerException("Compiler exit code != 0");
        }
    }

    /**
     * Returns paths to code sources of given classes.
     *
     * @param dependencies classes to resolve paths for
     * @return list of paths
     */

    private static List<Path> getClassPath(final List<Class<?>> dependencies) {
        return dependencies.stream()
                .map(dependency -> {
                    try {
                        return Path.of(dependency.getProtectionDomain().getCodeSource().getLocation().toURI());
                    } catch (final URISyntaxException e) {
                        throw new AssertionError(e);
                    }
                })
                .toList();
    }
}

