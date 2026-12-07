package de.evoal.surrogate.api.function;

import java.util.List;
import java.util.Optional;

import lombok.NonNull;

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

import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.languages.v202704.execution.ExecutionFactory;
import de.evoal.languages.v202704.execution.NamedVariable;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.surrogate.main.pipeline.ModelPredictionComponent;

/**
 * A prediction sets every output of the model, so that an output that the model leaves out is
 *   an error instead of the default 0.0.
 */
public class PredictionPipelineTest {
    private static final EPackage PACKAGE = EcoreFactory.eINSTANCE.createEPackage();

    private EAttribute x;
    private EAttribute y0;
    private EAttribute y1;
    private Space input;
    private Space output;

    /**
     * A model that writes the given values to the first outputs and leaves the others out.
     */
    private final class Constant extends ModelFunction {
        private final List<Double> values;

        Constant(final List<Double> values) {
            super("de.evoal.test.ml.constant", PredictionPipelineTest.this.input, PredictionPipelineTest.this.output);
            this.values = values;
        }

        @Override
        public void apply(final @NonNull TypedEObject in, final @NonNull TypedEObject out) {
            int i = 0;
            for(final EStructuralFeature feature : output) {
                if(i < values.size()) {
                    out.eSet(feature, values.get(i++));
                }
            }
        }
    }

    @BeforeEach
    void setUp() {
        final EClass data = EcoreFactory.eINSTANCE.createEClass();
        data.setName("data" + PACKAGE.getEClassifiers().size());
        PACKAGE.getEClassifiers().add(data);
        x = attribute(data, "x:0");
        y0 = attribute(data, "y:0");
        y1 = attribute(data, "y:1");

        final Space space = new Space(data);
        input = space.subSpace(List.of(x));
        output = space.subSpace(List.of(y0, y1));
    }

    /**
     * @return An attribute as {@code EClassProvider} creates it for a data description.
     */
    private static EAttribute attribute(final EClass type, final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);
        attribute.setUnsettable(true);
        type.getEStructuralFeatures().add(attribute);

        return attribute;
    }

    private TypedEObject candidate() {
        final TypedEObject candidate = input.newEObject();
        candidate.eSet(x, 1.0);

        return candidate;
    }

    @Nested
    @DisplayName("given a model that predicts every output")
    class EveryOutput {
        @Test
        public void aPredictedZeroCountsAsSet() {
            // given
            final PredictionPipeline pipeline = PredictionPipeline.implicit(new Constant(List.of(0.0, 2.0)));
            final TypedEObject result = output.newEObject();

            // when
            pipeline.predict(candidate(), result);

            // then
            Assertions.assertTrue(result.eIsSet(y0));
            Assertions.assertEquals(0.0, result.eGetAsDouble(y0));
            Assertions.assertEquals(2.0, result.eGetAsDouble(y1));
        }
    }

    @Nested
    @DisplayName("given a model that leaves an output out")
    class MissingOutput {
        /**
         * @return The model that predicts y:0 only.
         */
        private ModelFunction model() {
            return new Constant(List.of(1.0));
        }

        @Test
        public void thePredictionNamesTheModelAndTheOutput() {
            // given
            final PredictionPipeline pipeline = PredictionPipeline.implicit(model());

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> pipeline.predict(candidate(), output.newEObject()));

            // then
            Assertions.assertTrue(e.getMessage().contains("'de.evoal.test.ml.constant'"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("[y:1]"), e.getMessage());
        }

        @Test
        public void theModelPredictionStepFailsRightAfterTheModel() {
            // given: the steps after the prediction would set the output, so the step checks it
            final ModelPredictionComponent step = step(model());
            final TypedEObject row = row();

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, () -> step.apply(row));

            // then
            Assertions.assertTrue(e.getMessage().contains("[y:1]"), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given an object that already holds the outputs before the prediction")
    class OutputsSetBefore {
        @Test
        public void anOutputThatTheModelDoesNotWriteIsAnError() {
            // given
            final PredictionPipeline pipeline = PredictionPipeline.implicit(new Constant(List.of(1.0)));
            final TypedEObject result = output.newEObject();
            result.eSet(y0, 5.0);
            result.eSet(y1, 5.0);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> pipeline.predict(candidate(), result));

            // then
            Assertions.assertTrue(e.getMessage().contains("[y:1]"), e.getMessage());
        }

        @Test
        public void theModelPredictionStepFailsForARowWithTheOutput() {
            // given: a row of the training data holds y:1, the model does not write it
            final ModelPredictionComponent step = step(new Constant(List.of(1.0)));
            final TypedEObject row = row();
            row.eSet(y1, 5.0);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, () -> step.apply(row));

            // then
            Assertions.assertTrue(e.getMessage().contains("[y:1]"), e.getMessage());
        }

        @Test
        public void aModelThatWritesEveryOutputReplacesTheValues() {
            // given
            final ModelPredictionComponent step = step(new Constant(List.of(1.0, 2.0)));
            final TypedEObject row = row();
            row.eSet(y0, 5.0);
            row.eSet(y1, 5.0);

            // when
            step.apply(row);

            // then
            Assertions.assertEquals(1.0, row.eGetAsDouble(y0));
            Assertions.assertEquals(2.0, row.eGetAsDouble(y1));
            Assertions.assertEquals(1.0, row.eGetAsDouble(x));
        }
    }

    /**
     * @return A {@code 'model-prediction'} step whose pipeline context holds the model.
     */
    private static ModelPredictionComponent step(final ModelFunction model) {
        final InterpreterState context = new InterpreterState();
        final NamedVariable variable = ExecutionFactory.eINSTANCE.createNamedVariable();
        variable.setName("model-function");
        context.put(variable, new ModelFunctionData(model, Optional.empty(), Optional.empty()));
        final ModelPredictionComponent step = new ModelPredictionComponent();
        step.setContext(context);

        return step;
    }

    /**
     * @return A pipeline row with the input x:0 = 1.0 and no outputs.
     */
    private TypedEObject row() {
        final TypedEObject row = new TypedEObject(new Space(x.getEContainingClass()));
        row.eSet(x, 1.0);

        return row;
    }
}
