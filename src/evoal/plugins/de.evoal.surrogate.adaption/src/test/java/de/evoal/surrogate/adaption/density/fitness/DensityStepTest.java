package de.evoal.surrogate.adaption.density.fitness;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import smile.stat.distribution.GaussianDistribution;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.adaption.density.model.GaussianDensityData;
import de.evoal.surrogate.api.io.pson.Parameter;

/**
 * The density adaption: the formula (kept until #288 is decided), the offsets and the
 *   source-based probability over the inputs in the order of the model.
 */
public class DensityStepTest {
    private final EAttribute x0 = attribute("x:0");
    private final EAttribute x1 = attribute("x:1");
    private final Space space = space(x0, x1);

    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);
        attribute.setUnsettable(true);

        return attribute;
    }

    private static Space space(final EAttribute... features) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.getEStructuralFeatures().addAll(List.of(features));
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    private static double normalPdf(final double x, final double mu, final double sigma) {
        return Math.exp(-0.5 * Math.pow((x - mu) / sigma, 2)) / (sigma * Math.sqrt(2.0 * Math.PI));
    }

    @Nested
    @DisplayName("given a probability")
    class Formula {
        @Test
        public void aProbabilityOfOneKeepsThePrediction() {
            // when / then
            Assertions.assertEquals(4.0, DensityStep.adapt(4.0, 1.0, 1.0, 1.0));
        }

        @Test
        public void theFormulaWeightsThePredictionAndAddsThePenalty() {
            // when
            final double adapted = DensityStep.adapt(4.0, 0.5, 2.0, 1.0);

            // then: 4 * 0.5^2 + (1 - 0.5) / 0.5^1
            Assertions.assertEquals(1.0 + 1.0, adapted, 1e-12);
        }
    }

    @Nested
    @DisplayName("given the boundaries of a feature")
    class Offset {
        @Test
        public void aFiniteRangeGivesItsInverse() {
            // given
            final FeatureBoundaries.Boundaries boundaries = new FeatureBoundaries.Boundaries(-1.0, true, 3.0, true);

            // when / then
            Assertions.assertEquals(0.25, DensityStep.offsetOf(boundaries));
        }

        @Test
        public void noBoundariesGiveZero() {
            // when / then
            Assertions.assertEquals(0.0, DensityStep.offsetOf(null));
        }

        @Test
        public void anUnboundedSideGivesZero() {
            // when / then
            Assertions.assertEquals(0.0, DensityStep.offsetOf(new FeatureBoundaries.Boundaries(null, true, 3.0, true)));
        }
    }

    @Nested
    @DisplayName("given a model with the inputs x:1 and x:0, in this order")
    class TwoInputs {
        private final Space inputs = space.subSpace(List.of(x1, x0));

        private final Map<EStructuralFeature, GaussianDensityData> densities = Map.of(
                x0, new GaussianDensityData(new GaussianDistribution(0.0, 1.0)),
                x1, new GaussianDensityData(new GaussianDistribution(5.0, 2.0)));

        private final List<String> restored = new ArrayList<>();

        private List<DensityStep.FeatureDensity> densities() {
            return DensityStep.densitiesOf(inputs,
                                           feature -> List.<Parameter>of(),
                                           (feature, information) -> {
                                               restored.add(feature.getName());
                                               return densities.get(feature);
                                           },
                                           feature -> feature == x0 ? 0.1 : 0.0);
        }

        @Test
        public void theDensitiesFollowTheOrderOfTheModel() {
            // when
            final List<DensityStep.FeatureDensity> result = densities();

            // then
            final List<EStructuralFeature> features = result.stream()
                                                            .map(DensityStep.FeatureDensity::feature)
                                                            .toList();
            Assertions.assertEquals(List.of(x1, x0), features);
            Assertions.assertEquals(List.of("x:1", "x:0"), restored);
        }

        @Test
        public void theOffsetIsComputedOncePerFeature() {
            // when
            final List<DensityStep.FeatureDensity> result = densities();

            // then
            Assertions.assertEquals(0.0, result.get(0).offset());
            Assertions.assertEquals(0.1, result.get(1).offset());
        }

        @Test
        public void theSourceBasedProbabilityIsTheGeometricMeanOfTheOffsetDensities() {
            // given
            final TypedEObject candidate = space.newEObject();
            candidate.eSet(x0, 0.5);
            candidate.eSet(x1, 4.0);

            // when
            final double probability = DensityStep.sourceBasedProbability(densities(), candidate);

            // then: x:1 first, then x:0 with its offset 0.1
            final double first = Math.pow(normalPdf(4.0, 5.0, 2.0), 0.5);
            final double second = Math.pow(normalPdf(0.5, 0.0, 1.0) + 0.1, 0.5);
            Assertions.assertEquals(first * second, probability, 1e-15);
        }

        @Test
        public void anOffsetDensityIsAtMostOne() {
            // given
            final GaussianDistribution distribution = new GaussianDistribution(0.0, 0.1);
            final GaussianDensityData data = new GaussianDensityData(distribution);
            final DensityStep.FeatureDensity density = new DensityStep.FeatureDensity(x0, data, 0.5);

            // when
            final double probability = density.probability(0.0);

            // then
            Assertions.assertEquals(1.0, probability);
        }
    }

    @Nested
    @DisplayName("given a model without the information of the step")
    class MissingInformation {
        @Test
        public void restoringNamesTheFeature() {
            // given
            final Space inputs = space.subSpace(List.of(x0));

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> DensityStep.densitiesOf(inputs, feature -> List.of(), GaussianDensityData::restore,
                                                  feature -> 0.0));

            // then
            Assertions.assertTrue(e.getMessage().contains("'x:0'"), e.getMessage());
        }
    }
}
