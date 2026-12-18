package de.evoal.core.api.languages.paths;

import java.util.List;

import org.eclipse.emf.ecore.EObject;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.execution.CallStatement;

/**
 * Path expressions on the statements of a generator file that call functions of
 *   {@code types.dl} in {@code de/evoal/core/test/paths} with instances. The paths through an
 *   algorithm and its problem are tested in optimisation.api, since a problem needs its
 *   {@code 'optimisation-function'}.
 */
public class PathEvaluatorTest {
    private static String nameOf(final Object node) {
        return switch(node) {
            case Instance instance -> instance.getDefinition().getName();
            case DataDescription data -> data.getName();
            default -> String.valueOf(node);
        };
    }

    private static List<String> namesOf(final List<Object> selection) {
        return selection.stream()
                        .map(PathEvaluatorTest::nameOf)
                        .toList();
    }

    @Nested
    @DisplayName("given statements that call functions with instances")
    public class GivenCallStatements {
        private final EObject generator = LanguageHelper.parse("test.generator", """
                import "definitions" from 'de.evoal.core.test.paths.types';

                module test {
                    begin
                        for i in [1] begin
                            'move'('basic-mover' {});
                        end
                        'gather'('swarm' { 'size' := 3; });
                        'decrease-all'(['decrease' { 'iterations' := 1; }, 'decrease' { 'iterations' := 2; }]);
                        'move'('move'('special-mover' {}));
                    end
                }
                """);

        @Test
        public void anArgumentIsADescendantUnlessItsCallIsInAnExpression() {
            // when
            final List<Object> movers = PathEvaluator.evaluate("//[mover]", generator);
            final List<Object> decreases = PathEvaluator.evaluate("//[decrease]", generator);

            // then
            Assertions.assertEquals(List.of("basic-mover"), namesOf(movers));
            Assertions.assertEquals(List.of("decrease", "decrease"), namesOf(decreases));
        }

        @Test
        public void theParametersAreThoseOfTheStatement() {
            // when
            final List<Object> arguments = PathEvaluator.evaluate("/body/statements/parameters", generator);
            final List<Object> values = PathEvaluator.evaluate("/body/statements/parameters/size", generator);

            // then
            Assertions.assertEquals(List.of("swarm", "decrease", "decrease"), namesOf(arguments));
            Assertions.assertEquals(List.of(3), values);
        }

        @Test
        public void theParentOfAnArgumentIsItsStatement() {
            // given
            final List<Object> swarms = PathEvaluator.evaluate("//[swarm]", generator);
            final Instance swarm = (Instance) swarms.getFirst();

            // when
            final List<Object> parents = PathEvaluator.evaluate("..", swarm);
            final List<Object> siblings = PathEvaluator.evaluate("../parameters", swarm);

            // then
            Assertions.assertEquals(1, parents.size());
            Assertions.assertInstanceOf(CallStatement.class, parents.getFirst());
            Assertions.assertEquals(List.of(swarm), siblings);
        }
    }
}
