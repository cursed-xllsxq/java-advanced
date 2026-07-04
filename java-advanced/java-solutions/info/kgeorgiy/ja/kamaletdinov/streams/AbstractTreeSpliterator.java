package info.kgeorgiy.ja.kamaletdinov.streams;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.Spliterators;
import java.util.function.Consumer;

public abstract class AbstractTreeSpliterator<D, T> extends Spliterators.AbstractSpliterator<T> {

    protected Deque<D> deque = new ArrayDeque<>();

    protected AbstractTreeSpliterator(D node, long est, int additionalCharacteristics) {
        super(est, additionalCharacteristics);
        deque.push(node);
    }


    // :NOTE: Spliterators.AbstractSpliterator
    @Override
    public boolean tryAdvance(Consumer<? super T> action) {
        Optional<T> el = getNext();
        if (el.isPresent()) {
            action.accept(el.get());
            return true;
        }
        return false;
    }


    protected abstract Optional<T> getNext();
}
