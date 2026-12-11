package de.evoal.optimisation.api.models;

import java.lang.reflect.Field;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import org.slf4j.LoggerFactory;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.ecore.models.EcoreModels;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.optimisation.model.ModelFactory;
import de.evoal.models.v202704.optimisation.model.OptimisationModule;
import de.evoal.models.v202704.optimisation.model.Problem;

import de.evoal.optimisation.MarkedTypes;
import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;

/**
 * The markings of string attributes whose values name attributes of a type given with the problem
 *   ({@link AttributeNameMarks}) and the names of a run ({@link AttributeNames}), on the types of
 *   {@code de/evoal/optimisation/test/imported/types.dl} and on {@code signals.ecore}.
 */
public class AttributeNamesTest {
    private static final String START = "'input' names attributes of 'inputs' of the problem data, but ";

    private final MarkedTypes types = new MarkedTypes();

    /**
     * @return The classes of {@code signals.ecore}, loaded with the models.
     */
    private static EClass signalsClass(final EcoreModels models, final String name) throws URISyntaxException {
        final URL url = AttributeNamesTest.class.getResource("/de/evoal/optimisation/test/models/ecore/signals.ecore");
        Assertions.assertNotNull(url, "signals.ecore is missing");
        final URI folder = URI.createURI(url.toURI().toString());

        return models.classOf(List.of("signals.ecore"), "signals.ecore#//" + name, folder, "the test");
    }

    @Nested
    @DisplayName("given the markings of a DL type and of an Ecore class")
    class Markings {
        private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

        private final Logger logger = (Logger) LoggerFactory.getLogger(EcoreModels.class);

        private Level levelBefore;

        @Test
        public void anUnmarkedStringAttributeIsNotMarked() {
            // given
            final EAttribute label = types.attributeOf("test-label", "label");

            // when
            final Optional<String> problemData = types.marks().problemDataOf(label);

            // then
            Assertions.assertEquals(Optional.empty(), problemData);
        }

        @Test
        public void theMarkingOfADlAttributeNamesTheProblemData() {
            // given
            final EAttribute input = types.attributeOf("test-variable", "input");

            // when
            final Optional<String> problemData = types.marks().problemDataOf(input);

            // then
            Assertions.assertEquals(Optional.of("inputs"), problemData);
        }

        @Test
        public void theMarkingOfAnEcoreAttributeNamesTheProblemDataWithoutWarning() throws URISyntaxException {
            // given
            final EcoreModels models = new EcoreModels(List.of());

            // when
            final EClass atom = signalsClass(models, "Atom");
            final EAttribute signal = (EAttribute) atom.getEStructuralFeature("signal");
            final EAttribute threshold = (EAttribute) atom.getEStructuralFeature("threshold");

            // then
            final List<String> warnings = appender.list.stream()
                                                       .map(ILoggingEvent::getFormattedMessage)
                                                       .toList();
            Assertions.assertEquals(Optional.of("inputs"), types.marks().problemDataOf(signal));
            Assertions.assertEquals(Optional.empty(), types.marks().problemDataOf(threshold));
            Assertions.assertEquals(List.of(), warnings);
        }

        @BeforeEach
        public void recordWarnings() {
            levelBefore = logger.getLevel();
            logger.setLevel(Level.WARN);
            appender.start();
            logger.addAppender(appender);
        }

        @AfterEach
        public void stopRecording() {
            logger.detachAppender(appender);
            logger.setLevel(levelBefore);
        }
    }

    @Nested
    @DisplayName("given a problem whose inputs are 'test-inputs' with x0, x1 and x2")
    class ThreeInputs {
        private final EAttribute input = types.attributeOf("test-variable", "input");

        private AttributeNames names;

        @Test
        public void aModelWithNamesOfInputsHasNoProblems() {
            // given
            final EObject model = types.object("test-plus",
                                               "left", types.object("test-variable", "input", "x2"),
                                               "right", types.object("test-atom", "signal", "x0", "threshold", 0.5));

            // when
            final List<String> problems = names.problemsOf(model);

            // then
            Assertions.assertEquals(List.of(), problems);
        }

        @Test
        public void anUnsetOptionalAttributeOfADlTypeIsNotReported() {
            // given: the random builder leaves an optional attribute unset with a probability
            final EObject model = types.object("test-optional-name");

            // when
            final List<String> problems = names.problemsOf(model);

            // then
            Assertions.assertEquals(List.of(), problems);
        }

        @Test
        public void anUnsetOptionalAttributeOfAnEcoreClassIsNotReported() throws URISyntaxException {
            // given: lower bound 0 and unsettable
            final EClass probe = signalsClass(new EcoreModels(List.of()), "Probe");
            final EObject model = EcoreUtil.create(probe);

            // when
            final List<String> problems = names.problemsOf(model);

            // then
            Assertions.assertEquals(List.of(), problems);
        }

        @Test
        public void anUnsetRequiredAttributeOfAnEcoreClassIsReported() throws URISyntaxException {
            // given: lower bound 1
            final EClass atom = signalsClass(new EcoreModels(List.of()), "Atom");
            final EObject model = EcoreUtil.create(atom);

            // when
            final List<String> problems = names.problemsOf(model);

            // then
            final String expected = "'Atom.signal' has no value, so it names no attribute of 'inputs' of the data of "
                                    + "problem 'regression' (x0, x1, x2)";
            Assertions.assertEquals(List.of(expected), problems);
        }

        @Test
        public void aValueThatNamesNoInputIsReported() {
            // given
            final EObject model = types.object("test-plus",
                                               "left", types.object("test-variable", "input", "x9"),
                                               "right", types.object("test-variable", "input", "x1"));

            // when
            final List<String> problems = names.problemsOf(model);

            // then
            final String expected = "'test-variable.input' has the value \"x9\", which names no attribute of 'inputs' "
                                    + "of the data of problem 'regression' (x0, x1, x2)";
            Assertions.assertEquals(List.of(expected), problems);
        }

        @Test
        public void aVariableWithoutAValueIsReported() {
            // given
            final EObject model = types.object("test-plus",
                                               "left", types.object("test-variable"),
                                               "right", types.object("test-variable", "input", "x1"));

            // when
            final List<String> problems = names.problemsOf(model);

            // then
            final String expected = "'test-variable.input' has no value, so it names no attribute of 'inputs' of the "
                                    + "data of problem 'regression' (x0, x1, x2)";
            Assertions.assertEquals(List.of(expected), problems);
        }

        @BeforeEach
        public void setUp() {
            final EClass inputs = types.classOf("test-inputs");
            names = types.namesOfInputs(inputs);
        }

        @Test
        public void theDistinctValuesOfAModelAreInTheOrderOfTheObjects() {
            // given
            final EObject inner = types.object("test-plus",
                                               "left", types.object("test-variable", "input", "x0"),
                                               "right", types.object("test-variable", "input", "x1"));
            final EObject model = types.object("test-plus",
                                               "left", types.object("test-variable", "input", "x1"),
                                               "right", inner);

            // when
            final Set<String> values = names.valuesIn(model);

            // then
            Assertions.assertEquals(List.of("x1", "x0"), List.copyOf(values));
        }

        @Test
        public void theNamesAreTheAttributesOfTheInputsInTheirOrder() {
            // when
            final List<String> drawn = names.namesOf(input);

            // then
            Assertions.assertEquals(List.of("x0", "x1", "x2"), drawn);
            Assertions.assertEquals(Optional.empty(), names.problemOf(input));
        }
    }

    @Test
    @DisplayName("an Ecore class gives the names of its attributes as a DL type does")
    public void theAttributesOfAnEcoreClassAreTheNames() throws URISyntaxException {
        // given
        final EClass signals = signalsClass(new EcoreModels(List.of()), "Signals");
        final AttributeNames names = types.namesOfInputs(signals);
        final EAttribute input = types.attributeOf("test-variable", "input");

        // when
        final List<String> drawn = names.namesOf(input);

        // then
        Assertions.assertEquals(List.of("speed", "distance"), drawn);
    }

    @Nested
    @DisplayName("given a marked attribute whose names cannot be found")
    class WithoutNames {
        private final EAttribute input = types.attributeOf("test-variable", "input");

        private void assertProblem(final AttributeNames names, final EAttribute attribute, final String expected) {
            final Optional<String> problem = names.problemOf(attribute);

            Assertions.assertEquals(Optional.of(expected), problem);
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> names.namesOf(attribute));
            Assertions.assertEquals(expected + ".", e.getMessage());
        }

        @Test
        public void aMarkingOnAnIntegerIsReported() {
            // given
            final EAttribute index = types.attributeOf("test-marked-index", "index");
            final AttributeNames names = types.namesOfInputs(types.classOf("test-inputs"));

            // then
            assertProblem(names, index,
                          "'index' names attributes of 'inputs' of the problem data, but has the type EInt instead "
                          + "of string");
        }

        @Test
        public void aNamedAttributeWithoutStructuredDataIsReported() {
            // given
            final EAttribute name = types.attributeOf("test-file-name", "name");
            final Configuration data = types.problemData("test-file", "file", "graph.txt");
            final AttributeNames names = types.namesOf(MarkedTypes.problem(data));

            // then
            assertProblem(names, name,
                          "'name' names attributes of 'file' of the problem data, but 'file' of the data of problem "
                          + "'regression' is no structured data (data '…' of instance T)");
        }

        @Test
        public void aNamedDataOfNoStructuredDataIsReported() {
            // given
            final EAttribute name = types.attributeOf("test-column-name", "name");
            final EStructuralFeature column = types.attributeOf("test-constant", "value");
            final Configuration data = types.problemData("test-table", "column", column);
            final AttributeNames names = types.namesOf(MarkedTypes.problem(data));

            // then
            assertProblem(names, name,
                          "'name' names attributes of 'column' of the problem data, but 'column' of the data of "
                          + "problem 'regression' is no structured data (data '…' of instance T)");
        }

        @Test
        public void aProblemDataWithoutTheNamedAttributeIsReported() {
            // given
            final Configuration data = types.problemData("test-file", "file", "graph.txt");
            final AttributeNames names = types.namesOf(MarkedTypes.problem(data));

            // then
            assertProblem(names, input,
                          START + "the data of problem 'regression' (type '" + MarkedTypes.TYPES + "test-file') has "
                          + "no attribute 'inputs'");
        }

        @Test
        public void aProblemWithoutDataIsReported() {
            // given
            final AttributeNames names = types.namesOf(MarkedTypes.problem(null));

            // then
            assertProblem(names, input, START + "problem 'regression' gives no data ('given')");
        }

        @Test
        public void anInputTypeWithoutAttributesIsReported() {
            // given
            final AttributeNames names = types.namesOfInputs(types.classOf("plain-data"));

            // then
            assertProblem(names, input,
                          START + "the type '" + MarkedTypes.TYPES + "plain-data' of 'inputs' of the data of problem "
                          + "'regression' has no attributes");
        }

        @Test
        public void aRunWithoutProblemIsReported() {
            // given
            final AttributeNames names = types.namesOf(null);

            // then
            assertProblem(names, input, START + "the run has no problem");
        }

        @Test
        public void aValueOfAModelIsReportedWithTheProblemOfTheMarking() {
            // given
            final AttributeNames names = types.namesOf(MarkedTypes.problem(null));
            final EObject model = types.object("test-variable", "input", "x0");

            // when
            final List<String> problems = names.problemsOf(model);

            // then
            final String expected = "'test-variable.input' names attributes of 'inputs' of the problem data, but "
                                    + "problem 'regression' gives no data ('given')";
            Assertions.assertEquals(List.of(expected), problems);
        }
    }

    @Nested
    @DisplayName("given the names of a run read from the runtime model of the configuration")
    class FromTheConfiguration {
        private final Blackboard board = Mockito.mock(Blackboard.class);

        private final AttributeNames names = new AttributeNames();

        @Test
        public void anUnmarkedModelDoesNotReadTheProblem() {
            // given
            final EObject model = types.object("test-plus",
                                               "left", types.object("test-constant", "value", 0.5),
                                               "right", types.object("test-constant", "value", -0.5));
            final EObject label = types.object("test-label", "label", "x");

            // when
            final List<String> problems = names.problemsOf(model);
            final Set<String> values = names.valuesIn(model);
            final List<String> labelProblems = names.problemsOf(label);

            // then
            Assertions.assertEquals(List.of(), problems);
            Assertions.assertEquals(Set.of(), values);
            Assertions.assertEquals(List.of(), labelProblems);
            Mockito.verifyNoInteractions(board);
        }

        @Test
        public void theProblemIsReadOnceWhenAMarkedAttributeIsMet() {
            // given
            final Problem problem = types.problemWithInputs(types.classOf("test-inputs"));
            final OptimisationModule configuration = ModelFactory.eINSTANCE.createOptimisationModule();
            configuration.setProblem(problem);
            Mockito.when(board.getOrNull(OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION))
                   .thenReturn(configuration);
            final EAttribute input = types.attributeOf("test-variable", "input");
            final EAttribute signal = types.attributeOf("test-atom", "signal");

            // when
            final List<String> inputNames = names.namesOf(input);
            final List<String> signalNames = names.namesOf(signal);

            // then
            Assertions.assertEquals(List.of("x0", "x1", "x2"), inputNames);
            Assertions.assertEquals(inputNames, signalNames);
            Mockito.verify(board, Mockito.times(1))
                   .getOrNull(OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION);
        }

        @BeforeEach
        public void setUp() throws ReflectiveOperationException {
            inject("board", board);
            inject("marks", types.marks());
        }

        private void inject(final String name, final Object value) throws ReflectiveOperationException {
            final Field field = AttributeNames.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(names, value);
        }
    }
}
