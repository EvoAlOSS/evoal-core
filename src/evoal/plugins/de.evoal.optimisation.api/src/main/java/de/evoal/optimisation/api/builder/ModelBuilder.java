package de.evoal.optimisation.api.builder;

import java.util.Comparator;
import java.util.List;
import java.util.random.RandomGenerator;

import lombok.NonNull;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.optimisation.api.builder.TreeMethod.Plan;
import de.evoal.optimisation.api.builder.TreeMethod.Shape;

/**
 * Builds random model candidates: trees of objects whose classes are given by the
 *   {@link ModelTypes}. The tree of a candidate follows the shape and the depth limit of its
 *   {@link Plan} (full or grow, Koza 1992, and Poli, Langdon and McPhee 2008, sec. 2.2) and the
 *   size limit of the {@link BuildSettings}. The root has depth 0, a contained object one more
 *   than its container. The size is the number of objects.
 * <p>
 * The features of an object ({@link ModelFeatures}) are filled in the order of
 *   {@code getEAllStructuralFeatures}, its references to data of the problem first
 *   ({@link ModelFeatures#inOrderOfValues}), since the boundaries of its numbers can depend on them:
 * <ul>
 *   <li>a reference gets one of its data drawn uniformly, a single one without a random number,</li>
 *   <li>an attribute gets a value of the {@link ValueDrawer}, a multi-valued one a number of
 *     values drawn uniformly within its multiplicity,</li>
 *   <li>an optional feature gets a value with the optional probability (grow), an optional
 *     containment always (full),</li>
 *   <li>a containment first gets its required elements, then a number of further ones drawn
 *     uniformly within its multiplicity (full: at least one if the depth limit can be
 *     reached). Each element is an object of a concrete subtype drawn among the subtypes that
 *     fit the depth limit and the size limit (full: among those that can reach the depth limit,
 *     if there are any), with probabilities proportional to the {@link SubtypeWeights} of the
 *     settings and, for the classes they do not name, the default weights of the tables
 *     ({@link ModelTypes#defaultWeightOf}). Without configured weights and with default
 *     weights of 1 the class is drawn uniformly (one {@code nextInt}), otherwise by the weights
 *     (one {@code nextDouble}).</li>
 * </ul>
 * A class of weight 0 is never created: the builder works with the tables without it
 *   ({@link ModelTypes#withWeights}).
 * The size limit is kept by reserving the minimal size of every required object before the
 *   optional ones are drawn. If no subtype fits both limits, the depth limit wins and the
 *   smallest fitting subtype is taken, so the tree may exceed the size limit. The checks of the
 *   run ({@code 'maximum-size'}) catch it.
 * <p>
 * The {@link NestingLimits} of the settings are never exceeded: they come before the depth limit. The
 *   builder takes the tables of every place ({@link ModelTypes#inside}), which leave out the classes
 *   that the limits do not allow there. So the limits change which classes can be drawn, and without
 *   limits the draws stay the same. An array or an optional containment whose type has no class left
 *   gets no further element.
 */
public final class ModelBuilder {
    /**
     * The source of the random numbers.
     */
    private final RandomGenerator randomness;

    /**
     * The method, the size limit and the optional probability.
     */
    private final BuildSettings settings;

    /**
     * The classes of the models and their tables for the place of the root, without the classes the
     *   weights exclude and under the nesting limits.
     */
    private final ModelTypes types;

    /**
     * Draws the values of the attributes.
     */
    private final ValueDrawer values;

    /**
     * @param types The classes of the models and their tables, without weights and nesting limits.
     * @param values Draws the values of the attributes.
     * @param settings The method, the size limit, the optional probability, the weights and the nesting
     *   limits.
     * @param randomness The source of the random numbers.
     */
    public ModelBuilder(final @NonNull ModelTypes types,
                        final @NonNull ValueDrawer values,
                        final @NonNull BuildSettings settings,
                        final @NonNull RandomGenerator randomness) {
        this.types = settings.tablesOf(types);
        this.values = values;
        this.settings = settings;
        this.randomness = randomness;
    }

    private static void addChild(final EObject object, final EReference containment, final EObject child) {
        if(containment.isMany()) {
            @SuppressWarnings("unchecked")
            final List<EObject> children = (List<EObject>) object.eGet(containment);
            children.add(child);
        } else {
            object.eSet(containment, child);
        }
    }

    /**
     * Builds the model of a candidate.
     *
     * @param rootType The type of the root, e.g. the type of the structured data.
     * @param index The number of the candidate in its stream, which selects the plan of the
     *   method.
     * @return The root of the model.
     */
    public EObject build(final @NonNull EClass rootType, final int index) {
        final Plan plan = settings.method().planFor(index);
        final long maximumSize = settings.maximumSize();

        return build(rootType, 0, plan, maximumSize);
    }

    /**
     * Builds a tree whose root has the given depth as if no object above counted for a nesting limit.
     *
     * @param type The type of the root of the tree.
     * @param depth The depth of the root of the tree in its model.
     * @param plan The shape and the depth limit. The depth limit counts from the root of the
     *   model.
     * @param sizeLimit The largest number of objects of the tree.
     * @return The root of the tree.
     */
    public EObject build(final @NonNull EClass type, final int depth, final @NonNull Plan plan,
                         final long sizeLimit) {
        return build(types, type, depth, plan, sizeLimit);
    }

    /**
     * Builds a tree for a place of an existing model, e.g. a new subtree.
     *
     * @param place The tables of the place ({@link ModelTypes#below} of {@link BuildSettings#tablesOf}).
     * @param type The type of the root of the tree.
     * @param depth The depth of the root of the tree in its model.
     * @param plan The shape and the depth limit. The depth limit counts from the root of the
     *   model.
     * @param sizeLimit The largest number of objects of the tree.
     * @return The root of the tree.
     * @throws IllegalStateException if the place allows no class ({@link ModelTypes#canBuildType}).
     */
    public EObject build(final @NonNull ModelTypes place, final @NonNull EClass type, final int depth,
                         final @NonNull Plan plan, final long sizeLimit) {
        final Budget budget = new Budget(sizeLimit);
        final long freeSize = budget.free();
        final List<EClass> candidates = fittingSubtypes(place, type, depth, plan, freeSize);
        final EClass chosen = choose(place, candidates, type, depth, plan);

        final long minimumSize = place.minimumSize(chosen);
        budget.reserve(minimumSize);

        return buildObject(place, chosen, depth, plan, budget);
    }

    /**
     * Fills the attribute with a value, a multi-valued one with a number of values.
     */
    private void buildAttribute(final EObject object, final EStructuralFeature attribute) {
        if(attribute.isMany()) {
            final int minimumCount = types.minimumCount(attribute);
            final int maximumCount = types.maximumCount(attribute);
            final int count = drawCount(minimumCount, maximumCount);
            @SuppressWarnings("unchecked")
            final List<Object> elements = (List<Object>) object.eGet(attribute);
            for(int i = 0; i < count; i++) {
                final Object value = values.draw(object, attribute, randomness);
                elements.add(value);
            }

            return;
        }

        if(types.isOptional(attribute) && !drawsOptional()) {
            return;
        }

        final Object value = values.draw(object, attribute, randomness);
        object.eSet(attribute, value);
    }

    /**
     * Fills the containment with its required elements and a number of further ones.
     *
     * @param contents The tables for the contents of the object.
     */
    private void buildContainment(final ModelTypes contents, final EObject object, final EReference containment,
                                  final int depth, final Plan plan, final Budget budget) {
        final EClass type = containment.getEReferenceType();
        final int childDepth = depth + 1;
        final int required = types.minimumCount(containment);
        final int count = drawElementCount(contents, containment, childDepth, plan, budget);

        for(int i = 0; i < count; i++) {
            final boolean isRequired = i < required;
            if(isRequired) {
                // the minimal size of a required element was reserved with its container
                final long reservedSize = contents.minimumSizeOfType(type);
                budget.release(reservedSize);
            }

            final long freeSize = budget.free();
            final List<EClass> candidates = fittingSubtypes(contents, type, childDepth, plan, freeSize);
            if(candidates.isEmpty() && !isRequired) {
                break;
            }

            final EClass chosen = choose(contents, candidates, type, childDepth, plan);
            final long minimumSize = contents.minimumSize(chosen);
            budget.reserve(minimumSize);

            final EObject child = buildObject(contents, chosen, childDepth, plan, budget);
            addChild(object, containment, child);
        }
    }

    /**
     * Builds a tree of the smallest size that fits the depth limit, e.g. to repair a model that
     *   exceeds a limit. The subtype is drawn among the smallest ones that fit the depth limit,
     *   by the weights of the settings (the default weights for {@link #minimal}, uniformly if
     *   they are all 1). Only required features get values (with the optional probability 0 of
     *   {@link #minimal}).
     *
     * @param type The type of the root of the tree.
     * @param depth The depth of the root of the tree in its model.
     * @param depthLimit The largest depth of an object, counted from the root of the model.
     * @return The root of the tree.
     */
    public EObject buildMinimal(final @NonNull EClass type, final int depth, final int depthLimit) {
        return buildMinimal(types, type, depth, depthLimit);
    }

    /**
     * Builds a tree of the smallest size that fits the depth limit for a place of an existing model
     *   under nesting limits.
     *
     * @param place The tables of the place ({@link ModelTypes#below}).
     * @param type The type of the root of the tree.
     * @param depth The depth of the root of the tree in its model.
     * @param depthLimit The largest depth of an object, counted from the root of the model.
     * @return The root of the tree.
     * @throws IllegalStateException if the place allows no class ({@link ModelTypes#canBuildType}).
     */
    public EObject buildMinimal(final @NonNull ModelTypes place, final @NonNull EClass type, final int depth,
                                final int depthLimit) {
        final Plan plan = new Plan(Shape.GROW, depthLimit);
        final long minimumSize = place.minimumSizeOfType(type);

        return build(place, type, depth, plan, minimumSize);
    }

    /**
     * Creates an object of the concrete class and fills its features. The minimal size of the
     *   object is reserved in the budget.
     *
     * @param place The tables of the place of the object.
     */
    private EObject buildObject(final ModelTypes place, final EClass concrete, final int depth, final Plan plan,
                                final Budget budget) {
        final ModelTypes contents = place.inside(concrete);
        final EObject object = EcoreUtil.create(concrete);
        budget.use();

        for(final EStructuralFeature feature : ModelFeatures.inOrderOfValues(concrete)) {
            if(feature instanceof EReference containment && containment.isContainment()) {
                buildContainment(contents, object, containment, depth, plan, budget);
            } else {
                buildAttribute(object, feature);
            }
        }

        return object;
    }

    /**
     * @return {@code true} if a subtype of the type can still reach the depth limit from the depth.
     */
    private static boolean canReachLimit(final ModelTypes place, final EClass type, final int depth,
                                         final Plan plan) {
        final int remaining = plan.depthLimit() - depth;

        return place.concreteSubtypesOf(type)
                    .stream()
                    .anyMatch(candidate -> reaches(place, candidate, remaining));
    }

    /**
     * Chooses a class among the candidates, by their weights or uniformly if they all have the
     *   weight 1 by default. Full prefers the candidates that can reach the depth limit, else the
     *   deepest ones. Without candidate that fits the size limit, the smallest class that fits the
     *   depth limit is taken.
     */
    private EClass choose(final ModelTypes place, final List<EClass> candidates, final EClass type, final int depth,
                          final Plan plan) {
        if(candidates.isEmpty()) {
            return smallestFittingDepth(place, type, depth, plan);
        }

        final List<EClass> preferred = preferredOf(place, candidates, depth, plan);
        if(hasSingleChoice(preferred)) {
            return preferred.getFirst();
        }

        if(drawsUniformly(preferred)) {
            final int numberOfPreferred = preferred.size();
            final int index = randomness.nextInt(numberOfPreferred);

            return preferred.get(index);
        }

        return chooseByWeight(preferred);
    }

    /**
     * @return {@code true} if no weights are configured and every candidate has the default
     *   weight 1, so the candidates are drawn uniformly as without weights.
     */
    private boolean drawsUniformly(final List<EClass> candidates) {
        return settings.weights().isEmpty() && types.haveUnitDefaultWeights(candidates);
    }

    /**
     * @return A candidate drawn with a probability proportional to its weight, the configured one
     *   or its default weight. The candidates have positive weights, since the tables leave out
     *   the classes of weight 0.
     */
    private EClass chooseByWeight(final List<EClass> candidates) {
        final SubtypeWeights weights = settings.weights();
        final double[] cumulative = new double[candidates.size()];
        double total = 0.0;
        for(int i = 0; i < candidates.size(); i++) {
            final EClass candidate = candidates.get(i);
            final double defaultWeight = types.defaultWeightOf(candidate);
            total += weights.weightOf(candidate, defaultWeight);
            cumulative[i] = total;
        }

        final double point = randomness.nextDouble() * total;
        for(int i = 0; i < cumulative.length; i++) {
            if(point < cumulative[i]) {
                return candidates.get(i);
            }
        }

        return candidates.getLast();
    }

    /**
     * @return The candidates that can reach the remaining depth. If there are none, those with
     *   the largest maximal depth.
     */
    private static List<EClass> deepest(final ModelTypes place, final List<EClass> candidates, final int remaining) {
        final List<EClass> reaching = candidates.stream()
                                                .filter(candidate -> reaches(place, candidate, remaining))
                                                .toList();
        if(!reaching.isEmpty()) {
            return reaching;
        }

        final int largest = candidates.stream()
                                      .mapToInt(place::maximumDepth)
                                      .max()
                                      .orElse(0);

        return candidates.stream()
                         .filter(candidate -> place.maximumDepth(candidate) == largest)
                         .toList();
    }

    /**
     * @return A number drawn uniformly from {@code [minimum, maximum]}.
     */
    private int drawCount(final int minimum, final int maximum) {
        if(minimum >= maximum) {
            return minimum;
        }

        return randomness.nextInt(minimum, maximum + 1);
    }

    /**
     * @return The number of elements of the containment: the required ones plus further ones as
     *   long as the depth limit allows objects below. An optional single containment is set with
     *   the optional probability (grow) or always (full).
     */
    private int drawElementCount(final ModelTypes contents, final EReference containment, final int childDepth,
                                 final Plan plan, final Budget budget) {
        final int required = contents.minimumCount(containment);
        final EClass type = containment.getEReferenceType();
        final int depthLimit = plan.depthLimit();
        final boolean fitsDepth = contents.fitsDepthOfType(type, childDepth, depthLimit);
        final boolean fitsSize = contents.minimumSizeOfType(type) <= budget.free();
        if(!fitsDepth || !fitsSize) {
            return required;
        }

        if(contents.isOptional(containment)) {
            final boolean isSet = plan.shape() == Shape.FULL || drawsOptional();

            return isSet ? 1 : 0;
        }

        final boolean fillsUp = plan.shape() == Shape.FULL && canReachLimit(contents, type, childDepth, plan);
        final int minimum = fillsUp ? Math.max(required, 1) : required;
        final int maximumCount = contents.maximumCount(containment);
        final int maximum = Math.max(minimum, maximumCount);

        return drawCount(minimum, maximum);
    }

    /**
     * @return {@code true} if an optional feature gets a value.
     */
    private boolean drawsOptional() {
        return randomness.nextDouble() < settings.optionalProbability();
    }

    /**
     * @return The concrete subtypes of the type whose minimal trees fit the depth limit and the
     *   free size, in the order of the type tables.
     */
    private static List<EClass> fittingSubtypes(final ModelTypes place, final EClass type, final int depth,
                                                final Plan plan, final long freeSize) {
        final int depthLimit = plan.depthLimit();

        return place.concreteSubtypesOf(type)
                    .stream()
                    .filter(candidate -> place.fitsDepth(candidate, depth, depthLimit))
                    .filter(candidate -> place.minimumSize(candidate) <= freeSize)
                    .toList();
    }

    private static <T> boolean hasSingleChoice(final List<T> choices) {
        return choices.size() == 1;
    }

    /**
     * Creates a builder of minimal trees ({@link #buildMinimal}): no optional feature gets a
     *   value and arrays get only their required elements.
     *
     * @param types The classes of the models and their tables. For trees under nesting limits, give the
     *   tables of their place to {@link #buildMinimal(ModelTypes, EClass, int, int)}.
     * @param values Draws the values of the attributes.
     * @param randomness The source of the random numbers.
     */
    public static ModelBuilder minimal(final @NonNull ModelTypes types,
                                       final @NonNull ValueDrawer values,
                                       final @NonNull RandomGenerator randomness) {
        final TreeMethod method = new TreeMethod.Grow(0);
        final BuildSettings settings = new BuildSettings(method, BuildSettings.NO_SIZE_LIMIT, 0.0);

        return new ModelBuilder(types, values, settings, randomness);
    }

    /**
     * @return The candidates that full prefers, the deepest ones, or all candidates for grow.
     */
    private static List<EClass> preferredOf(final ModelTypes place, final List<EClass> candidates, final int depth,
                                            final Plan plan) {
        if(plan.shape() != Shape.FULL) {
            return candidates;
        }

        final int remaining = plan.depthLimit() - depth;

        return deepest(place, candidates, remaining);
    }

    /**
     * @return {@code true} if a tree with an object of the class as root can be as deep as the
     *   remaining depth.
     */
    private static boolean reaches(final ModelTypes place, final EClass candidate, final int remaining) {
        return place.maximumDepth(candidate) >= remaining;
    }

    /**
     * @return The concrete subtype of the type with the smallest minimal size among those that
     *   fit the depth limit, with none the one with the smallest minimal depth.
     */
    private static EClass smallestFittingDepth(final ModelTypes place, final EClass type, final int depth,
                                               final Plan plan) {
        final int depthLimit = plan.depthLimit();
        final List<EClass> subtypes = place.concreteSubtypesOf(type);
        final List<EClass> fittingDepth = subtypes.stream()
                                                  .filter(candidate -> place.fitsDepth(candidate, depth, depthLimit))
                                                  .toList();
        if(fittingDepth.isEmpty()) {
            final Comparator<EClass> byMinimumDepth = Comparator.comparingInt(place::minimumDepth);
            final String typeName = type.getName();

            return subtypes.stream()
                           .min(byMinimumDepth)
                           .orElseThrow(() -> new IllegalStateException("The type " + typeName
                                                                        + " has no concrete subtype for the"
                                                                        + " place."));
        }

        final Comparator<EClass> byMinimumSize = Comparator.comparingLong(place::minimumSize);

        return fittingDepth.stream()
                           .min(byMinimumSize)
                           .orElseThrow();
    }

    /**
     * The size budget of one tree: the objects already built ({@code used}) and the minimal size
     *   of the required objects not built yet ({@code reserved}).
     */
    private static final class Budget {
        private final long limit;

        private long reserved;

        private long used;

        private Budget(final long limit) {
            this.limit = limit;
        }

        /**
         * @return The number of objects that can still be added beyond the reserved ones.
         */
        private long free() {
            return Math.max(0, limit - used - reserved);
        }

        /**
         * Gives back the reservation of a required object that is built now.
         */
        private void release(final long size) {
            reserved = Math.max(0, reserved - size);
        }

        /**
         * Reserves the minimal size of an object that is built now (the object and its required
         *   containments).
         */
        private void reserve(final long size) {
            reserved += size;
        }

        /**
         * Turns the reservation of the object being created into a used object. Its required
         *   containments stay reserved until they are built.
         */
        private void use() {
            reserved = Math.max(0, reserved - 1);
            used += 1;
        }
    }
}
