package de.evoal.optimisation.main.statistics.correlations;

import java.util.List;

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

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.Rank;

import de.evoal.optimisation.EnumSpaces;
import de.evoal.optimisation.api.correlations.Correlation;
import de.evoal.optimisation.api.correlations.CorrelationKind;
import de.evoal.optimisation.api.correlations.CorrelationRange;

/**
 * The statistics of the {@link CorrelationStatistics}.
 */
public class CorrelationStatisticsTest {
    private final Space space = space();

    private final EStructuralFeature x = space.getEClass().getEStructuralFeature("x");

    private final EStructuralFeature y = space.getEClass().getEStructuralFeature("y");

    private Iteration iteration(final int number, final double[]... points) {
        final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();
        iteration.setNumber(number);

        final Rank rank = MemoryFactory.eINSTANCE.createRank();
        for(final double[] point : points) {
            final TypedEObject input = space.newEObject();
            input.eSet(x, point[0]);
            input.eSet(y, point[1]);

            final IndividualRecord individual = MemoryFactory.eINSTANCE.createIndividualRecord();
            individual.setInput(input);
            rank.getMembers().add(individual);
        }
        iteration.getRanks().add(rank);

        return iteration;
    }

    private static Space space() {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();

        for(final String name : List.of("x", "y")) {
            final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
            feature.setName(name);
            feature.setEType(EcorePackage.Literals.EDOUBLE);
            eClass.getEStructuralFeatures().add(feature);
        }

        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    @Nested
    @DisplayName("given a linear and a rank correlation of x and y with the expected coefficient 0.9")
    class LinearAndRankCorrelation {
        private CorrelationStatistics statistics;

        @BeforeEach
        public void setUp() {
            final Correlation linear = new Correlation(1, x, y, 0.9, null, null, CorrelationKind.LINEAR);
            final Correlation rank = new Correlation(2, x, y, 0.9, null, null, CorrelationKind.RANK);
            final List<Correlation> correlations = List.of(linear, rank);
            statistics = new CorrelationStatistics(correlations, true, false);
        }

        @Test
        public void theRowHasTheEmpiricalCorrelationAndItsDeviationPerCorrelation() {
            // given
            // y = x^3 is monotone, but not linear
            final Iteration iteration = iteration(3, new double[] {1, 1}, new double[] {2, 8}, new double[] {3, 27});

            // when
            final Object[] record = statistics.toRecord(iteration);

            // then
            Assertions.assertEquals(3, record[0]);
            Assertions.assertEquals(3L, record[1]);
            final double pearson = (Double) record[2];
            final boolean pearsonBetweenTargetAndOne = pearson < 1.0 && pearson > 0.9;
            Assertions.assertTrue(pearsonBetweenTargetAndOne, "Pearson " + pearson);
            Assertions.assertEquals(pearson - 0.9, (Double) record[3], 1e-12);
            Assertions.assertEquals(3L, record[4]);
            Assertions.assertEquals(1.0, (Double) record[5], 1e-12);
            Assertions.assertEquals(0.1, (Double) record[6], 1e-12);
        }
    }

    @Nested
    @DisplayName("given a correlation of an ordinal enum")
    class EnumCorrelation {
        @Test
        public void thePositionsOfTheLiteralsAreItsValues() {
            // given
            final EnumSpaces enums = new EnumSpaces();
            final Correlation rank = new Correlation(1, enums.c, enums.s, 1.0, null, null, CorrelationKind.RANK);
            final CorrelationStatistics statistics = new CorrelationStatistics(List.of(rank), true, false);
            final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();
            final Rank members = MemoryFactory.eINSTANCE.createRank();
            final List<TypedEObject> rows = List.of(enums.row("blue", "large"), enums.row("red", "small"),
                                                    enums.row("green", "medium"));
            for(final TypedEObject row : rows) {
                final IndividualRecord individual = MemoryFactory.eINSTANCE.createIndividualRecord();
                individual.setInput(row);
                members.getMembers().add(individual);
            }
            iteration.getRanks().add(members);

            // when
            final Object[] record = statistics.toRecord(iteration);

            // then
            Assertions.assertEquals(1.0, (Double) record[2], 1e-12);
        }
    }

    @Nested
    @DisplayName("given a linear correlation in the ranges [0, 2] of x and [0, 10] of y")
    class RangedCorrelation {
        private CorrelationStatistics statistics;

        @Test
        public void aRangedCorrelationOnlyCountsTheMembersInItsRanges() {
            // given
            final Iteration iteration = iteration(0, new double[] {1, 1}, new double[] {2, 2}, new double[] {3, 3},
                                                  new double[] {1.5, 20});

            // when
            final Object[] record = statistics.toRecord(iteration);

            // then
            // (3, 3) and (1.5, 20) lie outside
            Assertions.assertEquals(2L, record[1]);
            Assertions.assertEquals(1.0, (Double) record[2], 1e-12);
        }

        @BeforeEach
        public void setUp() {
            final CorrelationRange xRange = new CorrelationRange(0.0, 2.0);
            final CorrelationRange yRange = new CorrelationRange(0.0, 10.0);
            final Correlation ranged = new Correlation(1, x, y, 1.0, xRange, yRange, CorrelationKind.LINEAR);
            final List<Correlation> correlations = List.of(ranged);
            statistics = new CorrelationStatistics(correlations, true, false);
        }
    }

    @Nested
    @DisplayName("given a linear correlation with only the covariance difference")
    class CovarianceDifference {
        private CorrelationStatistics statistics;

        @BeforeEach
        public void setUp() {
            final Correlation linear = new Correlation(1, x, y, 0.5, null, null, CorrelationKind.LINEAR);
            final List<Correlation> correlations = List.of(linear);
            statistics = new CorrelationStatistics(correlations, false, true);
        }

        @Test
        public void theCovarianceDifferenceRefersToTheFirstIteration() {
            // given
            final Iteration firstIteration = iteration(0, new double[] {0, 0}, new double[] {1, 1},
                                                       new double[] {2, 2});
            final Iteration secondIteration = iteration(1, new double[] {0, 0}, new double[] {2, 2},
                                                        new double[] {4, 4});

            // when
            // covariance 1/3 * 2 = 2/3 first, then 2/3 * 2 = 4/3
            final Object[] first = statistics.toRecord(firstIteration);
            final Object[] second = statistics.toRecord(secondIteration);

            // then
            Assertions.assertEquals(2, first.length);
            Assertions.assertEquals(0.0, (Double) first[1], 1e-12);
            Assertions.assertEquals(8.0 / 3.0 - 2.0 / 3.0, (Double) second[1], 1e-12);
        }
    }

    @Nested
    @DisplayName("given a nominal correlation")
    class NominalCorrelation {
        private CorrelationStatistics statistics;

        @Test
        public void nominalCorrelationsHaveNoColumns() {
            // given
            final Iteration iteration = iteration(0, new double[] {0, 0});

            // when
            final Object[] record = statistics.toRecord(iteration);

            // then
            Assertions.assertEquals(1, record.length);
        }

        @BeforeEach
        public void setUp() {
            final Correlation nominal = new Correlation(1, x, y, 0.5, null, null, CorrelationKind.NOMINAL);
            final List<Correlation> correlations = List.of(nominal);
            statistics = new CorrelationStatistics(correlations, true, true);
        }
    }
}
