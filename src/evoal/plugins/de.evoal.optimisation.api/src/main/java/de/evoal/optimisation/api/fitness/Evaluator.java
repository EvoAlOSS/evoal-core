package de.evoal.optimisation.api.fitness;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalLong;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;

import de.evoal.core.api.cdi.Component;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

import de.evoal.optimisation.api.constraints.ConstraintEvaluation;
import de.evoal.optimisation.api.constraints.PartialViolationRecord;
import de.evoal.optimisation.api.constraints.ViolationRecord;
import de.evoal.optimisation.api.evaluation.ConfiguredEvaluationStrategy;
import de.evoal.optimisation.api.evaluation.EvaluationBudgetExhaustedException;
import de.evoal.optimisation.api.evaluation.EvaluationService;
import de.evoal.optimisation.api.evaluation.EvaluationStrategy;
import de.evoal.optimisation.api.evaluation.SampleAggregation;
import de.evoal.optimisation.api.model.OptimisationValueComparator;
import de.evoal.optimisation.main.evaluation.SingleEvaluation;

/**
 * Evaluates a candidate: the {@link EvaluationService} computes the objectives, the
 *   {@link ConstraintEvaluation} the violation record, the {@link FitnessPipeline} the fitness
 *   and the comparator the optimisation value. Every algorithm evaluates its candidates with
 *   an evaluator, so the four always belong together.
 * <p>
 * The {@link EvaluationStrategy} of the run decides how often the optimisation function is
 *   called for a new candidate: with several samples, the objectives of the candidate are
 *   aggregated ({@link ObjectiveSamples}) before the constraints, the pipeline and the
 *   comparator see them. The samples of a candidate are consecutive evaluations, so each has
 *   its own task stream, and every sample counts against the budget.
 * <p>
 * {@link #evaluateAll(List)} computes the objectives of a batch in parallel
 *   ({@link EvaluationService#evaluateAll(List)}). The aggregates, violation records, the
 *   fitness and the optimisation values are computed afterwards on the calling thread, in
 *   input order.
 * <p>
 * The evaluator binds its comparator to the layout of its pipeline when it is created
 *   ({@link OptimisationValueComparator#bind}), so a comparator that does not fit the fitness
 *   fails when the algorithm is created.
 */
@Dependent
public class Evaluator {
    /**
     * Computes the optimisation value from the objectives and the fitness.
     */
    @Inject @Dependent @Component
    private OptimisationValueComparator comparator;

    /**
     * Provides the evaluation strategy of the run, {@code null} for an evaluator that is
     *   created from its parts.
     */
    @Inject
    private ConfiguredEvaluationStrategy configuredStrategy;

    /**
     * Measures the constraints, {@code null} for an evaluator of a problem without
     *   constraints that is created from its parts.
     */
    @Inject
    private ConstraintEvaluation constraintEvaluation;

    /**
     * Evaluates and counts the candidates.
     */
    @Inject
    private EvaluationService evaluationService;

    /**
     * The evaluation strategy of an evaluator that is created from its parts.
     */
    private EvaluationStrategy givenStrategy = SingleEvaluation.INSTANCE;

    /**
     * Computes the fitness from the objectives.
     */
    @Inject
    private FitnessPipeline pipeline;

    /**
     * Creates an evaluator whose parts are injected.
     */
    public Evaluator() {
    }

    /**
     * Creates an evaluator from its parts that evaluates every candidate once.
     *
     * @param evaluationService Evaluates and counts the candidates.
     * @param pipeline Computes the fitness from the objectives.
     * @param comparator Computes the optimisation value from the objectives and the fitness.
     * @throws IllegalArgumentException if the comparator does not fit the layout of the pipeline.
     */
    public Evaluator(final EvaluationService evaluationService,
                     final FitnessPipeline pipeline,
                     final OptimisationValueComparator comparator) {
        this.evaluationService = evaluationService;
        this.pipeline = pipeline;
        this.comparator = comparator;
        bindComparator();
    }

    /**
     * Creates an evaluator from its parts that evaluates every candidate once.
     *
     * @param evaluationService Evaluates and counts the candidates.
     * @param constraintEvaluation Measures the constraints.
     * @param pipeline Computes the fitness from the objectives.
     * @param comparator Computes the optimisation value from the objectives and the fitness.
     */
    public Evaluator(final EvaluationService evaluationService,
                     final ConstraintEvaluation constraintEvaluation,
                     final FitnessPipeline pipeline,
                     final OptimisationValueComparator comparator) {
        this(evaluationService, pipeline, comparator);
        this.constraintEvaluation = constraintEvaluation;
    }

    /**
     * Creates an evaluator from its parts with an evaluation strategy, e.g., for tests.
     *
     * @param evaluationService Evaluates and counts the candidates.
     * @param pipeline Computes the fitness from the objectives.
     * @param comparator Computes the optimisation value from the objectives and the fitness.
     * @param strategy How often a candidate is evaluated.
     */
    public Evaluator(final EvaluationService evaluationService,
                     final FitnessPipeline pipeline,
                     final OptimisationValueComparator comparator,
                     final EvaluationStrategy strategy) {
        this(evaluationService, pipeline, comparator);
        this.givenStrategy = strategy;
    }

    /**
     * Binds the comparator to the layout of the pipeline, once the parts are injected or given.
     *
     * @throws IllegalArgumentException if the comparator does not fit the layout.
     */
    @PostConstruct
    private void bindComparator() {
        final FitnessLayout layout = pipeline.layout();
        comparator.bind(layout);
    }

    /**
     * @return The pessimistic confidence bound of the fitness for the rule of the best
     *   candidate so far: per component, the fitness plus the weight of the rule times the
     *   standard error s / sqrt(n), where s is the sample standard deviation of the component
     *   over the fitness of the n single samples. The pipeline computes the fitness of every
     *   sample with the violations of the aggregate, so the bound works for every pipeline
     *   and is pessimistic in every component, since the fitness is canonical. {@code null}
     *   if the rule does not rank by a bound or the candidate has fewer than two samples.
     */
    private FitnessBound boundOf(final TypedEObject input, final ObjectiveSamples samples,
                                 final ViolationRecord violations, final Fitness fitness) {
        final OptionalDouble weight = strategy().bestSoFar().boundWeight();
        final int numberOfSamples = samples.size();
        if(weight.isEmpty() || numberOfSamples < 2) {
            return null;
        }

        final List<Fitness> fitnessOfSamples = samples.samples()
                                                      .stream()
                                                      .map(sample -> pipeline.apply(input, sample, violations))
                                                      .toList();

        final double[] bounds = new double[fitness.size()];
        for(int component = 0; component < bounds.length; ++component) {
            final double[] valuesOfComponent = valuesOf(fitnessOfSamples, component);
            final double deviation = ObjectiveSamples.standardDeviation(valuesOfComponent);
            final double standardError = deviation / Math.sqrt(numberOfSamples);
            bounds[component] = fitness.value(component) + weight.getAsDouble() * standardError;
        }

        final FitnessLayout layout = fitness.layout();
        final Fitness boundedFitness = new Fitness(layout, bounds);
        final TypedEObject output = samples.aggregate();
        final OptimisationValue boundedValue = comparator.toValue(output, boundedFitness, violations);

        return new FitnessBound(boundedFitness, boundedValue);
    }

    /**
     * @return The number of candidates whose samples the remaining budget covers completely.
     */
    private int coveredCandidates(final int numberOfCandidates, final int samples) {
        final OptionalLong remaining = evaluationService.remainingEvaluations();

        final long remainingEvaluations = remaining.orElse(Long.MAX_VALUE);
        final long candidatesOfBudget = remainingEvaluations / samples;

        return (int) Math.min(numberOfCandidates, candidatesOfBudget);
    }

    /**
     * Evaluates a candidate.
     *
     * @param input The candidate (a point of the search space).
     * @return The objectives, the violation record, the fitness and the optimisation value.
     * @throws de.evoal.optimisation.api.evaluation.EvaluationBudgetExhaustedException if the
     *   evaluation budget is exhausted.
     */
    public Evaluation evaluate(final TypedEObject input) {
        return evaluate(input, PartialViolationRecord.EMPTY);
    }

    /**
     * Evaluates a candidate whose constraints are partly measured.
     *
     * @param input The candidate (a point of the search space).
     * @param known The degrees of the constraints measured before the evaluation. They are
     *   not measured again.
     * @return The objectives, the violation record, the fitness and the optimisation value.
     * @throws de.evoal.optimisation.api.evaluation.EvaluationBudgetExhaustedException if the
     *   evaluation budget does not cover all samples of the candidate.
     */
    public Evaluation evaluate(final TypedEObject input, final PartialViolationRecord known) {
        final int samples = strategy().samplesOfNewCandidates();
        final List<TypedEObject> outputs = outputsOf(input, samples);
        final ObjectiveSamples objectiveSamples = samplesOf(outputs);

        return toEvaluation(input, objectiveSamples, known);
    }

    /**
     * Evaluates a batch of candidates. If a budget with the policy {@code cut-off} does not
     *   cover all candidates, the first candidates whose samples it covers completely are
     *   evaluated and the result contains the exhaustion, so the evaluations equal the ones
     *   of a sequential run.
     *
     * @param inputs The candidates (points of the search space).
     * @return The evaluations of the first candidates and the exhaustion of the budget, if any.
     * @throws RuntimeException the failure of the evaluation with the lowest index, after all
     *   evaluations of the batch have ended.
     */
    public BatchEvaluation evaluateAll(final List<TypedEObject> inputs) {
        final int numberOfInputs = inputs.size();
        final List<PartialViolationRecord> known = Collections.nCopies(numberOfInputs, PartialViolationRecord.EMPTY);

        return evaluateAll(inputs, known);
    }

    /**
     * Evaluates a batch of candidates whose constraints are partly measured, like
     *   {@link #evaluateAll(List)}.
     *
     * @param inputs The candidates (points of the search space).
     * @param known The degrees of the constraints of every candidate measured before the
     *   evaluation, in the order of the candidates. They are not measured again.
     * @return The evaluations of the first candidates and the exhaustion of the budget, if any.
     * @throws IllegalArgumentException if the lists differ in size.
     * @throws RuntimeException the failure of the evaluation with the lowest index, after all
     *   evaluations of the batch have ended.
     */
    public BatchEvaluation evaluateAll(final List<TypedEObject> inputs, final List<PartialViolationRecord> known) {
        final int numberOfInputs = inputs.size();
        final int numberOfKnown = known.size();
        if(numberOfInputs != numberOfKnown) {
            throw new IllegalArgumentException("The batch has " + numberOfInputs + " candidates, but " + numberOfKnown
                                               + " partial violation records.");
        }

        final int samples = strategy().samplesOfNewCandidates();
        final int covered = coveredCandidates(numberOfInputs, samples);

        final List<TypedEObject> evaluated = inputs.subList(0, covered);
        final List<TypedEObject> repeatedInputs = repeated(evaluated, samples);
        final List<TypedEObject> outputs = evaluationService.evaluateAll(repeatedInputs);

        final List<Evaluation> evaluations = new ArrayList<>(covered);
        for(int i = 0; i < covered; ++i) {
            final List<TypedEObject> samplesOfCandidate = outputs.subList(i * samples, (i + 1) * samples);
            final TypedEObject input = evaluated.get(i);
            final ObjectiveSamples objectiveSamples = samplesOf(samplesOfCandidate);
            final PartialViolationRecord knownOfInput = known.get(i);
            final Evaluation evaluation = toEvaluation(input, objectiveSamples, knownOfInput);
            evaluations.add(evaluation);
        }

        final List<TypedEObject> beyondBudget = inputs.subList(covered, numberOfInputs);
        final EvaluationBudgetExhaustedException exhaustion = exhaustionBeyond(beyondBudget, samples);

        return new BatchEvaluation(evaluations, exhaustion);
    }

    /**
     * @return {@code true} iff a batch of more than one candidate is evaluated in parallel
     *   ({@link EvaluationService#evaluatesInParallel()}): the run has more than one thread,
     *   and the optimisation function is thread-safe.
     */
    public boolean evaluatesInParallel() {
        return evaluationService.evaluatesInParallel();
    }

    /**
     * @return The exhaustion that the service reports for the candidates beyond the budget,
     *   each with all its samples, {@code null} if there are none.
     */
    private EvaluationBudgetExhaustedException exhaustionBeyond(final List<TypedEObject> beyondBudget,
                                                                final int samples) {
        if(beyondBudget.isEmpty()) {
            return null;
        }

        final List<TypedEObject> repeatedInputs = repeated(beyondBudget, samples);

        return exhaustionFor(repeatedInputs);
    }

    /**
     * @return The exhaustion that the service reports for the evaluations beyond the budget.
     *   The service rejects them before making any of them.
     */
    private EvaluationBudgetExhaustedException exhaustionFor(final List<TypedEObject> beyondBudget) {
        try {
            evaluationService.evaluateAll(beyondBudget);
        } catch(final EvaluationBudgetExhaustedException e) {
            return e;
        }

        throw new IllegalStateException("The budget allowed more evaluations than reported.");
    }

    /**
     * @return The outputs of the evaluations of a new candidate, one per sample.
     */
    private List<TypedEObject> outputsOf(final TypedEObject input, final int samples) {
        if(samples == 1) {
            final TypedEObject output = evaluationService.evaluate(input);

            return List.of(output);
        }

        final List<TypedEObject> copies = Collections.nCopies(samples, input);

        return evaluationService.evaluateAll(copies);
    }

    /**
     * Evaluates every candidate once more and aggregates all its samples, e.g., the members
     *   of the population with the strategy {@code 're-evaluation'}. If a budget with the
     *   policy {@code cut-off} does not cover all candidates, the first candidates that it
     *   covers are evaluated and the result contains the exhaustion.
     *
     * @param inputs The candidates (points of the search space).
     * @param previous The evaluations of the candidates so far, in the order of the
     *   candidates. Their samples have an aggregation.
     * @return The new evaluations of the first candidates and the exhaustion of the budget,
     *   if any.
     * @throws IllegalArgumentException if the lists differ in size.
     */
    public BatchEvaluation reEvaluateAll(final List<TypedEObject> inputs, final List<Evaluation> previous) {
        final int numberOfInputs = inputs.size();
        final int numberOfPrevious = previous.size();
        if(numberOfInputs != numberOfPrevious) {
            throw new IllegalArgumentException("The batch has " + numberOfInputs + " candidates, but "
                                               + numberOfPrevious + " previous evaluations.");
        }

        final int covered = coveredCandidates(numberOfInputs, 1);

        final List<TypedEObject> evaluated = inputs.subList(0, covered);
        final List<TypedEObject> outputs = evaluationService.evaluateAll(evaluated);

        final List<Evaluation> evaluations = new ArrayList<>(covered);
        for(int i = 0; i < covered; ++i) {
            final TypedEObject output = outputs.get(i);
            final List<TypedEObject> newSamples = List.of(output);
            final ObjectiveSamples samples = previous.get(i)
                                                     .samples()
                                                     .with(newSamples);
            final TypedEObject input = evaluated.get(i);
            final Evaluation evaluation = toEvaluation(input, samples, PartialViolationRecord.EMPTY);
            evaluations.add(evaluation);
        }

        final List<TypedEObject> beyondBudget = inputs.subList(covered, numberOfInputs);
        final EvaluationBudgetExhaustedException exhaustion = exhaustionBeyond(beyondBudget, 1);

        return new BatchEvaluation(evaluations, exhaustion);
    }

    /**
     * @return Every input {@code samples} times in a row.
     */
    private static List<TypedEObject> repeated(final List<TypedEObject> inputs, final int samples) {
        if(samples == 1) {
            return inputs;
        }

        final int size = inputs.size() * samples;
        final List<TypedEObject> repeated = new ArrayList<>(size);
        for(final TypedEObject input : inputs) {
            final List<TypedEObject> copies = Collections.nCopies(samples, input);
            repeated.addAll(copies);
        }

        return repeated;
    }

    /**
     * @return The samples of a candidate with the outputs of its evaluations.
     */
    private ObjectiveSamples samplesOf(final List<TypedEObject> outputs) {
        final EvaluationStrategy strategy = strategy();
        if(!strategy.samples()) {
            final TypedEObject output = outputs.getFirst();

            return ObjectiveSamples.single(output);
        }

        final SampleAggregation aggregation = strategy.aggregation();

        return ObjectiveSamples.of(outputs, aggregation);
    }

    /**
     * @return The evaluation strategy: the one of the run, or the given one.
     */
    public EvaluationStrategy strategy() {
        return configuredStrategy == null ? givenStrategy : configuredStrategy.strategy();
    }

    /**
     * @return The evaluation of a candidate whose objectives are computed: the aggregate of
     *   its samples is the output.
     */
    private Evaluation toEvaluation(final TypedEObject input, final ObjectiveSamples samples,
                                    final PartialViolationRecord known) {
        final TypedEObject output = samples.aggregate();
        final ViolationRecord violations = constraintEvaluation == null
                ? ViolationRecord.NONE
                : constraintEvaluation.measure(input, output, known);
        final Fitness fitness = pipeline.apply(input, output, violations);
        final OptimisationValue value = comparator.toValue(output, fitness, violations);
        final FitnessBound bound = boundOf(input, samples, violations, fitness);

        return new Evaluation(output, fitness, value, violations, samples, bound);
    }

    /**
     * @return The values of a component of the fitness of every sample, in the order of the
     *   samples.
     */
    private static double[] valuesOf(final List<Fitness> fitnessOfSamples, final int component) {
        return fitnessOfSamples.stream()
                               .mapToDouble(fitness -> fitness.value(component))
                               .toArray();
    }
}
