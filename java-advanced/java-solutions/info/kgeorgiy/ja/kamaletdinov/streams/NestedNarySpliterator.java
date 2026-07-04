package info.kgeorgiy.ja.kamaletdinov.streams;

import info.kgeorgiy.java.advanced.streams.Trees;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;

public class NestedNarySpliterator<T> extends AbstractTreeSpliterator<Trees.Nary<List<T>>, T> {

    Iterator<T> iterator = Collections.emptyIterator();

    public NestedNarySpliterator(Trees.Nary<List<T>> nary) {
        super(nary, Long.MAX_VALUE, ORDERED);
    }


    @Override
    protected Optional<T> getNext() {
        if (iterator.hasNext()) return Optional.of(iterator.next());
        if (deque.isEmpty()) return Optional.empty();
        while (!iterator.hasNext()) {
            if (deque.isEmpty()) break;
            Trees.Nary<List<T>> binary = deque.pop();
            switch (binary) {
                case Trees.Leaf<List<T>> leaf -> {
                    iterator = leaf.value().iterator();
                }
                case Trees.Nary.Node<List<T>> node -> {
                    for (Trees.Nary<List<T>> el : node.children().reversed()) {
                        deque.push(el);
                    }
                }
            }
        }
        return getNext();
    }


}