package de.evoal.optimisation.api.builder;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.ecore.info.FeatureBoundaries;

import de.evoal.optimisation.EnumSpaces;

/**
 * Values that differ from the current one ({@link ValueDrawer#drawOther}), real values within
 *   excluded boundaries, and values that a unique array does not hold yet ({@link ValueDrawer#drawAbsent}).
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
    @DisplayName("given an object with a unique int array with the values 0 to 4")
    class UniqueArray {
        private final EAttribute numbers = EcoreFactory.eINSTANCE.createEAttribute();

        private final EObject object = object();

        private EObject object() {
            numbers.setName("numbers");
            numbers.setEType(EcorePackage.Literals.EINT);
            numbers.setUpperBound(5);
            boundaries.add(numbers, new FeatureBoundaries.Boundaries(0, true, 4, true));

            final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
            eClass.getEStructuralFeatures().add(numbers);
            EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

            return EcoreUtil.create(eClass);
        }

        @Test
        public void everyAbsentValueIsDrawnAndNoPresentOne() {
            // given
            final List<Integer> present = List.of(3, 0, 1);
            final Set<Object> drawn = new HashSet<>();

            // when
            for(int i = 0; i < DRAWS; ++i) {
                final Optional<Object> value = drawer.drawAbsent(object, numbers, present, random);
                value.ifPresent(drawn::add);
            }

            // then
            Assertions.assertEquals(Set.of(2, 4), drawn);
            Assertions.assertTrue(drawer.hasAbsent(object, numbers, present));
        }

        @Test
        public void aSingleAbsentValueTakesNoRandomNumber() {
            // given
            final List<Integer> present = List.of(0, 1, 3, 4);
            final RandomGenerator noRandomNumbers = () -> {
                throw new AssertionError("a random number was drawn");
            };

            // when
            final Optional<Object> value = drawer.drawAbsent(object, numbers, present, noRandomNumbers);

            // then
            Assertions.assertEquals(Optional.of(2), value);
        }

        @Test
        public void nothingIsDrawnIfEveryValueIsPresent() {
            // given
            final List<Integer> present = List.of(0, 1, 2, 3, 4);

            // when
            final Optional<Object> value = drawer.drawAbsent(object, numbers, present, random);

            // then
            Assertions.assertEquals(Optional.empty(), value);
            Assertions.assertFalse(drawer.hasAbsent(object, numbers, present));
            Assertions.assertEquals(5, drawer.numberOfValues(numbers));
        }
    }

    @Nested
    @DisplayName("given an object with a unique double array that holds the three doubles of its boundaries")
    class UniqueArrayOfFewDoubles {
        private final EAttribute reals = EcoreFactory.eINSTANCE.createEAttribute();

        private final EObject object = object();

        private EObject object() {
            reals.setName("reals");
            reals.setEType(EcorePackage.Literals.EDOUBLE);
            reals.setUpperBound(5);
            final double upper = Math.nextUp(Math.nextUp(1.0));
            boundaries.add(reals, new FeatureBoundaries.Boundaries(1.0, true, upper, true));

            final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
            eClass.setName("Sets");
            eClass.getEStructuralFeatures().add(reals);
            EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

            return EcoreUtil.create(eClass);
        }

        @Test
        public void theDrawOfAnAbsentValueStopsWithTheAttributeItsBoundariesAndItsValues() {
            // given
            final double middle = Math.nextUp(1.0);
            final double upper = Math.nextUp(middle);
            final List<Double> present = List.of(1.0, middle, upper);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> drawer.drawAbsent(object, reals, present, random));

            // then
            Assertions.assertEquals("'Sets.reals' is a unique array, but 1000 draws within [1.0, " + upper
                                    + "] gave only values of the 3 values that it holds.", e.getMessage());
            Assertions.assertTrue(drawer.hasAbsent(object, reals, present));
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
