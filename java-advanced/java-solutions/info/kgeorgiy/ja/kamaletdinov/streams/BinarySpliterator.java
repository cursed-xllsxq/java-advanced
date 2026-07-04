package info.kgeorgiy.ja.kamaletdinov.streams;

import info.kgeorgiy.java.advanced.streams.Trees;

import java.util.Optional;

public class BinarySpliterator<T> extends AbstractTreeSpliterator<Trees.Binary<T>, T> {


    protected BinarySpliterator(Trees.Binary<T> binary) {
        super(binary, Long.MAX_VALUE, ORDERED | SUBSIZED | IMMUTABLE);


    }

    @Override
    protected Optional<T> getNext() {
        if (deque.isEmpty()) return Optional.empty();
        while (true) {
            Trees.Binary<T> binary = deque.pop();
            switch (binary) {
                case Trees.Leaf<T> leaf -> {
                    return Optional.of(leaf.value());
                }
                case Trees.Binary.Branch<T> branch -> {
                    deque.push(branch.right());
                    deque.push(branch.left());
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
        return ORDERED | add | SUBSIZED | IMMUTABLE;
    }

}