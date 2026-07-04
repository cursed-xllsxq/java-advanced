package info.kgeorgiy.ja.kamaletdinov.streams;


import info.kgeorgiy.java.advanced.streams.AdvancedStreams;
import info.kgeorgiy.java.advanced.streams.Trees;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collector;
import java.util.stream.Gatherer;

public class Streams implements AdvancedStreams {
    @Override
    public <T> Spliterator<T> binaryTreeSpliterator(Trees.Binary<T> binary) {
        return new BinarySpliterator<>(binary);
    }

    @Override
    public <T> Spliterator<T> sizedBinaryTreeSpliterator(Trees.SizedBinary<T> sizedBinary) {
        return new SizedSpliterator<>(sizedBinary);
    }

    @Override
    public <T> Spliterator<T> naryTreeSpliterator(Trees.Nary<T> nary) {
        return new NarySpliterator<>(nary);
    }

    @Override
    public <T> Collector<T, ?, Optional<T>> first() {
        class State {
            T value = null;
        }
        return Collector.of(State::new,
                (State s, T t) -> {
                    if (s.value == null) s.value = t;
                },
                (State s1, State s2) -> s1.value == null ? s2 : s1,
                state -> (state.value == null) ? Optional.empty() : Optional.of(state.value));
    }

    @Override
    public <T> Collector<T, ?, Optional<T>> last() {
        class State {
            T value = null;
        }
        return Collector.of(State::new,
                (State s, T t) -> {
                    s.value = t;
                },
                (s1, s2) -> s2.value == null ? s1 : s2,
                s -> (s.value == null) ? Optional.empty() : Optional.of(s.value));
    }

    @Override
    public <T> Collector<T, ?, Optional<T>> middle() {
        return Collector.of(
                ArrayList<T>::new,
                ArrayList::add,
                (a, b) -> {
                    a.addAll(b);
                    return a;
                },

                acc -> acc.isEmpty() ? Optional.empty() : Optional.of(acc.get(acc.size() / 2))
        );
    }

    private Collector<CharSequence, ?, String> commonImpl(BiConsumer<CharSequence, StringBuilder> seqModifier, Function<StringBuilder, String> finisher, BiFunction<CharSequence, Integer, Character> getChar) {
        class State {
            final StringBuilder sb = new StringBuilder();
            boolean first = true;
        }
        return Collector.of(State::new, (State s, CharSequence seq) -> {
            if (s.first) {
                seqModifier.accept(seq, s.sb);
                s.first = false;
                return;
            }
            int index = 0;
            while (index < seq.length() && index < s.sb.length()) {
                if (s.sb.charAt(index) == getChar.apply(seq, index)) {
                    index++;
                    continue;
                }
                break;
            }
            s.sb.setLength(index);
        }, (s1, s2) -> {
            if (s2.first) {
                return s1;
            }
            if (s1.first) {
                return s2;
            }
            int index = 0;
            while (index < s1.sb.length() && index < s2.sb.length()) {
                if (s1.sb.charAt(index) == s2.sb.charAt(index)) {
                    index++;
                    continue;
                }
                break;
            }
            s1.sb.setLength(index);
            return s1;
        }, s -> finisher.apply(s.sb));
    }

    @Override
    public Collector<CharSequence, ?, String> commonPrefix() {
        return commonImpl(((charSequence, sb) -> sb.append(charSequence)), StringBuilder::toString, CharSequence::charAt);
    }

    @Override
    public Collector<CharSequence, ?, String> commonSuffix() {
        return commonImpl((charSequence, sb) -> {
            for (int i = charSequence.length() - 1; i >= 0; i--) {
                sb.append(charSequence.charAt(i));
            }
        }, (sb) -> sb.reverse().toString(), (seq, index) -> seq.charAt(seq.length() - 1 - index));
    }

    @Override
    public Gatherer<CharSequence, ?, CharSequence> stringPrefixes() {
        return Gatherer.of(
                Gatherer.defaultInitializer(),
                (_, el, downstream) -> {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < el.length(); i++) {
                        sb.append(el.charAt(i));
                        if (!downstream.push(sb.toString())) {
                            return false;
                        }
                    }
                    return true;
                },
                Gatherer.defaultCombiner(), Gatherer.defaultFinisher()
        );
    }

    public <T> Gatherer<T, ?, T> nth(int n) {
        return ithOfN(n - 1, n);
    }

    public <T> Gatherer<T, ?, T> distinctPrefix() {
        return distinctPrefixBy(Function.identity());
    }

    @Override
    public <T> Spliterator<T> nestedBinaryTreeSpliterator(Trees.Binary<List<T>> binary) {
        return new NestedBinarySpliterator<>(binary);
    }

    @Override
    public <T> Spliterator<T> nestedSizedBinaryTreeSpliterator(Trees.SizedBinary<List<T>> sizedBinary) {
        return new NestedSizedSpliterator<>(sizedBinary);
    }

    @Override
    public <T> Spliterator<T> nestedNaryTreeSpliterator(Trees.Nary<List<T>> nary) {
        return new NestedNarySpliterator<>(nary);
    }

    private <T> Collector<T, ?, List<T>> boundedQueueCollector(
            int k,
            BiConsumer<ArrayDeque<T>, T> accumulator) {

        return Collector.of(
                () -> new ArrayDeque<>(k + 1),
                accumulator,
                (left, right) -> {
                    left.addAll(right);
                    while (left.size() > k) {
                        left.removeLast();
                    }
                    return left;
                },
                ArrayList::new
        );
    }

    public <T> Collector<T, ?, List<T>> head(int k) {

        return boundedQueueCollector(k, (q, el) -> {
            if (q.size() < k) q.add(el);
        });
    }

    public <T> Collector<T, ?, List<T>> tail(int k) {
        if (k <= 0) {
            return Collector.of(
                    () -> null,
                    (_, _) -> {
                    },
                    (_, _) -> null,
                    _ -> new ArrayList<>()
            );
        }
        return boundedQueueCollector(k, (q, el) -> {
            if (q.size() == k) q.poll();
            q.add(el);
        });
    }

    public <T> Collector<T, ?, Optional<T>> kth(int k) {
        class State {
            int count = 0;
            T el = null;
            boolean found = false;
        }

        return Collector.of(
                State::new,
                (s, el) -> {
                    if (s.count == k) {
                        s.el = el;
                        s.found = true;
                    }
                    s.count++;
                },
                (left, right) -> {
                    if (right.found) {
                        left.found = true;
                        left.el = right.el;
                    }
                    left.count += right.count;
                    return left;
                },
                s ->
                        s.found ? Optional.of(s.el) : Optional.empty()
        );
    }

    @Override
    public Gatherer<CharSequence, ?, CharSequence> stringSuffixes() {
        return Gatherer.ofSequential(
                (_, el, downstream) -> {
                    StringBuilder sb = new StringBuilder();
                    for (int i = el.length() - 1; i >= 0; i--) {
                        sb.insert(0, el.charAt(i));
                        if (!downstream.push(sb.toString())) {
                            return false;
                        }
                    }
                    return true;
                }
        );
    }

    @Override
    public <T> Gatherer<T, ?, T> ithOfN(int i, int n) {
        class State {
            int value = 0;
        }


        return Gatherer.ofSequential(
                State::new,
                (counter, el, downstream) -> {
                    if (counter.value % n == i) {
                        if (!downstream.push(el)) {
                            return false;
                        }
                    }
                    counter.value++;
                    return true;
                }
        );
    }

    @Override
    public <T, K> Gatherer<T, ?, T> distinctPrefixBy(Function<? super T, K> keyF) {
        class State {
            final Set<K> was = new HashSet<>();
            boolean finished = false;
        }


        return Gatherer.of(
                State::new,
                (s, el, downstream) -> {
                    if (s.finished) {
                        return true;
                    }

                    K key = keyF.apply(el);
                    if (s.was.contains(key)) {
                        s.finished = true;
                        return true;
                    }

                    s.was.add(key);
                    return downstream.push(el);
                },
                (left, right) -> {
                    left.finished = left.finished || right.finished;
                    if (!left.finished) {
                        left.was.addAll(right.was);
                    }
                    return left;
                },
                Gatherer.defaultFinisher()
        );
    }


    public <T> Collector<T, ?, List<T>> distinctBy(Function<? super T, ?> mapper) {
        return Collector.of(
                LinkedHashMap::new,
                (Map<Object, T> map, T el) -> {
                    Object key = mapper.apply(el);
                    if (!map.containsKey(key)) {
                        map.put(key, el);
                    }
                },
                (left, right) -> {
                    left.putAll(right);
                    return left;
                },
                map -> new ArrayList<>(map.values())
        );
    }

    public <T> Collector<T, ?, List<T>> minimums(Comparator<? super T> comparator) {
        class State {
            List<T> mins = new ArrayList<>();
            T minEl = null;
        }
        return Collector.of(
                State::new,
                (s, el) -> {
                    if (s.minEl == null) {
                        s.mins.add(el);
                        s.minEl = el;
                    } else {
                        int cmp = comparator.compare(el, s.minEl);
                        if (cmp < 0) {
                            s.mins.clear();
                            s.mins.add(el);
                            s.minEl = el;
                        } else if (cmp == 0) {
                            s.mins.add(el);
                        }
                    }
                },
                (left, right) -> {
                    if (left.minEl == null) return right;
                    if (right.minEl == null) return left;

                    int cmp = comparator.compare(left.minEl, right.minEl);
                    if (cmp < 0) {
                        return left;
                    } else if (cmp > 0) {
                        return right;
                    } else {
                        left.mins.addAll(right.mins);
                        return left;
                    }
                },
                s -> s.mins
        );
    }

    public <T> Collector<T, ?, List<T>> maximums(Comparator<? super T> comparator) {
        return minimums(comparator.reversed());
    }

}
