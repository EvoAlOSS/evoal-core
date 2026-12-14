package de.evoal.optimisation.api.builder;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;

import lombok.NonNull;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.ecore.models.EcoreModels;

/**
 * The limits for the nesting of the types of a model ({@code 'nesting-limits'} of a
 *   {@code 'tree-method'} and of {@code 'maximum-nesting'}). The nesting of an object is the number
 *   of objects of the named type on the path from the root of its model to the object, both
 *   included. The objects need not follow each other directly. Logic has the same measure for its
 *   operators, e.g. the temporal height of a formula (Demri and Schnoebelen 2002).
 * <p>
 * A limit names a class or one of its supertypes as the memory model names it
 *   ({@link EcoreModels#typeNameOf}). An object counts for a limit if its class is the named type or
 *   a subtype of it. The limits are independent of each other, and an object can count for several.
 *   A limit of 0 excludes the type.
 * <p>
 * What the limits leave at a place of a model is a list with one number per limit, in the order of
 *   the limits: the limit minus the counted objects above the place. A negative number means that
 *   the objects above exceed the limit.
 */
public final class NestingLimits {
    /**
     * No limits.
     */
    public static final NestingLimits NONE = new NestingLimits(Map.of(), List.of());

    /**
     * How often an object of a class counts for every limit (0 or 1), computed when first needed.
     */
    private final Map<EClass, List<Integer>> counts = new ConcurrentHashMap<>();

    /**
     * The names that the configuration gives more than once.
     */
    private final List<String> duplicates;

    /**
     * The limit per name, in the order of the configuration.
     */
    private final Map<String, Integer> limits;

    private NestingLimits(final Map<String, Integer> limits, final List<String> duplicates) {
        this.limits = Collections.unmodifiableMap(limits);
        this.duplicates = List.copyOf(duplicates);
    }

    /**
     * Raises the largest nesting per limit to the one in the tree of the object.
     */
    private void collectNesting(final EObject object, final int[] above, final int[] largest) {
        final EClass eClass = object.eClass();
        final List<Integer> countsOfClass = countsOf(eClass);
        final int[] nesting = above.clone();
        for(int i = 0; i < nesting.length; i++) {
            nesting[i] += countsOfClass.get(i);
            largest[i] = Math.max(largest[i], nesting[i]);
        }

        for(final EObject child : object.eContents()) {
            collectNesting(child, nesting, largest);
        }
    }

    private List<Integer> computeCounts(final EClass eClass) {
        final Set<String> names = typeNamesOf(eClass);

        return limits.keySet()
                     .stream()
                     .map(name -> names.contains(name) ? 1 : 0)
                     .toList();
    }

    /**
     * @param eClass A concrete class of a model.
     * @return Per limit 1 if an object of the class counts for it, else 0.
     */
    List<Integer> countsOf(final @NonNull EClass eClass) {
        return counts.computeIfAbsent(eClass, this::computeCounts);
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof NestingLimits otherLimits
               && limits.equals(otherLimits.limits)
               && duplicates.equals(otherLimits.duplicates);
    }

    /**
     * @param root The root of a model.
     * @return The first limit, in the order of the configuration, that the model exceeds, with the
     *   largest nesting of its type in the model. Empty if the model keeps all limits.
     */
    public Optional<Excess> excessOf(final @NonNull EObject root) {
        final int numberOfLimits = limits.size();
        final int[] aboveRoot = new int[numberOfLimits];
        final int[] largest = new int[numberOfLimits];
        collectNesting(root, aboveRoot, largest);

        final List<String> names = names();

        return IntStream.range(0, numberOfLimits)
                        .mapToObj(i -> excessOf(names, largest, i))
                        .filter(excess -> excess.nesting() > excess.limit())
                        .findFirst();
    }

    private Excess excessOf(final List<String> names, final int[] largest, final int index) {
        final String name = names.get(index);
        final int nesting = largest[index];
        final int limit = limits.get(name);

        return new Excess(name, nesting, limit);
    }

    @Override
    public int hashCode() {
        return 31 * limits.hashCode() + duplicates.hashCode();
    }

    /**
     * @return {@code true} if no limit is configured.
     */
    public boolean isEmpty() {
        return limits.isEmpty();
    }

    /**
     * @return {@code true} if the objects exceed a limit, i.e. less than nothing is left of it.
     */
    static boolean isExceeded(final @NonNull List<Integer> left) {
        return left.stream()
                   .anyMatch(number -> number < 0);
    }

    /**
     * @param object The root of a tree in a model.
     * @param left What the limits leave at the place of the object.
     * @return {@code true} if the tree keeps the limits at its place.
     */
    boolean isKeptBy(final @NonNull EObject object, final @NonNull List<Integer> left) {
        final EClass eClass = object.eClass();
        final List<Integer> leftInside = leftInside(left, eClass);
        if(isExceeded(leftInside)) {
            return false;
        }

        return object.eContents()
                     .stream()
                     .allMatch(child -> isKeptBy(child, leftInside));
    }

    /**
     * @param container The object of a model that contains the place, {@code null} for the place of
     *   the root.
     * @param root The root of the model.
     * @return What the limits leave for the contents of the object.
     * @throws IllegalArgumentException if the object does not belong to the tree of the root.
     */
    List<Integer> leftBelow(final EObject container, final @NonNull EObject root) {
        List<Integer> left = limits();
        if(container == null) {
            return left;
        }

        final int depth = ModelTrees.depthOf(container, root);
        EObject current = container;
        for(int i = 0; i <= depth; i++) {
            final EClass eClass = current.eClass();
            left = leftInside(left, eClass);
            current = current.eContainer();
        }

        return left;
    }

    /**
     * @param left What the limits leave at a place.
     * @param eClass The class of the object at the place.
     * @return What the limits leave for the contents of the object.
     */
    List<Integer> leftInside(final @NonNull List<Integer> left, final @NonNull EClass eClass) {
        final List<Integer> countsOfClass = countsOf(eClass);

        return minus(left, countsOfClass);
    }

    /**
     * @return The limits, in the order of the configuration.
     */
    public List<Integer> limits() {
        final Collection<Integer> values = limits.values();

        return List.copyOf(values);
    }

    /**
     * @return The differences of the numbers.
     */
    static List<Integer> minus(final @NonNull List<Integer> left, final @NonNull List<Integer> used) {
        final int numberOfLimits = left.size();

        return IntStream.range(0, numberOfLimits)
                        .mapToObj(i -> left.get(i) - used.get(i))
                        .toList();
    }

    /**
     * @return The names of the limited types, in the order of the configuration.
     */
    public List<String> names() {
        final Set<String> names = limits.keySet();

        return List.copyOf(names);
    }

    /**
     * @param names The configured names, in their order.
     * @param limits The configured limits, one per name.
     * @return The limits. A name given more than once keeps its first limit and is reported by
     *   {@link #problems}.
     */
    public static NestingLimits of(final @NonNull List<String> names, final @NonNull List<Integer> limits) {
        if(names.size() != limits.size()) {
            throw new IllegalArgumentException("Every subtype needs one limit.");
        }

        final Map<String, Integer> byName = new LinkedHashMap<>();
        final Set<String> duplicates = new LinkedHashSet<>();
        for(int i = 0; i < names.size(); i++) {
            final String name = names.get(i);
            final Integer limit = limits.get(i);
            final Integer previous = byName.putIfAbsent(name, limit);
            if(previous != null) {
                duplicates.add(name);
            }
        }

        final List<String> duplicateNames = new ArrayList<>(duplicates);

        return new NestingLimits(byName, duplicateNames);
    }

    /**
     * @param types The tables of the models without weights.
     * @return The problems of the names for the models: a name that is no class or supertype of a
     *   class of the models, a name given more than once.
     */
    public List<String> problems(final @NonNull ModelTypes types) {
        if(isEmpty()) {
            return List.of();
        }

        final List<String> problems = new ArrayList<>();
        final Set<String> known = types.typeNames();
        limits.keySet()
              .stream()
              .filter(name -> !known.contains(name))
              .map(name -> "'nesting-limits' names '" + name
                           + "', which is no class of the models and no supertype of one")
              .forEach(problems::add);
        duplicates.stream()
                  .map(name -> "'nesting-limits' names '" + name + "' more than once")
                  .forEach(problems::add);

        return problems;
    }

    @Override
    public String toString() {
        return "nesting-limits " + limits;
    }

    /**
     * @return The names of the class and its supertypes, as the memory model writes them.
     */
    static Set<String> typeNamesOf(final @NonNull EClass eClass) {
        final Set<String> names = new LinkedHashSet<>();
        final String name = EcoreModels.typeNameOf(eClass);
        names.add(name);
        eClass.getEAllSuperTypes()
              .stream()
              .map(EcoreModels::typeNameOf)
              .forEach(names::add);

        return names;
    }

    /**
     * A limit that a model exceeds.
     *
     * @param type The name of the limited type.
     * @param nesting The largest nesting of the type in the model.
     * @param limit The limit.
     */
    public record Excess(@NonNull String type, int nesting, int limit) {
    }
}
