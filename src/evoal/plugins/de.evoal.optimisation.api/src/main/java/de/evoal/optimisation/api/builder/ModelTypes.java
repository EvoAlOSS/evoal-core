package de.evoal.optimisation.api.builder;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.ETypedElement;

import de.evoal.core.api.dynamic.DynamicArrays;

/**
 * The tables the random builder of model candidates works with, computed once for the types of
 *   a search space: the concrete subtypes of every type that occurs in a model, and per concrete
 *   class
 * <ul>
 *   <li>the minimal depth of a tree with an object of the class as root, i.e. the depth its
 *     required containments (at least one element) need,</li>
 *   <li>the minimal size of such a tree (number of objects), and</li>
 *   <li>the maximal depth such a tree can reach, {@link #UNBOUNDED} for recursive classes.</li>
 * </ul>
 * The minima are computed as fixpoints over the required containments. A class whose required
 *   containments never end (e.g. an expression that needs another expression without an
 *   alternative) has no finite minimal depth and cannot be built.
 * <p>
 * The tables also collect the problems that keep a model from being built (see
 *   {@link #problems()}): attributes whose values cannot be drawn (also a string attribute
 *   marked with {@code @AttributeName} that gets no names in the run, and a marked attribute
 *   that is no string, see {@link ValueDrawer#problemOf}), multi-valued features without upper
 *   bound, multi-dimensional arrays, non-containment references, abstract types without
 *   concrete subtype and classes that cannot terminate.
 * <p>
 * {@link #withWeights} gives the tables without the classes that the {@link SubtypeWeights}
 *   exclude, so the minimal depths and sizes only count the classes a builder may create.
 *   {@link #defaultWeightOf} gives the weight of a class that the weights do not name.
 */
public final class ModelTypes {
    /**
     * The depth or size of a tree that is not bounded (or not reachable).
     */
    public static final int UNBOUNDED = Integer.MAX_VALUE;

    /**
     * The weight of a class that is not weighted by its names.
     */
    private static final double DEFAULT_WEIGHT = 1.0;

    /**
     * The size of a tree that cannot be built: large enough to never fit a budget, small enough
     *   to be added without overflow.
     */
    private static final long UNBOUNDED_SIZE = Long.MAX_VALUE / 4;

    /**
     * The concrete classes of a model, in the order they were found.
     */
    private final Set<EClass> classes = new LinkedHashSet<>();

    /**
     * The maximal depth of a tree per concrete class.
     */
    private final Map<EClass, Integer> maximumDepths = new HashMap<>();

    /**
     * The default weight per concrete class, computed when first needed.
     */
    private final Map<EClass, Double> defaultWeights = new ConcurrentHashMap<>();

    /**
     * The minimal depth of a tree per concrete class.
     */
    private final Map<EClass, Integer> minimumDepths = new HashMap<>();

    /**
     * The minimal size of a tree per concrete class.
     */
    private final Map<EClass, Long> minimumSizes = new HashMap<>();

    /**
     * The problems found, in the order they were found.
     */
    private final Set<String> problems = new LinkedHashSet<>();

    /**
     * The types of the roots of the models.
     */
    private final List<EClass> roots;

    /**
     * Answers which subtypes a type has and which features are optional.
     */
    private final ModelTypeSource source;

    /**
     * The concrete subtypes per type.
     */
    private final Map<EClass, List<EClass>> subtypes = new LinkedHashMap<>();

    /**
     * Checks the values of the attributes.
     */
    private final ValueDrawer values;

    /**
     * The tables per weights that exclude classes, computed when first needed.
     */
    private final Map<SubtypeWeights, ModelTypes> weighted = new ConcurrentHashMap<>();

    /**
     * Computes the tables for the models whose roots have the given types.
     *
     * @param source Answers which subtypes a type has and which features are optional.
     * @param values Checks the values of the attributes.
     * @param roots The types of the roots of the models.
     */
    public ModelTypes(final @NonNull ModelTypeSource source,
                      final @NonNull ValueDrawer values,
                      final @NonNull Collection<EClass> roots) {
        this.source = source;
        this.values = values;
        this.roots = List.copyOf(roots);

        collectClasses(roots);
        computeMinimumDepths();
        computeMinimumSizes();
        classes.forEach(this::maximumDepthOf);
        reportClassesThatCannotTerminate();
    }

    private void checkFeatures(final EClass eClass) {
        for(final EStructuralFeature feature : ModelFeatures.of(eClass)) {
            problemOf(eClass, feature).ifPresent(problems::add);
        }
    }

    /**
     * @return The concrete classes of the models.
     */
    public List<EClass> classes() {
        return new ArrayList<>(classes);
    }

    /**
     * Collects the concrete classes reachable from the roots through containments and checks
     *   their features.
     */
    private void collectClasses(final Collection<EClass> roots) {
        final Deque<EClass> types = new ArrayDeque<>(roots);
        final Set<EClass> visitedTypes = new HashSet<>();

        while(!types.isEmpty()) {
            final EClass type = types.removeFirst();
            if(!visitedTypes.add(type)) {
                continue;
            }

            final List<EClass> concrete = concreteSubtypesOf(type);
            if(concrete.isEmpty()) {
                final String typeName = type.getName();
                problems.add("the type " + typeName + " has no concrete subtype");
            }

            for(final EClass eClass : concrete) {
                if(classes.add(eClass)) {
                    checkFeatures(eClass);
                    final List<EClass> containedTypes = containedTypesOf(eClass);
                    types.addAll(containedTypes);
                }
            }
        }
    }

    private void computeMinimumDepths() {
        boolean changed = true;
        while(changed) {
            changed = false;
            for(final EClass eClass : classes) {
                final int depth = requiredDepthOf(eClass);
                if(depth < minimumDepth(eClass)) {
                    minimumDepths.put(eClass, depth);
                    changed = true;
                }
            }
        }
    }

    private void computeMinimumSizes() {
        boolean changed = true;
        while(changed) {
            changed = false;
            for(final EClass eClass : classes) {
                final long size = requiredSizeOf(eClass);
                if(size < minimumSize(eClass)) {
                    minimumSizes.put(eClass, size);
                    changed = true;
                }
            }
        }
    }

    /**
     * @return The concrete classes that a feature of the type can hold, in a fixed order.
     */
    public List<EClass> concreteSubtypesOf(final @NonNull EClass type) {
        return subtypes.computeIfAbsent(type, source::concreteSubtypesOf);
    }

    /**
     * @return The types of the containments of the class whose targets are model classes.
     */
    private List<EClass> containedTypesOf(final EClass eClass) {
        return ModelFeatures.of(eClass)
                            .stream()
                            .filter(ModelTypes::isContainment)
                            .map(EReference.class::cast)
                            .map(EReference::getEReferenceType)
                            .filter(type -> !DynamicArrays.isArrayClass(type))
                            .toList();
    }

    /**
     * The weight of a class when the builder chooses the concrete class of a place and the
     *   {@link SubtypeWeights} name neither the class nor a supertype: the number of names if
     *   the only attribute of the class is a single-valued one marked with {@code @AttributeName}
     *   that gets names in the run ({@link ValueDrawer#namesOf}), else 1.
     *   So a variable of genetic programming with n inputs counts like n terminals, as in Koza
     *   1990 (sec. 3.3) and Poli, Langdon and McPhee 2008 (Algorithm 2.1), and a class with
     *   further attributes, e.g. a comparison with a threshold, counts once. Containments do
     *   not count. With a single name every class has the weight 1.
     *
     * @param concrete A concrete class of the models.
     * @return The default weight, at least 1.
     */
    public double defaultWeightOf(final @NonNull EClass concrete) {
        return defaultWeights.computeIfAbsent(concrete, this::computeDefaultWeight);
    }

    private double computeDefaultWeight(final EClass concrete) {
        final List<EAttribute> attributes = ModelFeatures.of(concrete)
                                                         .stream()
                                                         .filter(EAttribute.class::isInstance)
                                                         .map(EAttribute.class::cast)
                                                         .toList();
        if(attributes.size() != 1) {
            return DEFAULT_WEIGHT;
        }

        final EAttribute only = attributes.getFirst();
        if(only.isMany()) {
            return DEFAULT_WEIGHT;
        }

        final List<String> names = values.namesOf(only);

        return names.isEmpty() ? DEFAULT_WEIGHT : names.size();
    }

    /**
     * @param candidates Concrete classes of the models.
     * @return {@code true} if every candidate has the default weight 1, so a builder without
     *   {@link SubtypeWeights} draws them uniformly.
     */
    public boolean haveUnitDefaultWeights(final @NonNull Collection<EClass> candidates) {
        return candidates.stream()
                         .allMatch(candidate -> defaultWeightOf(candidate) == DEFAULT_WEIGHT);
    }

    /**
     * @return {@code true} if a model has a feature that is set only with a probability.
     */
    public boolean hasOptionalFeatures() {
        return classes.stream()
                      .map(ModelFeatures::of)
                      .flatMap(List::stream)
                      .anyMatch(this::isOptional);
    }

    private static boolean isContainment(final EStructuralFeature feature) {
        return feature instanceof EReference reference && reference.isContainment();
    }

    /**
     * @return {@code true} if the single-valued feature may stay without value.
     */
    public boolean isOptional(final @NonNull EStructuralFeature feature) {
        return !feature.isMany() && source.isOptional(feature);
    }

    /**
     * @return The largest number of elements of the feature: its upper bound for a multi-valued
     *   feature, 1 for a single-valued one.
     */
    public int maximumCount(final @NonNull EStructuralFeature feature) {
        if(!feature.isMany()) {
            return 1;
        }

        final int upper = feature.getUpperBound();

        return upper == ETypedElement.UNBOUNDED_MULTIPLICITY ? minimumCount(feature) : upper;
    }

    /**
     * @return The maximal depth of a tree with an object of the class as root,
     *   {@link #UNBOUNDED} if the class is recursive.
     */
    public int maximumDepth(final @NonNull EClass concrete) {
        return maximumDepthOf(concrete);
    }

    /**
     * Computes the maximal depth by a depth-first search. A class that is reached again while it
     *   is computed lies on a cycle and is unbounded.
     */
    private int maximumDepthOf(final EClass eClass) {
        return maximumDepthOf(eClass, new HashSet<>());
    }

    private int maximumDepthOf(final EClass eClass, final Set<EClass> inProgress) {
        final Integer known = maximumDepths.get(eClass);
        if(known != null) {
            return known;
        }

        if(!inProgress.add(eClass)) {
            return UNBOUNDED;
        }

        int depth = 0;
        for(final EStructuralFeature feature : ModelFeatures.of(eClass)) {
            final boolean canHoldObjects = isContainment(feature) && maximumCount(feature) > 0;
            if(!canHoldObjects) {
                continue;
            }

            final EClass target = ((EReference) feature).getEReferenceType();
            if(DynamicArrays.isArrayClass(target)) {
                continue;
            }

            for(final EClass child : concreteSubtypesOf(target)) {
                final int childDepth = maximumDepthOf(child, inProgress);
                depth = childDepth == UNBOUNDED ? UNBOUNDED : Math.max(depth, childDepth + 1);
                if(depth == UNBOUNDED) {
                    break;
                }
            }

            if(depth == UNBOUNDED) {
                break;
            }
        }

        inProgress.remove(eClass);
        maximumDepths.put(eClass, depth);

        return depth;
    }

    /**
     * @return The smallest number of elements of the feature: its lower bound for a
     *   multi-valued feature, 0 for an optional and 1 for every other single-valued feature
     *   (also one with a default value, which is searched like the others).
     */
    public int minimumCount(final @NonNull EStructuralFeature feature) {
        if(feature.isMany()) {
            return feature.getLowerBound();
        }

        return isOptional(feature) ? 0 : 1;
    }

    /**
     * @return The minimal depth of a tree with an object of the class as root,
     *   {@link #UNBOUNDED} if it cannot terminate.
     */
    public int minimumDepth(final @NonNull EClass concrete) {
        return minimumDepths.getOrDefault(concrete, UNBOUNDED);
    }

    /**
     * @return The smallest minimal depth among the concrete subtypes of the type.
     */
    public int minimumDepthOfType(final @NonNull EClass type) {
        return concreteSubtypesOf(type).stream()
                                       .mapToInt(this::minimumDepth)
                                       .min()
                                       .orElse(UNBOUNDED);
    }

    /**
     * @return The minimal size of a tree with an object of the class as root, a size larger than
     *   every budget if it cannot terminate.
     */
    public long minimumSize(final @NonNull EClass concrete) {
        return minimumSizes.getOrDefault(concrete, UNBOUNDED_SIZE);
    }

    /**
     * @return The smallest minimal size among the concrete subtypes of the type.
     */
    public long minimumSizeOfType(final @NonNull EClass type) {
        return concreteSubtypesOf(type).stream()
                                       .mapToLong(this::minimumSize)
                                       .min()
                                       .orElse(UNBOUNDED_SIZE);
    }

    private static String nameOf(final EClass eClass, final EStructuralFeature feature) {
        return eClass.getName() + "." + feature.getName();
    }

    private Optional<String> problemOf(final EClass eClass, final EStructuralFeature feature) {
        final String name = nameOf(eClass, feature);

        if(feature.isMany() && feature.getUpperBound() == ETypedElement.UNBOUNDED_MULTIPLICITY) {
            return Optional.of("'" + name + "' is an array without @MaximumNumberOfElements");
        }

        if(feature instanceof EAttribute attribute) {
            final String subject = "'" + name + "'";

            return values.problemOf(attribute, subject);
        }

        if(!isContainment(feature)) {
            return Optional.of("'" + name + "' refers to other objects, which models do not support");
        }

        final EClass target = ((EReference) feature).getEReferenceType();
        if(DynamicArrays.isArrayClass(target)) {
            return Optional.of("'" + name + "' is a multi-dimensional array, which models do not support");
        }

        return Optional.empty();
    }

    /**
     * @return The problems that keep the models from being built, e.g.
     *   {@code "'Entry.label' has the type EString, for which no random value can be drawn"}.
     */
    public List<String> problems() {
        return List.copyOf(problems);
    }

    private void reportClassesThatCannotTerminate() {
        classes.stream()
               .filter(eClass -> minimumDepth(eClass) == UNBOUNDED)
               .map(EClass::getName)
               .map(name -> "a model with an object of " + name
                            + " cannot end: its required attributes always need further objects")
               .forEach(problems::add);
    }

    /**
     * @return The depth the required containments of the class need with the current minimal
     *   depths of the classes.
     */
    private int requiredDepthOf(final EClass eClass) {
        int depth = 0;
        for(final EStructuralFeature feature : ModelFeatures.of(eClass)) {
            final boolean isRequiredContainment = isContainment(feature) && minimumCount(feature) > 0;
            if(!isRequiredContainment) {
                continue;
            }

            final EClass target = ((EReference) feature).getEReferenceType();
            final int childDepth = minimumDepthOfType(target);
            if(childDepth == UNBOUNDED) {
                return UNBOUNDED;
            }

            depth = Math.max(depth, childDepth + 1);
        }

        return depth;
    }

    /**
     * @return The size the class and its required containments need with the current minimal
     *   sizes of the classes.
     */
    private long requiredSizeOf(final EClass eClass) {
        long size = 1;
        for(final EStructuralFeature feature : ModelFeatures.of(eClass)) {
            final boolean isRequiredContainment = isContainment(feature) && minimumCount(feature) > 0;
            if(!isRequiredContainment) {
                continue;
            }

            final EClass target = ((EReference) feature).getEReferenceType();
            final long childSize = minimumSizeOfType(target);
            if(childSize >= UNBOUNDED_SIZE) {
                return UNBOUNDED_SIZE;
            }

            final long sizeOfChildren = minimumCount(feature) * childSize;
            size = Math.min(UNBOUNDED_SIZE, size + sizeOfChildren);
        }

        return size;
    }

    /**
     * @return New tables without the classes that the weights exclude.
     */
    private ModelTypes withoutExcludedClasses(final SubtypeWeights weights) {
        final ModelTypeSource excluding = new ExcludingTypeSource(source, weights);

        return new ModelTypes(excluding, values, roots);
    }

    /**
     * @param weights The weights of a builder.
     * @return The tables without the classes of weight 0, or these tables if the weights exclude no
     *   class of the models.
     */
    public ModelTypes withWeights(final @NonNull SubtypeWeights weights) {
        final boolean excludesNothing = weights.isEmpty()
                                        || classes.stream()
                                                  .noneMatch(weights::excludes);
        if(excludesNothing) {
            return this;
        }

        return weighted.computeIfAbsent(weights, this::withoutExcludedClasses);
    }

    /**
     * Leaves out the classes that the weights exclude.
     *
     * @param source Answers which subtypes a type has and which features are optional.
     * @param weights The weights of a builder.
     */
    private record ExcludingTypeSource(ModelTypeSource source, SubtypeWeights weights) implements ModelTypeSource {
        @Override
        public List<EClass> concreteSubtypesOf(final EClass type) {
            return source.concreteSubtypesOf(type)
                         .stream()
                         .filter(subtype -> !weights.excludes(subtype))
                         .toList();
        }

        @Override
        public boolean isOptional(final EStructuralFeature feature) {
            return source.isOptional(feature);
        }
    }
}
