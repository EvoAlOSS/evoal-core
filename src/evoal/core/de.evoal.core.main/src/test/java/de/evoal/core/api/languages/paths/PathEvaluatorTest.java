package de.evoal.core.api.languages.paths;

import java.util.List;

import org.eclipse.emf.ecore.EObject;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.ComparisonExpression;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.expressions.PartialComparisonExpression;
import de.evoal.languages.v202704.execution.CallStatement;
import de.evoal.languages.v202704.ol.AlgorithmInstance;
import de.evoal.languages.v202704.ol.OptimisationModule;

import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.main.validation.constraints.MultiVariateChecker;

/**
 * Path expressions on {@code configuration.ol} in {@code de/evoal/core/test/paths}: a
 *   {@code 'test-algorithm'} for the problem {@code 'p'} of another module (search variables
 *   {@code x} and {@code y}), with a swarm, a {@code 'special-mover'} (a {@code 'basic-mover'}),
 *   the criteria {@code 'count-criterion'} (maximum 100), {@code 'any-of'} [count 50,
 *   {@code 'any-of'} [count with the default 10]] and {@code 'all-of'} [count 1], the features
 *   [x, y] and two {@code 'decrease'}s with 10 and 11 iterations.
 */
public class PathEvaluatorTest {
    private static final String CONFIGURATION = "de/evoal/core/test/paths/configuration.ol";

    private final OptimisationModule module = LanguageHelper.loadFromClasspath(CONFIGURATION);

    private final AlgorithmInstance algorithm = module.getAlgorithm();

    private final Instance mover = attribute(algorithm, "mover");

    private static Instance attribute(final Instance instance, final String name) {
        return (Instance) instance.findAttribute(name).getValue();
    }

    private Instance decrease(final int index) {
        final ArrayExpression decreases = (ArrayExpression) algorithm.findAttribute("decreases").getValue();

        return (Instance) decreases.getValues().get(index);
    }

    private List<Object> evaluate(final String path) {
        return PathEvaluator.evaluate(path, mover);
    }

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
    @DisplayName("given the mover of the test configuration as the start of a path")
    public class GivenTheMoverAsStart {
        @Test
        public void allChildrenAreTheAttributesOfTheInstance() {
            // when
            final List<Object> selection = evaluate("../*[criterion]");

            // then
            Assertions.assertEquals(List.of("count-criterion", "any-of", "all-of"), namesOf(selection));
        }

        @Test
        public void anArraySelectsItsElementsAndTheReferencedData() {
            // when
            final List<Object> selection = evaluate("../features");

            // then
            Assertions.assertEquals(List.of("x", "y"), namesOf(selection));
        }

        @Test
        public void anUnsetAttributeHasItsDefault() {
            // when
            final List<Object> selection = evaluate("../swarm/size");

            // then
            Assertions.assertEquals(List.of(5), selection);
        }

        @Test
        public void anUnknownNameSelectsNothing() {
            // when
            final List<Object> selection = evaluate("../unknown");

            // then
            Assertions.assertEquals(List.of(), selection);
        }

        @Test
        public void theDescendantsIncludeEveryLevel() {
            // when
            final List<Object> selection = evaluate("//[count-criterion]");

            // then
            Assertions.assertEquals(4, selection.size());
        }

        @Test
        public void theBoundProblemIsReachedAlsoInAnotherModule() {
            // when
            final List<Object> selection = evaluate("/algorithm/problem/searchSpace");

            // then
            Assertions.assertEquals(List.of("x", "y"), namesOf(selection));
        }

        @Test
        public void theParentIsTheContainingInstance() {
            // when
            final List<Object> selection = evaluate("..");

            // then
            Assertions.assertEquals(List.of(algorithm), selection);
        }

        @Test
        public void theParentOfAValueSelectsNothing() {
            // when
            final List<Object> selection = evaluate("../swarm/size/..");

            // then
            Assertions.assertEquals(List.of(), selection);
        }

        @Test
        public void theRootIsTheModule() {
            // when
            final List<Object> root = evaluate("/");
            final List<Object> child = evaluate("/algorithm");

            // then
            Assertions.assertEquals(List.of(module), root);
            Assertions.assertEquals(List.of(algorithm), child);
        }

        @Test
        public void theSelfIsTheStart() {
            // when
            final List<Object> selection = evaluate(".");

            // then
            Assertions.assertEquals(List.of(mover), selection);
        }
    }

    @Nested
    @DisplayName("given a type filter in a path from the mover")
    public class GivenATypeFilter {
        @Test
        public void anExactFilterExcludesSubtypes() {
            // when
            final List<Object> basic = evaluate("../mover[exactly basic-mover]");
            final List<Object> special = evaluate("../mover[exactly special-mover]");

            // then
            Assertions.assertEquals(List.of(), basic);
            Assertions.assertEquals(List.of("special-mover"), namesOf(special));
        }

        @Test
        public void aFilterOnTheConfigureBlockUsesItsDlType() {
            // given
            final ClassDefinition type = algorithm.getDefinition();

            // when
            final List<Object> selection = evaluate("..[test-algorithm]");

            // then
            Assertions.assertEquals("test-algorithm", type.getName());
            Assertions.assertEquals(List.of(algorithm), selection);
        }

        @Test
        public void aFilterWithoutExactlyIncludesSubtypes() {
            // when
            final List<Object> basic = evaluate("../mover[basic-mover]");
            final List<Object> any = evaluate("../mover[mover]");

            // then
            Assertions.assertEquals(List.of("special-mover"), namesOf(basic));
            Assertions.assertEquals(List.of("special-mover"), namesOf(any));
        }

        @Test
        public void anUnknownTypeIsRejectedWithItsPosition() {
            // when
            final PathException e = Assertions.assertThrows(PathException.class, () -> evaluate("..[unknown-mover]"));

            // then
            Assertions.assertEquals(3, e.getOffset());
            Assertions.assertTrue(e.getMessage().contains("unknown type 'unknown-mover'"), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a repetition or a union in a path")
    public class GivenARepetitionOrAUnion {
        @Test
        public void aRepetitionAtLeastOnceStartsBelowTheSelection() {
            // when
            final List<Object> selection = evaluate("/algorithm/criteria([any-of]/criteria)+[count-criterion]/maximum");

            // then
            Assertions.assertEquals(List.of(50, 10), selection);
        }

        @Test
        public void aRepetitionDescendsOnlyThroughTheRepeatedPath() {
            // when
            final List<Object> selection = evaluate("/algorithm/criteria([any-of]/criteria)*[count-criterion]/maximum");

            // then
            Assertions.assertEquals(List.of(100, 50, 10), selection);
        }

        @Test
        public void anObjectInAUnionTwiceIsSelectedOnce() {
            // when
            final List<Object> selection = evaluate("../mover | ../swarm | ../mover");

            // then
            Assertions.assertEquals(List.of("special-mover", "swarm"), namesOf(selection));
        }
    }

    @Nested
    @DisplayName("given statements that call functions with instances")
    public class GivenCallStatements {
        private final EObject generator = LanguageHelper.parse("test.generator", """
                import "definitions" from 'de.evoal.core.test.parameters.functions';
                import "definitions" from 'de.evoal.core.test.paths.types';

                module test {
                    begin
                        for i in [1] begin
                            group('basic-mover' {});
                        end
                        group('swarm' { 'size' := 3; });
                        group(['decrease' { 'iterations' := 1; }, 'decrease' { 'iterations' := 2; }]);
                        group(group('special-mover' {}));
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

    @Nested
    @DisplayName("given an instance that is the right operand of a comparison")
    public class GivenAnInstanceInAComparison {
        @Test
        public void itsParentIsTheInstanceWithTheAttribute() {
            // given
            final ExpressionsFactory factory = ExpressionsFactory.eINSTANCE;
            final Instance operand = factory.createInstance();
            operand.setDefinition(mover.getDefinition());

            final PartialComparisonExpression partial = factory.createPartialComparisonExpression();
            partial.setSubExpression(operand);
            final ComparisonExpression comparison = factory.createComparisonExpression();
            comparison.setLeftOperand(factory.createIntegerLiteral());
            comparison.getComparison().add(partial);
            algorithm.findAttribute("mover").setValue(comparison);

            // when
            final List<Object> selection = PathEvaluator.evaluate("..", operand);

            // then
            Assertions.assertEquals(List.of(algorithm), selection);
        }
    }

    @Nested
    @DisplayName("given the DL type of the decreases whose constraint uses a path")
    public class GivenAConstraintWithAPath {
        @Test
        public void theConstraintUsesTheSelectionsOfItsPaths() {
            // given
            final ClassDefinition type = decrease(0).getDefinition();
            final Instance annotation = (Instance) type.getConstraints().getFirst();
            final Expression expression = annotation.findAttribute("expression").getValue();
            final MultiVariateChecker checker = new MultiVariateChecker(expression);

            // when
            final ConstraintCheck first = checker.check(decrease(0));
            final ConstraintCheck second = checker.check(decrease(1));

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, first);
            Assertions.assertInstanceOf(ConstraintCheck.Violated.class, second);
        }
    }
}
