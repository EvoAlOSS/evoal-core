package de.evoal.optimisation.ea.main;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.ecore.info.BoundaryExtractor;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.languages.paths.PathEvaluator;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.expressions.PathExpression;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.PropertyScope;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.correlations.BuildingBlock;
import de.evoal.optimisation.api.correlations.Correlation;
import de.evoal.optimisation.api.correlations.CorrelationKind;
import de.evoal.optimisation.api.correlations.Correlations;
import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;
import de.evoal.optimisation.ea.Candidates;
import de.evoal.optimisation.ea.api.genotype.BinaryChromosome;
import de.evoal.optimisation.ea.api.genotype.BoundaryHandling;
import de.evoal.optimisation.ea.api.genotype.Chromosome;
import de.evoal.optimisation.ea.api.genotype.DoubleChromosome;
import de.evoal.optimisation.ea.api.genotype.Genes;
import de.evoal.optimisation.ea.api.genotype.Genotype;
import de.evoal.optimisation.ea.api.operators.MutationOperator;
import de.evoal.optimisation.ea.api.operators.RecombinationOperator;
import de.evoal.optimisation.ea.main.correlation.CorrelationTransfer;
import de.evoal.optimisation.ea.main.correlation.Linkage;
import de.evoal.optimisation.ea.main.operators.CorrelationAwareMutation;
import de.evoal.optimisation.ea.main.operators.GaussianMutation;
import de.evoal.optimisation.ea.main.operators.LinkageCrossover;
import de.evoal.optimisation.ea.main.operators.UniformCrossover;
import de.evoal.optimisation.ea.main.statistics.LinkageStatistics;

/**
 * The correlation-aware operators in the {@link Variation}: x lives in a double chromosome,
 *   y in a Gray chromosome; x and y are correlated with rho = 1 or form a building block.
 */
public class CorrelationVariationTest {
    private final EAttribute x = bounded(Candidates.real("x"), -1.0, 1.0);
    private final EAttribute y = bounded(Candidates.real("y"), -1.0, 1.0);
    private final Space space = Candidates.space(x, y);
    private final Genotype genotype = new Genotype(
            List.of(new DoubleChromosome(List.of(x), new double[] {-1.0}, new double[] {1.0}),
                    new BinaryChromosome(List.of(y), new BinaryChromosome.Kind[] {BinaryChromosome.Kind.REAL},
                                         new double[] {-1.0}, new double[] {1.0}, 16, true)),
            space);
    private final CorrelationTransfer transfer = new CorrelationTransfer(
            List.of(new Correlation(1, x, y, 1.0, null, null, CorrelationKind.LINEAR)), 0.0, new FeatureBoundaries(),
            "test");
    private final Linkage linkage = new Linkage(transfer.correlations());

    @Test
    public void aFeatureOfAGrayChromosomeIsAnAnchorAlthoughTheParentLiesOffItsGrid() {
        // given: y (Gray, 16 bits) comes first in the building block, and 0.5 is not on the grid of
        // y. The uniform crossover only exchanges the chromosome of x, so y of the first child comes
        // from the first parent.
        final Linkage block = new Linkage(List.of(new BuildingBlock(1, List.of(y, x))));
        final RecombinationOperator crossover = new LinkageCrossover(new UniformCrossover(1.0, 1.0), block);
        final OperatorPlan plan = new OperatorPlan(List.of(new OperatorUse<>(crossover, 0, "test/recombination")),
                                                   List.of());
        final Variation variation = new Variation(genotype, plan, BoundaryHandling.STICK, RandomService.withSeed(5));

        // when
        final List<Offspring> children = variation.recombine(parent(0.5, 0.5), parent(-0.5, -0.5));
        final Candidate a = variation.toCandidate(children.get(0));

        // then: y anchors the building block, so x returns to the value of the first parent and the child keeps its
        // genome (without the anchor, x would anchor and y would come from the second parent)
        Assertions.assertEquals(0.5, (Double) a.input().eGet(x));
        Assertions.assertEquals(0.5, (Double) a.input().eGet(y), 2.0 / 65535);
        Assertions.assertNull(a.lineage().properties().get(Variation.OPERATORS));
    }

    @Test
    public void aLinkageCrossoverKeepsABuildingBlockFromTheSameParent() {
        // given: x and y form a building block, and the uniform crossover only exchanges the chromosome of x
        final Linkage block = new Linkage(List.of(new BuildingBlock(1, List.of(x, y))));
        final RecombinationOperator crossover = new LinkageCrossover(new UniformCrossover(1.0, 1.0), block);
        final OperatorPlan plan = new OperatorPlan(List.of(new OperatorUse<>(crossover, 0, "test/recombination")),
                                                   List.of());
        final Variation variation = new Variation(genotype, plan, BoundaryHandling.STICK, RandomService.withSeed(5));

        // when
        final List<Offspring> children = variation.recombine(parent(0.5, 0.5), parent(-0.5, -0.5));
        final Candidate a = variation.toCandidate(children.get(0));
        final Candidate b = variation.toCandidate(children.get(1));

        // then: x was exchanged, so y follows
        Assertions.assertEquals(-0.5, (Double) a.input().eGet(y), 2.0 / 65535);
        Assertions.assertEquals(0.5, (Double) b.input().eGet(y), 2.0 / 65535);
        Assertions.assertEquals(List.of("y with x"), a.lineage().properties().get(Variation.LINKED_FEATURES));
    }

    @Test
    public void aLinkageCrossoverKeepsXAndYFromTheSameParent() {
        // given: the uniform crossover only exchanges the chromosome of x
        final RecombinationOperator crossover = new LinkageCrossover(new UniformCrossover(1.0, 1.0), linkage);
        final OperatorPlan plan = new OperatorPlan(List.of(new OperatorUse<>(crossover, 0, "test/recombination")),
                                                   List.of());
        final Variation variation = new Variation(genotype, plan, BoundaryHandling.STICK, RandomService.withSeed(5));

        // when
        final List<Offspring> children = variation.recombine(parent(0.5, 0.5), parent(-0.5, -0.5));
        final Candidate a = variation.toCandidate(children.get(0));
        final Candidate b = variation.toCandidate(children.get(1));

        // then: x was exchanged, so y follows
        Assertions.assertEquals(-0.5, (Double) a.input().eGet(x));
        Assertions.assertEquals(-0.5, (Double) a.input().eGet(y), 2.0 / 65535);
        Assertions.assertEquals(0.5, (Double) b.input().eGet(y), 2.0 / 65535);
        Assertions.assertEquals(List.of("y with x"), a.lineage().properties().get(Variation.LINKED_FEATURES));
    }

    @Test
    public void aMutationOfXIsPropagatedToYInTheOtherChromosome() {
        // given: the gaussian mutation only changes the chromosome of x
        final MutationOperator mutation = new CorrelationAwareMutation(new GaussianMutation(1.0, 1.0, 0.2), transfer,
                                                                       1);
        final OperatorPlan plan = new OperatorPlan(List.of(),
                                                   List.of(new OperatorUse<>(mutation, 0, "test/mutation")));
        final Variation variation = new Variation(genotype, plan, BoundaryHandling.STICK, RandomService.withSeed(5));
        final Candidate parent = parent(0.0, 0.0);
        final Offspring child = new Offspring(genotype.encode(parent.input()), List.of(parent), null);

        // when
        variation.mutate(child);
        final Candidate candidate = variation.toCandidate(child);

        // then: y follows x (up to the precision of the Gray code)
        final double xValue = (Double) candidate.input().eGet(x);
        final double yValue = (Double) candidate.input().eGet(y);
        Assertions.assertNotEquals(0.0, xValue);
        Assertions.assertEquals(xValue, yValue, 2.0 / 65535);
        Assertions.assertEquals(List.of("x"), candidate.lineage().properties().get(Variation.PRIMARY_FEATURES));
        Assertions.assertEquals(List.of("y from x (1.0)"),
                                candidate.lineage().properties().get(Variation.PROPAGATED_FEATURES));
        Assertions.assertEquals(List.of("correlation-aware-mutation(gaussian-mutation)"),
                                candidate.lineage().properties().get(Variation.OPERATORS));
    }

    @Test
    public void aRecombinationThatDoesNotFireIsNotCounted() {
        final BuildingBlock block = new BuildingBlock(1, List.of(x, y));
        final LinkageStatistics statistics = new LinkageStatistics();
        statistics.setUp(List.of(block));
        final RecombinationOperator crossover = new UniformCrossover(0.0, 1.0);
        final OperatorPlan plan = new OperatorPlan(List.of(new OperatorUse<>(crossover, 0, "test/recombination")),
                                                   List.of());
        final Variation variation = new Variation(genotype, plan, BoundaryHandling.STICK, RandomService.withSeed(5),
                                                  statistics);

        variation.recombine(parent(0.5, 0.5), parent(-0.5, -0.5));
        final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();
        statistics.contributeTo(iteration);

        Assertions.assertEquals(0L, iteration.getMetrics().get(LinkageStatistics.CHILDREN + "building-block-1"));
    }

    private static EAttribute bounded(final EAttribute feature, final double lower, final double upper) {
        final Optional<BoundaryExtractor.Bound> lowerBound = Optional.of(new BoundaryExtractor.Bound(lower, true));
        final Optional<BoundaryExtractor.Bound> upperBound = Optional.of(new BoundaryExtractor.Bound(upper, true));
        FeatureBoundaries.annotate(feature, new BoundaryExtractor.Extracted(lowerBound, upperBound));
        return feature;
    }

    /**
     * @return The candidate of a child of the parent (0, 0) after the mutations of the plan.
     */
    private Candidate mutatedChild(final MutationOperator mutation) {
        final OperatorUse<MutationOperator> use = new OperatorUse<>(mutation, 0, "test/mutation");
        final OperatorPlan plan = new OperatorPlan(List.of(), List.of(use));
        final Variation variation = new Variation(genotype, plan, BoundaryHandling.STICK, RandomService.withSeed(5));
        final Candidate parent = parent(0.0, 0.0);
        final Offspring child = new Offspring(genotype.encode(parent.input()), List.of(parent), null);

        variation.mutate(child);

        return variation.toCandidate(child);
    }

    private Candidate parent(final double xValue, final double yValue) {
        final TypedEObject input = space.newEObject();
        input.eSet(x, xValue);
        input.eSet(y, yValue);

        return Candidate.evaluated(input, Candidates.withFitness(0.0).evaluation(), Lineage.NONE);
    }

    @Test
    public void theLinkageStatisticsCountTheBuildingBlockBeforeAndAfterTheLinkageStep() {
        // given: x and y form a building block. The uniform crossover exchanges x, the linkage step
        // brings y along.
        final BuildingBlock block = new BuildingBlock(1, List.of(x, y));
        final LinkageStatistics statistics = new LinkageStatistics();
        statistics.setUp(List.of(block));
        final Linkage linkageOfTheBlock = new Linkage(List.of(block));
        final RecombinationOperator crossover = new LinkageCrossover(new UniformCrossover(1.0, 1.0), linkageOfTheBlock);
        final OperatorPlan plan = new OperatorPlan(List.of(new OperatorUse<>(crossover, 0, "test/recombination")),
                                                   List.of());
        final Variation variation = new Variation(genotype, plan, BoundaryHandling.STICK, RandomService.withSeed(5),
                                                  statistics);

        // when
        variation.recombine(parent(0.5, 0.5), parent(-0.5, -0.5));
        final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();
        statistics.contributeTo(iteration);

        // then: both children are counted, preserved after the linkage step, not before it
        Assertions.assertEquals(2L, iteration.getMetrics().get(LinkageStatistics.CHILDREN + "building-block-1"));
        Assertions.assertEquals(2L, iteration.getMetrics().get(LinkageStatistics.PRESERVED + "building-block-1"));
        final String preservedBefore = LinkageStatistics.PRESERVED_BEFORE + "building-block-1";
        Assertions.assertEquals(0L, iteration.getMetrics().get(preservedBefore));
    }

    @Nested
    @DisplayName("given a correlation-aware mutation that uses no correlation")
    class WithoutCorrelations {
        private final CorrelationTransfer none = new CorrelationTransfer(List.of(), 0.0, new FeatureBoundaries(),
                                                                         "test");

        private final MutationOperator mutation = new CorrelationAwareMutation(new GaussianMutation(1.0, 1.0, 0.2),
                                                                               none, 1);

        @Test
        @DisplayName("every property it records is defined by the algorithm for a DDL without correlations")
        public void everyRecordedPropertyIsDefined() {
            // given: the definitions of the evolutionary algorithm for a DDL without correlations
            final ExecutionRecorder recorder = new ExecutionRecorder();
            EvolutionaryAlgorithm.defineVariationProperties(recorder, Correlations.NONE, new LinkageStatistics());

            // when
            final Candidate candidate = mutatedChild(mutation);

            // then: recording the relationship does not fail with an undefined property
            final Map<String, Object> properties = candidate.lineage().properties();
            Assertions.assertFalse(properties.isEmpty());
            for(final Map.Entry<String, Object> property : properties.entrySet()) {
                Assertions.assertDoesNotThrow(() -> recorder.requireProperty(property.getKey(),
                                                                             PropertyScope.RELATIONSHIP,
                                                                             property.getValue()),
                                              property.getKey());
            }
        }

        @Test
        @DisplayName("it applies the wrapped mutation and records neither primary nor propagated features")
        public void onlyTheWrappedMutationIsApplied() {
            // when
            final Candidate candidate = mutatedChild(mutation);

            // then: x changed, y did not follow (up to the precision of the Gray code), and only the
            // properties of every variation are recorded
            final Map<String, Object> properties = candidate.lineage().properties();
            Assertions.assertNotEquals(0.0, (Double) candidate.input().eGet(x));
            Assertions.assertEquals(0.0, (Double) candidate.input().eGet(y), 2.0 / 65535);
            Assertions.assertEquals(List.of("correlation-aware-mutation(gaussian-mutation)"),
                                    properties.get(Variation.OPERATORS));
            Assertions.assertNull(properties.get(Variation.PRIMARY_FEATURES));
            Assertions.assertNull(properties.get(Variation.PROPAGATED_FEATURES));
        }
    }

    @Nested
    @DisplayName("given the definitions of the evolutionary algorithm")
    class Definitions {
        private final ExecutionRecorder recorder = new ExecutionRecorder();

        @Test
        @DisplayName("with only a building block only the linked features of the linkage crossover are defined")
        public void aBuildingBlockAloneDefinesOnlyTheLinkedFeatures() {
            // given
            final Correlations blockOnly = new Correlations(List.of(new BuildingBlock(1, List.of(x, y))));

            // when
            EvolutionaryAlgorithm.defineVariationProperties(recorder, blockOnly, new LinkageStatistics());

            // then
            Assertions.assertFalse(defined(Variation.PRIMARY_FEATURES));
            Assertions.assertFalse(defined(Variation.PROPAGATED_FEATURES));
            Assertions.assertTrue(defined(Variation.LINKED_FEATURES));
        }

        @Test
        @DisplayName("with a correlation the properties of both correlation-aware operators are defined")
        public void aCorrelationDefinesThePropertiesOfBothOperators() {
            // given
            final Correlations correlations = new Correlations(transfer.correlations());

            // when
            EvolutionaryAlgorithm.defineVariationProperties(recorder, correlations, new LinkageStatistics());

            // then
            Assertions.assertTrue(defined(Variation.PRIMARY_FEATURES));
            Assertions.assertTrue(defined(Variation.PROPAGATED_FEATURES));
            Assertions.assertTrue(defined(Variation.LINKED_FEATURES));
        }

        private boolean defined(final String property) {
            return recorder.findPropertyDefinition(property, PropertyScope.RELATIONSHIP).isPresent();
        }

        @Test
        @DisplayName("without correlations or building blocks only the operators and the changed features are defined")
        public void withoutCorrelationsOnlyTheOperatorsAndTheChangedFeaturesAreDefined() {
            // when
            EvolutionaryAlgorithm.defineVariationProperties(recorder, Correlations.NONE, new LinkageStatistics());

            // then
            Assertions.assertTrue(defined(Variation.OPERATORS));
            Assertions.assertTrue(defined(Variation.CHANGED_FEATURES));
            Assertions.assertFalse(defined(Variation.PRIMARY_FEATURES));
            Assertions.assertFalse(defined(Variation.PROPAGATED_FEATURES));
            Assertions.assertFalse(defined(Variation.LINKED_FEATURES));
        }
    }

    /**
     * A mutation that counts 7 genes and whose check rejects every chromosome.
     */
    private static final class RejectingMutation implements MutationOperator {
        @Override
        public void check(final Chromosome chromosome) throws InitializationException {
            throw new InitializationException("rejected " + chromosome);
        }

        @Override
        public int geneCount(final Genes genes) {
            return 7;
        }

        @Override
        public OptionalDouble geneProbability() {
            return OptionalDouble.empty();
        }

        @Override
        public MutationOperator init(final EObject configuration) {
            return this;
        }

        @Override
        public void mutate(final Genes genes, final double geneProbability, final RandomGenerator random) {
        }

        @Override
        public String name() {
            return "rejecting-mutation";
        }

        @Override
        public double probability() {
            return 1.0;
        }
    }

    /**
     * A gene exchange whose check rejects every chromosome.
     */
    private static final class RejectingCrossover extends UniformCrossover {
        private RejectingCrossover() {
            super(1.0, 0.5);
        }

        @Override
        public void check(final Chromosome chromosome) throws InitializationException {
            throw new InitializationException("rejected " + chromosome);
        }
    }

    @Nested
    @DisplayName("given a wrapped operator")
    class Delegation {
        private final Chromosome chromosome = genotype.chromosomes().getFirst();

        @Test
        @DisplayName("the linkage crossover is rejected where the wrapped crossover is")
        public void theCrossoverChecksTheWrappedCrossover() {
            // given
            final RecombinationOperator crossover = new LinkageCrossover(new RejectingCrossover(), linkage);

            // when
            final InitializationException exception = Assertions.assertThrows(InitializationException.class,
                                                                               () -> crossover.check(chromosome));

            // then
            Assertions.assertTrue(exception.getMessage().startsWith("rejected"), exception.getMessage());
        }

        @Test
        @DisplayName("the correlation-aware mutation counts the genes as the wrapped mutation does")
        public void theGeneCountIsThatOfTheWrappedMutation() {
            // given
            final MutationOperator mutation = new CorrelationAwareMutation(new RejectingMutation(), transfer, 1);
            final Genes genes = genotype.encode(parent(0.0, 0.0).input()).chromosomes().getFirst();

            // when
            final int geneCount = mutation.geneCount(genes);

            // then
            Assertions.assertEquals(7, geneCount);
        }

        @Test
        @DisplayName("the correlation-aware mutation is rejected where the wrapped mutation is")
        public void theMutationChecksTheWrappedMutation() {
            // given
            final MutationOperator mutation = new CorrelationAwareMutation(new RejectingMutation(), transfer, 1);

            // when
            final InitializationException exception = Assertions.assertThrows(InitializationException.class,
                                                                               () -> mutation.check(chromosome));

            // then
            Assertions.assertTrue(exception.getMessage().startsWith("rejected"), exception.getMessage());
        }
    }

    @Nested
    @DisplayName("given the correlation-aware operators on every kind of chromosome")
    class ChromosomeTypes {
        private static final String MODEL_CHROMOSOME = "model-chromosome";

        private static final List<String> WRAPPERS = List.of("correlation-aware-mutation", "linkage-crossover");

        private final EObject module = LanguageHelper.loadFromClasspath(
                "de/evoal/optimisation/ea/test/wrappers/wrappers.ol");

        @Test
        @DisplayName("they are rejected on a model chromosome, also inside a 'single-choice-mutation'")
        public void aModelChromosomeIsRejected() {
            // when
            final List<Map.Entry<Instance, List<Object>>> onModels = selections(true);

            // then: the path of the @Requires selects nothing
            Assertions.assertEquals(3, onModels.size());
            for(final Map.Entry<Instance, List<Object>> entry : onModels) {
                final String wrapper = entry.getKey().getDefinition().getName();
                Assertions.assertTrue(entry.getValue().isEmpty(), wrapper);
            }
        }

        /**
         * @return The type of the chromosome that contains the operator.
         */
        private static String chromosomeOf(final Instance operator) {
            for(EObject current = operator.eContainer(); current != null; current = current.eContainer()) {
                final boolean isChromosome = current instanceof Instance instance
                                             && instance.getDefinition().getName().endsWith("-chromosome");
                if(isChromosome) {
                    return ((Instance) current).getDefinition().getName();
                }
            }

            throw new AssertionError("no chromosome around '" + operator.getDefinition().getName() + "'");
        }

        @Test
        @DisplayName("they apply to double, integer, bit and Gray chromosomes")
        public void doubleIntegerBitAndGrayChromosomesAreAccepted() {
            // when
            final List<Map.Entry<Instance, List<Object>>> others = selections(false);

            // then: the path of the @Requires selects the chromosome
            Assertions.assertEquals(8, others.size());
            for(final Map.Entry<Instance, List<Object>> entry : others) {
                final String wrapper = entry.getKey().getDefinition().getName();
                final String chromosome = chromosomeOf(entry.getKey());
                Assertions.assertFalse(entry.getValue().isEmpty(), wrapper + " on " + chromosome);
            }
        }

        private static boolean isNamed(final Instance instance, final String name) {
            return name.equals(instance.getDefinition().getName());
        }

        /**
         * @return The path of the {@code @Requires} of the operator's DL type.
         */
        private static String requiredPath(final Instance operator) {
            final String typeName = operator.getDefinition().getName();
            final Instance requires = operator.getDefinition()
                                              .getConstraints()
                                              .stream()
                                              .filter(Instance.class::isInstance)
                                              .map(Instance.class::cast)
                                              .filter(constraint -> isNamed(constraint, "Requires"))
                                              .findFirst()
                                              .orElseThrow(() -> new AssertionError("'" + typeName
                                                                                    + "' has no @Requires"));
            final EObject value = requires.findAttribute("selection").getValue();

            return Stream.concat(Stream.of(value), streamOf(value))
                         .filter(PathExpression.class::isInstance)
                         .map(PathExpression.class::cast)
                         .findFirst()
                         .orElseThrow(() -> new AssertionError("the @Requires has no path"))
                         .getPath();
        }

        /**
         * @return What the path of the wrapper's {@code @Requires} selects.
         */
        private static List<Object> selectionOf(final Instance wrapper) {
            final String path = requiredPath(wrapper);

            return PathEvaluator.evaluate(path, wrapper);
        }

        /**
         * @param onModels Whether to take the wrappers on model chromosomes or the others.
         * @return The wrappers of the file on model chromosomes or on the others, each with what
         *   the path of its {@code @Requires} selects, as the constraint validator evaluates it.
         */
        private List<Map.Entry<Instance, List<Object>>> selections(final boolean onModels) {
            return streamOf(module).filter(Instance.class::isInstance)
                                   .map(Instance.class::cast)
                                   .filter(instance -> WRAPPERS.contains(instance.getDefinition().getName()))
                                   .filter(wrapper -> MODEL_CHROMOSOME.equals(chromosomeOf(wrapper)) == onModels)
                                   .map(wrapper -> Map.entry(wrapper, selectionOf(wrapper)))
                                   .toList();
        }

        private static Stream<EObject> streamOf(final EObject root) {
            final List<EObject> contents = new ArrayList<>();
            EcoreUtil.<EObject>getAllContents(root, true).forEachRemaining(contents::add);

            return contents.stream();
        }
    }
}
