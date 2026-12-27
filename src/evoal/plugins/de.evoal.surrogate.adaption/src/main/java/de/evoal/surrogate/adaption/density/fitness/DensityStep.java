package de.evoal.surrogate.adaption.density.fitness;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;

import jakarta.enterprise.inject.Vetoed;
import jakarta.inject.Inject;

import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.math.EvoalMath;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.optimisation.api.fitness.Goal;
import de.evoal.surrogate.adaption.AdaptionStep;
import de.evoal.surrogate.adaption.density.model.DensityData;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.io.ModelReader;
import de.evoal.surrogate.api.io.pson.Parameter;

/**
 * Adapts the predicted objectives by the probability density of the candidate with respect
 *   to the training data of the surrogate (DL types {@code 'kernel-density'} and
 *   {@code 'gaussian-density'}): {@code ŷ · p^r + (1 − p) / p^e} with
 *   {@code r = 'root-exponent'} and {@code e = exponent}. The density information has to be
 *   calculated during training (see the goodness-of-fit calculators
 *   {@code kernel-density-estimation} and {@code gaussian-density-estimation}).
 * <p>
 * The step adapts the goals among the outputs of the surrogate, which it finds as the optimisation function or as the
 *   function of a {@code 'problem-function'} (see {@link AdaptionStep}). It reads the densities of all inputs and
 *   outputs of the model.
 * <p>
 * The probability {@code p} is {@code min(1, density + 1/range)}, computed from the inputs
 *   ({@code source-based}), the prediction ({@code target-based}) or both. The source-based
 *   probability is the geometric mean over the inputs in the order of the model's inputs, so
 *   it is the same in every run.
 */
@Vetoed
public abstract class DensityStep extends AdaptionStep {
    /**
     * Calculates the probability of a candidate for a single predicted objective.
     */
    @FunctionalInterface
    private interface ProbabilityCalculator {
        double apply(TypedEObject candidate, String objective, double predicted);
    }

    @Inject
    private AttributeHelper attributes;

    /**
     * The density of one feature with the offset that avoids a probability of zero.
     *
     * @param feature The feature.
     * @param density Its density, restored from the model.
     * @param offset The inverse of its range, or 0 if it has no finite range.
     */
    record FeatureDensity(EStructuralFeature feature, DensityData density, double offset) {
        /**
         * @return {@code min(1, density + offset)} at the value.
         */
        double probability(final double value) {
            return Math.min(1.0, density.probability(value) + offset);
        }
    }

    /**
     * Restores the density data of a feature from the information stored with the model.
     */
    private final BiFunction<EStructuralFeature, Collection<Parameter>, DensityData> modelCreator;

    @Inject
    private FeatureBoundaries ranges;

    /**
     * The densities of the surrogate's input features, in the order of the model's inputs.
     */
    private List<FeatureDensity> sourceDensities = List.of();

    /**
     * The densities of the surrogate's output features, by the name of the feature.
     */
    private final Map<String, FeatureDensity> targetDensities = new HashMap<>();

    private double exponent;

    private String kind;

    private ProbabilityCalculator probabilityCalculator;

    private double rootExponent;

    /**
     * @param modelCreator Restores the density data of a feature from the information stored
     *   with the model, and throws if the information is not the one the step needs.
     */
    protected DensityStep(final BiFunction<EStructuralFeature, Collection<Parameter>, DensityData> modelCreator) {
        this.modelCreator = modelCreator;
    }

    @Override
    protected double adapt(final TypedEObject candidate, final String objective, final double predicted) {
        final double probability = probabilityCalculator.apply(candidate, objective, predicted);

        return adapt(predicted, probability, rootExponent, exponent);
    }

    /**
     * @param predicted The (possibly already adapted) prediction.
     * @param probability The probability of the candidate.
     * @param rootExponent The exponent of the probability that weights the prediction.
     * @param exponent The exponent of the probability in the penalty term.
     * @return {@code predicted · probability^rootExponent + (1 − probability) / probability^exponent}.
     */
    static double adapt(final double predicted, final double probability, final double rootExponent, final double exponent) {
        final double weightedPrediction = predicted * EvoalMath.pow(probability, rootExponent);
        final double penalty = (1 - probability) / EvoalMath.pow(probability, exponent);

        return weightedPrediction + penalty;
    }

    @Override
    public DensityStep init(final EObject configuration) {
        kind = attributes.<EEnumLiteral>lookup(configuration, "kind").getName();
        exponent = attributes.lookup(configuration, "exponent");
        rootExponent = attributes.lookup(configuration, "root-exponent");

        probabilityCalculator = calculatorOf(kind);

        return this;
    }

    /**
     * @param kind A literal of the DL enumeration {@code 'density-kind'}.
     * @return The calculation of the probability.
     */
    private ProbabilityCalculator calculatorOf(final String kind) {
        return switch(kind) {
            case "both" -> this::bothProbability;
            case "source-based" -> this::sourceBasedProbability;
            case "target-based" -> this::targetBasedProbability;
            default -> throw new IllegalStateException("The DL enumeration 'density-kind' has the literal '" + kind
                                                       + "', which the density adaption does not know.");
        };
    }

    /**
     * Restores the densities of the model's inputs and outputs and computes their offsets once.
     *
     * @return The goals among the outputs of the model.
     * @throws IllegalStateException if the surrogate model lacks the density information of
     *   the step, naming the feature and the estimation that stores it.
     */
    @Override
    protected Set<String> prepare(final List<Goal> goals) {
        final ModelFunctionData surrogate = surrogate();
        final ModelFunction function = surrogate.function();
        final ModelReader reader = surrogate.reader()
                                            .orElseThrow(() -> new IllegalStateException("The surrogate model has no reader for its stored information."));
        final ToDoubleFunction<EStructuralFeature> offsets = feature -> offsetOf(ranges.get(feature));

        final Function<EStructuralFeature, Collection<Parameter>> inputInformation = reader::getInputFeatureInformation;
        final Function<EStructuralFeature, Collection<Parameter>> outputInformation =
                reader::getOutputFeatureInformation;

        final Space inputs = function.getInput();
        final Space outputs = function.getOutput();
        sourceDensities = densitiesOf(inputs, inputInformation, modelCreator, offsets);
        final List<FeatureDensity> outputDensities = densitiesOf(outputs, outputInformation, modelCreator, offsets);
        for(final FeatureDensity density : outputDensities) {
            targetDensities.put(density.feature().getName(), density);
        }

        return goals.stream()
                    .map(Goal::name)
                    .filter(targetDensities::containsKey)
                    .collect(Collectors.toSet());
    }

    /**
     * @param features The features in the order of the model.
     * @param information The stored information of a feature.
     * @param creator Restores the density of a feature from its information.
     * @param offsets The offset of a feature.
     * @return The densities in the order of the features.
     */
    static List<FeatureDensity> densitiesOf(
            final Space features,
            final Function<EStructuralFeature, Collection<Parameter>> information,
            final BiFunction<EStructuralFeature, Collection<Parameter>, DensityData> creator,
            final ToDoubleFunction<EStructuralFeature> offsets) {
        final List<FeatureDensity> densities = new ArrayList<>();
        for(final EStructuralFeature feature : features) {
            final Collection<Parameter> stored = information.apply(feature);
            final DensityData data = creator.apply(feature, stored);
            final double offset = offsets.applyAsDouble(feature);
            densities.add(new FeatureDensity(feature, data, offset));
        }

        return List.copyOf(densities);
    }

    /**
     * Combines the source-based and the target-based probability.
     */
    private double bothProbability(final TypedEObject candidate, final String objective, final double predicted) {
        final double sourceBased = sourceBasedProbability(candidate, objective, predicted);
        final double targetBased = targetBasedProbability(candidate, objective, predicted);

        return sourceBased * targetBased;
    }

    private double sourceBasedProbability(final TypedEObject candidate, final String objective,
                                          final double predicted) {
        return sourceBasedProbability(sourceDensities, candidate);
    }

    /**
     * Geometric mean of the (offset) densities of the candidate's input values, the factors
     *   in the order of the list.
     *
     * @param densities The densities of the inputs in the order of the model's inputs.
     * @param candidate The candidate.
     * @return The source-based probability.
     */
    static double sourceBasedProbability(final List<FeatureDensity> densities, final TypedEObject candidate) {
        double result = 1.0;

        for(final FeatureDensity density : densities) {
            final double offsetProbability = density.probability(candidate.eGetAsDouble(density.feature()));

            result *= EvoalMath.pow(offsetProbability, 1.0 / densities.size());
        }

        return result;
    }

    /**
     * The (offset) density of the predicted value.
     */
    private double targetBasedProbability(final TypedEObject candidate, final String objective, final double predicted) {
        return targetDensities.get(objective).probability(predicted);
    }

    /**
     * The offset avoids a probability of zero. It is the inverse of the feature's range, or
     *   zero if the feature has no finite range.
     *
     * @param boundaries The boundaries of the feature, possibly {@code null}.
     */
    static double offsetOf(final FeatureBoundaries.Boundaries boundaries) {
        if(boundaries == null || boundaries.lower() == null || boundaries.upper() == null) {
            return 0.0;
        }

        final double range = boundaries.upper().doubleValue() - boundaries.lower().doubleValue();
        final boolean hasFiniteRange = Double.isFinite(range) && range > 0.0;

        return hasFiniteRange ? 1.0 / range : 0.0;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + " " + kind;
    }
}
