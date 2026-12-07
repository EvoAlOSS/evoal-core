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
import org.junit.jupiter.api.io.TempDir;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.types.ArrayType;
import de.evoal.languages.v202704.base.types.ClassDefinitionReference;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.execution.TerminationCriterion;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.Rank;

import de.evoal.optimisation.api.fitness.Goal;
import de.evoal.optimisation.api.fitness.Goals;
import de.evoal.optimisation.api.run.CurrentEvaluation;
import de.evoal.optimisation.api.statistics.io.WriterStrategy;
import de.evoal.optimisation.api.statistics.writer.WriterContext;
import de.evoal.optimisation.main.statistics.io.csv.CsvStrategy;
import de.evoal.optimisation.main.stopping.TargetValueCriterion;

/**
 * The stopping criteria per individual ({@link StoppingCriteriaPerIndividual}): the DL types it accepts, the rejection
 *   of criteria that judge only iterations and the rows of the members that reach a target value.
 */
public class StoppingCriteriaPerIndividualTest {
    /**
     * The optimisation space with the objective {@code y}.
     */
    private static final Space SPACE = space("y");

    private static final EStructuralFeature Y = SPACE.getEClass().getEStructuralFeature("y");

    private final EObject configuration = Mockito.mock(EObject.class);

    private final WriterContext context = new WriterContext();

    private final EObject criterionConfiguration = Mockito.mock(EObject.class, Mockito.RETURNS_DEEP_STUBS);

    private final AttributeEvaluator evaluator = Mockito.mock(AttributeEvaluator.class);

    private final AttributeHelper helper = Mockito.mock(AttributeHelper.class);

    @TempDir
    private Path outputFolder;

    private final CsvStrategy strategy = new CsvStrategy();

    private final StoppingCriteriaPerIndividual writer = new StoppingCriteriaPerIndividual();

    /**
     * @return An individual with the objective and the degrees of violation (properties
     *   {@code violation-1}, {@code violation-2}, ...).
     */
    private static IndividualRecord individual(final int id, final double y, final double... violations) {
        final TypedEObject output = SPACE.newEObject();
        output.eSet(Y, y);

        final IndividualRecord individual = MemoryFactory.eINSTANCE.createIndividualRecord();
        individual.setId(id);
        individual.setOutput(output);
        for(int index = 0; index < violations.length; ++index) {
            final String name = "violation-" + (index + 1);

            individual.getProperties().put(name, violations[index]);
        }

        return individual;
    }

    /**
     * Initialises the writer with the criterion as its only criterion.
     */
    private void initWriterWith(final TerminationCriterion criterion) throws Exception {
        try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
            factory.when(() -> BeanFactory.createComponent(TerminationCriterion.class, criterionConfiguration))
                   .thenReturn(criterion);

            writer.init(configuration);
        }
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
        inject(StoppingCriteriaPerIndividual.class, writer, "evaluator", evaluator);
        inject(StoppingCriteriaPerIndividual.class, writer, "strategy", strategy);

        final EObject[] configurations = {criterionConfiguration};
        Mockito.when(evaluator.attributeToEObjectArray(configuration, "criteria"))
               .thenReturn(configurations);
    }

    private List<String> linesOf(final String fileName) throws IOException {
        final Path file = outputFolder.resolve(fileName);

        return Files.readAllLines(file);
    }

    private static Rank rank(final int number, final IndividualRecord... members) {
        final Rank rank = MemoryFactory.eINSTANCE.createRank();
        rank.setNumber(number);
        final List<IndividualRecord> memberList = List.of(members);
        rank.getMembers().addAll(memberList);

        return rank;
    }

    private static Space space(final String name) {
        final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
        feature.setName(name);
        feature.setEType(EcorePackage.Literals.EDOUBLE);

        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.getEStructuralFeatures().add(feature);
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    /**
     * @return The criterion {@code 'target-value'} for the objective {@code y}, a goal
     *   minimise and the target 0.01.
     */
    private TargetValueCriterion targetValue() throws Exception {
        final TargetValueCriterion criterion = new TargetValueCriterion();
        final Goal goal = new Goal.Minimise(Y);
        final List<Goal> goals = List.of(goal);

        inject(TargetValueCriterion.class, criterion, "evaluator", evaluator);
        final Goals problemGoals = new Goals(goals);

        inject(TargetValueCriterion.class, criterion, "goals", problemGoals);
        inject(TargetValueCriterion.class, criterion, "helper", helper);

        Mockito.when(helper.<EStructuralFeature>lookup(criterionConfiguration, "objective"))
               .thenReturn(Y);
        Mockito.when(evaluator.attributeToDouble(criterionConfiguration, "target"))
               .thenReturn(0.01);
        criterion.init(criterionConfiguration);

        return criterion;
    }

    @Nested
    @DisplayName("given the DL types of the core")
    class CoreTypes {
        private final DefinitionModule module = LanguageHelper.loadFromClasspath("de/evoal/optimisation/core.dl");

        @Test
        public void theTargetValueJudgesIndividuals() {
            // given
            final ClassDefinition targetValue = type("target-value");

            // when
            final ClassDefinition superType = targetValue.getSuperType();
            final String superTypeName = superType.getName();

            // then
            Assertions.assertEquals("individual-stopping-criterion", superTypeName);
        }

        @Test
        public void theWriterOnlyAcceptsCriteriaThatJudgeIndividuals() {
            // given
            final ClassDefinition writerType = type("stopping-criteria-per-individual");
            final AttributeDefinition criteria = writerType.findAttribute("criteria");

            // when
            final ArrayType arrayType = (ArrayType) criteria.getType();
            final ClassDefinitionReference elementType = (ClassDefinitionReference) arrayType.getElements();
            final ClassDefinition criterionType = elementType.getDefinition();
            final String criterionTypeName = criterionType.getName();
            final boolean isAbstract = criterionType.isAbstract();

            // then
            Assertions.assertEquals("individual-stopping-criterion", criterionTypeName);
            Assertions.assertTrue(isAbstract);
        }

        private ClassDefinition type(final String name) {
            return module.getTypes()
                         .stream()
                         .filter(type -> name.equals(type.getName()))
                         .findFirst()
                         .orElseThrow();
        }
    }

    @Nested
    @DisplayName("given a criterion that judges only iterations")
    class IterationCriterion {
        @Test
        public void theConfigurationIsRejectedWithTheNameOfTheCriterion() {
            // given
            final TerminationCriterion iterationCount = Mockito.mock(TerminationCriterion.class);
            Mockito.when(criterionConfiguration.eClass().getName())
                   .thenReturn("iteration-count");

            // when
            final InitializationException exception = Assertions.assertThrows(InitializationException.class,
                                                                              () -> initWriterWith(iterationCount));

            // then
            final String message = exception.getMessage();
            final boolean namesTheCriterion = message.contains("'iteration-count'");
            Assertions.assertTrue(namesTheCriterion, message);
        }
    }

    @Nested
    @DisplayName("given the target value 0.01 of an objective that is minimised")
    class TargetValue {
        @Test
        public void anIterationWithoutRanksWritesNoRow() throws Exception {
            // given
            final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();

            // when
            writer.add(iteration);
            strategy.closeAll();

            // then
            final List<String> lines = linesOf("stopping-criteria-per-individual.csv");
            final List<String> expected = List.of("iteration,individual-id,criterion-0");
            Assertions.assertEquals(expected, lines);
        }

        @BeforeEach
        public void initWriter() throws Exception {
            final TargetValueCriterion criterion = targetValue();

            initWriterWith(criterion);
        }

        @Test
        public void theMembersThatReachTheTargetAreMarked() throws Exception {
            // given
            // 7 reaches the target, 3 does not, 5 is below the target but infeasible
            final IndividualRecord reaching = individual(7, 0.005);
            final IndividualRecord above = individual(3, 0.5);
            final IndividualRecord infeasible = individual(5, 0.001, 0.2);
            final Rank best = rank(0, reaching);
            final Rank second = rank(1, above, infeasible);

            final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();
            iteration.setNumber(3);
            iteration.getRanks().add(best);
            iteration.getRanks().add(second);

            // when
            writer.add(iteration);
            strategy.closeAll();

            // then
            final List<String> lines = linesOf("stopping-criteria-per-individual.csv");
            final List<String> expected = List.of("iteration,individual-id,criterion-0", "3,7,1", "3,3,0", "3,5,0");
            Assertions.assertEquals(expected, lines);
        }
    }
}
