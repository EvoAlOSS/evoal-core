package de.evoal.optimisation.cma_es.main;

import java.util.List;

import org.eclipse.emf.common.util.EMap;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;

import de.evoal.optimisation.api.correlations.BuildingBlock;
import de.evoal.optimisation.api.correlations.Correlation;
import de.evoal.optimisation.api.correlations.CorrelationKind;
import de.evoal.optimisation.api.correlations.LinkageGroup;

/**
 * Tests {@link LearnedLinkageWriter#toRecord}, the row of an iteration in
 *   {@code learned-linkage.csv}, with the correlation 1 of x and y (coefficient 0.8) and the
 *   building block 2 of y and z.
 */
public class LearnedLinkageWriterTest {
    private final EStructuralFeature x = feature("x");

    private final EStructuralFeature y = feature("y");

    private final EStructuralFeature z = feature("z");

    private static EStructuralFeature feature(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);

        return attribute;
    }

    private static Iteration iteration() {
        final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();
        iteration.setNumber(7);

        return iteration;
    }

    private LearnedLinkageWriter writer() {
        final Correlation correlation = new Correlation(1, x, y, 0.8, null, null, CorrelationKind.LINEAR);
        final List<EStructuralFeature> blockFeatures = List.of(y, z);
        final BuildingBlock block = new BuildingBlock(2, blockFeatures);
        final List<LinkageGroup> groups = List.of(correlation, block);

        return new LearnedLinkageWriter(groups);
    }

    @Nested
    @DisplayName("given an iteration with learned metrics")
    class Learned {
        @Test
        public void theRowHasTheDeclaredAndLearnedValuesAndTheirDifference() {
            // given
            final Iteration iteration = iteration();
            final EMap<String, Number> metrics = iteration.getMetrics();
            metrics.put("learned-correlation-1", 0.5);
            metrics.put("learned-within-building-block-2", 0.25);
            metrics.put("learned-between-building-block-2", 0.125);
            final LearnedLinkageWriter writer = writer();

            // when
            final Object[] record = writer.toRecord(iteration);

            // then
            final Object[] expected = {7, 0.8, 0.5, 0.5 - 0.8, 0.25, 0.125};
            Assertions.assertArrayEquals(expected, record);
        }
    }

    @Nested
    @DisplayName("given an iteration without learned metrics, e.g. of the diagonal model")
    class NotLearned {
        @Test
        public void theRowHasOnlyTheDeclaredCoefficient() {
            // given
            final Iteration iteration = iteration();
            final LearnedLinkageWriter writer = writer();

            // when
            final Object[] record = writer.toRecord(iteration);

            // then
            final Object[] expected = {7, 0.8, null, null, null, null};
            Assertions.assertArrayEquals(expected, record);
        }
    }
}
