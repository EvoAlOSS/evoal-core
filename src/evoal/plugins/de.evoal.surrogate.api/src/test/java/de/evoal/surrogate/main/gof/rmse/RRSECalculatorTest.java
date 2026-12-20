package de.evoal.surrogate.main.gof.rmse;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.ecore.EObjectPair;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.core.api.interpreter.ProgramExecutionSwitch;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.EnumDefinition;
import de.evoal.languages.v202704.base.definitions.EnumLiteralDefinition;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.execution.CallStatement;
import de.evoal.languages.v202704.execution.ExecutionFactory;
import de.evoal.languages.v202704.execution.NamedVariable;
import de.evoal.languages.v202704.mll.MachineLearningModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.training.GoodnessOfFit;
import de.evoal.surrogate.api.training.PredictedValues;

/**
 * {@code rrse(enum 'reference-mean' mean)} compares with the mean of the assessed values or with the
 *   mean of the training rows of the model, and stores each under a key of its own.
 */
public class RRSECalculatorTest {
    private static final String ASSESSMENT = "de.evoal.surrogate.ml.rrse(assessment)";

    private static final String TRAINING = "de.evoal.surrogate.ml.rrse(training)";

    /**
     * An MLL module whose goodness of fit calls {@code rrse} with both means.
     */
    private static final String MODULE = """
            import "definitions" from 'de.evoal.pipeline.base';
            import "definitions" from 'de.evoal.surrogate.ml';
            import "definitions" from 'de.evoal.surrogate.pipeline';
            import "definitions" from 'de.evoal.surrogate.main.internal.model';

            import "data" from 'de.evoal.surrogate.main.internal.data';

            module test {
                specify learning-task {
                    input features 'x:0'
                    output features 'y:0'

                    learning from ["training.json"]
                    serialise to "output/model.pson"
                }

                specify model 'test-model' {}

                specify gof begin
                    rrse('reference-mean.assessment');
                    rrse('reference-mean.training');
                end
            }
            """;

    private EAttribute x;

    private EAttribute y;

    private Space space;

    private InterpreterState context;

    /**
     * Evaluates the arguments of calls as a run does.
     */
    private static final class Arguments extends ProgramExecutionSwitch {
        private Arguments() {
            super(new InterpreterState());
        }

        private Object[] of(final Call call) {
            return argumentsOf(call);
        }
    }

    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);

        return attribute;
    }

    /**
     * @return The values of the arguments of the calls of the goodness of fit of {@link #MODULE}, as a
     *   run passes them to the built-in functions.
     */
    private static List<Object[]> argumentsOfTheCalls() {
        final MachineLearningModule module = LanguageHelper.parse("test.mll", MODULE);
        final Arguments arguments = new Arguments();

        return module.getGof()
                     .getStatements()
                     .stream()
                     .map(CallStatement.class::cast)
                     .map(CallStatement::getCall)
                     .map(arguments::of)
                     .toList();
    }

    private static Object[] mean(final String literal) {
        return RRSECalculatorArguments.mean(literal);
    }

    @BeforeEach
    public void setUp() {
        x = attribute("x:0");
        y = attribute("y:0");

        final EClass type = EcoreFactory.eINSTANCE.createEClass();
        type.setName("data");
        type.getEStructuralFeatures().addAll(List.of(x, y));

        final EPackage pkg = EcoreFactory.eINSTANCE.createEPackage();
        pkg.setName("test");
        pkg.setNsURI("http://www.evoal.de/test/rrse");
        pkg.getEClassifiers().add(type);

        space = new Space(type);
        context = new InterpreterState();
    }

    /**
     * Binds a surrogate that predicts y = x and has the given mean of its training rows, if any.
     */
    private void bindModel(final Map<EStructuralFeature, Double> trainingMeans) {
        final ModelFunction function = new ModelFunction("identity", space.subSpace(List.of(x)),
                                                         space.subSpace(List.of(y))) {
            @Override
            public void apply(final TypedEObject input, final TypedEObject output) {
                output.eSet(y, input.eGetAsDouble(x));
            }
        };

        final NamedVariable variable = ExecutionFactory.eINSTANCE.createNamedVariable();
        variable.setName("model-function");
        final ModelFunctionData data = new ModelFunctionData(function, Optional.empty(), Optional.empty())
                .withTrainingMeans(trainingMeans);
        context.put(variable, data);
    }

    /**
     * Assesses rows with the given predictions (x) and actual values (y).
     */
    private void assess(final String dataSet, final double[] predicted, final double[] actual) {
        final List<TypedEObject> rows = new ArrayList<>();
        for(int i = 0; i < actual.length; ++i) {
            final TypedEObject row = new TypedEObject(space);
            row.eSet(x, predicted[i]);
            row.eSet(y, actual[i]);
            rows.add(row);
        }

        GoodnessOfFit.of(context).assess(dataSet, () -> rows.stream().map(row -> new EObjectPair(row, row)));
    }

    private Map<String, Map<String, Object>> callBoth() {
        new RRSECalculator().call(new InterpreterState(context), mean("assessment"));
        new RRSECalculator().call(new InterpreterState(context), mean("training"));

        return GoodnessOfFit.of(context).values().getOrDefault(y, Map.of());
    }

    @Nested
    @DisplayName("given the goodness of fit of an MLL module calls rrse with both means")
    class BothMeansInOneModule {
        @Test
        public void javaGetsTheLiteralsOfReferenceMean() {
            // when
            final List<Object[]> arguments = argumentsOfTheCalls();

            // then
            final List<String> literals = arguments.stream()
                                                   .map(values -> (EnumLiteralDefinition) values[0])
                                                   .map(EnumLiteralDefinition::getName)
                                                   .toList();
            Assertions.assertEquals(List.of("assessment", "training"), literals);
            final EnumLiteralDefinition literal = (EnumLiteralDefinition) arguments.getFirst()[0];
            final EnumDefinition definition = (EnumDefinition) literal.eContainer();
            Assertions.assertEquals("reference-mean", definition.getName());
        }

        @Test
        public void eachMeanIsStoredUnderAKeyOfItsOwn() {
            // given: the mean of the training rows is 2, of the test values 3
            bindModel(Map.of(y, 2.0));
            assess(GoodnessOfFit.TEST, new double[] {2.0, 3.0, 5.0}, new double[] {1.0, 3.0, 5.0});
            final List<Object[]> arguments = argumentsOfTheCalls();

            // when
            arguments.forEach(values -> new RRSECalculator().call(new InterpreterState(context), values));

            // then: model error 1, error of the means 8 and 1 + 1 + 9
            final Map<String, Map<String, Object>> values = GoodnessOfFit.of(context).values().get(y);
            Assertions.assertEquals(List.of(ASSESSMENT, TRAINING), List.copyOf(values.keySet()));
            Assertions.assertEquals(Math.sqrt(1.0 / 8.0), (Double) values.get(ASSESSMENT).get(GoodnessOfFit.TEST),
                                    1e-15);
            Assertions.assertEquals(Math.sqrt(1.0 / 11.0), (Double) values.get(TRAINING).get(GoodnessOfFit.TEST),
                                    1e-15);
        }
    }

    @Nested
    @DisplayName("given the training data is assessed")
    class TrainingData {
        @Test
        public void bothMeansGiveTheSameValue() {
            // given: the mean of the restored training rows differs from theirs by rounding
            final double[] actual = {0.1, 0.2, 0.3, 0.4};
            final double trainingMean = Math.nextUp(Arrays.stream(actual).average().orElseThrow());
            bindModel(Map.of(y, trainingMean));
            assess(GoodnessOfFit.TRAINING, new double[] {0.1, 0.25, 0.3, 0.35}, actual);

            // when
            final Map<String, Map<String, Object>> values = callBoth();

            // then
            final double assessment = (Double) values.get(ASSESSMENT).get(GoodnessOfFit.TRAINING);
            final double training = (Double) values.get(TRAINING).get(GoodnessOfFit.TRAINING);
            Assertions.assertEquals(assessment, training, 1e-12);
        }
    }

    @Nested
    @DisplayName("given test values that equal the mean of the training rows")
    class ValuesAtTheTrainingMean {
        @Test
        public void onlyTheValueWithTheTrainingMeanIsUndefined() {
            // given: the mean of 0.1 and 0.2 is rounded
            bindModel(Map.of(y, (0.1 + 0.2) / 2.0));
            assess(GoodnessOfFit.TEST, new double[] {0.1, 0.2}, new double[] {0.15, 0.15});

            // when
            final Map<String, Map<String, Object>> values = callBoth();

            // then: the test values are equal, so the value with their mean is undefined as well
            Assertions.assertEquals(Map.of(), values);
        }

        @Test
        public void theValueWithTheMeanOfTheAssessedValuesIsDefined() {
            // given: 3 is the mean of 1, 2, 4 and 5, the mean of the test values 2 and 4 is 3 as well
            bindModel(Map.of(y, 3.0));
            assess(GoodnessOfFit.TEST, new double[] {2.5, 3.5}, new double[] {2.0, 4.0});

            // when
            final Map<String, Map<String, Object>> values = callBoth();

            // then: both compare with 3
            Assertions.assertEquals(Math.sqrt(0.5 / 2.0), (Double) values.get(ASSESSMENT).get(GoodnessOfFit.TEST),
                                    1e-15);
            Assertions.assertEquals(Math.sqrt(0.5 / 2.0), (Double) values.get(TRAINING).get(GoodnessOfFit.TEST), 1e-15);
        }
    }

    @Nested
    @DisplayName("given a model without the means of its training rows")
    class LoadedModel {
        @BeforeEach
        public void bind() {
            bindModel(Map.of());
            assess(GoodnessOfFit.TEST, new double[] {1.0, 2.0}, new double[] {1.0, 3.0});
        }

        @Test
        public void theTrainingMeanStopsWithWhatToUseInstead() {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> new RRSECalculator().call(new InterpreterState(context), mean("training")));

            // then
            Assertions.assertEquals("rrse('reference-mean.training') needs the mean of the rows that the model learned "
                                    + "from, but the model has none: a model that is loaded from a file does not store "
                                    + "it. Use rrse('reference-mean.assessment'), which compares with the mean of the "
                                    + "assessed values.", e.getMessage());
        }

        @Test
        public void theMeanOfTheAssessedValuesNeedsNoTrainingMean() {
            // when
            new RRSECalculator().call(new InterpreterState(context), mean("assessment"));

            // then: model error 1, error of the mean 2
            final Map<String, Map<String, Object>> values = GoodnessOfFit.of(context).values().get(y);
            Assertions.assertEquals(Math.sqrt(0.5), (Double) values.get(ASSESSMENT).get(GoodnessOfFit.TEST), 1e-15);
        }
    }

    @Nested
    @DisplayName("given a call without a literal of 'reference-mean'")
    class WrongArgument {
        @Test
        public void aCallWithoutArgumentNamesBothMeans() {
            // given
            bindModel(Map.of(y, 2.0));
            assess(GoodnessOfFit.TEST, new double[] {1.0, 2.0}, new double[] {1.0, 3.0});

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> new RRSECalculator().call(new InterpreterState(context), new Object[0]));

            // then
            Assertions.assertEquals("rrse needs the mean it compares with, rrse('reference-mean.assessment') or "
                                    + "rrse('reference-mean.training'), but got [].", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given precomputed predictions of the parts of a resampling scheme")
    class Predictions {
        @Test
        public void eachRowIsComparedWithTheMeanOfItsPart() {
            // given: two parts with the training means 1 and 4
            final PredictedValues first = new PredictedValues(new double[] {2.0}, new double[] {2.5}, Optional.empty(),
                                                              Optional.of(new double[] {1.0}));
            final PredictedValues second = new PredictedValues(new double[] {3.0}, new double[] {3.5}, Optional.empty(),
                                                               Optional.of(new double[] {4.0}));
            final Map<EStructuralFeature, PredictedValues> pooled = PredictedValues.pool(List.of(Map.of(y, first),
                    Map.of(y, second)));
            GoodnessOfFit.of(context).assess("scheme", Stream::empty, pooled);

            // when
            new RRSECalculator().call(new InterpreterState(context), mean("training"));

            // then: model error 0.5, error of the means 1 + 1
            final Map<String, Map<String, Object>> values = GoodnessOfFit.of(context).values().get(y);
            Assertions.assertEquals(Math.sqrt(0.5 / 2.0), (Double) values.get(TRAINING).get("scheme"), 1e-15);
        }
    }
}
