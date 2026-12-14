package de.evoal.optimisation.main.checks;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.Mockito;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.random.RandomService;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.FormulaTypes;
import de.evoal.optimisation.api.builder.BuildSettings;
import de.evoal.optimisation.api.builder.ModelTrees;
import de.evoal.optimisation.api.builder.NestingLimits;
import de.evoal.optimisation.api.builder.SubtypeWeights;
import de.evoal.optimisation.api.builder.TreeMethod;
import de.evoal.optimisation.api.checks.CandidateCheck;
import de.evoal.optimisation.api.checks.CheckNewCandidates;
import de.evoal.optimisation.api.checks.CheckReaction;
import de.evoal.optimisation.api.checks.ConfiguredCheck;
import de.evoal.optimisation.api.checks.ReplacementSource;
import de.evoal.optimisation.api.checks.Resampler;
import de.evoal.optimisation.api.model.InitialCandidatesProvider;
import de.evoal.optimisation.api.models.ModelCandidates;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;
import de.evoal.optimisation.api.steps.SearchState;

/**
 * {@code 'maximum-nesting'} on candidates with formulas that nest temporal operators: the message, the
 *   reactions, the repair together with other checks, and the configurations that it rejects.
 */
public class MaximumNestingCheckTest {
    /**
     * Creates a candidate again. The tests that do not resample fail if it is used.
     */
    private static final Resampler NO_RESAMPLER = (state, index) -> {
        throw new AssertionError("Nothing is resampled.");
    };

    /**
     * A search space with one model per type, named {@code model0}, {@code model1} and so on.
     */
    private static final class Models {
        private final List<EReference> features = new ArrayList<>();

        private final ModelCandidates front;

        private final Space space;

        Models(final FormulaTypes module, final String... types) {
            final EClass spaceClass = EcoreFactory.eINSTANCE.createEClass();
            final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
            ePackage.getEClassifiers().add(spaceClass);
            for(final String type : types) {
                final EClass modelType = module.eClass(type);
                final EReference feature = EcoreFactory.eINSTANCE.createEReference();
                final int index = features.size();
                feature.setName("model" + index);
                feature.setContainment(true);
                feature.setEType(modelType);
                features.add(feature);
                spaceClass.getEStructuralFeatures().add(feature);
            }

            space = new Space(spaceClass);
            final DynamicEClassProvider provider = module.provider();
            final FeatureBoundaries boundaries = new FeatureBoundaries();
            front = new ModelCandidates(space, boundaries, provider);
        }

        /**
         * @return A candidate with the models, {@code null} for a model that is not set.
         */
        private Candidate candidate(final EObject... roots) {
            final TypedEObject input = input(roots);

            return new Candidate(input, Lineage.NONE);
        }

        private TypedEObject input(final EObject... roots) {
            final TypedEObject input = space.newEObject();
            for(int i = 0; i < roots.length; i++) {
                final EReference feature = features.get(i);
                if(roots[i] != null) {
                    input.eSet(feature, roots[i]);
                }
            }

            return input;
        }

        private EObject modelOf(final Candidate candidate, final int index) {
            final EReference feature = features.get(index);

            return (EObject) candidate.input().eGet(feature);
        }

        private String structureOf(final Candidate candidate, final int index) {
            final EObject model = modelOf(candidate, index);

            return FormulaTypes.structureOf(model);
        }
    }

    /**
     * @return The candidates after the checks, the replacing ones with the source.
     */
    private static List<Candidate> apply(final List<Candidate> candidates, final Resampler resampler,
                                         final InitialCandidatesProvider source, final CandidateCheck... checks) {
        final Supplier<ReplacementSource> sources = () -> new ReplacementSource(source);
        final List<ConfiguredCheck> configured = Arrays.stream(checks)
                                                       .map(check -> new ConfiguredCheck(check, sources))
                                                       .toList();
        final CheckNewCandidates step = CheckNewCandidates.of(configured, resampler);
        final SearchState state = new SearchState();
        state.setCandidates(candidates);
        step.execute(state);

        return state.getCandidates();
    }

    private static MaximumNestingCheck check(final Models models, final CheckReaction reaction,
                                             final CheckReaction fallback, final NestingLimits limits)
            throws InitializationException {
        final RandomService randomService = RandomService.withSeed(5);

        return new MaximumNestingCheck(reaction, 1, limits, fallback, models.front, randomService);
    }

    /**
     * @return Provides the input for every replacement.
     */
    private static InitialCandidatesProvider sourceOf(final TypedEObject input) {
        final InitialCandidatesProvider provider = Mockito.mock(InitialCandidatesProvider.class);
        Mockito.when(provider.create()).thenAnswer(invocation -> Stream.of(input));

        return provider;
    }

    @Nested
    @DisplayName("given a search space with two formulas")
    class Formulas {
        private final FormulaTypes formulas = new FormulaTypes();

        private final NestingLimits limits = formulas.limits("temporal", 2);

        private final Models models = new Models(formulas, "formula", "formula");

        private EObject atom() {
            return formulas.object("atom");
        }

        private EObject globally(final EObject operand) {
            return formulas.object("globally", operand);
        }

        /**
         * @return An atom inside the number of operators.
         */
        private EObject nested(final int operators) {
            EObject formula = atom();
            for(int i = 0; i < operators; i++) {
                formula = globally(formula);
            }

            return formula;
        }

        @Test
        public void repairCanInsertAClassThatTheWeightsOfTheMethodExclude() throws InitializationException {
            // given: no formula of the method has an atom or an assumption
            final SubtypeWeights weights = formulas.weights("atom", 0.0, "assumption", 0.0);
            final TreeMethod method = new TreeMethod.Full(5);
            final BuildSettings settings = new BuildSettings(method, BuildSettings.NO_SIZE_LIMIT, null, weights);
            final List<Candidate> candidates = formulas.build("formula", settings, 100, 6)
                                                       .stream()
                                                       .map(models::candidate)
                                                       .toList();
            final MaximumNestingCheck check = check(models, CheckReaction.REPAIR, CheckReaction.WARN, limits);

            // when
            final List<Candidate> checked = apply(candidates, NO_RESAMPLER, null, check);

            // then
            final String temporal = formulas.name("temporal");
            final String atom = formulas.name("atom");
            boolean insertedOne = false;
            for(final Candidate candidate : checked) {
                final EObject model = models.modelOf(candidate, 0);
                final int operators = FormulaTypes.nestingOf(model, temporal);
                Assertions.assertTrue(operators <= 2, "temporal operators " + operators);
                insertedOne |= FormulaTypes.nestingOf(model, atom) > 0;
            }
            Assertions.assertTrue(insertedOne, "the repair does not know the weights of the method");
        }

        @Test
        public void repairChangesEveryModelThatExceedsTheLimit() throws InitializationException {
            // given
            final EObject first = nested(3);
            final EObject four = nested(4);
            final EObject second = formulas.object("negation", four);
            final Candidate candidate = models.candidate(first, second);
            final List<Candidate> candidates = List.of(candidate);
            final MaximumNestingCheck check = check(models, CheckReaction.REPAIR, CheckReaction.WARN, limits);

            // when
            final List<Candidate> checked = apply(candidates, NO_RESAMPLER, null, check);

            // then
            final Candidate repaired = checked.getFirst();
            final String firstStructure = models.structureOf(repaired, 0);
            final String secondStructure = models.structureOf(repaired, 1);
            final boolean firstKeepsItsRoot = firstStructure.startsWith("globally(globally(");
            final boolean secondKeepsItsRoot = secondStructure.startsWith("negation(globally(globally(");
            final boolean passes = check.test(repaired).isEmpty();
            final Object strategy = repaired.properties().get("repair");
            final String originalStructure = models.structureOf(candidate, 0);
            Assertions.assertTrue(passes);
            Assertions.assertTrue(firstKeepsItsRoot, firstStructure);
            Assertions.assertTrue(secondKeepsItsRoot, secondStructure);
            Assertions.assertEquals("minimal-subtree-repair", strategy);
            Assertions.assertEquals("globally(globally(globally(atom)))", originalStructure,
                                    "the candidate itself stays unchanged");
        }

        @Test
        public void replaceTakesACandidateOfTheSource() throws InitializationException {
            // given
            final EObject replacementModel = atom();
            final TypedEObject replacement = models.input(replacementModel);
            final InitialCandidatesProvider source = sourceOf(replacement);
            final EObject passingModel = nested(2);
            final EObject failingModel = nested(3);
            final Candidate passing = models.candidate(passingModel);
            final Candidate failing = models.candidate(failingModel);
            final List<Candidate> candidates = List.of(passing, failing);
            final MaximumNestingCheck check = check(models, CheckReaction.REPLACE, CheckReaction.WARN, limits);

            // when
            final List<Candidate> checked = apply(candidates, NO_RESAMPLER, source, check);

            // then
            final Candidate first = checked.getFirst();
            final TypedEObject second = checked.getLast().input();
            Assertions.assertSame(passing, first);
            Assertions.assertSame(replacement, second);
        }

        @Test
        public void resampleCreatesTheCandidateAgain() throws InitializationException {
            // given
            final EObject failingModel = nested(3);
            final EObject resampledModel = nested(1);
            final Candidate failing = models.candidate(failingModel);
            final Candidate resampled = models.candidate(resampledModel);
            final List<Candidate> candidates = List.of(failing);
            final MaximumNestingCheck check = check(models, CheckReaction.RESAMPLE, CheckReaction.WARN, limits);

            // when
            final List<Candidate> checked = apply(candidates, (state, index) -> resampled, null, check);

            // then
            final TypedEObject expected = resampled.input();
            final TypedEObject input = checked.getFirst().input();
            Assertions.assertSame(expected, input);
        }

        @Test
        public void theFallbackReactsIfTheRootCannotKeepTheLimit() throws InitializationException {
            // given: a convergence needs two nested operators
            final NestingLimits one = formulas.limits("temporal", 1);
            final EObject always = nested(1);
            final EObject stabilisation = formulas.object("stabilisation", always);
            final EObject model = formulas.object("convergence", stabilisation);
            final Candidate failing = models.candidate(model);
            final List<Candidate> candidates = List.of(failing);
            final EObject replacementModel = atom();
            final TypedEObject replacement = models.input(replacementModel);
            final InitialCandidatesProvider source = sourceOf(replacement);
            final EObject resampledModel = atom();
            final Candidate resampled = models.candidate(resampledModel);
            final Resampler resampler = (state, index) -> resampled;
            final MaximumNestingCheck warning = check(models, CheckReaction.REPAIR, CheckReaction.WARN, one);
            final MaximumNestingCheck replacing = check(models, CheckReaction.REPAIR, CheckReaction.REPLACE, one);
            final MaximumNestingCheck resampling = check(models, CheckReaction.REPAIR, CheckReaction.RESAMPLE, one);

            // when
            final List<Candidate> warned = apply(candidates, NO_RESAMPLER, null, warning);
            final List<Candidate> replaced = apply(candidates, NO_RESAMPLER, source, replacing);
            final List<Candidate> created = apply(candidates, resampler, null, resampling);

            // then
            final Candidate kept = warned.getFirst();
            final TypedEObject replacedInput = replaced.getFirst().input();
            final TypedEObject createdInput = created.getFirst().input();
            final TypedEObject resampledInput = resampled.input();
            Assertions.assertSame(failing, kept);
            Assertions.assertSame(replacement, replacedInput);
            Assertions.assertSame(resampledInput, createdInput);
        }

        @Test
        public void theMessageNamesTheModelTheTypeTheNestingAndTheLimit() throws InitializationException {
            // given
            final NestingLimits none = formulas.limits("globally", 0);
            final MaximumNestingCheck two = check(models, CheckReaction.WARN, CheckReaction.WARN, limits);
            final MaximumNestingCheck zero = check(models, CheckReaction.WARN, CheckReaction.WARN, none);
            final EObject one = nested(1);
            final EObject kept = nested(2);
            final EObject three = nested(3);
            final EObject four = nested(4);
            final EObject otherFour = nested(4);
            final Candidate firstFails = models.candidate(three, four);
            final Candidate secondFails = models.candidate(kept, otherFour);
            final Candidate unset = models.candidate(null, one);

            // when
            final String first = two.test(firstFails).orElseThrow();
            final String second = two.test(secondFails).orElseThrow();
            final boolean unsetPasses = two.test(unset).isEmpty();
            final String single = zero.test(unset).orElseThrow();

            // then
            final String temporal = formulas.name("temporal");
            final String globally = formulas.name("globally");
            Assertions.assertEquals("the model 'model0' nests 3 objects of '" + temporal + "', the limit is 2", first);
            Assertions.assertEquals("the model 'model1' nests 4 objects of '" + temporal + "', the limit is 2", second);
            Assertions.assertEquals("the model 'model1' nests 1 object of '" + globally + "', the limit is 0", single);
            Assertions.assertTrue(unsetPasses);
        }

        @Test
        public void theRepairsOfTheDepthAndOfTheNestingKeepBothLimitsInBothOrders() throws InitializationException {
            // given: the smallest formulas do not count, so no repair breaks the limit of the other check
            final TreeMethod method = new TreeMethod.Full(6);
            final BuildSettings settings = new BuildSettings(method, BuildSettings.NO_SIZE_LIMIT, null);
            final List<Candidate> candidates = formulas.build("formula", settings, 100, 7)
                                                       .stream()
                                                       .map(models::candidate)
                                                       .toList();
            final RandomService randomOfDepth = RandomService.withSeed(8);
            final MaximumDepthCheck depth = new MaximumDepthCheck(CheckReaction.REPAIR, 1, 4, CheckReaction.WARN,
                                                                  models.front, randomOfDepth);
            final MaximumNestingCheck nesting = check(models, CheckReaction.REPAIR, CheckReaction.WARN, limits);

            // when
            final List<Candidate> depthFirst = apply(candidates, NO_RESAMPLER, null, depth, nesting);
            final List<Candidate> nestingFirst = apply(candidates, NO_RESAMPLER, null, nesting, depth);

            // then
            final String temporal = formulas.name("temporal");
            final List<Candidate> checked = new ArrayList<>(depthFirst);
            checked.addAll(nestingFirst);
            for(final Candidate candidate : checked) {
                final EObject model = models.modelOf(candidate, 0);
                final int operators = FormulaTypes.nestingOf(model, temporal);
                final int height = ModelTrees.height(model);
                Assertions.assertTrue(operators <= 2, "temporal operators " + operators);
                Assertions.assertTrue(height <= 4, "height " + height);
            }
        }

        @Test
        public void warnKeepsTheCandidate() throws InitializationException {
            // given
            final EObject model = nested(3);
            final Candidate failing = models.candidate(model);
            final List<Candidate> candidates = List.of(failing);
            final MaximumNestingCheck check = check(models, CheckReaction.WARN, CheckReaction.WARN, limits);

            // when
            final List<Candidate> checked = apply(candidates, NO_RESAMPLER, null, check);

            // then
            final boolean hasNoRepair = check.repair().isEmpty();
            Assertions.assertEquals(candidates, checked);
            Assertions.assertTrue(hasNoRepair);
        }
    }

    /**
     * The smallest measure counts for the limit, and the one that does not count is deeper. So each repair
     *   breaks the limit of the other check, and the check that comes last decides.
     */
    @Nested
    @DisplayName("given goals whose smallest subtree counts for the limit")
    class Goals {
        private final FormulaTypes formulas = new FormulaTypes();

        private final Models goals = new Models(formulas, "goal");

        private final Candidate candidate = candidate();

        private Candidate candidate() {
            final EObject part = formulas.object("part");
            final EObject composed = formulas.object("composed", part);
            final EObject goal = formulas.object("goal", composed);

            return goals.candidate(goal);
        }

        @Test
        public void theLastRepairDecides() throws InitializationException {
            // given
            final NestingLimits limits = formulas.limits("direct", 0);
            final List<Candidate> candidates = List.of(candidate);
            final RandomService randomOfDepth = RandomService.withSeed(9);
            final MaximumDepthCheck depth = new MaximumDepthCheck(CheckReaction.REPAIR, 1, 1, CheckReaction.WARN,
                                                                  goals.front, randomOfDepth);
            final MaximumNestingCheck nesting = check(goals, CheckReaction.REPAIR, CheckReaction.WARN, limits);

            // when
            final List<Candidate> nestingLast = apply(candidates, NO_RESAMPLER, null, depth, nesting);
            final List<Candidate> depthLast = apply(candidates, NO_RESAMPLER, null, nesting, depth);

            // then: only the check at the end finds what the other repair inserted
            final Candidate kept = nestingLast.getFirst();
            final Candidate exceeding = depthLast.getFirst();
            final String keptStructure = goals.structureOf(kept, 0);
            final String exceedingStructure = goals.structureOf(exceeding, 0);
            Assertions.assertEquals("goal(composed(part))", keptStructure);
            Assertions.assertEquals("goal(direct)", exceedingStructure);
        }
    }

    @Nested
    @DisplayName("given models whose values cannot be drawn")
    class GivenModels {
        @Test
        public void theyAreTestedNevertheless() throws InitializationException {
            // given
            final FormulaTypes broken = new FormulaTypes("broken");
            final Models models = new Models(broken, "named");
            final NestingLimits limits = broken.limits("named", 1);
            final EObject model = broken.object("named");
            final Candidate candidate = models.candidate(model);

            // when
            final MaximumNestingCheck check = check(models, CheckReaction.WARN, CheckReaction.WARN, limits);
            final boolean passes = check.test(candidate).isEmpty();

            // then
            Assertions.assertTrue(passes);
        }
    }

    @Nested
    @DisplayName("given a configuration that the check cannot handle")
    class InvalidConfiguration {
        private final FormulaTypes formulas = new FormulaTypes();

        private String messageOf(final Models models, final CheckReaction reaction, final CheckReaction fallback,
                                 final NestingLimits limits) {
            final Executable creation = () -> check(models, reaction, fallback, limits);

            return Assertions.assertThrows(InitializationException.class, creation)
                             .getMessage();
        }

        @Test
        public void itIsRejected() {
            // given
            final Models models = new Models(formulas, "formula");
            final Models goals = new Models(formulas, "goal");
            final Models none = new Models(formulas);
            final NestingLimits valid = formulas.limits("temporal", 2);
            final NestingLimits unknown = formulas.limits("goal", 2);
            final NestingLimits repeated = formulas.limits("temporal", 2, "temporal", 1);
            final NestingLimits impossible = formulas.limits("goal", 0);

            // when
            final String ofNoModels = messageOf(none, CheckReaction.WARN, CheckReaction.WARN, valid);
            final String ofFallback = messageOf(models, CheckReaction.REPAIR, CheckReaction.REPAIR, valid);
            final String ofUnknown = messageOf(models, CheckReaction.WARN, CheckReaction.WARN, unknown);
            final String ofRepeated = messageOf(models, CheckReaction.WARN, CheckReaction.WARN, repeated);
            final String ofImpossible = messageOf(goals, CheckReaction.WARN, CheckReaction.WARN, impossible);

            // then
            final String start = "The 'maximum-nesting' cannot limit the models: ";
            final String goal = formulas.name("goal");
            final String temporal = formulas.name("temporal");
            Assertions.assertEquals("The 'maximum-nesting' limits models, but the search space has no structured data.",
                                    ofNoModels);
            Assertions.assertEquals("The 'repair-fallback' of the 'maximum-nesting' cannot be 'repair'.", ofFallback);
            Assertions.assertEquals(start + "'nesting-limits' names '" + goal + "', which is no class of the models "
                                    + "and no supertype of one.", ofUnknown);
            Assertions.assertEquals(start + "'nesting-limits' names '" + temporal + "' more than once.", ofRepeated);
            Assertions.assertEquals(start + "a model of goal cannot keep the 'nesting-limits'.", ofImpossible);
        }
    }
}
