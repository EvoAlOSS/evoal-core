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
import java.util.SequencedMap;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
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
 *   that is no string, see {@link ValueDrawer#problemOf}), features of the type {@code data} without
 *   {@code @OneOf} and arrays of them, multi-valued features without upper
 *   bound, unique arrays that need more different values than their type has (only in classes of
 *   Ecore metamodels, the arrays of DL types are never unique), multi-dimensional arrays, other
 *   non-containment references, abstract types without concrete subtype and classes that cannot
 *   terminate.
 * <p>
 * {@link #withWeights} gives the tables without the classes that the {@link SubtypeWeights}
 *   exclude, so the minimal depths and sizes only count the classes a builder may create.
 *   {@link #defaultWeightOf} gives the weight of a class that the weights do not name.
 * <p>
 * {@link #withNestingLimits} gives the tables of the root of a model under {@link NestingLimits},
 *   {@link #inside} and {@link #below} the tables of a place inside an object. The tables of a place
 *   leave out a class that exceeds a limit there or that cannot be completed with what is left of
 *   the limits, and the minimal depths and sizes and the maximal depths count only trees that keep
 *   the limits at the place. A place without an allowed class is no problem of the models, so these
 *   tables have the same problems as the tables without limits. Without limits, all places have the
 *   same tables.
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
     * The concrete subtypes per type that the nesting limits allow at the place, computed when first
     *   needed. Unused without limits.
     */
    private final Map<EClass, List<EClass>> allowedSubtypes = new ConcurrentHashMap<>();

    /**
     * The concrete classes of a model, in the order they were found.
     */
    private final Set<EClass> classes;

    /**
     * The default weight per concrete class, computed when first needed.
     */
    private final Map<EClass, Double> defaultWeights;

    /**
     * What the nesting limits leave at the place of these tables, empty without limits.
     */
    private final List<Integer> left;

    /**
     * The maximal depth of a tree per concrete class.
     */
    private final Map<EClass, Integer> maximumDepths = new HashMap<>();

    /**
     * The minimal depth of a tree per concrete class.
     */
    private final Map<EClass, Integer> minimumDepths = new HashMap<>();

    /**
     * The minimal size of a tree per concrete class.
     */
    private final Map<EClass, Long> minimumSizes = new HashMap<>();

    /**
     * The tables of the root per nesting limits and depth limit, computed when first needed.
     */
    private final Map<NestingKey, ModelTypes> nested = new ConcurrentHashMap<>();

    /**
     * The tables of the other places, {@code null} without nesting limits.
     */
    private final NestingTables nesting;

    /**
     * The problems found, in the order they were found.
     */
    private final Set<String> problems;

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
    private final Map<EClass, List<EClass>> subtypes;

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
        this.classes = new LinkedHashSet<>();
        this.defaultWeights = new ConcurrentHashMap<>();
        this.left = List.of();
        this.nesting = null;
        this.problems = new LinkedHashSet<>();
        this.subtypes = new LinkedHashMap<>();

        collectClasses(roots);
        computeMinimumDepths();
        computeMinimumSizes();
        classes.forEach(this::maximumDepthOf);
        reportClassesThatCannotTerminate();
    }

    /**
     * Computes the tables of a place under nesting limits. The tables with less left that they need
     *   exist already.
     *
     * @param base The tables without limits, whose classes and problems are the same.
     * @param nesting The tables of the other places.
     * @param left What the limits leave at the place.
     */
    ModelTypes(final @NonNull ModelTypes base, final @NonNull NestingTables nesting,
               final @NonNull List<Integer> left) {
        this.source = base.source;
        this.values = base.values;
        this.roots = base.roots;
        this.classes = base.classes;
        this.defaultWeights = base.defaultWeights;
        this.left = left;
        this.nesting = nesting;
        this.problems = base.problems;
        this.subtypes = base.subtypes;

        computeMinimumDepths();
        computeMinimumSizes();
        classes.stream()
               .filter(this::canBuild)
               .forEach(this::maximumDepthOf);
    }

    private List<EClass> allowedSubtypesOf(final EClass type) {
        return subtypesOf(type).stream()
                               .filter(this::canBuild)
                               .toList();
    }

    /**
     * The tables of a place in an existing model under nesting limits: the objects above the place are
     *   counted first. Call it on the tables of {@link #withNestingLimits}.
     *
     * @param container The object of the model that contains the place, {@code null} for the place of
     *   the root.
     * @param root The root of the model.
     * @return The tables of the place, these tables without limits. If the objects above already
     *   exceed a limit, the place can only hold trees that do not count for it.
     */
    public ModelTypes below(final EObject container, final @NonNull EObject root) {
        if(nesting == null) {
            return this;
        }

        return nesting.below(container, root);
    }

    /**
     * @return The tables with the minimal depth, the minimal size and the maximal depth of a containment
     *   type inside an object of the class.
     */
    private ModelTypes boundsInside(final EClass eClass, final EClass type) {
        if(nesting == null) {
            return this;
        }

        return nesting.boundsInside(this, left, eClass, type);
    }

    /**
     * @return {@code true} if a tree with an object of the class as root ends, within the nesting
     *   limits of the place if there are any.
     */
    public boolean canBuild(final @NonNull EClass concrete) {
        return minimumDepth(concrete) != UNBOUNDED;
    }

    /**
     * @return {@code true} if a tree with an object of a concrete subtype of the type as root ends,
     *   within the nesting limits of the place if there are any.
     */
    public boolean canBuildType(final @NonNull EClass type) {
        return minimumDepthOfType(type) != UNBOUNDED;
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
     * @return The concrete classes that a feature of the type can hold, in a fixed order, without
     *   those that the nesting limits do not allow at the place.
     */
    public List<EClass> concreteSubtypesOf(final @NonNull EClass type) {
        if(nesting == null) {
            return subtypesOf(type);
        }

        return allowedSubtypes.computeIfAbsent(type, this::allowedSubtypesOf);
    }

    /**
     * @return The types of all containments whose targets are model classes.
     */
    Set<EClass> containedTypes() {
        return classes.stream()
                      .map(ModelTypes::containedTypesOf)
                      .flatMap(List::stream)
                      .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * @return The types of the containments of the class whose targets are model classes.
     */
    static List<EClass> containedTypesOf(final EClass eClass) {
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
     *   that gets names in the run ({@link ValueDrawer#namesOf}), the number of data if it is a
     *   reference to data of the problem ({@link ValueDrawer#dataOf}), else 1.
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
        final List<EStructuralFeature> attributes = ModelFeatures.valuesOf(concrete);
        if(attributes.size() != 1) {
            return DEFAULT_WEIGHT;
        }

        final EStructuralFeature only = attributes.getFirst();
        if(only.isMany()) {
            return DEFAULT_WEIGHT;
        }

        final int numberOfData = values.dataOf(only)
                                       .size();
        final int numberOfNames = only instanceof EAttribute attribute ? values.namesOf(attribute).size() : 0;
        final int numberOfTerminals = Math.max(numberOfData, numberOfNames);

        return numberOfTerminals == 0 ? DEFAULT_WEIGHT : numberOfTerminals;
    }

    /**
     * @return {@code true} if an object of the class exceeds a nesting limit at the place.
     */
    private boolean exceedsNestingLimit(final EClass eClass) {
        return nesting != null && nesting.exceeds(left, eClass);
    }

    /**
     * @param concrete A concrete class.
     * @param depth The depth of a place.
     * @param depthLimit The largest depth of an object.
     * @return {@code true} if a tree with an object of the class as root fits the depth limit at the
     *   place.
     */
    public boolean fitsDepth(final @NonNull EClass concrete, final int depth, final int depthLimit) {
        final int minimumDepth = minimumDepth(concrete);

        return fitsDepth(minimumDepth, depth, depthLimit);
    }

    private static boolean fitsDepth(final int minimumDepth, final int depth, final int depthLimit) {
        // UNBOUNDED means that there is no tree, and adding to it would overflow
        return minimumDepth != UNBOUNDED && depth + minimumDepth <= depthLimit;
    }

    /**
     * @param type The type of a place.
     * @param depth The depth of the place.
     * @param depthLimit The largest depth of an object.
     * @return {@code true} if a tree with an object of a concrete subtype of the type as root fits the
     *   depth limit at the place.
     */
    public boolean fitsDepthOfType(final @NonNull EClass type, final int depth, final int depthLimit) {
        final int minimumDepth = minimumDepthOfType(type);

        return fitsDepth(minimumDepth, depth, depthLimit);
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

    /**
     * @return {@code true} if the type has the same minimal depth, minimal size and maximal depth in the
     *   other tables.
     */
    boolean hasSameBounds(final EClass type, final ModelTypes other) {
        return minimumDepthOfType(type) == other.minimumDepthOfType(type)
               && minimumSizeOfType(type) == other.minimumSizeOfType(type)
               && maximumDepthOfType(type) == other.maximumDepthOfType(type);
    }

    /**
     * The tables for the contents of an object at the place of these tables. The object leaves one
     *   object less of every nesting limit it counts for.
     *
     * @param concrete The class of the object, which the place allows.
     * @return The tables for its contents, these tables if it counts for no limit.
     */
    public ModelTypes inside(final @NonNull EClass concrete) {
        if(nesting == null) {
            return this;
        }

        return nesting.inside(this, left, concrete);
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

            final ModelTypes contents = boundsInside(eClass, target);
            for(final EClass child : contents.concreteSubtypesOf(target)) {
                // other tables have less left and are complete, so a cycle stays within these tables
                final int childDepth = contents == this ? maximumDepthOf(child, inProgress)
                                                        : contents.maximumDepthOf(child);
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
     * @return The largest maximal depth among the concrete subtypes of the type that the place allows, -1
     *   if it allows none.
     */
    private int maximumDepthOfType(final EClass type) {
        return concreteSubtypesOf(type).stream()
                                       .mapToInt(this::maximumDepthOf)
                                       .max()
                                       .orElse(-1);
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
     * @return The smallest minimal depth among the concrete subtypes of the type, {@link #UNBOUNDED}
     *   if none can be built.
     */
    public int minimumDepthOfType(final @NonNull EClass type) {
        return subtypesOf(type).stream()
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
     * @return The smallest minimal size among the concrete subtypes of the type, a size larger than
     *   every budget if none can be built.
     */
    public long minimumSizeOfType(final @NonNull EClass type) {
        return subtypesOf(type).stream()
                               .mapToLong(this::minimumSize)
                               .min()
                               .orElse(UNBOUNDED_SIZE);
    }

    private static String nameOf(final EClass eClass, final EStructuralFeature feature) {
        return eClass.getName() + "." + feature.getName();
    }

    private Optional<String> problemOf(final EClass eClass, final EStructuralFeature feature) {
        final String name = nameOf(eClass, feature);
        final String subject = "'" + name + "'";
        final boolean hasValues = feature instanceof EAttribute
                                  || ModelFeatures.isData(feature)
                                  || values.isReference(feature);
        if(!hasValues) {
            // only here: a feature that holds objects is not checked for a value
            final Optional<String> misplaced = values.problemOfAnnotations(feature, subject);
            if(misplaced.isPresent()) {
                return misplaced;
            }
        }

        if(feature.isMany() && feature.getUpperBound() == ETypedElement.UNBOUNDED_MULTIPLICITY) {
            return Optional.of("'" + name + "' is an array without @MaximumNumberOfElements");
        }

        if(hasValues) {
            final Optional<String> problem = values.problemOf(feature, subject);
            if(problem.isPresent()) {
                return problem;
            }

            return problemOfUniqueArray(feature, subject);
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
     * @return Why a unique array whose boundaries follow data of the problem cannot reach its minimum size
     *   within the boundaries of one of the data, naming the first such data.
     */
    private Optional<String> problemOfDependentUniqueArray(final EAttribute attribute, final String subject,
                                                           final int minimum) {
        final SequencedMap<EStructuralFeature, Long> numbersByData = values.numberOfValuesByData(attribute);
        for(final Map.Entry<EStructuralFeature, Long> entry : numbersByData.entrySet()) {
            final long numberOfValues = entry.getValue();
            if(minimum > numberOfValues) {
                final String data = entry.getKey()
                                         .getName();

                return Optional.of(subject + " is a unique array that needs at least " + minimum
                                   + " different values, but its type has only " + numberOfValues
                                   + " within its boundaries and those of the data '" + data + "'");
            }
        }

        return Optional.empty();
    }

    /**
     * @return Why a unique array cannot reach its minimum size: it needs more different values than its
     *   type has within the boundaries ({@link ValueDrawer#numberOfValues}), for an attribute marked with
     *   {@code @WithinBoundariesOf} within the boundaries of one of the data that it takes them from
     *   ({@link ValueDrawer#numberOfValuesByData}), which the message names. Only a multi-valued attribute
     *   of a class of an Ecore metamodel can be unique, the arrays of DL types never are.
     */
    private Optional<String> problemOfUniqueArray(final EStructuralFeature feature, final String subject) {
        if(!(feature instanceof EAttribute attribute) || !attribute.isMany() || !attribute.isUnique()) {
            return Optional.empty();
        }

        final int minimum = minimumCount(attribute);
        if(values.isDependent(attribute)) {
            return problemOfDependentUniqueArray(attribute, subject, minimum);
        }

        final long numberOfValues = values.numberOfValues(attribute);
        if(minimum <= numberOfValues) {
            return Optional.empty();
        }

        return Optional.of(subject + " is a unique array that needs at least " + minimum
                           + " different values, but its type has only " + numberOfValues + " within its boundaries");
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
        if(exceedsNestingLimit(eClass)) {
            return UNBOUNDED;
        }

        int depth = 0;
        for(final EStructuralFeature feature : ModelFeatures.of(eClass)) {
            final boolean isRequiredContainment = isContainment(feature) && minimumCount(feature) > 0;
            if(!isRequiredContainment) {
                continue;
            }

            final EClass target = ((EReference) feature).getEReferenceType();
            final ModelTypes contents = boundsInside(eClass, target);
            final int childDepth = contents.minimumDepthOfType(target);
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
        if(exceedsNestingLimit(eClass)) {
            return UNBOUNDED_SIZE;
        }

        long size = 1;
        for(final EStructuralFeature feature : ModelFeatures.of(eClass)) {
            final boolean isRequiredContainment = isContainment(feature) && minimumCount(feature) > 0;
            if(!isRequiredContainment) {
                continue;
            }

            final EClass target = ((EReference) feature).getEReferenceType();
            final ModelTypes contents = boundsInside(eClass, target);
            final long childSize = contents.minimumSizeOfType(target);
            if(childSize >= UNBOUNDED_SIZE) {
                return UNBOUNDED_SIZE;
            }

            final long sizeOfChildren = minimumCount(feature) * childSize;
            size = Math.min(UNBOUNDED_SIZE, size + sizeOfChildren);
        }

        return size;
    }

    /**
     * @throws IllegalStateException if these tables have nesting limits.
     */
    private void requireNoNestingLimits() {
        if(nesting != null) {
            throw new IllegalStateException("The tables already have nesting limits.");
        }
    }

    /**
     * @return The tables of the root under the limits.
     */
    private ModelTypes rootUnder(final NestingKey key) {
        final NestingLimits limits = key.limits();
        final int largestDepthLimit = key.largestDepthLimit();
        final NestingTables tables = new NestingTables(this, limits, largestDepthLimit);

        return tables.countAnyClass() ? tables.root() : this;
    }

    /**
     * @return The classes that have the smallest size among the allowed classes of a place, i.e. the
     *   classes of the minimal trees at the places of these tables.
     */
    private Stream<EClass> smallestClasses() {
        return classes.stream()
                      .filter(this::canBuild)
                      .flatMap(this::smallestClassesInside);
    }

    private Stream<EClass> smallestClassesInside(final EClass eClass) {
        final ModelTypes contents = inside(eClass);

        return containedTypesOf(eClass).stream()
                                       .flatMap(contents::smallestSubtypesOf);
    }

    /**
     * The classes that the minimal trees of a repair under nesting limits can contain
     *   ({@link ModelBuilder#buildMinimal}): at a place of a model where the limits leave out the
     *   smaller classes, a larger one can be the smallest.
     *
     * @param limits The limits.
     * @return The classes of the minimal trees at all places, whatever is left of the limits.
     */
    public Set<EClass> smallestClassesUnder(final @NonNull NestingLimits limits) {
        final ModelTypes limited = withNestingLimits(limits);
        final List<ModelTypes> places = limited.nesting == null ? List.of(limited) : limited.nesting.places();

        return places.stream()
                     .flatMap(ModelTypes::smallestClasses)
                     .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private Stream<EClass> smallestSubtypesOf(final EClass type) {
        final long smallest = minimumSizeOfType(type);

        return concreteSubtypesOf(type).stream()
                                       .filter(this::canBuild)
                                       .filter(subtype -> minimumSize(subtype) == smallest);
    }

    /**
     * @return The concrete subtypes of the type, whatever the nesting limits are.
     */
    private List<EClass> subtypesOf(final EClass type) {
        return subtypes.computeIfAbsent(type, source::concreteSubtypesOf);
    }

    /**
     * @return The names of the concrete classes of the models and of their supertypes, as the memory
     *   model writes them.
     */
    Set<String> typeNames() {
        return classes.stream()
                      .map(NestingLimits::typeNamesOf)
                      .flatMap(Set::stream)
                      .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * The tables under nesting limits for the minimal depths and sizes. The maximal depths are only
     *   exact up to the number of classes that count for a limit, so a builder uses
     *   {@link #withNestingLimits(NestingLimits, int)}.
     *
     * @param limits The limits.
     * @return The tables of the root of a model, or these tables if no class of the models counts for a
     *   limit.
     */
    public ModelTypes withNestingLimits(final @NonNull NestingLimits limits) {
        return withNestingLimits(limits, 0);
    }

    /**
     * The tables under the nesting limits of a builder.
     *
     * @param limits The limits.
     * @param largestDepthLimit The largest depth limit of the builder, up to which the maximal depths
     *   are exact.
     * @return The tables of the root of a model, or these tables if no class of the models counts for a
     *   limit.
     */
    public ModelTypes withNestingLimits(final @NonNull NestingLimits limits, final int largestDepthLimit) {
        if(limits.isEmpty()) {
            return this;
        }
        requireNoNestingLimits();

        final NestingKey key = new NestingKey(limits, largestDepthLimit);

        return nested.computeIfAbsent(key, this::rootUnder);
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
        requireNoNestingLimits();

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

    /**
     * What the tables under nesting limits depend on.
     *
     * @param limits The limits.
     * @param largestDepthLimit The largest depth limit of the builder.
     */
    private record NestingKey(NestingLimits limits, int largestDepthLimit) {
    }
}
