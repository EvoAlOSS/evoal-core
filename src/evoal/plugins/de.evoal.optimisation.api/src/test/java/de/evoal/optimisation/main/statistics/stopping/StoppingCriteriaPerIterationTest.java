package de.evoal.optimisation.main.statistics.stopping;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

import org.mockito.ArgumentMatchers;
import org.mockito.MockSettings;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.execution.TerminationCriterion;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;

import de.evoal.optimisation.api.evaluation.BudgetDeclaring;
import de.evoal.optimisation.api.run.CurrentEvaluation;
import de.evoal.optimisation.api.statistics.io.WriterStrategy;
import de.evoal.optimisation.api.statistics.writer.WriterContext;
import de.evoal.optimisation.main.statistics.io.csv.CsvStrategy;

/**
 * The stopping criteria per iteration ({@link StoppingCriteriaPerIteration}): one row per iteration with the result of
 *   each criterion, no budget declaration and the required criteria.
 */
public class StoppingCriteriaPerIterationTest {
    private final EObject budgetConfiguration = Mockito.mock(EObject.class);

    private final EObject configuration = Mockito.mock(EObject.class);

    private final WriterContext context = new WriterContext();

    private final AttributeEvaluator evaluator = Mockito.mock(AttributeEvaluator.class);

    @TempDir
    private Path outputFolder;

    private final CsvStrategy strategy = new CsvStrategy();

    private final EObject targetConfiguration = Mockito.mock(EObject.class);

    private final StoppingCriteriaPerIteration writer = new StoppingCriteriaPerIteration();

    /**
     * @return A criterion that can declare a budget, like {@code 'evaluation-budget'}.
     */
    private static TerminationCriterion budgetCriterion() {
        final MockSettings settings = Mockito.withSettings()
                                             .extraInterfaces(BudgetDeclaring.class);

        return Mockito.mock(TerminationCriterion.class, settings);
    }

    private static void inject(final Class<?> owner, final Object target, final String name, final Object value)
            throws Exception {
        final Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    @BeforeEach
    public void injectDependencies() throws Exception {
        final File folder = outputFolder.toFile();
        final CurrentEvaluation evaluation = CurrentEvaluation.of(folder);

        inject(CsvStrategy.class, strategy, "evaluation", evaluation);
        inject(WriterStrategy.class, strategy, "context", context);
        inject(StoppingCriteriaPerIteration.class, writer, "evaluator", evaluator);
        inject(StoppingCriteriaPerIteration.class, writer, "strategy", strategy);
    }

    private static Iteration iteration(final int number) {
        final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();
        iteration.setNumber(number);

        return iteration;
    }

    private List<String> linesOf(final String fileName) throws IOException {
        final Path file = outputFolder.resolve(fileName);

        return Files.readAllLines(file);
    }

    @Nested
    @DisplayName("given a writer with an evaluation budget and a target value")
    class BudgetAndTarget {
        private final TerminationCriterion budget = budgetCriterion();

        private final TerminationCriterion target = Mockito.mock(TerminationCriterion.class);

        @Test
        public void everyIterationGetsARowWithTheResultOfEachCriterion() throws Exception {
            // given
            final Iteration first = iteration(0);
            final Iteration second = iteration(1);
            Mockito.when(budget.shouldTerminate(first))
                   .thenReturn(false);
            Mockito.when(budget.shouldTerminate(second))
                   .thenReturn(true);
            Mockito.when(target.shouldTerminate(first))
                   .thenReturn(true);
            Mockito.when(target.shouldTerminate(second))
                   .thenReturn(true);

            // when
            writer.add(first);
            writer.add(second);
            strategy.closeAll();

            // then
            final List<String> lines = linesOf("stopping-criteria-per-iteration.csv");
            final List<String> expected = List.of("iteration,criterion-0,criterion-1", "0,0,1", "1,1,1");
            Assertions.assertEquals(expected, lines);
        }

        @BeforeEach
        public void initWriter() throws Exception {
            final EObject[] configurations = {budgetConfiguration, targetConfiguration};
            Mockito.when(evaluator.attributeToEObjectArray(configuration, "criteria"))
                   .thenReturn(configurations);

            try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
                factory.when(() -> BeanFactory.createComponent(TerminationCriterion.class, budgetConfiguration))
                       .thenReturn(budget);
                factory.when(() -> BeanFactory.createComponent(TerminationCriterion.class, targetConfiguration))
                       .thenReturn(target);

                writer.init(configuration);
            }
        }

        @Test
        public void theWriterDoesNotDeclareTheBudget() {
            // given
            final Iteration iteration = iteration(0);

            // when
            writer.add(iteration);
            writer.write();

            // then
            final BudgetDeclaring declaring = (BudgetDeclaring) budget;
            Mockito.verify(declaring, Mockito.never()).declareBudget(ArgumentMatchers.any());
        }
    }

    @Nested
    @DisplayName("given a writer without criteria")
    class WithoutCriteria {
        @Test
        public void theConfigurationIsRejected() {
            // given
            final EObject[] configurations = {};
            Mockito.when(evaluator.attributeToEObjectArray(configuration, "criteria"))
                   .thenReturn(configurations);

            // when
            final Executable initialisation = () -> writer.init(configuration);

            // then
            Assertions.assertThrows(InitializationException.class, initialisation);
        }
    }
}
