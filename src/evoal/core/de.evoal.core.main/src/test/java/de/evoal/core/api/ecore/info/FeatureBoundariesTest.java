package de.evoal.core.api.ecore.info;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class FeatureBoundariesTest {
    private static EAttribute boundedFeature(final int index) {
        final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
        feature.setName("x:" + index);
        feature.setEType(EcorePackage.eINSTANCE.getEDouble());

        final BoundaryExtractor.Bound lower = new BoundaryExtractor.Bound(-index, true);
        final BoundaryExtractor.Bound upper = new BoundaryExtractor.Bound(index, false);
        final BoundaryExtractor.Extracted extracted = new BoundaryExtractor.Extracted(Optional.of(lower),
                                                                                      Optional.of(upper));
        FeatureBoundaries.annotate(feature, extracted);

        return feature;
    }

    @Nested
    @DisplayName("given 200 annotated features")
    public class GivenAnnotatedFeatures {
        private final List<EAttribute> features = IntStream.range(0, 200)
                                                          .mapToObj(FeatureBoundariesTest::boundedFeature)
                                                          .toList();

        @Test
        public void eightThreadsAllReadTheAnnotatedBoundaries() throws Exception {
            // given
            final FeatureBoundaries boundaries = new FeatureBoundaries();
            final ExecutorService executor = Executors.newFixedThreadPool(8);

            try {
                // when
                final List<Future<Boolean>> results = new ArrayList<>();
                for(int task = 0; task < 64; ++task) {
                    results.add(executor.submit(() -> readsAllBoundaries(boundaries)));
                }

                // then
                for(final Future<Boolean> result : results) {
                    Assertions.assertTrue(result.get());
                }
            } finally {
                executor.shutdownNow();
            }
        }

        @Test
        public void boundariesAddedWhileThreadsReadWin() throws Exception {
            // given
            final FeatureBoundaries boundaries = new FeatureBoundaries();
            final FeatureBoundaries.Boundaries added = new FeatureBoundaries.Boundaries(-1.0, true, 1.0, true);
            final ExecutorService executor = Executors.newFixedThreadPool(8);

            try {
                // when
                final List<Future<Boolean>> readers = new ArrayList<>();
                for(int task = 0; task < 8; ++task) {
                    readers.add(executor.submit(() -> readsAllBoundaries(boundaries)));
                }
                features.forEach(feature -> boundaries.add(feature, added));
                for(final Future<Boolean> reader : readers) {
                    reader.get();
                }

                // then
                features.forEach(feature -> Assertions.assertEquals(added, boundaries.get(feature)));
                features.forEach(feature -> Assertions.assertTrue(boundaries.contains(feature)));
            } finally {
                executor.shutdownNow();
            }
        }

        private boolean readsAllBoundaries(final FeatureBoundaries boundaries) {
            return IntStream.range(0, features.size())
                            .allMatch(index -> hasAnnotatedBoundaries(boundaries, index));
        }

        private boolean hasAnnotatedBoundaries(final FeatureBoundaries boundaries, final int index) {
            final FeatureBoundaries.Boundaries read = boundaries.get(features.get(index));
            final boolean isAdded = read.lower().doubleValue() == -1.0 && read.upper().doubleValue() == 1.0;
            final boolean isAnnotated = read.lower().doubleValue() == -index && read.upper().doubleValue() == index
                                        && read.lowerIncluded() && !read.upperIncluded();

            return isAnnotated || isAdded;
        }
    }
}
