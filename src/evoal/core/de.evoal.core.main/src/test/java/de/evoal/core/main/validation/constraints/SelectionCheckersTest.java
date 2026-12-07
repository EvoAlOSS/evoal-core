package de.evoal.core.main.validation.constraints;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.ol.AlgorithmInstance;
import de.evoal.languages.v202704.ol.OptimisationModule;

import de.evoal.core.api.languages.base.ElementSwitch;
import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.junit.dsl.LanguageHelper;

/**
 * The checkers of {@code @Requires} and {@code @Excludes} on the swarm of {@code configuration.ol}
 *   in {@code de/evoal/core/test/paths}, whose sibling 'mover' is a 'special-mover' (a
 *   'basic-mover').
 */
public class SelectionCheckersTest {
    private static final String CONFIGURATION = "de/evoal/core/test/paths/configuration.ol";

    private final OptimisationModule module = LanguageHelper.loadFromClasspath(CONFIGURATION);

    private final Instance swarm = instanceAssignedTo(module, "swarm");

    private static void assertViolated(final ConstraintCheck check, final String message) {
        final ConstraintCheck.Violated violated = Assertions.assertInstanceOf(ConstraintCheck.Violated.class, check);

        Assertions.assertEquals(message, violated.message());
    }

    /**
     * @return The instance that the algorithm of the module assigns to the attribute.
     */
    private static Instance instanceAssignedTo(final OptimisationModule module, final String attributeName) {
        final AlgorithmInstance algorithm = module.getAlgorithm();
        final Attribute attribute = algorithm.findAttribute(attributeName);
        final Expression value = attribute.getValue();

        return (Instance) ElementSwitch.elementOf(value).orElseThrow();
    }

    @Nested
    @DisplayName("given a requires path on the swarm")
    public class GivenARequiresPath {
        @Test
        public void alternativesOfThePathAreAUnion() {
            // given
            final String alternatives = "../mover[exactly basic-mover] | ../mover[exactly special-mover]";
            final RequiresChecker oneOf = new RequiresChecker(alternatives);

            // when
            final ConstraintCheck check = oneOf.check(swarm);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, check);
        }

        @Test
        public void thePathMustSelectSomething() {
            // given
            final RequiresChecker selecting = new RequiresChecker("../mover[basic-mover]");
            final RequiresChecker notSelecting = new RequiresChecker("../mover[exactly basic-mover]");

            // when
            final ConstraintCheck selectingCheck = selecting.check(swarm);
            final ConstraintCheck notSelectingCheck = notSelecting.check(swarm);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, selectingCheck);
            assertViolated(notSelectingCheck,
                           "requires path \"../mover[exactly basic-mover]\" to select something, but it selects "
                           + "nothing");
        }

        @Test
        public void anUnknownTypeInThePathIsAViolation() {
            // given
            final RequiresChecker unknown = new RequiresChecker("../mover[unknown]");

            // when
            final ConstraintCheck check = unknown.check(swarm);

            // then
            final ConstraintCheck.Violated violated = Assertions.assertInstanceOf(ConstraintCheck.Violated.class,
                                                                                  check);
            Assertions.assertTrue(violated.message().contains("unknown type 'unknown'"), violated.message());
        }
    }

    @Nested
    @DisplayName("given an excludes path on the swarm")
    public class GivenAnExcludesPath {
        @Test
        public void thePathMustSelectNothing() {
            // given
            final ExcludesChecker notSelecting = new ExcludesChecker("../mover[exactly basic-mover]");
            final ExcludesChecker selecting = new ExcludesChecker("../mover[basic-mover]");

            // when
            final ConstraintCheck notSelectingCheck = notSelecting.check(swarm);
            final ConstraintCheck selectingCheck = selecting.check(swarm);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, notSelectingCheck);
            assertViolated(selectingCheck, "excludes path \"../mover[basic-mover]\", but it selects 'special-mover'");
        }
    }
}
