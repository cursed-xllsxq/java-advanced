package info.kgeorgiy.ja.kamaletdinov.student;

import info.kgeorgiy.java.advanced.student.AdvancedQuery;
import info.kgeorgiy.java.advanced.student.Group;
import info.kgeorgiy.java.advanced.student.GroupName;
import info.kgeorgiy.java.advanced.student.Student;

import java.util.*;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class StudentDB implements AdvancedQuery {
    public static final Comparator<Map.Entry<GroupName, Long>> GROUP_COUNT_COMPARATOR = Comparator.comparing(Map.Entry<GroupName, Long>::getValue).thenComparing(Map.Entry::getKey);
    public static final Comparator<Map.Entry<GroupName, Set<String>>> GROUP_FIRST_NAME_COMPARATOR = Comparator.comparing((Map.Entry<GroupName, Set<String>> e) -> e.getValue().size()).thenComparing(Map.Entry::getKey, Comparator.reverseOrder());
    public static final Comparator<Map.Entry<GroupName, Long>> MAX_GROUP_COMPARATOR = Comparator.comparing(Map.Entry<GroupName, Long>::getValue).thenComparing(Map.Entry::getKey, Comparator.reverseOrder());


    private static final Comparator<Student> COMPARATOR_BY_NAME = Comparator.comparing(Student::lastName, Comparator.reverseOrder()).thenComparing(Student::firstName, Comparator.reverseOrder()).thenComparing(Comparator.naturalOrder());


    @Override
    public List<Group> getGroupsByName(Collection<Student> collection) {
        return getGroupsSortedByComparator(collection, COMPARATOR_BY_NAME);
    }

    private static List<Group> getGroupsSortedByComparator(Collection<Student> collection, Comparator<Student> comparator) {
        return collection.stream().collect(Collectors.groupingBy(Student::groupName, TreeMap::new, Collectors.toList())).entrySet().stream().map(elem -> new Group(elem.getKey(), elem.getValue().stream().sorted(comparator).toList())).collect(Collectors.toList());
    }

    @Override
    public List<Group> getGroupsById(Collection<Student> collection) {
        return getGroupsSortedByComparator(collection, Comparator.naturalOrder());
    }

    @Override
    public GroupName getLargestGroup(Collection<Student> collection) {
        return collection.stream().collect(Collectors.groupingBy(Student::groupName, Collectors.counting())).entrySet().stream().max(GROUP_COUNT_COMPARATOR).map(Map.Entry::getKey).orElse(null);
    }

    @Override
    public GroupName getLargestGroupFirstName(Collection<Student> collection) {
        return getMaxGroup(collection, GROUP_FIRST_NAME_COMPARATOR);
    }

    private static GroupName getMaxGroup(Collection<Student> collection, Comparator<Map.Entry<GroupName, Set<String>>> comparator) {
        return collection.stream().collect(Collectors.groupingBy(Student::groupName, Collectors.mapping(Student::firstName, Collectors.toSet()))).entrySet().stream().max(comparator).map(Map.Entry::getKey).orElse(null);
    }


    @Override
    public List<String> getFirstNames(List<Student> list) {
        return getMapped(list, Student::firstName);
    }

    private static <Y> List<Y> getMapped(List<Student> list, Function<Student, Y> mapper) {
        return list.stream().map(mapper).collect(Collectors.toList());
    }

    @Override
    public List<String> getLastNames(List<Student> list) {
        return getMapped(list, Student::lastName);
    }

    @Override
    public List<GroupName> getGroupNames(List<Student> list) {
        return getMapped(list, Student::groupName);
    }

    @Override
    public List<String> getFullNames(List<Student> list) {
        return getMapped(list, s -> s.firstName() + " " + s.lastName());
    }

    @Override
    public Set<String> getDistinctFirstNames(List<Student> list) {
        return list.stream().map(Student::firstName).sorted().collect(Collectors.toCollection(LinkedHashSet::new));
    }

    @Override
    public String getMaxStudentFirstName(List<Student> list) {
        return list.stream().max(Comparator.naturalOrder()).map(Student::firstName).orElse("");
    }

    @Override
    public List<Student> sortStudentsById(Collection<Student> collection) {
        return sortStudentsByComparator(collection, Comparator.naturalOrder()).collect(Collectors.toList());
    }

    @Override
    public List<Student> sortStudentsByName(Collection<Student> collection) {
        return sortStudentsByNameStream(collection).collect(Collectors.toList());
    }

    private Stream<Student> sortStudentsByNameStream(Collection<Student> collection) {
        return sortStudentsByComparator(collection, COMPARATOR_BY_NAME);
    }


    private Stream<Student> sortStudentsByComparator(Collection<Student> collection, Comparator<Student> comparator) {
        return collection.stream().sorted(comparator);
    }

    @Override
    public List<Student> findStudentsByFirstName(Collection<Student> collection, String s) {
        return findStudentsOrderedByName(collection, student -> student.firstName().equals(s));
    }

    @Override
    public List<Student> findStudentsByLastName(Collection<Student> collection, String s) {
        return findStudentsOrderedByName(collection, (student) -> student.lastName().equals(s));
    }

    @Override
    public List<Student> findStudentsByGroup(Collection<Student> collection, GroupName groupName) {
        return findStudentsOrderedByName(collection, s -> s.groupName().equals(groupName));
    }

    private List<Student> findStudentsOrderedByName(Collection<Student> collection, Predicate<Student> predicate) {
        return sortStudentsByNameStream(collection).filter(predicate).collect(Collectors.toList());
    }

    @Override
    public Map<String, String> findStudentNamesByGroup(Collection<Student> collection, GroupName groupName) {
        return collection.stream().filter(s -> s.groupName().equals(groupName)).collect(Collectors.toMap(Student::lastName, Student::firstName, BinaryOperator.minBy(String::compareTo)));
    }

    @Override
    public GroupName getMaxGroup(Collection<Student> collection, String s) {
        return collection.stream().filter(student -> student.firstName().equals(s)).collect(Collectors.groupingBy(Student::groupName, Collectors.counting())).entrySet().stream().max(MAX_GROUP_COMPARATOR).map(Map.Entry::getKey).orElse(null);
    }

    @Override
    public List<String> getFirstNames(Collection<Student> collection, int[] ints) {
        return getInfoFirst(collection, ints, Student::firstName);

    }

    private static <Y> List<Y> getInfoFirst(Collection<Student> collection, int[] ints, Function<Student, Y> mapper) {
        return getList(ints, mapper, collection.stream().collect(Collectors.toMap(Student::id, Function.identity())));

    }

    private static <Y> List<Y> getList(int[] ints, Function<Student, Y> mapper, Map<Integer, Student> map) {
        return Arrays.stream(ints).mapToObj(map::get).map(mapper).toList();
    }


    @Override
    public List<String> getLastNames(Collection<Student> collection, int[] ints) {
        return getInfoFirst(collection, ints, Student::lastName);
    }

    @Override
    public List<GroupName> getGroupNames(Collection<Student> collection, int[] ints) {
        return getInfoFirst(collection, ints, Student::groupName);
    }

    @Override
    public List<String> getFullNames(Collection<Student> collection, int[] ints) {
        return getInfoFirst(collection, ints, (student) -> student.firstName() + " " + student.lastName());
    }

}
