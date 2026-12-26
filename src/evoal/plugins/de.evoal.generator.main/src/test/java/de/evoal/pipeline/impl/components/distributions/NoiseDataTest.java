package de.evoal.pipeline.impl.components.distributions;

import java.lang.reflect.Field;
import java.util.List;
import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.core.api.random.RandomService;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.distribution.Distribution;
import de.evoal.pipeline.api.distribution.DistributionFactory;

/**
 * The step {@code 'noise-data'}: the noise of the i-th read data goes into the i-th written data, and the guard of
 *   {@code init} for the Java API.
 */
public class NoiseDataTest {
    private final EAttribute a = attribute("a", EcorePackage.Literals.EDOUBLE);

    private final EAttribute b = attribute("b", EcorePackage.Literals.EDOUBLE);

    private final EAttribute i = attribute("i", EcorePackage.Literals.EINT);

    private final EAttribute noisy = attribute("noisy y", EcorePackage.Literals.EDOUBLE);

    private final EAttribute y = attribute("y", EcorePackage.Literals.EDOUBLE);

    private final Space space = space(a, b, i, noisy, y);

    private static EAttribute attribute(final String name, final EDataType type) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(type);

        return attribute;
    }

    /**
     * @return A standard normal distribution whose stream starts with the same numbers each time.
     */
    private static NormalDistribution normal() {
        final RandomGenerator random = RandomStreams.of(RandomService.withSeed(42))
                                                    .forNewInstance("test");

        return new NormalDistribution(0.0, 1.0, random);
    }

    private TypedEObject row(final double valueOfA, final double valueOfB, final double valueOfY) {
        final TypedEObject row = space.newEObject();
        row.eSet(a, valueOfA);
        row.eSet(b, valueOfB);
        row.eSet(y, valueOfY);

        return row;
    }

    private static Space space(final EAttribute... attributes) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.getEStructuralFeatures().addAll(List.of(attributes));
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    private NoiseData step(final List<EStructuralFeature> reads,
                           final List<EStructuralFeature> writes,
                           final Distribution... distributions) throws InitializationException {
        final NoiseData step = new NoiseData();
        step.setFeatures(space, space.subSpace(reads), space.subSpace(writes));
        step.configure(List.of(distributions));

        return step;
    }

    @Nested
    @DisplayName("given distributions of normal noise")
    class GivenNormalNoise {
        @Test
        public void aNoisyCopyKeepsTheReadData() throws InitializationException {
            // given
            final NoiseData step = step(List.of(y), List.of(noisy), normal());
            final double noise = normal().sample()[0];

            // when
            final TypedEObject row = step.apply(row(0.0, 0.0, 2.0));

            // then
            Assertions.assertEquals(2.0, row.eGet(y));
            Assertions.assertEquals(2.0 + noise, row.eGet(noisy));
        }

        @Test
        public void inPlaceTheNoiseIsAddedToTheData() throws InitializationException {
            // given
            final NoiseData step = step(List.of(y), List.of(y), normal());
            final double noise = normal().sample()[0];

            // when
            final TypedEObject row = step.apply(row(0.0, 0.0, 2.0));

            // then
            Assertions.assertEquals(2.0 + noise, row.eGet(y));
        }

        @Test
        public void theDataReadBeforeAnyIsWrittenSoSwappedDataGetTheOtherValue() throws InitializationException {
            // given
            final NoiseData step = step(List.of(a, b), List.of(b, a), normal(), normal());
            final double noise = normal().sample()[0];

            // when
            final TypedEObject row = step.apply(row(1.0, 10.0, 0.0));

            // then: both distributions draw the same noise
            Assertions.assertEquals(1.0 + noise, row.eGet(b));
            Assertions.assertEquals(10.0 + noise, row.eGet(a));
        }
    }

    @Nested
    @DisplayName("given a step built in Java, whose data evoal-lang has not checked")
    class GivenAStepBuiltInJava {
        /**
         * @return The message of the exception of {@code init}.
         */
        private String messageOfInit(final List<EStructuralFeature> reads,
                                     final List<EStructuralFeature> writes,
                                     final Distribution... distributions) throws ReflectiveOperationException {
            final DistributionFactory factory = Mockito.mock(DistributionFactory.class);
            Mockito.when(factory.readDistributions(null, "distributions"))
                   .thenReturn(List.of(distributions));
            final NoiseData step = new NoiseData();
            final Field field = NoiseData.class.getDeclaredField("factory");
            field.setAccessible(true);
            field.set(step, factory);
            step.setFeatures(space, space.subSpace(reads), space.subSpace(writes));

            return Assertions.assertThrows(InitializationException.class, () -> step.init(null))
                             .getMessage();
        }

        @Test
        public void anotherNumberOfReadThanOfWrittenDataIsAnError() throws ReflectiveOperationException {
            // when
            final String message = messageOfInit(List.of(a, b), List.of(a), normal());

            // then
            Assertions.assertEquals("'noise-data' reads 2 data, but writes 1 data. It adds the i-th noise to the i-th "
                                    + "read data and writes the sum into the i-th written data.", message);
        }

        @Test
        public void integerDataIsAnError() throws ReflectiveOperationException {
            // when
            final String message = messageOfInit(List.of(i), List.of(i), normal());

            // then
            Assertions.assertEquals("'noise-data' adds real numbers, but 'i' is no real data.", message);
        }

        @Test
        public void moreValuesPerSampleThanWrittenDataAreAnError() throws ReflectiveOperationException {
            // when
            final String message = messageOfInit(List.of(y), List.of(y), normal(), normal());

            // then
            Assertions.assertEquals("'noise-data' writes 1 data, but its distributions give 2 values per sample.",
                                    message);
        }
    }
}
