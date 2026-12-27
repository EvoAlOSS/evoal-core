package de.evoal.surrogate.adaption.density.fitness;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import jakarta.enterprise.inject.Vetoed;
import jakarta.inject.Inject;

import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.math.EvoalMath;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.optimisation.api.fitness.FitnessContext;
import de.evoal.optimisation.api.fitness.Goal;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.io.ModelReader;
import de.evoal.surrogate.api.io.pson.Parameter;

import de.evoal.surrogate.adaption.AdaptionStep;
import de.evoal.surrogate.adaption.density.model.DensityData;

/**
 * Adapts the predicted objectives by the probability density of the candidate with respect
 *   to the training data of the surrogate (DL types {@code 'kernel-density'} and
 *   {@code 'gaussian-density'}): {@code v · p^r + (1 − p) / p^e} with
 *   {@code r = 'root-exponent'} and {@code e = exponent}, where {@code v} is the distance from
 *   the target of a target goal or the value of the objective of a minimise or maximise goal
 *   (see {@link AdaptionStep}). The density information has to be calculated during training
 *   (see the goodness-of-fit calculators {@code kernel-density-estimation} and
 *   {@code gaussian-density-estimation}).
 * <p>
 * The step adapts the goals among the outputs of the surrogate, which it finds as the optimisation function or as the
 *   function of a {@code 'problem-function'} (see {@link AdaptionStep}).
 * <p>
 * The probability of a feature at a value {@code x} is {@code p = min(pdf(x) · range, 1)} as in Plump et al. (2022,
 *   p. 6), with the density {@code pdf} of the feature and the range {@code max − min} of its training values. It is
 *   the ratio of the density to the uniform density over the range, so it does not depend on the unit of the feature.
 *   The probability of the candidate is computed from the inputs ({@code source-based}), from the prediction
 *   ({@code target-based}) or both:
 * <ul>
 *   <li>{@code source-based}: the geometric mean of the probabilities of all inputs at the candidate, in the order of
 *     the model's inputs, so it is the same in every run,</li>
 *   <li>{@code target-based}: the probability of the adapted goal at the prediction of the surrogate, also when the
 *     step follows another adaption,</li>
 *   <li>{@code both}: the product of both.</li>
 * </ul>
 * The step reads the densities of the features its kind uses: all inputs, the outputs that are adapted goals, or both.
 * <p>
 * Far from the training data {@code p = 0}: the kernel density of {@code 'kernel-density'} is exactly 0 from five
 *   bandwidths away from every training value, since Smile sums only the training values within {@code x ± 5h}, and
 *   the normal density of {@code 'gaussian-density'} underflows to 0. With positive exponents the adapted value is
 *   then {@code +∞}, the limit of the formula. An infinite value of the previous step in a chain stays as it is, so a
 *   chain gives no NaN where {@code p = 0}. A feature whose training values are all the same has the range 0 and so
 *   {@code p = 0} everywhere: if the kind uses it, the run stops at its start.
 */
@Vetoed
public abstract class DensityStep extends AdaptionStep {
    @Inject
    private AttributeHelper attributes;

    private double exponent;

    private Kind kind;

    /**
     * Restores the density data of a feature from the information stored with the model.
     */
    private final BiFunction<EStructuralFeature, Collection<Parameter>, DensityData> modelCreator;

    /**
     * The probability of a candidate, built when the step is prepared.
     */
    private Probability probability;

    private double rootExponent;

    /**
     * @param modelCreator Restores the density data of a feature from the information stored
     *   with the model, and throws if the information is not the one the step needs.
     */
    protected DensityStep(final BiFunction<EStructuralFeature, Collection<Parameter>, DensityData> modelCreator) {
        this.modelCreator = modelCreator;
    }

    @Override
    protected double adapt(final FitnessContext context, final Goal goal, final double value) {
        final double probabilityOfCandidate = probability.of(context, goal);

        return adapt(value, probabilityOfCandidate, rootExponent, exponent);
    }

    /**
     * @param value The (possibly already adapted) value: the distance from the target of a target goal or the value of
     *   the objective of a minimise or maximise goal.
     * @param probability The probability of the candidate.
     * @param rootExponent The exponent of the probability that weights the value.
     * @param exponent The exponent of the probability in the penalty term.
     * @return The value itself if it is infinite, else
     *   {@code value · probability^rootExponent + (1 − probability) / probability^exponent}. An infinite value comes
     *   from the previous step of a chain, e.g. from {@code p = 0}, and would give NaN for {@code p = 0} here.
     */
    static double adapt(final double value, final double probability, final double rootExponent,
                        final double exponent) {
        if(Double.isInfinite(value)) {
            return value;
        }

        final double weightedValue = value * EvoalMath.pow(probability, rootExponent);
        final double penalty = (1 - probability) / EvoalMath.pow(probability, exponent);

        return weightedValue + penalty;
    }

    /**
     * @param features The features in the order of the model.
     * @param information The stored information of a feature.
     * @param creator Restores the density of a feature from its information.
     * @return The densities in the order of the features.
     */
    static List<FeatureDensity> densitiesOf(
            final Space features,
            final Function<EStructuralFeature, Collection<Parameter>> information,
            final BiFunction<EStructuralFeature, Collection<Parameter>, DensityData> creator) {
        final List<FeatureDensity> densities = new ArrayList<>();
        for(final EStructuralFeature feature : features) {
            final Collection<Parameter> stored = information.apply(feature);
            final DensityData data = creator.apply(feature, stored);
            densities.add(new FeatureDensity(feature, data));
        }

        return List.copyOf(densities);
    }

    /**
     * Restores the densities of the outputs that are adapted goals. An output that is no goal does not matter, also
     *   if the model stores no density for it.
     *
     * @param outputs The outputs of the model.
     * @param adaptedGoals The names of the adapted goals.
     * @param information The stored information of an output.
     * @param creator Restores the density of an output from its information.
     * @return The densities of the adapted goals, in the order of the outputs.
     */
    static List<FeatureDensity> densitiesOfGoals(
            final Space outputs,
            final Set<String> adaptedGoals,
            final Function<EStructuralFeature, Collection<Parameter>> information,
            final BiFunction<EStructuralFeature, Collection<Parameter>, DensityData> creator) {
        final Stream<EStructuralFeature> goalFeatures = outputs.stream()
                                                               .filter(output -> isAdapted(output, adaptedGoals));
        final Space adaptedOutputs = outputs.subSpace(goalFeatures);

        return densitiesOf(adaptedOutputs, information, creator);
    }

    /**
     * @return The step and its kind, for messages, e.g. {@code 'kernel-density' with the kind 'both'}.
     */
    private String describe() {
        final String type = typeNameOf(this);

        return type + " with the kind '" + kind.literal() + "'";
    }

    @Override
    public DensityStep init(final EObject configuration) {
        final String literal = attributes.<EEnumLiteral>lookup(configuration, "kind").getName();
        kind = Kind.of(literal);
        exponent = attributes.lookup(configuration, "exponent");
        rootExponent = attributes.lookup(configuration, "root-exponent");

        return this;
    }

    /**
     * @return {@code true} if the output is one of the adapted goals.
     */
    private static boolean isAdapted(final EStructuralFeature output, final Set<String> adaptedGoals) {
        final String name = output.getName();

        return adaptedGoals.contains(name);
    }

    /**
     * Restores the densities of the features the kind uses: all inputs of the model, the outputs that are adapted
     *   goals, or both. Without an adapted goal the step reads no density.
     *
     * @return The goals among the outputs of the model.
     * @throws IllegalStateException if the surrogate model lacks the density information of
     *   the step, naming the feature and the estimation that stores it, or if the training values of a feature the
     *   kind uses are all the same, naming the feature, the model and the kind.
     */
    @Override
    protected Set<String> prepare(final List<Goal> goals) {
        final ModelFunctionData surrogate = surrogate();
        final ModelFunction function = surrogate.function();
        final Space outputs = function.getOutput();
        final Set<String> adaptedGoals = goalsAmongOutputs(goals, outputs);
        if(adaptedGoals.isEmpty()) {
            return adaptedGoals;
        }

        final ModelReader reader = surrogate.reader()
                                            .orElseThrow(() -> new IllegalStateException(
                                                    "The surrogate model has no reader for its stored information."));
        final List<FeatureDensity> sourceDensities = kind.usesInputs()
                                                     ? sourceDensitiesOf(function, reader)
                                                     : List.of();
        final Map<String, FeatureDensity> targetDensities = kind.usesPrediction()
                                                            ? targetDensitiesOf(function, reader, adaptedGoals)
                                                            : Map.of();
        probability = new Probability(kind, sourceDensities, targetDensities);

        return adaptedGoals;
    }

    /**
     * A feature whose training values are all the same has the range 0, so its probability is 0 at every value.
     *
     * @param densities The densities of the features the step uses.
     * @param model The name of the surrogate model.
     * @param step The step and its kind, for the message.
     * @throws IllegalStateException if a feature has the range 0, naming the feature, the model and the step with its
     *   kind.
     */
    static void requireNoConstantFeature(final List<FeatureDensity> densities, final String model,
                                         final String step) {
        for(final FeatureDensity density : densities) {
            if(density.isConstant()) {
                final String feature = density.feature().getName();
                throw new IllegalStateException("The training values of the feature '" + feature + "' of the"
                                                + " surrogate model '" + model + "' are all the same, so the"
                                                + " probability min(pdf · range, 1) of " + step + " is 0 for every"
                                                + " candidate. Use a kind that does not use the feature, or a model"
                                                + " without it.");
            }
        }
    }

    /**
     * Geometric mean of the probabilities of the candidate's input values, the factors in
     *   the order of the list.
     *
     * @param densities The densities of the inputs in the order of the model's inputs.
     * @param candidate The candidate.
     * @return The source-based probability.
     */
    static double sourceBasedProbability(final List<FeatureDensity> densities, final TypedEObject candidate) {
        double result = 1.0;

        for(final FeatureDensity density : densities) {
            final EStructuralFeature feature = density.feature();
            final double value = candidate.eGetAsDouble(feature);
            final double probabilityOfInput = density.probability(value);

            result *= EvoalMath.pow(probabilityOfInput, 1.0 / densities.size());
        }

        return result;
    }

    /**
     * @return The densities of all inputs of the model, in the order of its inputs.
     * @throws IllegalStateException if the information of an input is missing or its training values are all the
     *   same.
     */
    private List<FeatureDensity> sourceDensitiesOf(final ModelFunction function, final ModelReader reader) {
        final Space inputs = function.getInput();
        final Function<EStructuralFeature, Collection<Parameter>> information = reader::getInputFeatureInformation;
        final List<FeatureDensity> densities = densitiesOf(inputs, information, modelCreator);
        final String model = function.getModelName();
        final String step = describe();
        requireNoConstantFeature(densities, model, step);

        return densities;
    }

    /**
     * @return The densities of the outputs that are adapted goals, by their name.
     * @throws IllegalStateException if the information of such an output is missing or its training values are all the
     *   same.
     */
    private Map<String, FeatureDensity> targetDensitiesOf(final ModelFunction function, final ModelReader reader,
                                                          final Set<String> adaptedGoals) {
        final Space outputs = function.getOutput();
        final Function<EStructuralFeature, Collection<Parameter>> information = reader::getOutputFeatureInformation;
        final List<FeatureDensity> densities = densitiesOfGoals(outputs, adaptedGoals, information, modelCreator);
        final String model = function.getModelName();
        final String step = describe();
        requireNoConstantFeature(densities, model, step);

        return densities.stream()
                        .collect(Collectors.toMap(density -> density.feature().getName(), density -> density));
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + " " + kind.literal();
    }

    /**
     * The density of one feature and its probability at a value.
     *
     * @param feature The feature.
     * @param density Its density, restored from the model.
     */
    record FeatureDensity(EStructuralFeature feature, DensityData density) {
        /**
         * @return {@code true} if the training values of the feature are all the same (range 0).
         */
        boolean isConstant() {
            final double range = density.range();

            return range == 0.0;
        }

        /**
         * @return {@code p = min(pdf(value) · range, 1)} with the range of the training values.
         */
        double probability(final double value) {
            final double pdf = density.probability(value);
            final double range = density.range();

            return Math.min(pdf * range, 1.0);
        }
    }

    /**
     * The literals of the DL enumeration {@code 'density-kind'}: whether the probability uses the inputs of the
     *   candidate, the prediction or both.
     */
    enum Kind {
        BOTH("both", true, true),
        SOURCE_BASED("source-based", true, false),
        TARGET_BASED("target-based", false, true);

        private final String literal;

        private final boolean usesInputs;

        private final boolean usesPrediction;

        /**
         * @param literal The literal of the DL enumeration.
         * @param usesInputs Whether the probability uses the inputs of the candidate (source-based).
         * @param usesPrediction Whether the probability uses the prediction (target-based).
         */
        Kind(final String literal, final boolean usesInputs, final boolean usesPrediction) {
            this.literal = literal;
            this.usesInputs = usesInputs;
            this.usesPrediction = usesPrediction;
        }

        /**
         * @return The literal of the DL enumeration.
         */
        String literal() {
            return literal;
        }

        /**
         * @param literal A literal of the DL enumeration {@code 'density-kind'}.
         * @return The kind of the literal.
         * @throws IllegalStateException if the density adaption does not know the literal.
         */
        static Kind of(final String literal) {
            return Arrays.stream(values())
                         .filter(kind -> kind.literal.equals(literal))
                         .findFirst()
                         .orElseThrow(() -> new IllegalStateException("The DL enumeration 'density-kind' has the"
                                                                      + " literal '" + literal + "', which the"
                                                                      + " density adaption does not know."));
        }

        /**
         * @return Whether the probability uses the inputs of the candidate.
         */
        boolean usesInputs() {
            return usesInputs;
        }

        /**
         * @return Whether the probability uses the prediction of the surrogate.
         */
        boolean usesPrediction() {
            return usesPrediction;
        }
    }

    /**
     * The probability of a candidate for an adapted goal.
     *
     * @param kind What the probability uses.
     * @param sourceDensities The densities of all inputs in the order of the model's inputs, empty if the kind does not
     *   use the inputs.
     * @param targetDensities The densities of the adapted goals by their name, empty if the kind does not use the
     *   prediction.
     */
    record Probability(Kind kind, List<FeatureDensity> sourceDensities, Map<String, FeatureDensity> targetDensities) {
        /**
         * @param context The candidate and the result of the optimisation function for it, the prediction.
         * @param goal The adapted goal.
         * @return The source-based probability, the target-based probability at the prediction, or their product.
         */
        double of(final FitnessContext context, final Goal goal) {
            final TypedEObject candidate = context.input();
            final double sourceBased = kind.usesInputs() ? sourceBasedProbability(sourceDensities, candidate) : 1.0;
            final double targetBased = kind.usesPrediction() ? targetBasedProbability(context, goal) : 1.0;

            return sourceBased * targetBased;
        }

        /**
         * @return The probability of the goal's output at the prediction of the surrogate, not at a value that an
         *   earlier adaption changed.
         */
        private double targetBasedProbability(final FitnessContext context, final Goal goal) {
            final TypedEObject objectives = context.objectives();
            final double prediction = objectives.eGetAsDouble(goal.objective());
            final FeatureDensity density = targetDensities.get(goal.name());

            return density.probability(prediction);
        }
    }
}
