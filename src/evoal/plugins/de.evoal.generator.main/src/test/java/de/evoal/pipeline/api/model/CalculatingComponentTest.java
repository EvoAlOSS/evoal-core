package de.evoal.pipeline.api.model;

import java.util.stream.Stream;

import lombok.NonNull;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.EnumSpace;
import de.evoal.pipeline.impl.components.benchmarks.Ackley;
import de.evoal.pipeline.impl.components.benchmarks.Forrester;
import de.evoal.pipeline.impl.components.benchmarks.Rastrigin;
import de.evoal.pipeline.impl.components.benchmarks.Rosenbrock;
import de.evoal.pipeline.impl.components.benchmarks.WeightedSphere;
import de.evoal.pipeline.impl.components.benchmarks.Zdt1;
import de.evoal.pipeline.impl.components.benchmarks.Zdt2;
import de.evoal.pipeline.impl.components.distributions.NoiseData;
import de.evoal.pipeline.impl.components.misc.ConstantFunction;
import de.evoal.pipeline.impl.components.sequences.SequenceGenerator;

public class CalculatingComponentTest {
    private final EnumSpace data = new EnumSpace();

    private static EObject configuration() {
        final EClass type = EcoreFactory.eINSTANCE.createEClass();
        type.setName("calculation");
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(type);

        return EcoreUtil.create(type);
    }

    private Space spaceOf(final String... names) {
        return data.space.subSpace(Stream.of(names).map(data::feature));
    }

    @Nested
    @DisplayName("given data of an enum")
    class DataOfAnEnum {
        private static Stream<CalculatingComponent> components() {
            return Stream.of(new Ackley(), new Forrester(), new Rastrigin(), new Rosenbrock(), new WeightedSphere(),
                             new Zdt1(), new Zdt2(), new NoiseData(), new ConstantFunction(), new SequenceGenerator());
        }

        @ParameterizedTest
        @MethodSource("components")
        public void aComponentThatReadsItIsRejected(final CalculatingComponent component) {
            // given
            component.setFeatures(data.space, spaceOf("x", "s"), spaceOf("x"));

            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                                                                      () -> component.init(configuration()));

            // then
            Assertions.assertEquals("'calculation' calculates with numbers and cannot use the enum data [s].",
                                    e.getMessage());
        }

        @ParameterizedTest
        @MethodSource("components")
        public void aComponentThatWritesItIsRejected(final CalculatingComponent component) {
            // given
            component.setFeatures(data.space, spaceOf("x"), spaceOf("c"));

            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                                                                      () -> component.init(configuration()));

            // then
            Assertions.assertEquals("'calculation' calculates with numbers and cannot use the enum data [c].",
                                    e.getMessage());
        }
    }

    @Nested
    @DisplayName("given structured data")
    class StructuredData {
        @Test
        public void aComponentIsRejected() {
            // given
            final EReference model = EcoreFactory.eINSTANCE.createEReference();
            model.setName("f");
            final EClass type = EcoreFactory.eINSTANCE.createEClass();
            type.getEStructuralFeatures()
                .add(model);
            final Space space = new Space(type);
            final CalculatingComponent component = new Forrester();
            component.setFeatures(space, space, space);

            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                                                                      () -> component.init(configuration()));

            // then
            Assertions.assertEquals("'calculation' calculates with numbers and cannot use the structured data [f].",
                                    e.getMessage());
        }
    }

    @Nested
    @DisplayName("given numbers")
    class Numbers {
        @Test
        public void aComponentIsAccepted() {
            // given
            final CalculatingComponent component = new CalculatingComponent() {
                @Override
                public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
                    return object;
                }
            };
            component.setFeatures(data.space, spaceOf("x"), spaceOf("n"));

            // then
            Assertions.assertDoesNotThrow(() -> component.init(configuration()));
        }
    }
}
