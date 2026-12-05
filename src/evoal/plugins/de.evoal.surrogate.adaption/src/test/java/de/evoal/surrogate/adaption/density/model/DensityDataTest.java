package de.evoal.surrogate.adaption.density.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import smile.stat.distribution.GaussianDistribution;

import de.evoal.surrogate.api.io.pson.Parameter;

/**
 * The densities of the density adaption: their values, their information stored with the
 *   model and the messages for information of the other estimation.
 */
public class DensityDataTest {
    private static final EAttribute X = attribute("x:0");

    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);

        return attribute;
    }

    private static List<Parameter> informationOf(final DensityData... densities) {
        final List<Parameter> information = new ArrayList<>();
        for(final DensityData density : densities) {
            density.attachTo(information::add);
        }

        return information;
    }

    private static double normalPdf(final double x, final double mu, final double sigma) {
        return Math.exp(-0.5 * Math.pow((x - mu) / sigma, 2)) / (sigma * Math.sqrt(2.0 * Math.PI));
    }

    @Nested
    @DisplayName("given a normal distribution with μ = 2 and σ = 0.5")
    class Gaussian {
        private final GaussianDensityData density = new GaussianDensityData(new GaussianDistribution(2.0, 0.5));

        @Test
        public void theProbabilityIsTheNormalPdfAtMu() {
            // when
            final double probability = density.probability(2.0);

            // then
            final double expected = normalPdf(2.0, 2.0, 0.5);
            Assertions.assertEquals(expected, probability, 1e-12);
            Assertions.assertEquals(0.7978845608028654, probability, 1e-12);
        }

        @Test
        public void theProbabilityIsTheNormalPdfOneSigmaAway() {
            // when
            final double below = density.probability(1.5);
            final double above = density.probability(2.5);

            // then
            final double expectedBelow = normalPdf(1.5, 2.0, 0.5);
            final double expectedAbove = normalPdf(2.5, 2.0, 0.5);
            Assertions.assertEquals(expectedBelow, below, 1e-12);
            Assertions.assertEquals(expectedAbove, above, 1e-12);
        }

        @Test
        public void theProbabilityIsNeverNegative() {
            // when
            final double[] probabilities = IntStream.rangeClosed(-100, 100)
                                                    .mapToDouble(i -> density.probability(i / 4.0))
                                                    .toArray();

            // then
            Assertions.assertTrue(Arrays.stream(probabilities).allMatch(p -> p >= 0.0));
        }

        @Test
        public void itIsRestoredFromItsInformation() {
            // when
            final GaussianDensityData restored = GaussianDensityData.restore(X, informationOf(density));

            // then
            Assertions.assertEquals(density.probability(1.7), restored.probability(1.7));
        }

        @Test
        public void itStoresMuAndSigma() {
            // when
            final Map<String, Object> stored = informationOf(density).stream()
                                                                     .collect(Collectors.toMap(Parameter::getName,
                                                                                               Parameter::getValue));

            // then
            Assertions.assertEquals(Map.of(GaussianDensityData.MU, 2.0, GaussianDensityData.SIGMA, 0.5), stored);
        }
    }

    @Nested
    @DisplayName("given a constant feature (σ = 0)")
    class ConstantGaussian {
        private final GaussianDensityData density =
                new GaussianDensityData(GaussianDistribution.fit(new double[] {3.0, 3.0, 3.0}));

        @Test
        public void theProbabilityIsOneAtMuAndZeroElsewhere() {
            // when
            final double atMu = density.probability(3.0);
            final double elsewhere = density.probability(3.5);

            // then
            Assertions.assertEquals(1.0, atMu);
            Assertions.assertEquals(0.0, elsewhere);
        }
    }

    @Nested
    @DisplayName("given a kernel density with h = 0.5 on the training values 3, 1, 2")
    class Kernel {
        private final double[] training = {3.0, 1.0, 2.0};
        private final KernelDensityData density = new KernelDensityData(0.5, training);

        @Test
        public void theProbabilityIsTheMeanOfTheGaussianKernels() {
            // given: every training value lies within x ± 5h, so Smile sums all three kernels
            final double x = 1.8;
            final double first = normalPdf(x, 3.0, 0.5);
            final double second = normalPdf(x, 1.0, 0.5);
            final double third = normalPdf(x, 2.0, 0.5);

            // when
            final double probability = density.probability(x);

            // then
            Assertions.assertEquals((first + second + third) / 3.0, probability, 1e-12);
        }

        @Test
        public void itStoresTheTrainingValuesInTheirOrder() {
            // when
            final List<Parameter> information = informationOf(density);

            // then
            Assertions.assertEquals(KernelDensityData.BANDWIDTH, information.get(0).getName());
            Assertions.assertEquals(0.5, information.get(0).getValue());
            Assertions.assertEquals(KernelDensityData.TRAINING, information.get(1).getName());
            Assertions.assertArrayEquals(new double[] {3.0, 1.0, 2.0}, (double[]) information.get(1).getValue());
        }

        @Test
        public void itIsRestoredFromItsInformation() {
            // when
            final KernelDensityData restored = KernelDensityData.restore(X, informationOf(density));

            // then
            Assertions.assertEquals(density.probability(1.8), restored.probability(1.8));
        }
    }

    @Nested
    @DisplayName("given a model trained with both estimations")
    class BothEstimations {
        private final GaussianDensityData gaussian = new GaussianDensityData(new GaussianDistribution(2.0, 0.5));
        private final KernelDensityData kernel = new KernelDensityData(0.5, new double[] {3.0, 1.0, 2.0});
        private final List<Parameter> information = informationOf(kernel, gaussian);

        @Test
        public void theGaussianDensityIsRestored() {
            // when
            final GaussianDensityData restored = GaussianDensityData.restore(X, information);

            // then
            Assertions.assertEquals(gaussian.probability(1.8), restored.probability(1.8));
        }

        @Test
        public void theKernelDensityIsRestored() {
            // when
            final KernelDensityData restored = KernelDensityData.restore(X, information);

            // then
            Assertions.assertEquals(kernel.probability(1.8), restored.probability(1.8));
        }
    }

    @Nested
    @DisplayName("given the information of the other estimation")
    class OtherEstimation {
        @Test
        public void theKernelDensityNamesTheKernelEstimation() {
            // given
            final GaussianDensityData gaussian = new GaussianDensityData(new GaussianDistribution(2.0, 0.5));
            final List<Parameter> information = informationOf(gaussian);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> KernelDensityData.restore(X, information));

            // then
            Assertions.assertTrue(e.getMessage().contains("'x:0'"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("'kernel-density-estimation'"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("density-mu"), e.getMessage());
        }

        @Test
        public void theGaussianDensityNamesTheGaussianEstimation() {
            // given
            final List<Parameter> information = informationOf(new KernelDensityData(0.5, new double[] {3.0, 1.0, 2.0}));

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> GaussianDensityData.restore(X, information));

            // then
            Assertions.assertTrue(e.getMessage().contains("'x:0'"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("'gaussian-density-estimation'"), e.getMessage());
        }

        @Test
        public void noInformationIsNamedAsNothing() {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> GaussianDensityData.restore(X, List.of()));

            // then
            Assertions.assertTrue(e.getMessage().contains("stores nothing"), e.getMessage());
        }
    }
}
