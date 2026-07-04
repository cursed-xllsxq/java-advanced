package info.kgeorgiy.ja.kamaletdinov.implementor;

import info.kgeorgiy.java.advanced.implementor.Impler;
import info.kgeorgiy.java.advanced.implementor.ImplerException;
import info.kgeorgiy.java.advanced.implementor.tools.JarImpler;

import java.io.*;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Consumer;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Implements {@link Impler} and {@link JarImpler}
 *
 * @see Impler
 * @see JarImpler
 */
public class Implementor implements Impler, JarImpler {

    /**
     * Name of temporary directory used in {@link Implementor#getTempDir(Path)}
     */
    private static final String TMP = "tmp";

    /**
     * Creates an implementor
     */
    public Implementor() {
    }

    /**
     * Produces <var>.jar</var> file implementing class or interface specified by provided <var>token</var>.
     * <p>
     * Generated class' name should be the same as the class name of the type token with <var>Impl</var> suffix
     * added.
     *
     * @param token   type token to create implementation for.
     * @param jarFile target <var>.jar</var> file.
     * @throws ImplerException when implementation cannot be generated.
     */
    @Override
    public void implementJar(Class<?> token, Path jarFile) throws ImplerException {
        Path root = jarFile.getParent();
        Path tmp;
        try {
            tmp = getTempDir(root);
        } catch (IOException e) {
            throw new ImplerException("Error while creating temp dir", e);
        }
        Path generated = implementImpl(token, tmp);
        Path relative = tmp.relativize(generated);
        try {
            Compiler.compile(List.of(generated), List.of(token), StandardCharsets.UTF_8);
        } catch (CompilerException e) {
            throw new ImplerException("Compile error", e);
        }

        Manifest manifest = new Manifest();
        manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        manifest.getMainAttributes().put(Attributes.Name.MAIN_CLASS, relative.toString().replace(File.separatorChar, '.'));
        try (JarOutputStream jarOut = new JarOutputStream(Files.newOutputStream(jarFile)/*,manifest*/)) {
            try (Stream<Path> classes = Files.walk(tmp)) {
                classes.filter(Files::isRegularFile)
                        .filter(p -> p.toString().endsWith(".class"))
                        .forEach(p -> {
                            try {
                                String entryName = tmp.relativize(p).toString().replace(File.separatorChar, '/');
                                jarOut.putNextEntry(new JarEntry(entryName));
                                Files.copy(p, jarOut);
                                jarOut.closeEntry();
                            } catch (IOException e) {
                                throw new UncheckedIOException(e);
                            }
                        });

            }
        } catch (IOException e2) {
            throw new ImplerException("Error while creating jar", e2);
        } catch (UncheckedIOException e1) {
            throw new ImplerException(e1.getMessage(), e1.getCause());
        }
        try {
            cleanUp(tmp);
        } catch (IOException e) {
            throw new ImplerException("Error while cleanup", e);
        }

    }

    /**
     * Creates and returns a temporary directory path under the specified root directory.
     * <p>
     * This method resolves a predefined temporary directory name against the provided
     * root path and creates the directory structure if it does not already exist.
     *
     * @param root the root directory under which the temporary directory will be created
     * @return the {@link Path} to the created or existing temporary directory
     * @throws IOException if an I/O error occurs while creating the directory structure
     */

    private static Path getTempDir(Path root) throws IOException {
        Path tmp = root.resolve(TMP);
        Files.createDirectories(tmp);
        return tmp;
    }


    /**
     * Recursively deletes a temporary directory and all its contents.
     * <p>
     * This method traverses the directory tree in depth-first order, deleting files
     * and subdirectories from the deepest level upward to ensure complete removal.
     *
     * @param tmp the path to the temporary directory to be deleted
     * @throws IOException if an I/O error occurs while walking the file tree or
     *                     deleting any file or directory. The original exception
     *                     is preserved as the cause of the thrown exception
     */
    private static void cleanUp(Path tmp) throws IOException {
        try (Stream<Path> tmpFiles = Files.walk(tmp)) {
            tmpFiles.sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException e) {
                            throw new UncheckedIOException(e);
                        }
                    });
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
    }


    /**
     * Produces code implementing class or interface specified by provided {@code token}.
     * <p>
     * Generated class' name should be the same as the class name of the type token with {@code Impl} suffix
     * added. Generated source code should be placed in the correct subdirectory of the specified
     * {@code root} directory and have correct file name. For example, the implementation of the
     * interface {@link java.util.List} should go to {@code $root/java/util/ListImpl.java}
     *
     * @param token type token to create implementation for.
     * @param root  root directory.
     * @throws info.kgeorgiy.java.advanced.implementor.ImplerException when implementation cannot be
     *                                                                 generated.
     */

    @Override
    public void implement(Class<?> token, Path root) throws ImplerException {
        implementImpl(token, root);
    }


    /**
     * Produces code implementing class or interface specified by provided {@code token}.
     * <p>
     * Generated class' name should be the same as the class name of the type token with {@code Impl} suffix
     * added. Generated source code should be placed in the correct subdirectory of the specified
     * {@code root} directory and have correct file name. For example, the implementation of the
     * interface {@link java.util.List} should go to {@code $root/java/util/ListImpl.java}
     *
     * @param token type token to create implementation for.
     * @param root  root directory.
     * @return {@link Path} object to generated file
     * @throws info.kgeorgiy.java.advanced.implementor.ImplerException when implementation cannot be
     *                                                                 generated.
     */
    private static Path implementImpl(Class<?> token, Path root) throws ImplerException {
        if (token == void.class) {
            throw new ImplerException("impossible to implement void");
        } else if (token == Enum.class) {
            throw new ImplerException("impossible to implement enum");
        } else if (token == Record.class) {
            throw new ImplerException("impossible to implement void");
        } else if (token.isSealed()) {
            throw new ImplerException("impossible to implement sealed");
        } else if (Modifier.isFinal(token.getModifiers())) {
            throw new ImplerException("impossible to implement final");
        } else if (Modifier.isPrivate(token.getModifiers())) {
            throw new ImplerException("impossible to implement private");
        }

        Path outputPath = getOutputPath(token, root);

        try (BufferedWriter writer = Files.newBufferedWriter(outputPath, StandardCharsets.UTF_8)) {
            generateImplementation(token, writer);
        } catch (IOException e) {
            throw new ImplerException("Error writing to output file", e);
        }
        return outputPath;
    }


    /**
     * Builds the output file path for the generated implementation.
     *
     * @param class_ the class or interface being implemented
     * @param root   the root directory for output files
     * @return the full path to the generated Impl.java file
     * @throws ImplerException if directories cannot be created
     */
    private static Path getOutputPath(Class<?> class_, Path root) throws ImplerException {
        String packageName = class_.getPackageName();
        Path packagePath = root;
        if (!packageName.isEmpty()) {
            packagePath = root.resolve(packageName.replace('.', File.separatorChar));
        }

        Path outputPath = packagePath.resolve(class_.getSimpleName() + "Impl.java");

        try {
            Files.createDirectories(packagePath);
        } catch (IOException e) {
            throw new ImplerException("Cannot create directories for output file", e);
        }
        return outputPath;
    }


    /**
     * Builds a list of generable elements (constructors and methods) for a class implementation.
     *
     * @param class_ the class or interface to analyze for generating implementation
     * @return a {@link List} of {@link Generable} elements representing constructors and methods
     * that need to be included in the implementation
     * @throws ImplerException if no accessible constructors are available (for non-interface types)
     *                         or if any abstract method cannot be implemented
     */
    private static List<Generable> getClassBody(Class<?> class_) throws ImplerException {
        List<Generable> classBodyElements = new ArrayList<>();

        Arrays.stream(class_.getDeclaredConstructors())
                .filter(constructor -> !Modifier.isPrivate(constructor.getModifiers()) && Arrays.stream(constructor.getParameterTypes()).noneMatch(t -> Modifier.isPrivate(t.getModifiers())))
                .map(constructor -> new ConstructorSignature(class_.getSimpleName() + "Impl", constructor.getParameterTypes(), constructor.getExceptionTypes()))
                .forEach(classBodyElements::add);

        if (classBodyElements.isEmpty() && !class_.isInterface()) {
            throw new ImplerException("Impossible to create object: no available constructors");
        }

        try {
            getMethodsStream(class_)
                    .filter(method -> Modifier.isAbstract(method.getModifiers()))
                    .forEach(method -> {
                        if (method.isNotImplementable())
                            throw new UncheckedImplerException("Impossible to implement method '" + method.getName() + "', because it's not implementable");
                        classBodyElements.add(method);
                    });
        } catch (UncheckedImplerException e) {
            throw new ImplerException(e.getMessage());
        }

        return classBodyElements;
    }

    /**
     * Returns a stream of method signatures for all methods declared or inherited by the given class.
     *
     * @param class_ the class to analyze for methods
     * @return a {@link Stream} of distinct {@link MethodSignature} objects representing all methods
     * available in the class hierarchy
     */
    private static Stream<MethodSignature> getMethodsStream(Class<?> class_) {
        return Stream.concat(Arrays.stream(class_.getMethods()), StreamSupport.stream(new MethodSpliterator(class_), false)).map(MethodSignature::new).distinct();
    }

    /**
     * Generates the complete implementation class source code.
     * <p>
     * This method writes the full Java source code for a class implementation,
     * including package declaration, class header, and all necessary constructors
     * and abstract methods.
     *
     * @param class_ the class or interface to implement
     * @param writer the writer to output the generated source code
     * @throws IOException     if an I/O error occurs while writing
     * @throws ImplerException if implementation cannot be generated
     */
    private static void generateImplementation(Class<?> class_, Writer writer) throws
            IOException, ImplerException {
        List<Generable> classBody = getClassBody(class_);
        String packageName = class_.getPackageName();
        if (!packageName.isEmpty()) {
            writer.write("package " + escapeUnicode(packageName) + ";");
            writer.write(System.lineSeparator());
            writer.write(System.lineSeparator());
        }

        writer.write("public class " + escapeUnicode(class_.getSimpleName()) + "Impl ");

        if (class_.isInterface()) {
            writer.write("implements ");
        } else {
            writer.write("extends ");
        }
        writer.write(escapeUnicode(class_.getCanonicalName()) + "{ ");
        for (Generable obj : classBody) {
            obj.generate(writer);
        }
        writer.write(" }");

    }

    /**
     * Unchecked version of {@link ImplerException}
     */
    private static class UncheckedImplerException extends RuntimeException {
        /**
         * Constructs a new unchecked impler exception with the specified detail message.
         *
         * @param message message
         */
        UncheckedImplerException(String message) {
            super(message);
        }

        /**
         * Constructs a new unchecked impler exception with the specified detail message
         * and cause.
         *
         * @param message message
         * @param cause   cause
         */
        UncheckedImplerException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Represents a method signature for code generation.
     *
     * @see Generable
     */
    private static class MethodSignature implements Generable {
        /**
         * The method modifiers (e.g., public, protected, static).
         *
         * @see Modifier
         */
        private final int modifiers;

        /**
         * The return type of the method.
         */
        private final Class<?> returnType;

        /**
         * The name of the method.
         */
        private final String name;

        /**
         * The parameter types of the method in declaration order.
         */
        private final Class<?>[] args;

        /**
         * Returns the modifiers of this method.
         *
         * @return the method modifiers as an integer bitmask
         */
        public int getModifiers() {
            return modifiers;
        }

        /**
         * Returns the return type of this method.
         *
         * @return the {@link Class} object representing the return type
         */
        public Class<?> getReturnType() {
            return returnType;
        }

        /**
         * Returns the name of this method.
         *
         * @return the method name
         */
        public String getName() {
            return name;
        }

        /**
         * Returns the parameter types of this method.
         *
         * @return an array of {@link Class} objects representing the parameter types
         * in declaration order
         */
        public Class<?>[] getArgs() {
            return args;
        }

        /**
         * Constructs a method signature from the given method object.
         *
         * @param method the method to create a signature from
         */
        MethodSignature(Method method) {
            this.modifiers = method.getModifiers();
            this.returnType = method.getReturnType();
            this.name = method.getName();
            this.args = method.getParameterTypes();
        }


        /**
         * Checks whether this method cannot be implemented due to inaccessible types.
         * <p>
         * A method is considered non-implementable if any of its return type or parameter types
         * are private. Private types are inaccessible from outside their declaring class,
         * making it impossible to generate a valid implementation that references them.
         *
         * @return {@code true} if the method's return type or any parameter type is private,
         * {@code false} otherwise
         */
        private boolean isNotImplementable() {
            if (Modifier.isPrivate(this.getReturnType().getModifiers())) {
                return true;
            }
            for (Class<?> paramType : this.getArgs()) {
                if (Modifier.isPrivate(paramType.getModifiers())) {
                    return true;
                }
            }

            return false;
        }

        /**
         * {@inheritDoc}
         */

        public void generate(Writer writer) throws IOException {
            writer.write(System.lineSeparator());
            writer.write("public " + escapeUnicode(returnType.getCanonicalName()) + " " + escapeUnicode(name) + "( ");
            for (int i = 0; i < args.length; i++) {
                if (i > 0) {
                    writer.write(", ");
                }
                writer.write(escapeUnicode(args[i].getCanonicalName()) + " arg" + i);
            }
            writer.write(") ");
            writer.write("{");
            writer.write(System.lineSeparator());
            writer.write("return " + (returnType.isPrimitive() ? (returnType == void.class ? "" : (returnType == boolean.class ? "false" : "0")) : "null") + "; }");
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public boolean equals(Object o) {
            if (o instanceof MethodSignature other) {
                return Arrays.equals(other.args, args) && name.equals(other.name);
            }
            return false;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public int hashCode() {
            return Objects.hash(name, Arrays.hashCode(args));
        }
    }

    /**
     * Constructor signature for code generation.
     *
     * @param className  the class name
     * @param args       parameter types
     * @param exceptions thrown exception types
     */
    private record ConstructorSignature(String className, Class<?>[] args,
                                        Class<?>[] exceptions) implements Generable {
        /**
         * {@inheritDoc}
         */
        @Override
        public void generate(Writer writer) throws IOException {
            writer.write(System.lineSeparator());
            writer.write("public " + escapeUnicode(className) + " (");
            for (int i1 = 0; i1 < args.length; i1++) {
                if (i1 > 0) {
                    writer.write(", ");
                }
                writer.write(escapeUnicode(args[i1].getCanonicalName()) + " arg" + i1);
            }
            writer.write(") ");
            if (exceptions.length > 0) writer.write("throws ");
            for (int i1 = 0; i1 < exceptions.length; i1++) {
                if (i1 > 0) {
                    writer.write(", ");
                }
                writer.write(escapeUnicode(exceptions[i1].getCanonicalName()));
            }
            writer.write(" {");
            writer.write(System.lineSeparator());
            writer.write("super(");
            for (int i = 0; i < args.length; i++) {
                if (i > 0) {
                    writer.write(", ");
                }
                writer.write("arg" + i);
            }
            writer.write("); }");
        }
    }

    /**
     * Represents a code element that can be generated as source code.
     * <p>
     * This interface defines a contract for objects that can write their own
     * source code representation to a {@link Writer}. Implementations typically
     * represent various Java language constructs such as:
     * <ul>
     *     <li>Method signatures with their bodies</li>
     *     <li>Constructor signatures with their bodies</li>
     *     <li>Fields and their initializers</li>
     *     <li>Other code structures that can be rendered as source code</li>
     * </ul>
     *
     * @see MethodSignature
     * @see ConstructorSignature
     */
    private interface Generable {
        /**
         * Writes the source code representation of this element to the specified writer.
         *
         * @param writer the {@link Writer} to which the source code will be written
         * @throws IOException if an I/O error occurs while writing to the writer
         */
        void generate(Writer writer) throws IOException;
    }

    /**
     * A spliterator that traverses all methods in a class hierarchy.
     * <p>
     * This spliterator iterates through all declared methods (including non-public,
     * static, and default methods) from the given class and all its superclasses,
     * but does not include methods from implemented interfaces.
     * <p>
     * The traversal follows a depth-first approach:
     * <ul>
     *     <li>Starts from the given class and processes all its declared methods</li>
     *     <li>Moves to the superclass and processes all its declared methods</li>
     *     <li>Continues up the inheritance chain until reaching {@code Object} and beyond</li>
     *     <li>Stops when no more superclasses exist</li>
     * </ul>
     */
    private static class MethodSpliterator extends Spliterators.AbstractSpliterator<Method> {
        /**
         * Current class being traversed.
         */
        private Class<?> current;
        /**
         * Methods of the current class.
         */
        private Method[] methods = null;

        /**
         * Current index in the methods array.
         */
        private int index = 0;

        /**
         * Constructs a method spliterator starting from the specified class.
         *
         * @param class_ the starting class from which to begin traversing methods
         */
        protected MethodSpliterator(Class<?> class_) {
            super(Long.MAX_VALUE, ORDERED | IMMUTABLE);
            this.current = class_;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public boolean tryAdvance(Consumer<? super Method> action) {
            while (true) {

                if (methods == null) {
                    if (current != null) {
                        methods = current.getDeclaredMethods();
                    } else {
                        return false;
                    }
                }

                if (index == methods.length) {
                    index = 0;
                    current = current.getSuperclass();
                    methods = null;
                    continue;
                }
                action.accept(methods[index]);
                index++;
                return true;
            }
        }
    }

    /**
     * Escapes non-ASCII characters in the given string to Unicode escape sequences.
     *
     * @param s {@link String} given for process
     * @return processed {@link String}
     */
    private static String escapeUnicode(String s) {


        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c > 127) {
                sb.append(String.format("\\u%04x", (int) c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * main method of the class. Usages: class-name / -jar class-name jar-name.jar
     *
     * @param args arguments
     */
    public static void main(String[] args) {
        if (args == null || !(args.length == 1 || args.length == 3)) {
            System.err.println("Usages: java Implementor <class-name> / java Implementor -jar <class-name> <jar-name>.jar");
            return;
        }


        boolean isJar = args.length == 3;
        if (isJar && (!Objects.equals(args[0], "-jar") || !args[2].endsWith(".jar"))) {
            System.err.println("Usages: java Implementor -jar <class-name> <jar-name>.jar");
            return;
        }

        try {
            Implementor implementor = new Implementor();
            Class<?> class_ = Class.forName(args[(isJar ? 1 : 0)]);
            if (isJar) {
                implementor.implementJar(class_, Path.of(args[2]));
                System.out.println("Jar implementation generated successfully for " + args[0]);
            } else {
                implementor.implement(class_, Path.of("."));
                System.out.println("Implementation generated successfully for " + args[0]);
            }
        } catch (ClassNotFoundException e) {
            System.err.println("Class not found: " + args[0]);
        } catch (ImplerException e) {
            System.err.println("Failed to generate implementation: " + e.getMessage());
        }
    }

}
