package de.evoal.optimisation.api.builder;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.ecore.info.FeatureBoundaries;

import de.evoal.optimisation.EnumSpaces;

/**
 * Values that differ from the current one ({@link ValueDrawer#drawOther}), and real values within
 *   excluded boundaries.
 */
public class ValueDrawerTest {
    private static final int DRAWS = 200;

    private final FeatureBoundaries boundaries = new FeatureBoundaries();

    private final ValueDrawer drawer = new ValueDrawer(boundaries);

    private final Random random = new Random(1);

    private Set<Object> othersOf(final EAttribute attribute, final Object current) {
        final Set<Object> drawn = new HashSet<>();
        for(int i = 0; i < DRAWS; ++i) {
            drawn.add(drawer.drawOther(attribute, current, random));
        }

        return drawn;
    }

    @Nested
    @DisplayName("given an integer within boundaries")
    class BoundedInteger {
        @Test
        public void everyOtherValueIsDrawn() {
            // given
            final EAttribute n = attribute(2, 4);

            // when
            final Set<Object> drawn = othersOf(n, 3);

            // then
            Assertions.assertEquals(Set.of(2, 4), drawn);
        }

        @Test
        public void aSingleValueStays() {
            // given
            final EAttribute n = attribute(3, 3);

            // when
            final Set<Object> drawn = othersOf(n, 3);

            // then
            Assertions.assertEquals(Set.of(3), drawn);
        }

        private EAttribute attribute(final int lower, final int upper) {
            final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
            attribute.setName("n");
            attribute.setEType(EcorePackage.Literals.EINT);
            boundaries.add(attribute, new FeatureBoundaries.Boundaries(lower, true, upper, true));

            return attribute;
        }
    }

    @Nested
    @DisplayName("given an enum")
    class EnumAttribute {
        @Test
        public void everyOtherLiteralIsDrawn() {
            // given
            final EnumSpaces enums = new EnumSpaces();
            final EAttribute colour = (EAttribute) enums.c;

            // when
            final Set<Object> drawn = othersOf(colour, EnumSpaces.literal(colour, "red"));

            // then
            final Set<Object> others = Set.of(EnumSpaces.literal(colour, "green"), EnumSpaces.literal(colour, "blue"));
            Assertions.assertEquals(others, drawn);
        }
    }

    @Nested
    @DisplayName("given a real with the excluded boundaries (0, 1)")
    class ExcludedReal {
        private final EAttribute x = attribute();

        private EAttribute attribute() {
            final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
            attribute.setName("x");
            attribute.setEType(EcorePackage.Literals.EDOUBLE);
            boundaries.add(attribute, new FeatureBoundaries.Boundaries(0.0, false, 1.0, false));

            return attribute;
        }

        @Test
        public void theSmallestDrawIsTheSmallestRealWithin() {
            // given
            final RandomGenerator zero = () -> 0L;

            // when
            final Object drawn = drawer.draw(x, zero);

            // then
            Assertions.assertEquals(Math.nextUp(0.0), drawn);
        }

        @Test
        public void theLargestDrawIsBelowTheExcludedUpperBound() {
            // given: nextDouble() gives the largest double below 1.0
            final RandomGenerator largest = () -> -1L;

            // when
            final double drawn = (double) drawer.draw(x, largest);

            // then
            final boolean isWithin = drawn > 0.0 && drawn <= Math.nextDown(1.0);
            Assertions.assertTrue(isWithin, "drawn " + drawn);
        }

        @Test
        public void noDrawIsAnExcludedBound() {
            for(int i = 0; i < DRAWS; ++i) {
                // when
                final double drawn = (double) drawer.draw(x, random);

                // then
                Assertions.assertTrue(drawn > 0.0 && drawn < 1.0, "drawn " + drawn);
            }
        }
    }

    @Nested
    @DisplayName("given a boolean")
    class BooleanAttribute {
        @Test
        public void theOtherValueIsDrawn() {
            // given
            final EAttribute flag = EcoreFactory.eINSTANCE.createEAttribute();
            flag.setEType(EcorePackage.Literals.EBOOLEAN);

            // when
            final Set<Object> drawn = othersOf(flag, true);

            // then
            Assertions.assertEquals(Set.of(false), drawn);
        }
    }
}
