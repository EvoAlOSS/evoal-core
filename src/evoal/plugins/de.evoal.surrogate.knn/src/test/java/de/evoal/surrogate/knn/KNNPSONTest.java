package de.evoal.surrogate.knn;

import java.util.List;
import java.util.stream.Stream;

import de.evoal.core.api.ecore.EObjectPair;
import de.evoal.core.api.ecore.stream.EObjectPairStreamSupplier;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.io.pson.PSONModelStorage;
import de.evoal.surrogate.api.io.pson.SurrogateConfiguration;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * A kNN model keeps its k, its tie-breaking rule and its training rows in the model file.
 */
public class KNNPSONTest {
    private final EAttribute x = realAttribute("x:0");
    private final EAttribute y = realAttribute("y:0");
    private final Space space = space(x, y);
    private final Space inputs = space.subSpace(Stream.of(x));
    private final Space outputs = space.subSpace(Stream.of(y));

    // the query 0 has the row at 0 nearest and the rows at -1 and 1 tied
    private final List<TypedEObject> rows = List.of(row(0.0, 10.0), row(-1.0, 20.0), row(1.0, 40.0));

    /**
     * @return A real attribute as {@code EClassProvider} creates it for a data description.
     */
    private static EAttribute realAttribute(final String name) {
        final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
        feature.setName(name);
        feature.setEType(EcorePackage.Literals.EDOUBLE);
        feature.setUnsettable(true);

        return feature;
    }

    private static Space space(final EAttribute... features) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.getEStructuralFeatures().addAll(List.of(features));
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    private TypedEObject row(final double xValue, final double yValue) {
        final TypedEObject row = space.newEObject();
        row.eSet(x, xValue);
        row.eSet(y, yValue);

        return row;
    }

    private KNNFunction function(final TieBreaking rule) {
        final TieNumbers numbers = rule == TieBreaking.RANDOMISATION
                                   ? new TieNumbers(0.5, new double[] {0.0, 0.45, 0.1})
                                   : null;
        final EObjectPairStreamSupplier pairs = () -> rows.stream().map(row -> new EObjectPair(row, row));

        return new KNNFunction(inputs, outputs, pairs, 2, rule, numbers);
    }

    private SurrogateConfiguration write(final KNNFunction function) {
        final SurrogateConfiguration configuration = new SurrogateConfiguration();
        new KNNPSONWriter().toConfiguration(function, configuration);

        return configuration;
    }

    private KNNFunction read(final SurrogateConfiguration configuration) {
        final PSONModelStorage storage = new PSONModelStorage().keepInMemory();
        storage.setSpaces(inputs, outputs);
        storage.setConfiguration(configuration);

        final KNNPSONReader reader = new KNNPSONReader();
        reader.setSpace(inputs, outputs);
        reader.setStorage(storage);

        return (KNNFunction) reader.load();
    }

    private double predict(final KNNFunction function) {
        final TypedEObject input = space.newEObject();
        input.eSet(x, 0.0);
        final TypedEObject output = space.newEObject();
        function.apply(input, output);

        return output.eGetAsDouble(y);
    }

    @Nested
    @DisplayName("given a model written and read again")
    class RoundTrip {
        @ParameterizedTest
        @EnumSource(TieBreaking.class)
        public void theRuleAndTheKAreKept(final TieBreaking rule) {
            // when
            final KNNFunction restored = read(write(function(rule)));

            // then
            Assertions.assertEquals(rule, restored.getTieBreaking());
            Assertions.assertEquals(2, restored.getK());
            Assertions.assertEquals(3, restored.getNumberOfRows());
        }

        @ParameterizedTest
        @EnumSource(TieBreaking.class)
        public void theRestoredModelPredictsTheSame(final TieBreaking rule) {
            // when / then
            Assertions.assertEquals(predict(function(rule)), predict(read(write(function(rule)))));
        }
    }

    @Nested
    @DisplayName("given a model file written before the rule could be chosen")
    class OlderModelFile {
        @Test
        public void theModelPredictsByIndices() {
            // given
            final SurrogateConfiguration configuration = write(function(TieBreaking.STONE));
            configuration.getState()
                         .removeIf(parameter -> KNNLerner.PARAMETER_TIE_BREAKING.equals(parameter.getName()));

            // when
            final KNNFunction restored = read(configuration);

            // then
            Assertions.assertEquals(TieBreaking.BY_INDICES, restored.getTieBreaking());
            Assertions.assertEquals(15.0, predict(restored));
        }
    }

    @Nested
    @DisplayName("given a model with the tie breaking by randomisation")
    class Randomisation {
        @Test
        public void theNumbersAreKept() {
            // when
            final KNNFunction restored = read(write(function(TieBreaking.RANDOMISATION)));

            // then
            Assertions.assertEquals(function(TieBreaking.RANDOMISATION).getTieNumbers(), restored.getTieNumbers());
        }

        @Test
        public void theNumbersDecideTheTiedRow() {
            // when / then: the right row (y = 40) has |Z - z| = 0.4, the left row (y = 20) 0.05
            Assertions.assertEquals(15.0, predict(read(write(function(TieBreaking.RANDOMISATION)))));
        }

        @Test
        public void aModelFileWithoutTheNumbersFails() {
            // given
            final SurrogateConfiguration configuration = write(function(TieBreaking.RANDOMISATION));
            configuration.getState()
                         .removeIf(parameter -> KNNPSONReader.PARAMETER_TIE_ROWS.equals(parameter.getName()));

            // when
            final IllegalStateException thrown = Assertions.assertThrows(IllegalStateException.class,
                                                                         () -> read(configuration));

            // then
            Assertions.assertTrue(thrown.getMessage().contains(KNNPSONReader.PARAMETER_TIE_ROWS), thrown.getMessage());
        }
    }

    @Nested
    @DisplayName("given another rule")
    class OtherRule {
        @Test
        public void theModelFileStoresNoNumbers() {
            // when
            final SurrogateConfiguration configuration = write(function(TieBreaking.STONE));

            // then
            final boolean noNumbers = configuration.getState()
                                                   .stream()
                                                   .noneMatch(parameter -> parameter.getName()
                                                                                    .startsWith("tie-breaking-"));
            Assertions.assertTrue(noNumbers);
        }
    }

    @Nested
    @DisplayName("given the name of a DL type")
    class DlTypes {
        @ParameterizedTest
        @EnumSource(TieBreaking.class)
        public void eachRuleIsFoundByItsName(final TieBreaking rule) {
            // when / then
            Assertions.assertEquals(rule, TieBreaking.fromDlType(rule.getDlType()));
        }

        @Test
        public void anUnknownNameIsRejected() {
            // when
            final String unknown = "de.evoal.surrogate.knn.ml.random";
            final IllegalArgumentException thrown = Assertions.assertThrows(IllegalArgumentException.class,
                                                                            () -> TieBreaking.fromDlType(unknown));

            // then
            Assertions.assertTrue(thrown.getMessage().contains(unknown), thrown.getMessage());
        }
    }
}
