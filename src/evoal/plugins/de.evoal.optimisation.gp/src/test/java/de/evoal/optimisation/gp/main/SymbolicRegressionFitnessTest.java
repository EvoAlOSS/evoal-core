package de.evoal.optimisation.gp.main;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.slf4j.LoggerFactory;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.gp.Expressions;
import de.evoal.optimisation.gp.TestCheckers;
import de.evoal.optimisation.gp.api.ExpressionTypes;

/**
 * The problem data {@code 'symbolic-regression'} ({@link SymbolicRegressionData}) and the fitness
 *   {@code 'symbolic-regression-fitness'} on the inputs of the types of {@code terms.dl}: the
 *   fitness cases by the names of the attributes, the checks of the configuration and of the
 *   rows, both error measures, and the fitness in several runs and on several threads.
 */
public class SymbolicRegressionFitnessTest {
    private EAttribute error;

    private final Expressions expressions = new Expressions("de/evoal/optimisation/gp/test/terms.dl");

    @TempDir
    private Path folder;

    private EReference function;

    private final AttributeHelper helper = new AttributeHelper();

    private Space optimisationSpace;

    private Space searchSpace;

    /**
     * The numeric target data {@code y}.
     */
    private EAttribute y;

    @BeforeEach
    public void createTheSpaces() throws ReflectiveOperationException {
        final EClass search = EcoreFactory.eINSTANCE.createEClass();
        function = EcoreFactory.eINSTANCE.createEReference();
        function.setName("f");
        function.setContainment(true);
        function.setEType(expressions.library("expression"));
        search.getEStructuralFeatures().add(function);
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(search);
        searchSpace = new Space(search);

        final EClass objectives = EcoreFactory.eINSTANCE.createEClass();
        error = attribute(objectives, "error", EcorePackage.Literals.EDOUBLE);
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(objectives);
        optimisationSpace = new Space(objectives);

        final EClass data = EcoreFactory.eINSTANCE.createEClass();
        y = attribute(data, "y", EcorePackage.Literals.EDOUBLE);
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(data);

        inject(AttributeHelper.class, helper, "evaluator", new AttributeEvaluator());
    }

    private static EAttribute attribute(final EClass owner, final String name, final EClassifier type) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(type);
        owner.getEStructuralFeatures().add(attribute);

        return attribute;
    }

    private static void inject(final Class<?> type, final Object target, final String name, final Object value)
            throws ReflectiveOperationException {
        final Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    /**
     * @return The configuration of the fitness.
     */
    private EObject configuration(final String measure, final EStructuralFeature functionData) {
        final EObject configuration = expressions.node(expressions.library("symbolic-regression-fitness"));
        set(configuration, "function", functionData);
        set(configuration, "error", error);

        final EStructuralFeature measureAttribute = configuration.eClass().getEStructuralFeature("measure");
        final EEnum measures = (EEnum) measureAttribute.getEType();
        configuration.eSet(measureAttribute, measures.getEEnumLiteral(measure));

        return configuration;
    }

    /**
     * @return A fitness of the spaces of the test with the problem data of its run.
     */
    private SymbolicRegressionFitness fitnessWith(final SymbolicRegressionData data)
            throws ReflectiveOperationException {
        final SymbolicRegressionFitness fitness = new SymbolicRegressionFitness();
        inject(SymbolicRegressionFitness.class, fitness, "helper", helper);
        inject(SymbolicRegressionFitness.class, fitness, "dynamicClasses", expressions.dynamicClasses());
        inject(SymbolicRegressionFitness.class, fitness, "searchSpace", searchSpace);
        inject(SymbolicRegressionFitness.class, fitness, "optimisationSpace", optimisationSpace);
        inject(SymbolicRegressionFitness.class, fitness, "data", data);

        return fitness;
    }

    /**
     * @return The problem data of a run, not yet prepared. It reads the fitness cases as CSV
     *   without CDI ({@link #rowsOf}).
     */
    private SymbolicRegressionData newData() {
        return new SymbolicRegressionData(helper, new TestCheckers()) {
            @Override
            protected List<TypedEObject> rowsOf(final File file, final Space columns) {
                return SymbolicRegressionFitnessTest.rowsOf(file, columns);
            }
        };
    }

    /**
     * Reads the numbers of a CSV file with a header line, an empty cell has no value.
     *
     * @throws IllegalArgumentException if a column is missing.
     */
    private static List<TypedEObject> rowsOf(final File file, final Space columns) {
        final List<String> lines;
        try {
            lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
        } catch(final IOException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }

        final List<String> header = List.of(lines.getFirst().split(","));
        final List<TypedEObject> rows = new ArrayList<>();
        for(final String line : lines.subList(1, lines.size())) {
            final String[] cells = line.split(",", -1);
            final TypedEObject row = columns.newEObject();
            for(final EStructuralFeature column : columns) {
                final int index = header.indexOf(column.getName());
                if(index < 0) {
                    throw new IllegalArgumentException("no column '" + column.getName() + "'");
                }
                if(!cells[index].isEmpty()) {
                    row.eSet(column, Double.parseDouble(cells[index]));
                }
            }
            rows.add(row);
        }

        return rows;
    }

    /**
     * @return The problem data of a run, prepared with the inputs of the test type and the table.
     */
    private SymbolicRegressionData prepared(final String inputsType, final String table) throws Exception {
        final SymbolicRegressionData data = newData();
        data.init(problemData(inputsType, write("cases.csv", table)));

        return data;
    }

    /**
     * @return The problem data {@code 'symbolic-regression'} with the inputs of the test type,
     *   the file and the target {@code y}.
     */
    private EObject problemData(final String inputsType, final File file) {
        final EReference inputs = expressions.structuredData("inputs", inputsType);

        return expressions.symbolicRegression("inputs", inputs, "fitness-cases", file.getPath(), "target", y);
    }

    private InitializationException rejectedData(final EObject configuration) {
        return Assertions.assertThrows(InitializationException.class, () -> newData().init(configuration));
    }

    private static void set(final EObject object, final String name, final Object value) {
        object.eSet(object.eClass().getEStructuralFeature(name), value);
    }

    private File write(final String name, final String content) throws IOException {
        final Path file = folder.resolve(name);
        Files.writeString(file, content, StandardCharsets.UTF_8);

        return file.toFile();
    }

    /**
     * @return x0 + 2 * x1.
     */
    private EObject expression() {
        final EObject two = expressions.constant("c", 2.0);
        final EObject x1 = expressions.variable("x1");
        final EObject product = expressions.function("multiply", two, x1);
        final EObject x0 = expressions.variable("x0");

        return expressions.function("plus", x0, product);
    }

    @Nested
    @DisplayName("given the problem data 'symbolic-regression'")
    class ProblemData {
        @Test
        public void theColumnsAreNamedByTheAttributesOfTheInputs() throws Exception {
            // when: the columns of the file are in another order
            final SymbolicRegressionData data = prepared("test-inputs", "y,x1,x0\n5,2,1\n6,0,4\n");

            // then: the inputs are in the order of the attributes
            Assertions.assertEquals(Map.of("x0", 0, "x1", 1), data.columns());
            Assertions.assertEquals(List.of("x0", "x1"), List.copyOf(data.columns().keySet()));
            Assertions.assertArrayEquals(new double[] {1.0, 2.0}, data.inputs()[0]);
            Assertions.assertArrayEquals(new double[] {4.0, 0.0}, data.inputs()[1]);
            Assertions.assertArrayEquals(new double[] {5.0, 6.0}, data.targets());
        }

        @Test
        public void theInputsAreStructuredData() {
            // given
            final EObject configuration = expressions.symbolicRegression("inputs", y, "fitness-cases", "cases.csv",
                                                                          "target", y);

            // then
            Assertions.assertEquals("The 'inputs' of 'symbolic-regression' have to be structured data (data '…' of "
                                    + "instance T), but 'y' is not.", rejectedData(configuration).getMessage());
        }

        @Test
        public void theInputsAreNumbers() throws IOException {
            // given
            final EObject configuration = problemData("text-inputs", write("cases.csv", "x0,label,y\n1,a,2\n"));

            // then
            Assertions.assertEquals("The inputs of 'symbolic-regression' have to be single numeric values, but 'label' "
                                    + "of the type of 'inputs' is not.", rejectedData(configuration).getMessage());
        }

        @Test
        public void theTargetIsANumber() throws IOException {
            // given
            final EClass texts = EcoreFactory.eINSTANCE.createEClass();
            final EAttribute label = attribute(texts, "label", EcorePackage.Literals.ESTRING);
            final EObject configuration = problemData("test-inputs", write("cases.csv", "x0,x1,label\n1,2,a\n"));
            set(configuration, "target", label);

            // then
            Assertions.assertEquals("The 'target' of 'symbolic-regression' has to be numeric data, but 'label' is not.",
                                    rejectedData(configuration).getMessage());
        }

        @Test
        public void noInputHasTheNameOfTheTarget() throws IOException {
            // given
            final EClass other = EcoreFactory.eINSTANCE.createEClass();
            final EAttribute x1 = attribute(other, "x1", EcorePackage.Literals.EDOUBLE);
            final EObject configuration = problemData("test-inputs", write("cases.csv", "x0,x1\n1,2\n"));
            set(configuration, "target", x1);

            // then
            Assertions.assertEquals("The 'target' 'x1' of 'symbolic-regression' has the name of an input of 'inputs', "
                                    + "but the fitness cases need a column of each.",
                                    rejectedData(configuration).getMessage());
        }

        @Test
        public void everyRowHasEveryValue() throws IOException {
            // given
            final File missing = write("missing.csv", "x0,x1,y\n1,2,3\n4,,6\n");
            final File empty = write("empty.csv", "x0,x1,y\n");
            final File withoutColumn = write("without-column.csv", "x0,y\n1,3\n");

            // then
            Assertions.assertEquals("Row 2 of the fitness cases '" + missing + "' has no value of 'x1'.",
                                    rejectedData(problemData("test-inputs", missing)).getMessage());
            Assertions.assertEquals("The fitness cases '" + empty + "' have no rows.",
                                    rejectedData(problemData("test-inputs", empty)).getMessage());
            Assertions.assertEquals("no column 'x1'",
                                    rejectedData(problemData("test-inputs", withoutColumn)).getMessage());
        }

        @Test
        public void aRowBelowABoundaryOfSeverityErrorStopsTheRun() throws IOException {
            // given
            final File file = write("cases.csv", "x0,x1,y\n1,2,3\n-11,2,3\n");

            // when
            final InitializationException e = rejectedData(problemData("bounded-inputs", file));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("Row 2 of the fitness cases '" + file + "' has 'inputs'.'x0' that is -11.0, but "
                                    + "must be >= -10.0 (@LowerBoundary).", message);
        }

        @Test
        public void aRowAboveABoundaryOfSeverityWarningIsKept() throws Exception {
            // when: x1 of the first row is above its boundary of severity warning
            final SymbolicRegressionData data = prepared("bounded-inputs", "x0,x1,y\n1,11,3\n1,2,3\n");

            // then
            Assertions.assertEquals(2, data.targets().length);
            Assertions.assertArrayEquals(new double[] {1.0, 11.0}, data.inputs()[0]);
        }

        @Test
        public void rowsAboveABoundaryOfSeverityWarningGiveOneWarning() throws Exception {
            // given: x1 of the rows 1 and 3 is above its boundary of severity warning
            final File file = write("cases.csv", "x0,x1,y\n1,11,3\n1,2,3\n1,12,3\n");
            final EObject configuration = problemData("bounded-inputs", file);
            final SymbolicRegressionData data = newData();

            // when
            data.init(configuration);

            // then
            final List<String> warnings = data.warnings();
            final List<String> expected = List.of("The fitness cases '" + file + "' keep 2 rows that violate "
                                                  + "@UpperBoundary of 'inputs'.'x1', the rows 1, 3. Row 1 has "
                                                  + "'inputs'.'x1' that is 11.0, but must be <= 10.0.");
            Assertions.assertEquals(expected, warnings);
        }

        @Test
        public void oneKeptRowIsNamedInTheSingular() throws Exception {
            // given: x1 of row 1 is above its boundary of severity warning
            final File file = write("cases.csv", "x0,x1,y\n1,11,3\n1,2,3\n");
            final EObject configuration = problemData("bounded-inputs", file);
            final SymbolicRegressionData data = newData();

            // when
            data.init(configuration);

            // then
            final List<String> warnings = data.warnings();
            final List<String> expected = List.of("The fitness cases '" + file + "' keep 1 row that violates "
                                                  + "@UpperBoundary of 'inputs'.'x1'. Row 1 has 'inputs'.'x1' that is "
                                                  + "11.0, but must be <= 10.0.");
            Assertions.assertEquals(expected, warnings);
        }

        @Test
        public void moreThanFiveKeptRowsListTheFirstFive() throws Exception {
            // given: x1 of the rows 1 to 7 is above its boundary of severity warning
            final String row = "1,11,3\n";
            final String table = "x0,x1,y\n" + row.repeat(7);
            final File file = write("cases.csv", table);
            final EObject configuration = problemData("bounded-inputs", file);
            final SymbolicRegressionData data = newData();

            // when
            data.init(configuration);

            // then
            final List<String> warnings = data.warnings();
            final List<String> expected = List.of("The fitness cases '" + file + "' keep 7 rows that violate "
                                                  + "@UpperBoundary of 'inputs'.'x1', the first rows 1, 2, 3, 4, 5. "
                                                  + "Row 1 has 'inputs'.'x1' that is 11.0, but must be <= 10.0.");
            Assertions.assertEquals(expected, warnings);
        }

        @Test
        public void twoMultivariateConstraintsOfSeverityWarningGiveTwoWarnings() throws Exception {
            // given: row 1 violates the sum of the super type, row 2 the order of the type
            final File file = write("cases.csv", "x0,x1,y\n6,7,3\n2,1,3\n");
            final EObject configuration = problemData("ordered-inputs", file);
            final SymbolicRegressionData data = newData();

            // when
            data.init(configuration);

            // then
            final List<String> warnings = data.warnings();
            Assertions.assertEquals(2, warnings.size(), warnings.toString());
            final String sumWarning = warnings.get(0);
            final String orderWarning = warnings.get(1);
            final String start = "The fitness cases '" + file + "' keep 1 row that violates @MultiVariateConstraint "
                                 + "of 'inputs'. Row ";
            Assertions.assertTrue(sumWarning.startsWith(start + "1 has 'inputs' that violates '"), sumWarning);
            Assertions.assertTrue(sumWarning.contains("+"), sumWarning);
            Assertions.assertTrue(orderWarning.startsWith(start + "2 has 'inputs' that violates '"), orderWarning);
            Assertions.assertFalse(orderWarning.contains("+"), orderWarning);
        }

        @Test
        public void theWarningsOfTheRowsBeforeAnErrorAreLogged() throws IOException {
            // given: x1 of row 1 is above its boundary of severity warning, x0 of row 2 below one of
            // severity error
            final File file = write("cases.csv", "x0,x1,y\n1,11,3\n-11,2,3\n");
            final EObject configuration = problemData("bounded-inputs", file);
            final Logger logger = (Logger) LoggerFactory.getLogger(SymbolicRegressionData.class);
            final Level levelBefore = logger.getLevel();
            final ListAppender<ILoggingEvent> appender = new ListAppender<>();
            appender.start();
            logger.addAppender(appender);
            logger.setLevel(Level.WARN);

            // when
            try {
                rejectedData(configuration);
            } finally {
                logger.detachAppender(appender);
                logger.setLevel(levelBefore);
            }

            // then
            final List<String> warnings = appender.list.stream()
                                                       .map(ILoggingEvent::getFormattedMessage)
                                                       .toList();
            final List<String> expected = List.of("The fitness cases '" + file + "' keep 1 row that violates "
                                                  + "@UpperBoundary of 'inputs'.'x1'. Row 1 has 'inputs'.'x1' that is "
                                                  + "11.0, but must be <= 10.0.");
            Assertions.assertEquals(expected, warnings);
        }

        @Test
        public void aRowThatViolatesAMultivariateConstraintStopsTheRun() throws IOException {
            // given
            final File file = write("cases.csv", "x0,x1,y\n1,2,3\n3,2,3\n");

            // when
            final InitializationException e = rejectedData(problemData("bounded-inputs", file));

            // then
            final String message = e.getMessage();
            final boolean namesTheRow = message.startsWith("Row 2 of the fitness cases '" + file + "' has 'inputs' "
                                                           + "that violates '");
            final boolean namesTheAnnotation = message.endsWith("(@MultiVariateConstraint).");
            Assertions.assertTrue(namesTheRow, message);
            Assertions.assertTrue(namesTheAnnotation, message);
        }

        @Test
        public void anAnnotationThatOnlyTheConfigurationChecksStopsTheRunBeforeTheRows() throws IOException {
            // given
            final File file = write("cases.csv", "x0,y\n1,3\n");

            // when
            final InitializationException e = rejectedData(problemData("requiring-inputs", file));

            // then
            final String message = e.getMessage();
            final boolean namesTheAnnotation = message.startsWith("The fitness cases of 'symbolic-regression' cannot "
                                                                  + "be checked against @Requires of 'inputs': ");
            Assertions.assertTrue(namesTheAnnotation, message);
        }

        @Test
        public void eachRunPreparesTheFitnessCasesAnew() throws Exception {
            // given: the configuration is shared by the runs, and the file changes between them
            final File file = write("cases.csv", "x0,x1,y\n1,2,3\n");
            final EObject configuration = problemData("test-inputs", file);

            // when
            final SymbolicRegressionData first = newData();
            first.init(configuration);
            write("cases.csv", "x0,x1,y\n1,2,3\n4,5,6\n");
            final SymbolicRegressionData second = newData();
            second.init(configuration);

            // then
            Assertions.assertEquals(1, first.targets().length);
            Assertions.assertEquals(2, second.targets().length);
        }

        @Test
        public void anUnpreparedProviderHasNoData() {
            // then
            Assertions.assertThrows(IllegalStateException.class, () -> newData().inputs());
        }
    }

    @Nested
    @DisplayName("given the fitness on x0 and x1")
    class Fitness {
        @Test
        public void aCandidateWithoutAnExpressionIsRejectedWithItsData() throws Exception {
            // given
            final SymbolicRegressionData data = prepared("test-inputs", "x0,x1,y\n1,1,10\n");
            final SymbolicRegressionFitness fitness = fitnessWith(data);
            final EObject configuration = configuration("sum-of-absolute-errors", function);
            fitness.init(configuration);
            final TypedEObject candidate = searchSpace.newEObject();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> fitness.evaluate(candidate));

            // then
            final String functionName = function.getName();
            final String message = e.getMessage();
            Assertions.assertEquals("The candidate has no expression in '" + functionName + "'.", message);
        }

        @Test
        public void aNonFinitePredictionGivesANonFiniteError() throws Exception {
            // given
            final SymbolicRegressionFitness fitness = fitnessWith(prepared("test-inputs", "x0,x1,y\n1e200,1e200,0\n"));
            fitness.init(configuration("mean-squared-error", function));
            final EObject x0 = expressions.variable("x0");
            final EObject x1 = expressions.variable("x1");
            final EObject product = expressions.function("multiply", x0, x1);

            // then
            Assertions.assertEquals(Double.POSITIVE_INFINITY, fitness.errorOf(product));
        }

        @Test
        public void aSubtypeOfVariableIsRejectedWithTheHint() throws Exception {
            // given: expressions of broken.dl and x0 declared in Java as a subtype of variable, which the language
            // rejects in a DL file
            final Expressions broken = new Expressions("de/evoal/optimisation/gp/test/broken.dl");
            broken.declare("x0", ExpressionTypes.VARIABLE);
            final EReference brokenFunction = EcoreFactory.eINSTANCE.createEReference();
            brokenFunction.setName("f");
            brokenFunction.setContainment(true);
            brokenFunction.setEType(broken.library("expression"));
            final EClass search = EcoreFactory.eINSTANCE.createEClass();
            search.getEStructuralFeatures().add(brokenFunction);
            EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(search);
            searchSpace = new Space(search);

            final SymbolicRegressionFitness fitness = fitnessWith(prepared("test-inputs", "x0,x1,y\n1,2,3\n"));
            inject(SymbolicRegressionFitness.class, fitness, "dynamicClasses", broken.dynamicClasses());

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> fitness.init(configuration("mean-squared-error", brokenFunction)));

            // then
            final String message = e.getMessage();
            final boolean hasTheHint = message.contains("the type de.evoal.optimisation.gp.test.declared.x0 extends "
                                                        + "variable, but the inputs are no subtypes of variable any "
                                                        + "more: declare them as attributes of the type of the "
                                                        + "'inputs' of the problem data 'symbolic-regression'");
            Assertions.assertTrue(hasTheHint, message);
        }

        @Test
        public void bothMeasuresCompareThePredictionsWithTheTargets() throws Exception {
            // given: the predictions of x0 + 2 * x1 are 5, 4 and 0
            final String table = "x0,x1,y\n1,2,5\n4,0,6\n-2,1,3\n";
            final SymbolicRegressionFitness absolute = fitnessWith(prepared("test-inputs", table));
            final SymbolicRegressionFitness squared = fitnessWith(prepared("test-inputs", table));

            // when
            absolute.init(configuration("sum-of-absolute-errors", function));
            squared.init(configuration("mean-squared-error", function));

            // then
            Assertions.assertEquals(5.0, absolute.errorOf(expression()));
            Assertions.assertEquals(13.0 / 3.0, squared.errorOf(expression()), 1e-12);
        }

        @Test
        public void everyRunUsesItsOwnFitnessCases() throws Exception {
            // given: two runs of an evaluation, whose files differ
            final SymbolicRegressionFitness first = fitnessWith(prepared("test-inputs", "x0,x1,y\n1,2,5\n"));
            final SymbolicRegressionFitness second = fitnessWith(prepared("test-inputs", "x0,x1,y\n1,2,9\n"));

            // when
            first.init(configuration("sum-of-absolute-errors", function));
            second.init(configuration("sum-of-absolute-errors", function));

            // then
            Assertions.assertEquals(0.0, first.errorOf(expression()));
            Assertions.assertEquals(4.0, second.errorOf(expression()));
        }

        @Test
        public void theErrorIsOptimisationData() throws Exception {
            // given
            final EObject configuration = configuration("mean-squared-error", function);
            set(configuration, "error", y);
            final SymbolicRegressionFitness fitness = fitnessWith(newData());

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> fitness.configure(configuration));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The 'error' of 'symbolic-regression-fitness' has to be optimisation data, but 'y' "
                                    + "is not.", message);
        }

        @Test
        public void theErrorIsTheObjective() throws Exception {
            // given
            final SymbolicRegressionFitness fitness = fitnessWith(prepared("test-inputs", "x0,x1,y\n1,1,10\n"));
            fitness.init(configuration("sum-of-absolute-errors", function));
            final TypedEObject candidate = searchSpace.newEObject();
            candidate.eSet(function, expression());

            // when
            final TypedEObject result = fitness.evaluate(candidate);

            // then
            Assertions.assertEquals(7.0, result.eGet(error));
        }

        @ParameterizedTest
        @ValueSource(ints = {1, 4})
        public void theErrorsDoNotDependOnTheThreads(final int threads) throws Exception {
            // given: 200 expressions c * x0 + x1 on 100 fitness cases
            final StringBuilder table = new StringBuilder("x0,x1,y\n");
            for(int i = 0; i < 100; ++i) {
                table.append(i).append(',').append(i % 7).append(',').append(3 * i).append('\n');
            }
            final SymbolicRegressionFitness fitness = fitnessWith(prepared("test-inputs", table.toString()));
            fitness.init(configuration("mean-squared-error", function));
            final List<TypedEObject> candidates = new ArrayList<>();
            for(int i = 0; i < 200; ++i) {
                final EObject product = expressions.function("multiply", expressions.constant("c", i / 20.0),
                                                             expressions.variable("x0"));
                final TypedEObject candidate = searchSpace.newEObject();
                candidate.eSet(function, expressions.function("plus", product, expressions.variable("x1")));
                candidates.add(candidate);
            }
            final List<Object> sequential = new ArrayList<>();
            for(final TypedEObject candidate : candidates) {
                sequential.add(fitness.evaluate(candidate).eGet(error));
            }

            // when
            final List<Object> parallel = new ArrayList<>();
            final ExecutorService executor = Executors.newFixedThreadPool(threads);
            try {
                final List<Future<TypedEObject>> results = new ArrayList<>();
                for(final TypedEObject candidate : candidates) {
                    results.add(executor.submit(() -> fitness.evaluate(candidate)));
                }
                for(final Future<TypedEObject> result : results) {
                    parallel.add(result.get().eGet(error));
                }
            } catch(final ExecutionException e) {
                throw new AssertionError(e.getCause());
            } finally {
                executor.shutdown();
            }

            // then
            Assertions.assertTrue(fitness.isThreadSafe());
            Assertions.assertEquals(sequential, parallel);
        }

        @Test
        public void theFunctionIsStructuredSearchData() throws Exception {
            // given
            final EClass other = EcoreFactory.eINSTANCE.createEClass();
            final EAttribute x0 = attribute(other, "x0", EcorePackage.Literals.EDOUBLE);
            final SymbolicRegressionFitness fitness = fitnessWith(newData());

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> fitness.configure(configuration("mean-squared-error", x0)));

            // then
            Assertions.assertEquals("The 'function' of 'symbolic-regression-fitness' has to be structured search data, "
                                    + "but 'x0' is not.", e.getMessage());
        }

        @Test
        public void withoutTheProblemDataTheFitnessStopsAtInit() throws ReflectiveOperationException {
            // given: the problem of the run gives no 'symbolic-regression'
            final SymbolicRegressionFitness fitness = fitnessWith(newData());

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> fitness.init(configuration("mean-squared-error", function)));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("'symbolic-regression-fitness' needs the problem data 'symbolic-regression', but "
                                    + "the problem of the run gives none: add given 'symbolic-regression' { inputs := "
                                    + "...; 'fitness-cases' := ...; 'target' := ...; } to the problem.", message);
        }
    }
}
