package de.evoal.optimisation.api.steps;

import java.lang.reflect.Field;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.eclipse.emf.ecore.EObject;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.api.cdi.TerminationCriterionProducer;
import de.evoal.optimisation.api.checks.CandidateCheck;
import de.evoal.optimisation.api.checks.CandidateCheckProducer;
import de.evoal.optimisation.api.checks.CheckPoint;
import de.evoal.optimisation.api.checks.CheckReaction;
import de.evoal.optimisation.api.checks.ConfiguredCheck;
import de.evoal.optimisation.api.evaluation.ConfiguredEvaluationStrategy;
import de.evoal.optimisation.api.evaluation.EvaluationStrategy;
import de.evoal.optimisation.api.evaluation.SampleAggregation;
import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.main.evaluation.ReEvaluation;
import de.evoal.optimisation.main.evaluation.Resampling;

/**
 * The set-up of a template algorithm ({@link TemplateAlgorithm}): the reactions of its checks and the evaluation
 *   strategy it supports.
 */
public class TemplateAlgorithmTest {
    private static SamplingAlgorithm algorithmWith(final CandidateCheck check) throws Exception {
        final ConfiguredCheck configured = new ConfiguredCheck(check, () -> null);
        final List<ConfiguredCheck> configuredChecks = List.of(configured);
        final CandidateCheckProducer checks = Mockito.mock(CandidateCheckProducer.class);
        Mockito.when(checks.create(Mockito.any(), Mockito.any(), Mockito.anyBoolean())).thenReturn(configuredChecks);
        final TerminationCriterionProducer producer = Mockito.mock(TerminationCriterionProducer.class);

        final SamplingAlgorithm algorithm = new SamplingAlgorithm();
        inject(algorithm, "checkProducer", checks);
        inject(algorithm, "producer", producer);

        return algorithm;
    }

    private static CandidateCheck check(final CheckReaction reaction) {
        final CandidateCheck check = Mockito.mock(CandidateCheck.class, Mockito.CALLS_REAL_METHODS);
        final Optional<Object> noRepair = Optional.empty();
        Mockito.doReturn(reaction).when(check).reaction();
        Mockito.doReturn(noRepair).when(check).repair();
        Mockito.doReturn("constraint-check").when(check).name();

        return check;
    }

    private static void inject(final Object target, final String name, final Object value)
            throws ReflectiveOperationException {
        final Field field = TemplateAlgorithm.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    /**
     * @return A strategy of the run whose objectives {@code invalid} cannot be aggregated.
     */
    private static ConfiguredEvaluationStrategy strategyOfRun(final EvaluationStrategy strategy,
                                                              final List<String> invalid) {
        final ConfiguredEvaluationStrategy configured = Mockito.mock(ConfiguredEvaluationStrategy.class);
        Mockito.when(configured.strategy()).thenReturn(strategy);
        Mockito.when(configured.objectivesThatCannotBeAggregated()).thenReturn(invalid);

        return configured;
    }

    /**
     * An algorithm that supports the reactions warn and resample only.
     */
    private static final class SamplingAlgorithm extends TemplateAlgorithm {
        private boolean configured;

        @Override
        protected Set<CheckPoint> checkPoints() {
            return Set.of(CheckPoint.NEW_CANDIDATES);
        }

        @Override
        protected void configure(final EObject configuration) {
            configured = true;
        }

        @Override
        protected Set<CheckReaction> reactions() {
            return EnumSet.of(CheckReaction.WARN, CheckReaction.RESAMPLE);
        }

        @Override
        protected Template template() {
            final List<Step> noSteps = List.of();

            return new Template(noSteps, noSteps);
        }
    }

    @Nested
    @DisplayName("given an algorithm that supports warn and resample")
    class RestrictedReactions {
        @Test
        public void supportedReactionIsAccepted() throws Exception {
            // given
            final CandidateCheck check = check(CheckReaction.RESAMPLE);
            final SamplingAlgorithm algorithm = algorithmWith(check);
            final EObject configuration = Mockito.mock(EObject.class);

            // when
            algorithm.init(configuration);

            // then
            Assertions.assertTrue(algorithm.configured);
        }

        @Test
        public void unsupportedReactionIsRejected() throws Exception {
            // given
            final CandidateCheck check = check(CheckReaction.REPLACE);
            final SamplingAlgorithm algorithm = algorithmWith(check);
            final EObject configuration = Mockito.mock(EObject.class);

            // when
            final InitializationException exception =
                    Assertions.assertThrows(InitializationException.class, () -> algorithm.init(configuration));

            // then
            final String message = exception.getMessage();
            final boolean namesTheReaction = message.contains("replace");

            Assertions.assertTrue(namesTheReaction, message);
            Assertions.assertFalse(algorithm.configured);
        }
    }

    @Nested
    @DisplayName("given an evaluation strategy")
    class EvaluationStrategies {
        @Test
        public void anAlgorithmThatSupportsReEvaluationGetsTheStep() throws Exception {
            // given
            final ReEvaluatingAlgorithm algorithm = new ReEvaluatingAlgorithm();
            final CandidateCheckProducer checks = Mockito.mock(CandidateCheckProducer.class);
            final TerminationCriterionProducer producer = Mockito.mock(TerminationCriterionProducer.class);
            final List<String> invalid = List.of();
            final ConfiguredEvaluationStrategy strategy =
                    strategyOfRun(new ReEvaluation(1, SampleAggregation.MEAN), invalid);
            final EObject configuration = Mockito.mock(EObject.class);
            inject(algorithm, "checkProducer", checks);
            inject(algorithm, "producer", producer);
            inject(algorithm, "evaluationStrategy", strategy);

            // when
            algorithm.init(configuration);

            // then
            final Evaluator evaluator = Mockito.mock(Evaluator.class);
            final List<Step> steps = algorithm.reEvaluation(evaluator);
            final int numberOfSteps = steps.size();
            final Step step = steps.getFirst();

            Assertions.assertEquals(1, numberOfSteps);
            Assertions.assertInstanceOf(ReEvaluatePopulation.class, step);
        }

        @Test
        public void objectivesThatAreNotRealValuedCannotBeAggregated() throws Exception {
            // given
            final CandidateCheck check = check(CheckReaction.WARN);
            final SamplingAlgorithm algorithm = algorithmWith(check);
            final List<String> invalid = List.of("score");
            final ConfiguredEvaluationStrategy strategy =
                    strategyOfRun(new Resampling(2, SampleAggregation.MEAN), invalid);
            final EObject configuration = Mockito.mock(EObject.class);
            inject(algorithm, "evaluationStrategy", strategy);

            // when
            final InitializationException exception =
                    Assertions.assertThrows(InitializationException.class, () -> algorithm.init(configuration));

            // then
            final String message = exception.getMessage();
            final boolean namesTheObjective = message.contains("score");

            Assertions.assertTrue(namesTheObjective, message);
            Assertions.assertFalse(algorithm.configured);
        }

        @Test
        public void reEvaluationIsRejectedByAnAlgorithmWithoutCarriedOverMembers() throws Exception {
            // given
            final CandidateCheck check = check(CheckReaction.WARN);
            final SamplingAlgorithm algorithm = algorithmWith(check);
            final List<String> invalid = List.of();
            final ConfiguredEvaluationStrategy strategy =
                    strategyOfRun(new ReEvaluation(1, SampleAggregation.MEAN), invalid);
            final EObject configuration = Mockito.mock(EObject.class);
            inject(algorithm, "evaluationStrategy", strategy);

            // when
            final InitializationException exception =
                    Assertions.assertThrows(InitializationException.class, () -> algorithm.init(configuration));

            // then
            final String message = exception.getMessage();
            final boolean namesReEvaluation = message.contains("re-evaluation");

            Assertions.assertTrue(namesReEvaluation, message);
        }

        @Test
        public void resamplingIsSupportedByEveryAlgorithm() throws Exception {
            // given
            final CandidateCheck check = check(CheckReaction.WARN);
            final SamplingAlgorithm algorithm = algorithmWith(check);
            final List<String> invalid = List.of();
            final ConfiguredEvaluationStrategy strategy =
                    strategyOfRun(new Resampling(2, SampleAggregation.MEAN), invalid);
            final EObject configuration = Mockito.mock(EObject.class);
            inject(algorithm, "evaluationStrategy", strategy);

            // when
            algorithm.init(configuration);

            // then
            final Evaluator evaluator = Mockito.mock(Evaluator.class);
            final List<Step> expectedSteps = List.of();
            final List<Step> steps = algorithm.reEvaluation(evaluator);

            Assertions.assertTrue(algorithm.configured);
            Assertions.assertEquals(expectedSteps, steps);
        }
    }

    /**
     * An algorithm that carries its members over and supports re-evaluation.
     */
    private static final class ReEvaluatingAlgorithm extends TemplateAlgorithm {
        @Override
        protected void configure(final EObject configuration) {
        }

        @Override
        protected boolean supportsReEvaluation() {
            return true;
        }

        @Override
        protected Template template() {
            final List<Step> noSteps = List.of();

            return new Template(noSteps, noSteps);
        }
    }
}
