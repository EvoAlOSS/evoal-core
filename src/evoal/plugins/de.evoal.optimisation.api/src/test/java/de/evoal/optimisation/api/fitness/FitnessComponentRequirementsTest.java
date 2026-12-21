package de.evoal.optimisation.api.fitness;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.Definition;
import de.evoal.languages.v202704.base.definitions.FunctionDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.core.exceptions.InitializationException;

/**
 * The check of {@code @RequiresFitnessComponents} ({@link FitnessComponentRequirements}) on DL
 *   types with the annotation of {@code de.evoal.core.constraints}, a subtype that inherits it, and
 *   types with an annotation of the same name from another module.
 */
public class FitnessComponentRequirementsTest {
    /**
     * Types with the requirements of {@code de.evoal.core.constraints}.
     */
    private static final String ANNOTATED = """
            import "definitions" from 'de.evoal.core.constraints';

            module annotated {
                @RequiresFitnessComponents { minimum := 1; maximum := 1; }
                type single {}

                type 'single-subtype' extends single {}

                @RequiresFitnessComponents { minimum := 2; }
                type multiple {}

                @RequiresFitnessComponents { minimum := 2; maximum := 3; }
                type ranged {}

                type free {}

                @RequiresFitnessComponents { minimum := 5 / 2; }
                type halved {}

                def void function();
            }
            """;

    /**
     * A type with an annotation of the same name that does not come from
     *   {@code de.evoal.core.constraints}.
     */
    private static final String FOREIGN = """
            module foreign {
                type RequiresFitnessComponents {
                    minimum : integer;
                }

                @RequiresFitnessComponents { minimum := 5; }
                type other {}
            }
            """;

    private DefinitionModule module;

    /**
     * Checks the types of the module against a layout with the number of components.
     */
    private void check(final int components, final String... names) throws InitializationException {
        final List<ClassDefinition> types = typesOf(names);
        final FitnessLayout layout = layoutOf(components);

        FitnessComponentRequirements.check(types, layout);
    }

    /**
     * @return A layout with the number of components {@code f0}, {@code f1}, ...
     */
    private static FitnessLayout layoutOf(final int components) {
        final List<FitnessComponent> named = IntStream.range(0, components)
                                                      .mapToObj(index -> FitnessComponent.named("f" + index))
                                                      .toList();

        return new FitnessLayout(named);
    }

    /**
     * @return The message of the rejection of the type for a layout with the number of components.
     */
    private String rejectionOf(final String name, final int components) {
        final Executable check = () -> check(components, name);
        final InitializationException e = Assertions.assertThrows(InitializationException.class, check);

        return e.getMessage();
    }

    private ClassDefinition typeOf(final String name) {
        return module.getTypes()
                     .stream()
                     .filter(type -> name.equals(type.getName()))
                     .findFirst()
                     .orElseThrow();
    }

    private List<ClassDefinition> typesOf(final String... names) {
        return List.of(names)
                   .stream()
                   .map(this::typeOf)
                   .toList();
    }

    @Nested
    @DisplayName("given types with the requirements of de.evoal.core.constraints")
    class Requirements {
        @Test
        public void aSubtypeInheritsTheRequirementOfItsSuperType() {
            // when
            final String message = rejectionOf("single-subtype", 2);

            // then
            Assertions.assertEquals("'single-subtype' needs exactly 1 fitness component, but the fitness of the "
                                    + "problem has 2. A scalarisation in the 'fitness-pipeline' (e.g. "
                                    + "'weighted-sum') reduces the fitness to one component.",
                                    message);
        }

        @Test
        public void aTypeThatNeedsExactlyOneComponentIsRejectedForTwo() {
            // when
            final String message = rejectionOf("single", 2);

            // then
            Assertions.assertEquals("'single' needs exactly 1 fitness component, but the fitness of the problem "
                                    + "has 2. A scalarisation in the 'fitness-pipeline' (e.g. 'weighted-sum') "
                                    + "reduces the fitness to one component.",
                                    message);
        }

        @Test
        public void aTypeThatNeedsSeveralComponentsIsRejectedForOne() {
            // when
            final String message = rejectionOf("multiple", 1);

            // then
            Assertions.assertEquals("'multiple' needs at least 2 fitness components, but the fitness of the problem "
                                    + "has 1. The problem needs more goals, or the 'fitness-pipeline' must not "
                                    + "reduce them by a scalarisation.",
                                    message);
        }

        @Test
        public void aTypeWithARangeIsRejectedAboveTheMaximum() {
            // when
            final String message = rejectionOf("ranged", 4);

            // then
            Assertions.assertEquals("'ranged' needs between 2 and 3 fitness components, but the fitness of the "
                                    + "problem has 4. A scalarisation in the 'fitness-pipeline' (e.g. "
                                    + "'weighted-sum') reduces the fitness to one component.",
                                    message);
        }

        @Test
        public void fittingLayoutsAreAccepted() {
            // when
            final Executable singleWithOne = () -> check(1, "single", "single-subtype");
            final Executable multipleWithThree = () -> check(3, "multiple");
            final Executable rangedWithTwo = () -> check(2, "ranged");
            final Executable rangedWithThree = () -> check(3, "ranged");

            // then
            Assertions.assertDoesNotThrow(singleWithOne);
            Assertions.assertDoesNotThrow(multipleWithThree);
            Assertions.assertDoesNotThrow(rangedWithTwo);
            Assertions.assertDoesNotThrow(rangedWithThree);
        }

        @Test
        public void theFractionOfADivisionOfIntegersIsCut() {
            // when
            final Executable halvedWithTwo = () -> check(2, "halved");
            final String message = rejectionOf("halved", 1);

            // then
            Assertions.assertDoesNotThrow(halvedWithTwo);
            Assertions.assertTrue(message.startsWith("'halved' needs at least 2 fitness components"), message);
        }

        @Test
        public void otherDefinitionsAndTypesWithoutRequirementAreIgnored() {
            // given
            final FunctionDefinition function = module.getFunctions()
                                                       .getFirst();
            final ClassDefinition free = typeOf("free");
            final List<Definition> definitions = List.of(function, free);
            final FitnessLayout layout = layoutOf(5);

            // when
            final Executable check = () -> FitnessComponentRequirements.check(definitions, layout);

            // then
            Assertions.assertDoesNotThrow(check);
        }

        @BeforeEach
        public void setUp() {
            module = LanguageHelper.parse("annotated.dl", ANNOTATED);
        }
    }

    @Nested
    @DisplayName("given a type with an annotation of the same name from another module")
    class ForeignAnnotation {
        @BeforeEach
        public void setUp() {
            module = LanguageHelper.parse("foreign.dl", FOREIGN);
        }

        @Test
        public void theAnnotationIsIgnored() {
            // when
            final Executable check = () -> check(1, "other");

            // then
            Assertions.assertDoesNotThrow(check);
        }
    }
}
