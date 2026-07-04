package info.kgeorgiy.ja.kamaletdinov.streams;

import info.kgeorgiy.java.advanced.streams.Trees;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;


public class NestedSizedSpliterator<T> extends AbstractTreeSpliterator<Trees.SizedBinary<List<T>>, T> {

    Iterator<T> iterator = Collections.emptyIterator();
    public NestedSizedSpliterator(Trees.SizedBinary<List<T>> binary) {
        super(binary, Long.MAX_VALUE, ORDERED);
    }


    @Override
    protected Optional<T> getNext() {
        if (iterator.hasNext()) {
            return Optional.of(iterator.next());
        }
        if (deque.isEmpty()) return Optional.empty();
        while (!iterator.hasNext()) {
            if (deque.isEmpty()) break;
            Trees.SizedBinary<List<T>> binary = deque.pop();
            switch (binary) {
                case Trees.Leaf<List<T>> leaf -> {
                    iterator = leaf.value().iterator();
                }
                case Trees.SizedBinary.Branch<List<T>> branch -> {
                    deque.push(branch.right());
                    deque.push(branch.left());
                }
            }
        }
        return getNext();
    }



}