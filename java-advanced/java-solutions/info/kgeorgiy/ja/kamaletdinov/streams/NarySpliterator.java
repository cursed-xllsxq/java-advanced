package info.kgeorgiy.ja.kamaletdinov.streams;

import info.kgeorgiy.java.advanced.streams.Trees;

import java.util.Optional;

public class NarySpliterator<T> extends AbstractTreeSpliterator<Trees.Nary<T>, T> {


    public NarySpliterator(Trees.Nary<T> nary) {
        super(nary, Long.MAX_VALUE, ORDERED | IMMUTABLE | SUBSIZED);
    }


    @Override
    protected Optional<T> getNext() {
        if (deque.isEmpty()) return Optional.empty();
        while (true) {
            Trees.Nary<T> binary = deque.pop();
            switch (binary) {
                case Trees.Leaf<T> leaf -> {
                    return Optional.of(leaf.value());
                }
                case Trees.Nary.Node<T> node -> {
                    for (Trees.Nary<T> el : node.children().reversed()) {
                        deque.push(el);
                    }
                }
            }
        }
    }


    @Override
    public long estimateSize() {
        if (deque.isEmpty()) return 0;
        if (deque.size() == 1 && deque.getFirst() instanceof Trees.Leaf<T>) {
            return 1;
        }
        return Long.MAX_VALUE;
    }

    @Override
    public int characteristics() {
        int add = 0;
        if (estimateSize() != Long.MAX_VALUE) {
            add |= SIZED;
        }
        return ORDERED | IMMUTABLE | add | SUBSIZED;
    }
}