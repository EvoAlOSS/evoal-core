package de.evoal.pipeline.impl.components.statistics;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.languages.v202704.base.definitions.ScaleType;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.optimisation.api.correlations.CorrelationRange;
import de.evoal.optimisation.api.correlations.RankStandardError;

import de.evoal.pipeline.EnumSpace;
import de.evoal.pipeline.api.values.PipelineValues;

/**
 * The estimates of {@link CorrelationEstimation} on rows of the real features {@code x},
 *   {@code y}, {@code z}, the integer feature {@code o} and the string feature {@code n}.
 */
public class CorrelationEstimationTest {
    private static final double[] X = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10};

    private static final double[] Y = {2.1, 3.9, 6.2, 7.8, 9.9, 12.5, 13.1, 16.4, 17.2, 21.0};

    private final InterpreterState context = new InterpreterState();

    private final Space space = space();

    /**
     * Adds an attribute as {@code EClassProvider} creates it for a data description.
     */
    private static void add(final EClass eClass, final String name, final EClassifier type) {
        final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
        feature.setName(name);
        feature.setEType(type);
        feature.setUnsettable(true);
        eClass.getEStructuralFeatures().add(feature);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> estimates() {
        return (List<Map<String, Object>>) PipelineValues.of(context).get("correlations");
    }

    private CorrelationEstimation estimation(final List<String> names, final List<ScaleType> scales,
                                             final double minimum,
                                             final Map<EStructuralFeature, List<CorrelationRange>> ranges)
            throws InitializationException {
        final CorrelationEstimation estimation = new CorrelationEstimation();
        estimation.setContext(context);
        PipelineValues.of(context).beginExecution();

        return estimation.configure(names.stream().map(this::feature).toList(), scales, "correlations", minimum, 0.95,
                                    RankStandardError.BONETT_WRIGHT, ranges);
    }

    private EStructuralFeature feature(final String name) {
        return space.getEClass().getEStructuralFeature(name);
    }

    private void feed(final CorrelationEstimation estimation, final double[] x, final double[] y, final double[] z) {
        for(int i = 0; i < x.length; ++i) {
            final TypedEObject row = space.newEObject();
            row.eSet(feature("x"), x[i]);
            row.eSet(feature("y"), y[i]);
            row.eSet(feature("z"), z == null ? 0.0 : z[i]);
            row.eSet(feature("o"), i % 3);
            row.eSet(feature("n"), "v" + i);
            estimation.apply(row);
        }
        estimation.streamEnded();
    }

    /**
     * @return The estimation of all pairs of x, y and z, which are quotient data.
     */
    private CorrelationEstimation quotientEstimation(final double minimum) throws InitializationException {
        final List<ScaleType> scales = List.of(ScaleType.QUOTIENT, ScaleType.QUOTIENT, ScaleType.QUOTIENT);

        return estimation(List.of("x", "y", "z"), scales, minimum, Map.of());
    }

    private static Space space() {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.setName("row");

        add(eClass, "x", EcorePackage.Literals.EDOUBLE);
        add(eClass, "y", EcorePackage.Literals.EDOUBLE);
        add(eClass, "z", EcorePackage.Literals.EDOUBLE);
        add(eClass, "o", EcorePackage.Literals.EINT);
        add(eClass, "n", EcorePackage.Literals.ESTRING);

        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    @Nested
    @DisplayName("given two quotient features")
    class TwoQuotientFeatures {
        @Test
        public void everyCombinationOfRangesGetsAnEstimateBesidesTheOneOnAllRows() throws InitializationException {
            // given
            final Map<EStructuralFeature, List<CorrelationRange>> ranges =
                    Map.of(feature("x"), List.of(new CorrelationRange(1, 5), new CorrelationRange(6, 10)),
                           feature("y"), List.of(new CorrelationRange(0, 100)));
            final CorrelationEstimation estimation =
                    estimation(List.of("x", "y"), List.of(ScaleType.QUOTIENT, ScaleType.QUOTIENT), 0.0, ranges);

            // when
            feed(estimation, X, Y, null);

            // then
            final List<Map<String, Object>> estimates = estimates();
            Assertions.assertEquals(List.of(false, true, true), estimates.stream().map(e -> e.get("ranged")).toList());
            Assertions.assertEquals(List.of(10, 5, 5), estimates.stream().map(e -> e.get("n")).toList());
            Assertions.assertEquals(6.0, estimates.get(2).get("firstLower"));
            Assertions.assertEquals(100.0, estimates.get(2).get("secondUpper"));
        }

        @Test
        public void thePearsonEstimateHasItsIntervalAndKeys() throws InitializationException {
            // given
            final CorrelationEstimation estimation =
                    estimation(List.of("x", "y"), List.of(ScaleType.QUOTIENT, ScaleType.QUOTIENT), 0.0, Map.of());

            // when
            feed(estimation, X, Y, null);

            // then
            final Map<String, Object> estimate = estimates().getFirst();
            Assertions.assertEquals(List.of("first", "second", "firstLower", "firstUpper", "secondLower",
                                            "secondUpper", "ranged", "kind", "n", "coefficient",
                                            "absoluteCoefficient", "confidenceLower", "confidenceUpper",
                                            "confidenceLevel", "intervalMethod"),
                                    List.copyOf(estimate.keySet()));
            Assertions.assertEquals("x", estimate.get("first"));
            Assertions.assertEquals("y", estimate.get("second"));
            Assertions.assertEquals(false, estimate.get("ranged"));
            Assertions.assertNull(estimate.get("firstLower"));
            Assertions.assertEquals("pearson", estimate.get("kind"));
            Assertions.assertEquals(10, estimate.get("n"));
            Assertions.assertEquals(0.9956358982969217, (Double) estimate.get("coefficient"), 1e-12);
            Assertions.assertEquals(0.9809395711258976, (Double) estimate.get("confidenceLower"), 1e-9);
            Assertions.assertEquals(0.9990064725507297, (Double) estimate.get("confidenceUpper"), 1e-9);
            Assertions.assertEquals("fisher", estimate.get("intervalMethod"));
        }
    }

    @Nested
    @DisplayName("given features of other scales")
    class OtherScales {
        @Test
        public void anOrdinalEnumCountsItsLiteralsAndLeavesOutMissingValues() throws InitializationException {
            // given
            final EnumSpace data = new EnumSpace();
            final EStructuralFeature s = data.feature("s");
            final EStructuralFeature x = data.feature("x");
            final CorrelationEstimation estimation = new CorrelationEstimation();
            estimation.setContext(context);
            PipelineValues.of(context).beginExecution();
            estimation.configure(List.of(x, s), List.of(ScaleType.QUOTIENT, ScaleType.ORDINAL), "correlations", 0.0,
                                 0.95, RankStandardError.BONETT_WRIGHT, Map.of());

            // when: the larger the size, the smaller x
            final List<String> sizes = Arrays.asList("small", "medium", "large", null, "medium");
            final double[] values = {3.0, 2.0, 1.0, 100.0, 2.0};
            for(int i = 0; i < values.length; ++i) {
                final TypedEObject row = data.row("red", "red", sizes.get(i));
                row.eSet(x, values[i]);
                estimation.apply(row);
            }
            estimation.streamEnded();

            // then
            final Map<String, Object> estimate = estimates().getFirst();
            Assertions.assertEquals("spearman", estimate.get("kind"));
            Assertions.assertEquals(4, estimate.get("n"));
            Assertions.assertEquals(-1.0, (Double) estimate.get("coefficient"), 1e-12);
        }

        @Test
        public void anOrdinalFeatureGivesASpearmanEstimate() throws InitializationException {
            // given
            final CorrelationEstimation estimation =
                    estimation(List.of("x", "o"), List.of(ScaleType.QUOTIENT, ScaleType.ORDINAL), 0.0, Map.of());

            // when
            feed(estimation, X, Y, null);

            // then
            Assertions.assertEquals("spearman", estimates().getFirst().get("kind"));
            Assertions.assertEquals("bonett-wright", estimates().getFirst().get("intervalMethod"));
        }

        @Test
        public void nonNumericFeaturesThatAreNotNominalAreRejected() {
            // given
            final List<EStructuralFeature> withString = List.of(feature("x"), feature("n"));
            final List<EStructuralFeature> one = List.of(feature("x"));

            // when, then
            Assertions.assertThrows(InitializationException.class,
                    () -> CorrelationEstimation.checkFeatures(withString,
                                                              List.of(ScaleType.QUOTIENT, ScaleType.ORDINAL)));
            Assertions.assertThrows(InitializationException.class,
                    () -> CorrelationEstimation.checkFeatures(one, List.of(ScaleType.QUOTIENT)));
        }

        @Test
        public void pairsWithANominalFeatureAreSkipped() throws InitializationException {
            // given
            final List<ScaleType> scales = List.of(ScaleType.QUOTIENT, ScaleType.QUOTIENT, ScaleType.NOMINAL);
            final CorrelationEstimation estimation = estimation(List.of("x", "y", "n"), scales, 0.0, Map.of());

            // when
            feed(estimation, X, Y, null);

            // then
            Assertions.assertEquals(1, estimates().size());
        }
    }

    @Nested
    @DisplayName("given three quotient features")
    class ThreeQuotientFeatures {
        @Test
        public void aMissingValueLeavesOutTheRowOnlyForItsPairs() throws InitializationException {
            // given
            final double[] z = {1, 3, 2, 5, 4, 7, 6, 9, 8, Double.NaN};
            final CorrelationEstimation estimation = quotientEstimation(0.0);

            // when
            feed(estimation, X, Y, z);

            // then
            Assertions.assertEquals(List.of(10, 9, 9), estimates().stream().map(e -> e.get("n")).toList());
        }

        @Test
        public void aRowWithoutAValueIsLeftOutOnlyForItsPairs() throws InitializationException {
            // given: the last row has no value for z, e.g. a missing value of an ARFF file (#355)
            final CorrelationEstimation estimation = quotientEstimation(0.0);
            final double[] z = {1, 3, 2, 5, 4, 7, 6, 9, 8};

            // when
            for(int i = 0; i < X.length; ++i) {
                final TypedEObject row = space.newEObject();
                row.eSet(feature("x"), X[i]);
                row.eSet(feature("y"), Y[i]);
                if(i < z.length) {
                    row.eSet(feature("z"), z[i]);
                }
                estimation.apply(row);
            }
            estimation.streamEnded();

            // then
            Assertions.assertEquals(List.of(10, 9, 9), estimates().stream().map(e -> e.get("n")).toList());
        }

        @Test
        public void aValueOfZeroIsAValue() throws InitializationException {
            // given (#355)
            final double[] z = {0, 3, 2, 5, 4, 7, 6, 9, 8, 0};
            final CorrelationEstimation estimation = quotientEstimation(0.0);

            // when
            feed(estimation, X, Y, z);

            // then
            Assertions.assertEquals(List.of(10, 10, 10), estimates().stream().map(e -> e.get("n")).toList());
        }

        @Test
        public void weakAndConstantEstimatesAreLeftOut() throws InitializationException {
            // given: z is constant (no coefficient), the pairs with it are left out, x and y stay
            final CorrelationEstimation estimation = quotientEstimation(0.99);

            // when
            feed(estimation, X, Y, null);

            // then
            Assertions.assertEquals(1, estimates().size());
            Assertions.assertEquals("y", estimates().getFirst().get("second"));
        }
    }
}
