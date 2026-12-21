package de.evoal.surrogate.simple;

import java.util.List;
import java.util.function.DoubleUnaryOperator;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.io.pson.AbstractPSONReader;
import de.evoal.surrogate.api.io.pson.AbstractPSONWriter;
import de.evoal.surrogate.api.io.pson.PSONModelStorage;
import de.evoal.surrogate.api.io.pson.Parameter;
import de.evoal.surrogate.api.io.pson.SurrogateConfiguration;
import de.evoal.surrogate.api.training.ModelLearner;

/**
 * The features {@code x:0}, {@code x:1}, {@code y:0} and {@code y:1} and what the tests of the regressions do with
 *   them.
 */
public final class RegressionData {
    private final EAttribute x0 = attribute("x:0");

    private final EAttribute x1 = attribute("x:1");

    private final EAttribute y0 = attribute("y:0");

    private final EAttribute y1 = attribute("y:1");

    private final Space space = space(x0, x1, y0, y1);

    /**
     * @return An attribute as {@code EClassProvider} creates it for a data description.
     */
    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);
        attribute.setUnsettable(true);

        return attribute;
    }

    /**
     * Learns a model.
     *
     * @param learner The configured learner.
     * @param function The function of {@code y:0}.
     * @param values The values of {@code x:0}, one per row.
     * @return The model from {@code x:0} to {@code y:0}.
     */
    public ModelFunction learn(final @NonNull ModelLearner learner, final @NonNull DoubleUnaryOperator function,
                               final double... values) {
        learner.setFeatureSpaces(oneInput(), oneOutput());
        for(final double value : values) {
            final double result = function.applyAsDouble(value);
            final TypedEObject row = row(value, result);
            learner.add(row);
        }
        learner.learn();

        return learner.toFunction();
    }

    /**
     * @return {@code x:0}.
     */
    public Space oneInput() {
        return space.subSpace(List.of(x0));
    }

    /**
     * @return {@code y:0}.
     */
    public Space oneOutput() {
        return space.subSpace(List.of(y0));
    }

    /**
     * @return The value that the model predicts for {@code y:0}.
     */
    public double predict(final @NonNull ModelFunction function, final double value) {
        final TypedEObject row = row(value, null);
        function.apply(row, row);

        return row.eGetAsDouble(y0);
    }

    /**
     * Reads a model from a storage in memory.
     *
     * @param reader The reader of the model.
     * @param state The state of the model from {@code x:0} to {@code y:0}.
     * @return The model.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public ModelFunction read(final @NonNull AbstractPSONReader reader, final @NonNull List<Parameter> state) {
        final Space input = oneInput();
        final Space output = oneOutput();
        final SurrogateConfiguration configuration = new SurrogateConfiguration();
        configuration.setState(state);

        final PSONModelStorage storage = new PSONModelStorage().keepInMemory();
        storage.setSpaces(input, output);
        storage.setConfiguration(configuration);

        reader.setSpace(input, output);
        reader.setStorage(storage);

        return reader.load();
    }

    /**
     * @param input The value of {@code x:0}, {@code null} for none.
     * @param output The value of {@code y:0}, {@code null} for none.
     * @return The row.
     */
    public TypedEObject row(final Double input, final Double output) {
        final TypedEObject row = space.newEObject();
        if(input != null) {
            row.eSet(x0, input);
        }
        if(output != null) {
            row.eSet(y0, output);
        }

        return row;
    }

    private static Space space(final EAttribute... attributes) {
        final EClass type = EcoreFactory.eINSTANCE.createEClass();
        type.setName("data");
        type.getEStructuralFeatures().addAll(List.of(attributes));
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(type);

        return new Space(type);
    }

    /**
     * @return {@code x:0} and {@code x:1}.
     */
    public Space twoInputs() {
        return space.subSpace(List.of(x0, x1));
    }

    /**
     * @return {@code y:0} and {@code y:1}.
     */
    public Space twoOutputs() {
        return space.subSpace(List.of(y0, y1));
    }

    /**
     * @param writer The writer of the model.
     * @param function A model.
     * @return The state that the writer stores in the model file.
     */
    public List<Parameter> write(final @NonNull AbstractPSONWriter writer, final @NonNull ModelFunction function) {
        final PSONModelStorage storage = new PSONModelStorage().keepInMemory();
        writer.setStorage(storage);
        writer.store(function);

        return storage.getConfiguration()
                      .orElseThrow()
                      .getState();
    }
}
