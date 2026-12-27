package de.evoal.optimisation.api.run;

import java.io.File;
import java.util.List;

import jakarta.inject.Provider;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentMatchers;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.cdi.ScopeControl;
import de.evoal.core.api.random.RandomService;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.optimisation.model.OptimisationModule;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.api.execution.EvaluationPosition;
import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.fitness.FitnessPipeline;
import de.evoal.optimisation.api.model.OptimisationAlgorithm;
import de.evoal.optimisation.main.search.OptimisationConfigurationSetup;

/**
 * The set-up, the evaluation and the runs of the search runner ({@link SearchRunner}) inside their scopes.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class SearchRunnerTest {
    @Mock
    private OptimisationConfigurationSetup configurationSetup;

    @Spy
    private CurrentEvaluation currentEvaluation = new CurrentEvaluation();

    @Spy
    private CurrentRun currentRun = new CurrentRun();

    @Mock
    private ExecutionRecorder executionRecorder;

    @Mock
    private Provider<FitnessPipeline> fitnessPipelines;

    @Mock
    private RunLiterature literature;

    @Mock
    private ProblemDataProviders problemDataProviders;

    @Mock
    private RandomService randomService;

    @InjectMocks
    private SearchRunner runner;

    @Mock
    private ScopeControl scopes;

    /**
     * The scopes run their bodies.
     */
    @BeforeEach
    public void runTheBodiesOfTheScopes() throws Throwable {
        Mockito.doAnswer(invocation -> {
            invocation.<ScopeControl.Body<?>>getArgument(0).run();
            return null;
        }).when(scopes).inEvaluation(ArgumentMatchers.any());

        Mockito.doAnswer(invocation -> {
            invocation.<ScopeControl.Body<?>>getArgument(1).run();
            return null;
        }).when(scopes).inRun(ArgumentMatchers.anyLong(), ArgumentMatchers.any());
    }

    @Nested
    @DisplayName("given a runner whose scopes run their bodies")
    class ScopesRunTheirBodies {
        @Test
        public void evaluateOpensAnEvaluationWithItsOutputFolder() throws Throwable {
            // given
            final File outputFolder = new File("output/search");
            final boolean[] ran = { false };

            // when
            runner.evaluate(outputFolder, () -> ran[0] = true);

            // then
            final File folderOfTheEvaluation = currentEvaluation.outputFolder();

            Mockito.verify(scopes).inEvaluation(ArgumentMatchers.any());
            Assertions.assertTrue(ran[0]);
            Assertions.assertSame(outputFolder, folderOfTheEvaluation);
        }

        @Test
        public void runOpensARunWithItsParametersAndRunsTheAlgorithm() throws Throwable {
            // given
            final OptimisationModule configuration = Mockito.mock(OptimisationModule.class);
            final Configuration algorithmConfiguration = Mockito.mock(Configuration.class);
            Mockito.when(configuration.getAlgorithm()).thenReturn(algorithmConfiguration);

            final FitnessPipeline pipeline = Mockito.mock(FitnessPipeline.class);
            final FitnessLayout layout = Mockito.mock(FitnessLayout.class);
            Mockito.when(fitnessPipelines.get()).thenReturn(pipeline);
            Mockito.when(pipeline.layout()).thenReturn(layout);

            final OptimisationAlgorithm algorithm = Mockito.mock(OptimisationAlgorithm.class);
            final File outputFolder = new File("output/search");
            final EvaluationPosition position = EvaluationPosition.withoutTarget(3, 5);
            final RunParameters parameters = new RunParameters(7, outputFolder, position, null);

            // when
            try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
                factory.when(() -> BeanFactory.createComponent(OptimisationAlgorithm.class, algorithmConfiguration))
                       .thenReturn(algorithm);

                runner.run(configuration, parameters);
            }

            // then
            final RunParameters parametersOfTheRun = currentRun.getParameters();
            Assertions.assertSame(parameters, parametersOfTheRun);

            final InOrder order = Mockito.inOrder(scopes, literature, executionRecorder, algorithm);
            order.verify(scopes).inRun(ArgumentMatchers.eq(7L), ArgumentMatchers.any());
            order.verify(literature).start(configuration, outputFolder);
            order.verify(executionRecorder).defineFitness(layout);
            order.verify(executionRecorder).beginExecution();
            order.verify(algorithm).run();
            order.verify(executionRecorder).finishRun();
        }

        @Test
        public void runPreparesTheDataOfTheProblemBeforeTheFitnessPipelineAndTheAlgorithm() throws Throwable {
            // given
            final OptimisationModule configuration = Mockito.mock(OptimisationModule.class);
            final Problem problem = Mockito.mock(Problem.class);
            final Configuration algorithmConfiguration = Mockito.mock(Configuration.class);
            Mockito.when(configuration.getProblem()).thenReturn(problem);
            Mockito.when(configuration.getAlgorithm()).thenReturn(algorithmConfiguration);

            final FitnessPipeline pipeline = Mockito.mock(FitnessPipeline.class);
            final FitnessLayout layout = Mockito.mock(FitnessLayout.class);
            Mockito.when(fitnessPipelines.get()).thenReturn(pipeline);
            Mockito.when(pipeline.layout()).thenReturn(layout);

            final OptimisationAlgorithm algorithm = Mockito.mock(OptimisationAlgorithm.class);
            final RunParameters parameters = new RunParameters(7, new File("output/search"),
                                                               EvaluationPosition.withoutTarget(3, 5), null);

            // when
            try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
                factory.when(() -> BeanFactory.createComponent(OptimisationAlgorithm.class, algorithmConfiguration))
                       .thenAnswer(invocation -> {
                           Mockito.verify(problemDataProviders).create(problem);
                           return algorithm;
                       });

                runner.run(configuration, parameters);
            }

            // then
            final InOrder order = Mockito.inOrder(scopes, problemDataProviders, fitnessPipelines, algorithm);
            order.verify(scopes).inRun(ArgumentMatchers.eq(7L), ArgumentMatchers.any());
            order.verify(problemDataProviders).create(problem);
            order.verify(fitnessPipelines).get();
            order.verify(algorithm).run();
        }

        @Test
        public void setUpDelegatesToTheConfigurationSetup() {
            // given
            final OptimisationModule configuration = Mockito.mock(OptimisationModule.class);
            Mockito.when(configurationSetup.setUp("search.ol")).thenReturn(configuration);

            // when
            final OptimisationModule setUp = runner.setUp("search.ol");

            // then
            Assertions.assertSame(configuration, setUp);
        }

        @Test
        public void setUpPassesTheOverridesToTheConfigurationSetup() {
            // given
            final OptimisationModule configuration = Mockito.mock(OptimisationModule.class);
            final List<String> overrides = List.of("/algorithm/'size' := 40");
            Mockito.when(configurationSetup.setUp("search.ol", overrides)).thenReturn(configuration);

            // when
            final OptimisationModule setUp = runner.setUp("search.ol", overrides);

            // then
            Assertions.assertSame(configuration, setUp);
        }
    }
}
