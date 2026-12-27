package de.evoal.optimisation.pso.main.mover;

import java.util.Locale;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.models.core.ecore.Space;

public class BoundaryHandlingTest {
    @Nested
    @DisplayName("given the literals of the DL enumeration under a Turkish default locale")
    class Literals {
        private final Locale defaultLocale = Locale.getDefault();

        @BeforeEach
        public void useTurkish() {
            // the upper case of the i of stick is the dotted capital I in Turkish
            final Locale turkish = Locale.forLanguageTag("tr");
            Locale.setDefault(turkish);
        }

        @AfterEach
        public void restoreTheDefaultLocale() {
            Locale.setDefault(defaultLocale);
        }

        @Test
        public void everyLiteralIsFoundByItsName() {
            // given
            final EEnumLiteral wrapLiteral = Movers.boundaryHandling("wrap");
            final EEnumLiteral bounceLiteral = Movers.boundaryHandling("bounce");
            final EEnumLiteral stickLiteral = Movers.boundaryHandling("stick");

            // when
            final BoundaryHandling wrap = BoundaryHandling.of(wrapLiteral);
            final BoundaryHandling bounce = BoundaryHandling.of(bounceLiteral);
            final BoundaryHandling stick = BoundaryHandling.of(stickLiteral);

            // then
            Assertions.assertEquals(BoundaryHandling.WRAP, wrap);
            Assertions.assertEquals(BoundaryHandling.BOUNCE, bounce);
            Assertions.assertEquals(BoundaryHandling.STICK, stick);
        }

        @Test
        public void anUnknownLiteralIsRejectedWithItsName() {
            // given
            final EEnumLiteral unknown = Movers.boundaryHandling("absorb");

            // when
            final IllegalArgumentException error = Assertions.assertThrows(IllegalArgumentException.class,
                                                                           () -> BoundaryHandling.of(unknown));

            // then
            final String message = error.getMessage();
            final boolean namesTheLiteral = message.contains("'absorb'");
            Assertions.assertTrue(namesTheLiteral, message);
        }
    }

    @Nested
    @DisplayName("given a variable with the included boundaries [0, 10]")
    class IncludedBoundaries {
        private BoundaryHandling.Moved move(final BoundaryHandling type, final double position, final double velocity) {
            return type.apply(position, velocity, 0.0, 10.0);
        }

        @Test
        public void aPositionWithinTheBoundariesIsKept() {
            for(final BoundaryHandling type : BoundaryHandling.values()) {
                // when
                final BoundaryHandling.Moved moved = move(type, 5.0, 3.0);

                // then
                Assertions.assertEquals(new BoundaryHandling.Moved(5.0, 3.0), moved);
            }
        }

        @Test
        public void bounceReflectsThePositionAndNegatesTheVelocity() {
            // when
            final BoundaryHandling.Moved aboveUpper = move(BoundaryHandling.BOUNCE, 12.0, 3.0);
            final BoundaryHandling.Moved belowLower = move(BoundaryHandling.BOUNCE, -2.0, -3.0);

            // then
            Assertions.assertEquals(new BoundaryHandling.Moved(8.0, -3.0), aboveUpper);
            Assertions.assertEquals(new BoundaryHandling.Moved(2.0, 3.0), belowLower);
        }

        @Test
        public void stickSetsThePositionToTheBoundaryAndStopsTheParticle() {
            // when
            final BoundaryHandling.Moved aboveUpper = move(BoundaryHandling.STICK, 12.0, 3.0);
            final BoundaryHandling.Moved belowLower = move(BoundaryHandling.STICK, -2.0, -3.0);

            // then
            Assertions.assertEquals(new BoundaryHandling.Moved(10.0, 0.0), aboveUpper);
            Assertions.assertEquals(new BoundaryHandling.Moved(0.0, 0.0), belowLower);
        }

        @Test
        public void wrapEntersFromTheOtherSideWithTheSameVelocity() {
            // when
            final BoundaryHandling.Moved aboveUpper = move(BoundaryHandling.WRAP, 12.0, 3.0);
            final BoundaryHandling.Moved belowLower = move(BoundaryHandling.WRAP, -2.0, -3.0);

            // then
            Assertions.assertEquals(new BoundaryHandling.Moved(2.0, 3.0), aboveUpper);
            Assertions.assertEquals(new BoundaryHandling.Moved(8.0, -3.0), belowLower);
        }
    }

    @Nested
    @DisplayName("given a variable with the excluded boundaries (0, 10), read through the search space bounds")
    class ExcludedBoundaries {
        private final SearchSpaceBounds bounds = excludedBounds();

        private BoundaryHandling.Moved move(final BoundaryHandling type, final double position, final double velocity) {
            final double minimum = bounds.lower(0);
            final double maximum = bounds.upper(0);

            return type.apply(position, velocity, minimum, maximum);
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
            final double smallestValid = Math.nextUp(0.0);
            final double largestValid = Math.nextDown(10.0);
            Assertions.assertEquals(smallestValid, minimum);
            Assertions.assertEquals(largestValid, maximum);
        }

        @Test
        public void stickSetsThePositionToTheLargestOrSmallestValidPosition() {
            // when
            final BoundaryHandling.Moved aboveUpper = move(BoundaryHandling.STICK, 12.0, 3.0);
            final BoundaryHandling.Moved belowLower = move(BoundaryHandling.STICK, -2.0, -3.0);

            // then
            final double largestValid = Math.nextDown(10.0);
            final double smallestValid = Math.nextUp(0.0);
            Assertions.assertEquals(new BoundaryHandling.Moved(largestValid, 0.0), aboveUpper);
            Assertions.assertEquals(new BoundaryHandling.Moved(smallestValid, 0.0), belowLower);
        }

        @Test
        public void aPositionOnAnExcludedBoundIsHandledAsOutside() {
            for(final BoundaryHandling type : BoundaryHandling.values()) {
                // when
                final BoundaryHandling.Moved onUpper = move(type, 10.0, 3.0);
                final BoundaryHandling.Moved onLower = move(type, 0.0, -3.0);

                // then
                final boolean upperInside = isInside(onUpper);
                final boolean lowerInside = isInside(onLower);
                Assertions.assertTrue(upperInside, type + ": " + onUpper);
                Assertions.assertTrue(lowerInside, type + ": " + onLower);
            }
        }

        @Test
        public void bounceAndWrapNeverReturnAnExcludedBound() {
            final BoundaryHandling[] types = {BoundaryHandling.BOUNCE, BoundaryHandling.WRAP};
            final double[] positions = {Math.nextUp(10.0), 10.0 + 1e-15, 20.0, Math.nextDown(0.0), -1e-15, -10.0};

            for(final BoundaryHandling type : types) {
                for(final double position : positions) {
                    // when
                    final BoundaryHandling.Moved moved = move(type, position, 1.0);

                    // then
                    final boolean inside = isInside(moved);
                    Assertions.assertTrue(inside, type + " of " + position + ": " + moved);
                }
            }
        }

        private static boolean isInside(final BoundaryHandling.Moved moved) {
            return moved.position() > 0.0 && moved.position() < 10.0;
        }
    }
}
