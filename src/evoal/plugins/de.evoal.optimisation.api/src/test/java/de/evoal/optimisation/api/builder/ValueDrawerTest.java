package de.evoal.optimisation.api.builder;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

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
 * Values that differ from the current one ({@link ValueDrawer#drawOther}).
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
