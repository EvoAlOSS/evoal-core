package de.evoal.optimisation.api.fitness;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
import org.junit.jupiter.api.function.Executable;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.evaluation.SampleAggregation;

/**
 * The samples of an evaluation ({@link ObjectiveSamples}), their aggregations ({@link SampleAggregation}) and the
 *   properties they record.
 */
public class ObjectiveSamplesTest {
    /**
     * An optimisation space with the real objectives {@code y} and {@code z}.
     */
    static final Space SPACE = space("y", "z");

    static final EAttribute Y = objective("y");

    static final EAttribute Z = objective("z");

    /**
     * @return The objective of {@link #SPACE} with the name.
     */
    private static EAttribute objective(final String name) {
        final EClass eClass = SPACE.getEClass();
        final EStructuralFeature feature = eClass.getEStructuralFeature(name);

        return (EAttribute) feature;
    }

    /**
     * @return Objectives with the values of {@code y} and {@code z}.
     */
    static TypedEObject objectives(final double y, final double z) {
        final TypedEObject objectives = SPACE.newEObject();
        objectives.eSet(Y, y);
        objectives.eSet(Z, z);

        return objectives;
    }

    private static Space space(final String... names) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.setName("Objectives");
        for(final String name : names) {
            final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
            attribute.setName(name);
            attribute.setEType(EcorePackage.Literals.EDOUBLE);
            eClass.getEStructuralFeatures().add(attribute);
        }
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    @Nested
    @DisplayName("given the aggregations")
    class Aggregations {
        @Test
        public void theMeanIsTheArithmeticMean() {
            // given
            final double[] samples = {1.0, 2.0, 3.0};

            // when
            final double mean = SampleAggregation.MEAN.apply(samples);

            // then
            Assertions.assertEquals(2.0, mean);
        }

        @Test
        public void theMedianOfAnEvenNumberIsTheMeanOfTheMiddleSamples() {
            // given
            final double[] samples = {9.0, 1.0, 2.0, 3.0};

            // when
            final double median = SampleAggregation.MEDIAN.apply(samples);

            // then
            Assertions.assertEquals(2.5, median);
        }

        @Test
        public void theMedianOfAnOddNumberIsTheMiddleSample() {
            // given
            final double[] samples = {9.0, 1.0, 2.0};

            // when
            final double median = SampleAggregation.MEDIAN.apply(samples);

            // then
            Assertions.assertEquals(2.0, median);
        }

        @Test
        public void theStandardDeviationUsesNMinusOne() {
            // given
            final double[] samples = {1.0, 2.0, 3.0};

            // when
            final double deviation = ObjectiveSamples.standardDeviation(samples);

            // then
            Assertions.assertEquals(1.0, deviation, 1e-12);
        }
    }

    @Nested
    @DisplayName("given a single evaluation")
    class SingleEvaluation {
        @Test
        public void itHasNoFurtherSamples() {
            // given
            final TypedEObject output = objectives(1.0, 2.0);
            final TypedEObject further = objectives(3.0, 4.0);
            final List<TypedEObject> furtherSamples = List.of(further);
            final ObjectiveSamples samples = ObjectiveSamples.single(output);

            // when
            final Executable adding = () -> samples.with(furtherSamples);

            // then
            Assertions.assertThrows(IllegalStateException.class, adding);
        }

        @Test
        public void theAggregateIsTheOutputAndNothingIsRecorded() {
            // given
            final TypedEObject output = objectives(1.0, 2.0);

            // when
            final ObjectiveSamples samples = ObjectiveSamples.single(output);

            // then
            final TypedEObject aggregate = samples.aggregate();
            final Map<String, Object> expectedProperties = Map.of();
            final Map<String, Object> properties = samples.toProperties();

            Assertions.assertSame(output, aggregate);
            Assertions.assertEquals(expectedProperties, properties);
        }
    }

    @Nested
    @DisplayName("given several samples")
    class SeveralSamples {
        private List<TypedEObject> outputs;

        @Test
        public void everyObjectiveIsAggregatedAndTheSamplesStayUnchanged() {
            // when
            final ObjectiveSamples mean = ObjectiveSamples.of(outputs, SampleAggregation.MEAN);
            final ObjectiveSamples median = ObjectiveSamples.of(outputs, SampleAggregation.MEDIAN);

            // then
            final TypedEObject meanAggregate = mean.aggregate();
            final TypedEObject medianAggregate = median.aggregate();
            final Object meanOfY = meanAggregate.eGet(Y);
            final Object meanOfZ = meanAggregate.eGet(Z);
            final Object medianOfY = medianAggregate.eGet(Y);
            final Object medianOfZ = medianAggregate.eGet(Z);
            final Object firstY = outputs.get(0)
                                         .eGet(Y);
            final Space space = meanAggregate.eSpace();

            Assertions.assertEquals(3.0, meanOfY);
            Assertions.assertEquals(20.0, meanOfZ);
            Assertions.assertEquals(2.0, medianOfY);
            Assertions.assertEquals(20.0, medianOfZ);
            Assertions.assertEquals(1.0, firstY);
            Assertions.assertSame(SPACE, space);
        }

        @Test
        public void furtherSamplesAreAggregatedWithTheEarlierOnes() {
            // given
            final List<TypedEObject> earlier = outputs.subList(0, 1);
            final List<TypedEObject> further = outputs.subList(1, 3);
            final ObjectiveSamples first = ObjectiveSamples.of(earlier, SampleAggregation.MEAN);

            // when
            final ObjectiveSamples all = first.with(further);

            // then
            final int sizeOfFirst = first.size();
            final int sizeOfAll = all.size();
            final Object meanOfY = all.aggregate()
                                      .eGet(Y);

            Assertions.assertEquals(1, sizeOfFirst);
            Assertions.assertEquals(3, sizeOfAll);
            Assertions.assertEquals(3.0, meanOfY);
        }

        @Test
        public void oneSampleWithAnAggregationRecordsOnlyItsNumber() {
            // given
            final List<TypedEObject> one = outputs.subList(0, 1);

            // when
            final ObjectiveSamples samples = ObjectiveSamples.of(one, SampleAggregation.MEAN);

            // then
            final TypedEObject expectedAggregate = outputs.get(0);
            final TypedEObject aggregate = samples.aggregate();
            final Map<String, Object> expectedProperties = Map.of(ObjectiveSamples.SAMPLES, 1L);
            final Map<String, Object> properties = samples.toProperties();

            Assertions.assertSame(expectedAggregate, aggregate);
            Assertions.assertEquals(expectedProperties, properties);
        }

        @BeforeEach
        public void setUp() {
            final TypedEObject first = objectives(1.0, 10.0);
            final TypedEObject second = objectives(2.0, 30.0);
            final TypedEObject third = objectives(6.0, 20.0);

            outputs = List.of(first, second, third);
        }

        @Test
        public void theNumberAndTheStandardDeviationsAreRecorded() {
            // given
            final ObjectiveSamples samples = ObjectiveSamples.of(outputs, SampleAggregation.MEAN);

            // when
            final Map<String, Object> properties = samples.toProperties();

            // then
            final List<String> expectedKeys = List.of(ObjectiveSamples.SAMPLES, ObjectiveSamples.STANDARD_DEVIATIONS);
            final Set<String> keySet = properties.keySet();
            final List<String> keys = List.copyOf(keySet);
            final Object numberOfSamples = properties.get(ObjectiveSamples.SAMPLES);
            final double deviationOfY = Math.sqrt(7.0);
            final List<Double> expectedDeviations = List.of(deviationOfY, 10.0);
            final Object deviations = properties.get(ObjectiveSamples.STANDARD_DEVIATIONS);

            Assertions.assertEquals(expectedKeys, keys);
            Assertions.assertEquals(3L, numberOfSamples);
            Assertions.assertEquals(expectedDeviations, deviations);
        }
    }

    @Nested
    @DisplayName("given several samples of a float objective")
    class FloatObjective {
        private final EAttribute objective = EcoreFactory.eINSTANCE.createEAttribute();

        private final List<TypedEObject> outputs = new ArrayList<>();

        @BeforeEach
        public void setUp() {
            final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
            eClass.setName("FloatObjectives");
            objective.setName("f");
            objective.setEType(EcorePackage.Literals.EFLOAT);
            eClass.getEStructuralFeatures().add(objective);
            final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
            ePackage.getEClassifiers().add(eClass);
            final Space space = new Space(eClass);

            for(final float value : new float[] {1.0f, 2.0f}) {
                final TypedEObject output = space.newEObject();
                output.eSet(objective, value);
                outputs.add(output);
            }
        }

        @Test
        public void theAggregateKeepsTheTypeOfTheObjective() {
            // when
            final ObjectiveSamples samples = ObjectiveSamples.of(outputs, SampleAggregation.MEAN);

            // then
            final TypedEObject aggregate = samples.aggregate();
            final Object value = aggregate.eGet(objective);

            Assertions.assertEquals(1.5f, value);
        }
    }
}
