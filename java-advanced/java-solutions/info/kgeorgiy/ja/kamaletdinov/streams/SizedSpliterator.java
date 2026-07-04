package info.kgeorgiy.ja.kamaletdinov.streams;

import info.kgeorgiy.java.advanced.streams.Trees;

import java.util.Optional;


public class SizedSpliterator<T> extends AbstractTreeSpliterator<Trees.SizedBinary<T>, T> {

    public SizedSpliterator(Trees.SizedBinary<T> binary) {
        super(binary, binary.size(), ORDERED | SIZED |  SUBSIZED | IMMUTABLE);

    }



    @Override
    protected Optional<T> getNext() {
        if (deque.isEmpty()) return Optional.empty();
        while (true) {
            Trees.SizedBinary<T> binary = deque.pop();
            switch (binary) {
                case Trees.Leaf<T> leaf -> {
                    return Optional.of(leaf.value());
                }
                case Trees.SizedBinary.Branch<T> branch -> {
                    deque.push(branch.right());
                    deque.push(branch.left());
                }
            }
        }
    }
}