package info.kgeorgiy.ja.kamaletdinov.iterative;

import info.kgeorgiy.java.advanced.iterative.AdvancedIP;
import info.kgeorgiy.java.advanced.mapper.ParallelMapper;

import java.util.*;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.function.Predicate;

public class IterativeParallelism implements AdvancedIP {

    private ParallelMapper mapper = null;

    public IterativeParallelism() {}

    public IterativeParallelism(ParallelMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public <T> T reduce(int threads, List<T> values, T identity,
                        BinaryOperator<T> operator, int step)
            throws InterruptedException {
        return doWork(threads, new SteppedList<>(values, step),
                (_, partition) ->
                        partition.stream().map(el -> (T) el).reduce(identity, operator),
                results -> results.stream().reduce(identity, operator)
        );
    }



    /**
     * {@inheritDoc}
     */

    @Override
    public <T, R> R mapReduce(int threads, List<T> values, Function<T, R> lift,
                              R identity, BinaryOperator<R> operator, int step)
            throws InterruptedException {

        return doWork(threads, new SteppedList<>(values, step),
                (_, partition) -> partition.stream()
                        .map(lift)
                        .reduce(identity, operator),
                results -> results.stream().reduce(identity, operator)
        );
    }

    /**
     * {@inheritDoc}
     */

    @Override
    public <T> int[] indices(int threads, List<? extends T> list, Predicate<? super T> predicate, int step) throws InterruptedException {
        if (list.isEmpty()) {
            return new int[0];
        }
        List<? extends T> actualList = (step > 1 ? new SteppedList<>(list, step) : list);
        return doWork(threads, actualList,
                (startIndex, partition) -> {
                    List<Integer> indices = new ArrayList<>();
                    for (int i = 0; i < partition.size(); i++) {
                        if (predicate.test(partition.get(i))) {
                            indices.add(startIndex + i);
                        }
                    }
                    return indices;
                },
                results -> results.stream().flatMap(List::stream).toList()
        ).stream().mapToInt(i -> i * step).toArray();
    }

    /**
     * {@inheritDoc}
     */

    @Override
    public <T> List<T> filter(int i, List<? extends T> list, Predicate<? super T> predicate, int step) throws InterruptedException {
        return filter(i, new SteppedList<>(list, step), predicate);
    }

    /**
     * {@inheritDoc}
     */

    @Override
    public <T, R> List<R> map(int i, List<? extends T> list, Function<? super T, ? extends R> function, int step) throws InterruptedException {
        return map(i, new SteppedList<T>(list, step), function);
    }

    /**
     * {@inheritDoc}
     */

    @Override
    public <T> int argMax(int i, List<T> list, Comparator<? super T> comparator, int step) throws InterruptedException {
        return argMax(i, new SteppedList<>(list, step), comparator) * step;
    }

    /**
     * {@inheritDoc}
     */

    @Override
    public <T> int argMin(int i, List<T> list, Comparator<? super T> comparator, int step) throws InterruptedException {
        return argMax(i, list, comparator.reversed(), step);
    }

    /**
     * {@inheritDoc}
     */

    @Override
    public <T> int indexOf(int i, List<T> list, Predicate<? super T> predicate, int step) throws InterruptedException {
        int index = indexOf(i, new SteppedList<>(list, step), predicate);
        return (index >= 0 ? index * step : -1);
    }

    /**
     * {@inheritDoc}
     */

    @Override
    public <T> int lastIndexOf(int i, List<T> list, Predicate<? super T> predicate, int step) throws InterruptedException {
        int index = lastIndexOf(i, new SteppedList<>(list, step), predicate);
        return (index >= 0 ? index * step : -1);
    }

    /**
     * {@inheritDoc}
     */

    @Override
    public <T> long sumIndices(int i, List<? extends T> list, Predicate<? super T> predicate, int step) throws InterruptedException {
        return sumIndices(i, new SteppedList<T>(list, step), predicate) * step;
    }

    @FunctionalInterface
    private interface Workable<T, R> {
        R work(int startIndex, List<? extends T> partition);
    }

    private static RuntimeException unionExceptions(RuntimeException[] a) {
        RuntimeException runtimeException = null;
        for (RuntimeException exception : a) {
            if (runtimeException == null && exception != null) {
                runtimeException = exception;
                continue;
            }
            if (exception != null) {
                runtimeException.addSuppressed(exception);
            }

        }
        return runtimeException;
    }

    private static <T> List<List<? extends T>> getPartitions(List<? extends T> list, int threads) {
        int countPerWorker = list.size() / threads;
        int extraWork = list.size() % threads;
        int nextIndex = 0;
        List<List<? extends T>> partitions = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            int begin = nextIndex;
            int end = begin + countPerWorker + (extraWork > 0 ? 1 : 0);
            extraWork--;
            partitions.add(list.subList(begin, end));
            nextIndex = end;

        }
        return partitions;
    }

    private <T, M, R> R doWork(int threads, List<? extends T> list,
                               Workable<T, M> workable,
                               Function<List<M>, R> finisher) throws InterruptedException {
        int actualThreads = Math.max(1, Math.min(list.size(), threads));
        List<List<? extends T>> partitions = getPartitions(list, actualThreads);
        List<M> results = new ArrayList<>(Collections.nCopies(actualThreads, null));

        if (mapper != null) {
            class Helper {
                int index;
                List<? extends T> list;
                int resultIndex;
                Helper(int index, int resultIndex, List<? extends T> list) {
                    this.index = index;
                    this.list = list;
                    this.resultIndex = resultIndex;
                }
            }
            List<Helper> listHelper = new ArrayList<>(partitions.size());
            int index = 0;
            int result = 0;
            for (List<? extends T> el : partitions) {
                listHelper.add(new Helper(index, result, el));
                index += el.size();
                result++;
            }
            mapper.map((helper) -> results.set(helper.resultIndex, workable.work(helper.index, helper.list)), listHelper);
        } else {

            Thread[] workers = new Thread[actualThreads];
            final RuntimeException[] exceptions = new RuntimeException[actualThreads];
            int nextIndex = 0;
            for (int i = 0; i < actualThreads; i++) {

                int index = i;
                int begin = nextIndex;
                workers[i] = new Thread(() -> {
                    try {
                        results.set(index, workable.work(begin, partitions.get(index)));
                    } catch (RuntimeException e) {
                        exceptions[index] = e;
                    }
                });
                nextIndex += partitions.get(i).size();
                workers[i].start();
            }

            for (int i = 0; i < actualThreads; i++) {
                try {
                    workers[i].join();
                } catch (InterruptedException e) {
                    for (int j = i + 1; j < actualThreads; j++) workers[j].interrupt();
                    RuntimeException unified = unionExceptions(exceptions);
                    if (unified != null) e.addSuppressed(unified);
                    throw e; // :NOTE: так мы все еще не дожидаемся остальных потоков
                }
            }
            RuntimeException unified = unionExceptions(exceptions);
            if (unified != null) {
                throw unified;
            }
        }

        return finisher.apply(results);
    }

    /**
     * {@inheritDoc}
     */

    @Override
    public <T> int[] indices(int threads, List<? extends T> list, Predicate<? super T> predicate)
            throws InterruptedException {
        return indices(threads, list, predicate, 1);

    }

    /**
     * {@inheritDoc}
     */

    @Override
    public <T> List<T> filter(int threads, List<? extends T> list, Predicate<? super T> predicate)
            throws InterruptedException {

        if (list.isEmpty()) {
            return List.of();
        }

        return doWork(threads, list,
                (_, partition) -> partition.stream().filter(predicate).toList(),
                results ->
                        results.stream().flatMap(List::stream).map(el -> (T) el).toList()

        );
    }

    /**
     * {@inheritDoc}
     */

    @Override
    public <T, U> List<U> map(int threads, List<? extends T> list, Function<? super T, ? extends U> function)
            throws InterruptedException {

        if (list.isEmpty()) {
            return List.of();
        }
        if (function == null) {
            throw new NullPointerException("function == null");
        }
        return doWork(threads, list,
                (_, partition) ->
                        partition.stream().map(function).toList()
                ,
                results -> {
                    List<U> result = new ArrayList<>();
                    results.forEach(result::addAll);
                    return result;
                }
        );
    }

    /**
     * {@inheritDoc}
     */

    @Override
    public <T> int argMax(int threads, List<T> list, Comparator<? super T> comparator)
            throws InterruptedException {

        if (list.isEmpty()) {
            throw new NoSuchElementException();
        }

        int result = doWork(threads, list,
                (startIndex, partition) -> {

                    Optional<T> max = partition.stream().map(el -> (T) el).max(comparator);
                    return max.map(el -> startIndex + partition.indexOf(el)).orElse(-1); // :NOTE: O(n^2)
                },
                results -> results.stream()
                        .filter(idx -> idx >= 0)
                        .max((i1, i2) ->
                                comparator.compare(list.get(i1), list.get(i2))
                        )
                        .orElse(-1)
        );
        if (result < 0) {
            throw new NoSuchElementException();
        }
        return result;
    }

    /**
     * {@inheritDoc}
     */

    @Override
    public <T> int argMin(int threads, List<T> list, Comparator<? super T> comparator)
            throws InterruptedException {
        return argMax(threads, list, comparator.reversed());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public <T> int indexOf(int threads, List<T> list, Predicate<? super T> predicate)
            throws InterruptedException {

        if (list.isEmpty()) {
            return -1;
        }

        return doWork(threads, list,
                (startIndex, partition) -> {
                    for (int i = 0; i < partition.size(); i++) {
                        if (predicate.test(partition.get(i))) {
                            return startIndex + i;
                        }
                    }
                    return -1;
                },
                results -> results.stream().filter(i -> i >= 0).findFirst().orElse(-1)
        );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public <T> int lastIndexOf(int threads, List<T> list, Predicate<? super T> predicate)
            throws InterruptedException {
        int indexReversed = indexOf(threads, list.reversed(), predicate);
        return (indexReversed == -1 ? -1 : list.size() - 1 - indexReversed);

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public <T> long sumIndices(int threads, List<? extends T> list, Predicate<? super T> predicate)
            throws InterruptedException {

        if (list.isEmpty()) {
            return 0;
        }

        return doWork(threads, list,
                (startIndex, partition) -> {
                    long sum = 0;
                    for (int i = 0; i < partition.size(); i++) {
                        if (predicate.test(partition.get(i))) {
                            sum += startIndex + i;
                        }
                    }
                    return sum;
                },
                results -> results.stream()
                        .mapToLong(Long::longValue)
                        .sum()
        );
    }











    public static class SteppedList<E> extends AbstractList<E> {
        private final List<? extends E> source;
        private final int step;

        public SteppedList(List<? extends E> source, int step) {
            if (step <= 0) {
                throw new IllegalArgumentException("Step must be positive");
            }
            this.source = source;
            this.step = step;
        }

        @Override
        public E get(int index) {
            int sourceIndex = index * step;
            if (sourceIndex >= source.size()) {
                throw new IndexOutOfBoundsException("Index: " + index);
            }
            return source.get(sourceIndex);
        }

        @Override
        public int size() {
            return (int) Math.ceil((double) source.size() / step);
        }
    }
}