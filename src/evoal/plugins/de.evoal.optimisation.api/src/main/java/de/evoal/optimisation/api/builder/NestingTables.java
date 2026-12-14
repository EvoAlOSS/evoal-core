package de.evoal.optimisation.api.builder;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;

/**
 * The tables of the places of a model under {@link NestingLimits}, one {@link ModelTypes} per
 *   combination of what is left of the limits. An object that counts for a limit leaves one object
 *   less for its contents, so the tables of a place only need tables with less left, which are built
 *   first.
 * <p>
 * The number of combinations is a product over the limits, so the tables are built when a place asks
 *   for them. The contents of an object often need no tables of their own: the minimal depth and size of
 *   a type only fall and its maximal depth only grows with what is left. If a type has the same depths
 *   and sizes without limits and where nothing is left, it has them at every place. This holds for the
 *   functions of genetic programming if a terminal and a function count for no limit. Otherwise, the
 *   tables of a place need those of all combinations below it.
 * <p>
 * What is left is capped, so that a large limit does not need many tables. The cap of a limit is the
 *   number of concrete classes that count for it plus the largest depth limit of the method, and
 *   changes no result:
 * <ul>
 *   <li>A tree of minimal depth or size never needs the same class twice on a path, since the lower
 *     object could take the place of the upper one. So it has at most as many counted objects on a
 *     path as there are counted classes.</li>
 *   <li>At a place with the depth {@code d}, the builder asks for the maximal depth of a class only up
 *     to the depth limit {@code D}. The path down to it has at most {@code D - d} objects above the
 *     last one, and the rest of the tree is completed by minimal trees. At most {@code d} objects
 *     above the place have been subtracted from the cap, so enough is left.</li>
 * </ul>
 * The counted objects above a place of an existing model are always subtracted from the limit itself,
 *   not from the cap.
 */
final class NestingTables {
    /**
     * The tables without limits.
     */
    private final ModelTypes base;

    /**
     * The largest number that is distinguished per limit.
     */
    private final List<Integer> caps;

    /**
     * The different counts of the classes that count for a limit.
     */
    private final Set<List<Integer>> counts;

    /**
     * The counts of the classes whose contents need tables of their own before the tables of a place can
     *   be built.
     */
    private final Set<List<Integer>> countsOfUnsettledClasses;

    /**
     * The limits.
     */
    private final NestingLimits limits;

    /**
     * The tables of a place where nothing is left of any limit.
     */
    private final ModelTypes nothingLeft;

    /**
     * The types with the same minimal depth, minimal size and maximal depth at every place.
     */
    private final Set<EClass> settledTypes;

    /**
     * The tables per what is left.
     */
    private final Map<List<Integer>, ModelTypes> tables = new HashMap<>();

    /**
     * @param base The tables without limits.
     * @param limits The limits.
     * @param largestDepthLimit The largest depth limit of the method, 0 if only the minimal depths and
     *   sizes are needed.
     */
    NestingTables(final ModelTypes base, final NestingLimits limits, final int largestDepthLimit) {
        this.base = base;
        this.limits = limits;

        final List<List<Integer>> countsOfClasses = base.classes()
                                                        .stream()
                                                        .map(limits::countsOf)
                                                        .filter(NestingTables::countsForALimit)
                                                        .toList();
        this.counts = new LinkedHashSet<>(countsOfClasses);

        final int numberOfLimits = limits.limits().size();
        this.caps = IntStream.range(0, numberOfLimits)
                             .mapToObj(i -> capOf(i, countsOfClasses, largestDepthLimit))
                             .toList();

        final List<Integer> nothing = Collections.nCopies(numberOfLimits, 0);
        this.nothingLeft = new ModelTypes(base, this, nothing);
        tables.put(nothing, nothingLeft);
        this.settledTypes = base.containedTypes()
                                .stream()
                                .filter(type -> base.hasSameBounds(type, nothingLeft))
                                .collect(Collectors.toSet());
        this.countsOfUnsettledClasses = base.classes()
                                            .stream()
                                            .filter(this::hasUnsettledContents)
                                            .map(limits::countsOf)
                                            .filter(NestingTables::countsForALimit)
                                            .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * @param container The object of a model that contains the place, {@code null} for the place of
     *   the root.
     * @param root The root of the model.
     * @return The tables of the place. If the objects above already exceed a limit, nothing is left of
     *   it, so the place can only hold trees that do not count for it.
     */
    ModelTypes below(final EObject container, final EObject root) {
        final List<Integer> left = limits.leftBelow(container, root);

        return tablesFor(left);
    }

    /**
     * The tables that give the minimal depth, the minimal size and the maximal depth of a type inside an
     *   object, which can be other tables than those of its contents.
     *
     * @param place The tables of the place of the object, possibly still under construction.
     * @param left What is left at the place.
     * @param eClass The class of the object.
     * @param type The type of a containment of the class.
     * @return Tables with the depths and sizes of the type inside the object.
     */
    ModelTypes boundsInside(final ModelTypes place, final List<Integer> left, final EClass eClass,
                            final EClass type) {
        final List<Integer> countsOfClass = limits.countsOf(eClass);
        if(countsForALimit(countsOfClass) && settledTypes.contains(type)) {
            return nothingLeft;
        }

        return inside(place, left, eClass);
    }

    private static int capOf(final int limit, final List<List<Integer>> countsOfClasses,
                             final int largestDepthLimit) {
        final long numberOfClasses = countsOfClasses.stream()
                                                    .filter(countsOfClass -> countsOfClass.get(limit) > 0)
                                                    .count();
        final long cap = numberOfClasses + largestDepthLimit;

        return (int) Math.min(Integer.MAX_VALUE, cap);
    }

    private List<Integer> capped(final List<Integer> left) {
        final int numberOfLimits = left.size();

        return IntStream.range(0, numberOfLimits)
                        .mapToObj(i -> capped(left, i))
                        .toList();
    }

    private int capped(final List<Integer> left, final int limit) {
        final int number = left.get(limit);
        final int cap = caps.get(limit);

        return Math.clamp(number, 0, cap);
    }

    /**
     * @return {@code true} if a class of the models counts for a limit.
     */
    boolean countAnyClass() {
        return !counts.isEmpty();
    }

    private static boolean countsForALimit(final List<Integer> countsOfClass) {
        return countsOfClass.stream()
                            .anyMatch(count -> count > 0);
    }

    /**
     * @return {@code true} if an object of the class exceeds a limit at a place.
     */
    boolean exceeds(final List<Integer> left, final EClass eClass) {
        final List<Integer> leftInside = limits.leftInside(left, eClass);

        return NestingLimits.isExceeded(leftInside);
    }

    private boolean hasUnsettledContents(final EClass eClass) {
        return ModelTypes.containedTypesOf(eClass)
                         .stream()
                         .anyMatch(type -> !settledTypes.contains(type));
    }

    /**
     * @param place The tables of the place of an object, possibly still under construction.
     * @param left What is left at the place.
     * @param eClass The class of the object.
     * @return The tables for the contents of the object, the same tables if the object counts for no
     *   limit.
     */
    ModelTypes inside(final ModelTypes place, final List<Integer> left, final EClass eClass) {
        final List<Integer> countsOfClass = limits.countsOf(eClass);
        if(!countsForALimit(countsOfClass)) {
            return place;
        }

        final List<Integer> leftInside = limits.leftInside(left, eClass);
        if(NestingLimits.isExceeded(leftInside)) {
            final String name = eClass.getName();

            throw new IllegalArgumentException("An object of " + name + " exceeds its nesting limit.");
        }

        return tablesFor(leftInside);
    }

    /**
     * @return What is left at the place and at all places below it whose tables it needs, as far as it
     *   has no tables yet, the smallest numbers first.
     */
    private List<List<Integer>> missingFrom(final List<Integer> left) {
        final Deque<List<Integer>> open = new ArrayDeque<>();
        final Set<List<Integer>> missing = new LinkedHashSet<>();
        open.add(left);

        while(!open.isEmpty()) {
            final List<Integer> next = open.removeFirst();
            if(tables.containsKey(next) || !missing.add(next)) {
                continue;
            }

            countsOfUnsettledClasses.stream()
                                    .map(countsOfClass -> NestingLimits.minus(next, countsOfClass))
                                    .filter(inside -> !NestingLimits.isExceeded(inside))
                                    .forEach(open::add);
        }

        final List<List<Integer>> ordered = new ArrayList<>(missing);
        ordered.sort(Comparator.comparingLong(NestingTables::sumOf));

        return ordered;
    }

    /**
     * Only for the tests of the number of tables, which nothing else shows.
     *
     * @return The number of tables built so far.
     */
    synchronized int numberOfTables() {
        return tables.size();
    }

    /**
     * @return The tables of all places that the limits allow, whatever the objects above them are. The
     *   objects above a place are subtracted from a limit and not from its cap. So a limit above its cap
     *   can stay at the cap while the others fall.
     */
    List<ModelTypes> places() {
        final List<Integer> limitsOfRoot = limits.limits();
        final List<Integer> left = capped(limitsOfRoot);
        final Deque<List<Integer>> open = new ArrayDeque<>();
        final Set<List<Integer>> found = new LinkedHashSet<>();
        open.add(left);

        while(!open.isEmpty()) {
            final List<Integer> next = open.removeFirst();
            if(!found.add(next)) {
                continue;
            }

            counts.stream()
                  .map(countsOfClass -> NestingLimits.minus(next, countsOfClass))
                  .filter(inside -> !NestingLimits.isExceeded(inside))
                  .flatMap(inside -> withLimitsAtTheirCaps(next, inside))
                  .forEach(open::add);
        }

        return found.stream()
                    .map(this::tablesFor)
                    .toList();
    }

    /**
     * @return The tables of the place of the root.
     */
    ModelTypes root() {
        final List<Integer> left = limits.limits();

        return tablesFor(left);
    }

    private static long sumOf(final List<Integer> left) {
        return left.stream()
                   .collect(Collectors.summingLong(Integer::longValue));
    }

    private synchronized ModelTypes tablesFor(final List<Integer> left) {
        final List<Integer> capped = capped(left);
        final ModelTypes known = tables.get(capped);
        if(known != null) {
            return known;
        }

        for(final List<Integer> missing : missingFrom(capped)) {
            final ModelTypes built = new ModelTypes(base, this, missing);
            tables.put(missing, built);
        }

        return tables.get(capped);
    }

    private static Stream<List<Integer>> withAndWithout(final List<Integer> numbers, final int index,
                                                        final int number) {
        final List<Integer> changed = new ArrayList<>(numbers);
        changed.set(index, number);

        return Stream.of(numbers, changed);
    }

    /**
     * @param left What is left at a place, at most the caps.
     * @param inside What is left inside an object at the place.
     * @return What can be left inside the object: every number that the object lowered from the cap can
     *   also stay there if the limit is larger than its cap.
     */
    private Stream<List<Integer>> withLimitsAtTheirCaps(final List<Integer> left, final List<Integer> inside) {
        final List<Integer> limitsOfRoot = limits.limits();

        Stream<List<Integer>> results = Stream.of(inside);
        for(int i = 0; i < left.size(); i++) {
            final int index = i;
            final int cap = caps.get(i);
            final boolean canStay = left.get(i) == cap && inside.get(i) < cap && limitsOfRoot.get(i) > cap;
            if(canStay) {
                results = results.flatMap(numbers -> withAndWithout(numbers, index, cap));
            }
        }

        return results;
    }
}
