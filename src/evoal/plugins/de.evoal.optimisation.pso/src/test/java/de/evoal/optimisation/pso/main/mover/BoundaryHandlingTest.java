package de.evoal.optimisation.pso.main.mover;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.models.core.ecore.Space;

import de.evoal.optimisation.pso.api.BoundaryType;

public class BoundaryHandlingTest {
    @Nested
    @DisplayName("given a variable with the included boundaries [0, 10]")
    class IncludedBoundaries {
        private BoundaryHandling.Moved move(final BoundaryType type, final double position, final double velocity) {
            return BoundaryHandling.apply(type, position, velocity, 0.0, 10.0);
        }

        @Test
        public void aPositionWithinTheBoundariesIsKept() {
            for(final BoundaryType type : BoundaryType.values()) {
                // when
                final BoundaryHandling.Moved moved = move(type, 5.0, 3.0);

                // then
                Assertions.assertEquals(new BoundaryHandling.Moved(5.0, 3.0), moved);
            }
        }

        @Test
        public void bounceReflectsThePositionAndNegatesTheVelocity() {
            // when
            final BoundaryHandling.Moved aboveUpper = move(BoundaryType.BOUNCE, 12.0, 3.0);
            final BoundaryHandling.Moved belowLower = move(BoundaryType.BOUNCE, -2.0, -3.0);

            // then
            Assertions.assertEquals(new BoundaryHandling.Moved(8.0, -3.0), aboveUpper);
            Assertions.assertEquals(new BoundaryHandling.Moved(2.0, 3.0), belowLower);
        }

        @Test
        public void stickSetsThePositionToTheBoundaryAndStopsTheParticle() {
            // when
            final BoundaryHandling.Moved aboveUpper = move(BoundaryType.STICK, 12.0, 3.0);
            final BoundaryHandling.Moved belowLower = move(BoundaryType.STICK, -2.0, -3.0);

            // then
            Assertions.assertEquals(new BoundaryHandling.Moved(10.0, 0.0), aboveUpper);
            Assertions.assertEquals(new BoundaryHandling.Moved(0.0, 0.0), belowLower);
        }

        @Test
        public void wrapEntersFromTheOtherSideWithTheSameVelocity() {
            // when
            final BoundaryHandling.Moved aboveUpper = move(BoundaryType.WRAP, 12.0, 3.0);
            final BoundaryHandling.Moved belowLower = move(BoundaryType.WRAP, -2.0, -3.0);

            // then
            Assertions.assertEquals(new BoundaryHandling.Moved(2.0, 3.0), aboveUpper);
            Assertions.assertEquals(new BoundaryHandling.Moved(8.0, -3.0), belowLower);
        }
    }

    @Nested
    @DisplayName("given a variable with the excluded boundaries (0, 10), read through the search space bounds")
    class ExcludedBoundaries {
        private final SearchSpaceBounds bounds = excludedBounds();

        private BoundaryHandling.Moved move(final BoundaryType type, final double position, final double velocity) {
            final double minimum = bounds.lower(0);
            final double maximum = bounds.upper(0);

            return BoundaryHandling.apply(type, position, velocity, minimum, maximum);
        }

        private static SearchSpaceBounds excludedBounds() {
            final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
            feature.setName("x");
            feature.setEType(EcorePackage.Literals.EDOUBLE);

            final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
            eClass.getEStructuralFeatures().add(feature);
            EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

            final FeatureBoundaries boundaries = new FeatureBoundaries();
            boundaries.add(feature, new FeatureBoundaries.Boundaries(0.0, false, 10.0, false));
            final Space space = new Space(eClass);

            return SearchSpaceBounds.of(space, boundaries);
        }

        @Test
        public void theValidPositionsLieInsideTheBounds() {
            // when
            final double minimum = bounds.lower(0);
            final double maximum = bounds.upper(0);

            // then
            Assertions.assertEquals(Math.nextUp(0.0), minimum);
            Assertions.assertEquals(Math.nextDown(10.0), maximum);
        }

        @Test
        public void stickSetsThePositionToTheLargestOrSmallestValidPosition() {
            // when
            final BoundaryHandling.Moved aboveUpper = move(BoundaryType.STICK, 12.0, 3.0);
            final BoundaryHandling.Moved belowLower = move(BoundaryType.STICK, -2.0, -3.0);

            // then
            Assertions.assertEquals(new BoundaryHandling.Moved(Math.nextDown(10.0), 0.0), aboveUpper);
            Assertions.assertEquals(new BoundaryHandling.Moved(Math.nextUp(0.0), 0.0), belowLower);
        }

        @Test
        public void aPositionOnAnExcludedBoundIsHandledAsOutside() {
            for(final BoundaryType type : BoundaryType.values()) {
                // when
                final BoundaryHandling.Moved onUpper = move(type, 10.0, 3.0);
                final BoundaryHandling.Moved onLower = move(type, 0.0, -3.0);

                // then
                Assertions.assertTrue(isInside(onUpper), type + ": " + onUpper);
                Assertions.assertTrue(isInside(onLower), type + ": " + onLower);
            }
        }

        @Test
        public void bounceAndWrapNeverReturnAnExcludedBound() {
            final BoundaryType[] types = {BoundaryType.BOUNCE, BoundaryType.WRAP};
            final double[] positions = {Math.nextUp(10.0), 10.0 + 1e-15, 20.0, Math.nextDown(0.0), -1e-15, -10.0};

            for(final BoundaryType type : types) {
                for(final double position : positions) {
                    // when
                    final BoundaryHandling.Moved moved = move(type, position, 1.0);

                    // then
                    Assertions.assertTrue(isInside(moved), type + " of " + position + ": " + moved);
                }
            }
        }

        private static boolean isInside(final BoundaryHandling.Moved moved) {
            return moved.position() > 0.0 && moved.position() < 10.0;
        }
    }
}
