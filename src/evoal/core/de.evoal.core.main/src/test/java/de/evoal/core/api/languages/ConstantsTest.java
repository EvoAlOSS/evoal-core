package de.evoal.core.api.languages;

import java.util.List;
import java.util.function.Predicate;

import org.eclipse.emf.ecore.EObject;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.interpreter.Constants;
import de.evoal.languages.v202704.base.definitions.ConstantDefinition;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.IntegerLiteral;
import de.evoal.languages.v202704.dl.DefinitionModule;

/**
 * What the parts of a file use through constants ({@link Constants}). The test is not in the module of that class,
 *   since {@link LanguageHelper} belongs to {@code de.evoal.core.junit}, which depends on it.
 */
public class ConstantsTest {
    @Nested
    @DisplayName("given an array with a constant that uses another constant, twice")
    class ArrayWithConstants {
        private final DefinitionModule module = LanguageHelper.parse("test.dl", """
                module test {
                    const integer 'one' := 1;
                    const array integer 'both' := ['one', 2];
                    const array array integer 'all' := ['both', [3], 'both'];
                }
                """);

        private final Expression all = module.getConstants()
                                             .getLast()
                                             .getValue();

        private List<Integer> numbersIn(final Predicate<EObject> isLeftOut) {
            final List<Expression> elements = List.of(all);

            return Constants.contentsOf(elements, isLeftOut)
                            .stream()
                            .filter(IntegerLiteral.class::isInstance)
                            .map(IntegerLiteral.class::cast)
                            .map(IntegerLiteral::getLiteral)
                            .toList();
        }

        @Test
        public void theContentsIncludeTheValueOfEachUse() {
            // when
            final List<Integer> numbers = numbersIn(element -> false);

            // then
            Assertions.assertEquals(List.of(1, 2, 3, 1, 2), numbers);
        }

        @Test
        public void theContentsOfAnElementThatIsLeftOutAreMissing() {
            // given
            final ConstantDefinition both = module.getConstants()
                                                  .get(1);
            final ArrayExpression value = (ArrayExpression) both.getValue();

            // when
            final List<Integer> numbers = numbersIn(element -> element == value);

            // then
            Assertions.assertEquals(List.of(3), numbers);
        }
    }
}
