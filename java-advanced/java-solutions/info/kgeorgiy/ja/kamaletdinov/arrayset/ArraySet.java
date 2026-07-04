package info.kgeorgiy.ja.kamaletdinov.arrayset;


import java.util.*;

public class ArraySet<E> extends AbstractSet<E> implements NavigableSet<E>, List<E> {

    private final List<E> list;
    private final Comparator<? super E> comparator;

    public ArraySet() {
        this(Collections.emptyList());
    }

    private ArraySet(Comparator<? super E> comparator, List<E> list) {
        this.list = list;
        this.comparator = comparator;
    }

    public ArraySet(Collection<? extends E> collection, Comparator<? super E> comparator) {

        this.comparator = comparator;
        TreeSet<E> treeSet = new TreeSet<>(comparator);
        treeSet.addAll(collection);
        ArrayList<E> list = new ArrayList<>(treeSet);

        this.list = Collections.unmodifiableList(list);
    }

    public ArraySet(Collection<? extends E> collection) {
        this(collection, null);
    }

    public ArraySet(SortedSet<E> sortedSet) {
        List<E> list = new ArrayList<>(sortedSet.size());
        list.addAll(sortedSet);
        this.list = Collections.unmodifiableList(list);
        this.comparator = sortedSet.comparator();

    }

//    private final Comparator<Object> DEFAULT_ORDER = new Comparator<Object>() {
//        @Override
//        public int compare(Object o1, Object o2) {
//            return Collections.reverseOrder().reversed().compare(o1, o2);
//        }
//    };

    @SuppressWarnings("unchecked")
    private int compare(E e1, E e2) {
        return comparator != null ? comparator.compare(e1, e2) : ((Comparable<? super E>) (e1)).compareTo(e2);
    }

    @Override
    public E lower(E e) {
        int index = greater(e, true) - 1;
        return index >= 0 ? list.get(index) : null;

    }

    @Override
    public E floor(E e) {
        int index = greater(e, false) - 1;
        return index >= 0 ? list.get(index) : null;
    }

    @Override
    public E ceiling(E e) {
        int index = greater(e, true);
        return index < list.size() ? list.get(index) : null;
    }

    @Override
    public E higher(E e) {
        int index = greater(e, false);
        return index < list.size() ? list.get(index) : null;
    }


    @Override
    public E pollFirst() {
        throw new UnsupportedOperationException();
    }

    @Override
    public E pollLast() {
        throw new UnsupportedOperationException();
    }

    @Override
    public int size() {
        return list.size();
    }


    @Override
    public boolean contains(Object o) {
        return indexOf(o) >= 0;
    }


    @Override
    public Iterator<E> iterator() {
        return list.iterator();
    }


    @Override
    public boolean addAll(int index, Collection<? extends E> c) {
        throw new UnsupportedOperationException();
    }


    @Override
    public E get(int index) {
        return list.get(index);
    }

    @Override
    public E set(int index, E element) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void add(int index, E element) {
        throw new UnsupportedOperationException();
    }

    @Override
    public E remove(int index) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int lastIndexOf(Object o) {
        return indexOf(o);
    }

    @Override
    public int indexOf(Object o) {
        int index = getBinarySearch(o);
        return index >= 0 ? index : -1;
    }

    private int greater(E e, boolean equal) {
        int index = getBinarySearch(e);
        if (index < 0) {
            index = -index - 1;
            return index;
        }
        return (equal ? index : index + 1);
    }


    @SuppressWarnings("unchecked")
    private int getBinarySearch(Object e) {
        return Collections.binarySearch(list, (E) e, comparator);
    }

    @Override
    public ListIterator<E> listIterator() {
        return list.listIterator();
    }

    @Override
    public ListIterator<E> listIterator(int index) {
        return list.listIterator(index);
    }

    @Override
    public List<E> subList(int fromIndex, int toIndex) {
        return list.subList(fromIndex, toIndex);
    }

    @Override
    public NavigableSet<E> descendingSet() {
        return new ArraySet<>(Collections.reverseOrder(comparator), list.reversed());
    }

    @Override
    public Iterator<E> descendingIterator() {
        return descendingSet().iterator();
    }

    @Override
    public NavigableSet<E> subSet(E fromElement, boolean fromInclusive,
                                  E toElement, boolean toInclusive) {
        if (compare(fromElement, toElement) > 0) {
            throw new IllegalArgumentException("fromElement > toElement");
        }

        return tailSet(fromElement, fromInclusive).headSet(toElement, toInclusive);
    }

    @Override
    public NavigableSet<E> headSet(E toElement, boolean inclusive) {
        if (isEmpty()) {
            return emptySubSet();
        }
        int idx = greater(toElement, !inclusive);
        idx = Math.max(0, Math.min(idx, size()));
        return new ArraySet<>(comparator, list.subList(0, idx));
    }

    @Override
    public NavigableSet<E> tailSet(E fromElement, boolean inclusive) {
        if (isEmpty()) {
            return emptySubSet();
        }
        int idx = greater(fromElement, inclusive);
        idx = Math.max(0, Math.min(idx, size()));
        return new ArraySet<>(comparator, list.subList(idx, size()));
    }

    private NavigableSet<E> emptySubSet() {
        return new ArraySet<>(list.subList(0, 0), comparator);
    }

    @Override
    public Comparator<? super E> comparator() {
        return comparator;
    }

    @Override
    public NavigableSet<E> subSet(E fromElement, E toElement) {
        return subSet(fromElement, true, toElement, false);
    }

    @Override
    public NavigableSet<E> headSet(E toElement) {
        return headSet(toElement, false);
    }

    @Override
    public NavigableSet<E> tailSet(E fromElement) {
        return tailSet(fromElement, true);
    }

    @Override
    public E removeFirst() {
        throw new UnsupportedOperationException();
    }

    @Override
    public E removeLast() {
        throw new UnsupportedOperationException();
    }

    @Override
    public ArraySet<E> reversed() {
        return (ArraySet<E>) descendingSet();
    }


    @Override
    public E first() {
        return list.getFirst();
    }

    @Override
    public E last() {
        return list.getLast();
    }

    @Override
    public Spliterator<E> spliterator() {
        return NavigableSet.super.spliterator();
    }

    @Override
    public void addFirst(E e) {
        NavigableSet.super.addFirst(e);
    }

    @Override
    public void addLast(E e) {
        throw new UnsupportedOperationException();
    }

    @Override
    public E getFirst() {
        return list.getFirst();
    }

    @Override
    public E getLast() {
        return list.getLast();
    }


}




