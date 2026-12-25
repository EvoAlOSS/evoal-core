package de.evoal.optimisation.gp.api;

import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.types.IntType;
import de.evoal.languages.v202704.base.types.TypesFactory;

import de.evoal.optimisation.gp.Expressions;

/**
 * The evaluation of expressions built from the library, the variables of the inputs x0 and x1
 *   and the constant c.
 */
public class ExpressionEvaluatorTest {
    /**
     * The functions of the library.
     */
    private static final Map<String, ExpressionFunction> FUNCTIONS = ExpressionFunctions.standard();

    private final Expressions expressions = new Expressions("de/evoal/optimisation/gp/test/terms.dl");

    /**
     * The inputs x0 and x1 in this order.
     */
    private final Map<String, Integer> inputs = Map.of("x0", 0, "x1", 1);

    private final ExpressionEvaluator evaluator = new ExpressionEvaluator(FUNCTIONS, inputs);

    /**
     * @return The function of the variables of x0 and x1, e.g. {@code x0 + x1}.
     */
    private EObject functionOfTheInputs(final String function) {
        final EObject x0 = expressions.variable("x0");
        final EObject x1 = expressions.variable("x1");

        return expressions.function(function, x0, x1);
    }

    /**
     * @return The attribute {@code 'value' : integer}, which no constant type may have.
     */
    private static AttributeDefinition integerValue() {
        final IntType integer = TypesFactory.eINSTANCE.createIntType();

        return Expressions.attribute(ExpressionTypes.VALUE, integer);
    }

    /**
     * @return The value of the expression for the given inputs.
     */
    private double valueOf(final EObject root, final double x0, final double x1) {
        final double[] row = {x0, x1};

        return evaluator.evaluate(root, row);
    }

    @Nested
    @DisplayName("given the functions of the library on the inputs x0 and x1")
    class GivenTheFunctions {
        @Test
        public void aFunctionOfOnlyAnArrayGetsItsTwoOperandsInAnArray() {
            // given: a plus that only implements the operation on the array of its operands
            final ExpressionFunction tens = new ExpressionFunction() {
                @Override
                public double apply(final double[] operands) {
                    return 10 * operands[0] + operands[1];
                }

                @Override
                public int arity() {
                    return 2;
                }
            };
            final String plusType = ExpressionTypes.MODULE + ".plus";
            final Map<String, ExpressionFunction> functions = Map.of(plusType, tens);
            final ExpressionEvaluator arrays = new ExpressionEvaluator(functions, inputs);
            final EObject sum = functionOfTheInputs("plus");
            final double[] row = {2, 3};

            // when
            final double value = arrays.evaluate(sum, row);

            // then
            Assertions.assertEquals(23.0, value);
        }

        @Test
        public void aFunctionWithoutAnOperandCannotBeCompiled() {
            // given: a sum without its summands
            final EClass plus = expressions.library("plus");
            final EObject sum = expressions.node(plus);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> evaluator.compile(sum));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The operand 'left' of the function "
                                    + "de.evoal.optimisation.gp.genetic-programming.plus is missing.", message);
        }

        @Test
        public void anOverflowOfOtherFunctionsIsKept() {
            // given
            final EObject product = functionOfTheInputs("multiply");

            // when
            final double value = valueOf(product, 1e200, 1e200);

            // then
            Assertions.assertEquals(Double.POSITIVE_INFINITY, value);
        }

        @Test
        public void everyFunctionIsEvaluated() {
            // given
            final EObject plus = functionOfTheInputs("plus");
            final EObject minus = functionOfTheInputs("minus");
            final EObject multiply = functionOfTheInputs("multiply");
            final EObject division = functionOfTheInputs("protected-division");
            final EObject power = functionOfTheInputs("protected-power");
            final EObject nine = expressions.constant("c", 9.0);
            final EObject root = expressions.function("protected-square-root", nine);

            // when
            final double sum = valueOf(plus, 2, 3);
            final double difference = valueOf(minus, 2, 3);
            final double product = valueOf(multiply, 2, 3);
            final double quotient = valueOf(division, 1, 2);
            final double powerValue = valueOf(power, 2, 3);
            final double rootValue = valueOf(root, 0, 0);

            // then
            Assertions.assertEquals(5.0, sum);
            Assertions.assertEquals(-1.0, difference);
            Assertions.assertEquals(6.0, product);
            Assertions.assertEquals(0.5, quotient);
            Assertions.assertEquals(8.0, powerValue);
            Assertions.assertEquals(3.0, rootValue);
        }

        @Test
        public void theProtectedDivisionByZeroIsOne() {
            // given
            final EObject division = functionOfTheInputs("protected-division");

            // when
            final double byZero = valueOf(division, 7, 0);
            final double zeroByZero = valueOf(division, 0, 0);
            final double byNegativeZero = valueOf(division, 7, -0.0);

            // then
            Assertions.assertEquals(1.0, byZero);
            Assertions.assertEquals(1.0, zeroByZero);
            Assertions.assertEquals(1.0, byNegativeZero);
        }

        @Test
        public void theProtectedPowerIsTheAbsoluteBaseToTheExponentOrOneIfItIsNotFinite() {
            // given
            final EObject power = functionOfTheInputs("protected-power");

            // when
            final double cubeRoot = valueOf(power, -8, 1.0 / 3.0);
            final double infinite = valueOf(power, 0, -1);
            final double overflow = valueOf(power, 10, 400);
            final double zeroExponent = valueOf(power, 5, 0);

            // then
            Assertions.assertEquals(2.0, cubeRoot, 1e-12);
            Assertions.assertEquals(1.0, infinite, "0^-1 is infinite");
            Assertions.assertEquals(1.0, overflow, "10^400 overflows");
            Assertions.assertEquals(1.0, zeroExponent);
        }

        @Test
        public void theProtectedSquareRootOfANegativeNumberIsTheRootOfItsAbsoluteValue() {
            // given
            final EObject x0 = expressions.variable("x0");
            final EObject root = expressions.function("protected-square-root", x0);

            // when
            final double value = valueOf(root, -4, 0);

            // then
            Assertions.assertEquals(2.0, value);
        }
    }

    @Nested
    @DisplayName("given the tree 5 * x0 * x0 * x0 + 42")
    class GivenATree {
        private final EObject root;

        GivenATree() {
            final EObject innerSquare = squareOf("x0");
            final EObject x0 = expressions.variable("x0");
            final EObject cube = expressions.function("multiply", x0, innerSquare);
            final EObject five = expressions.constant("c", 5.0);
            final EObject scaled = expressions.function("multiply", five, cube);
            final EObject fortyTwo = expressions.constant("c", 42.0);
            root = expressions.function("plus", scaled, fortyTwo);
        }

        /**
         * @return The square of the variable of the input.
         */
        private EObject squareOf(final String input) {
            final EObject left = expressions.variable(input);
            final EObject right = expressions.variable(input);

            return expressions.function("multiply", left, right);
        }

        @Test
        public void theTreeCombinesItsSubtrees() {
            // when
            final ExpressionEvaluator.CompiledExpression compiled = evaluator.compile(root);
            final double atZero = compiled.evaluate(new double[] {0, 0});
            final double atMinusThousand = compiled.evaluate(new double[] {-1000, 0});
            final double atTwo = compiled.evaluate(new double[] {2, 7});

            // then
            Assertions.assertEquals(42.0, atZero);
            Assertions.assertEquals(-4999999958.0, atMinusThousand);
            Assertions.assertEquals(82.0, atTwo);
        }
    }

    @Nested
    @DisplayName("given variables of the inputs x0 and x1")
    class GivenVariables {
        @Test
        public void aVariableOfAnUnknownInputCannotBeCompiled() {
            // given
            final EObject unknown = expressions.variable("x9");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> evaluator.compile(unknown));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("A variable names the input 'x9', but the inputs are x0, x1.", message);
        }

        @Test
        public void aVariableTakesTheValueOfTheInputItNames() {
            // given
            final Map<String, Integer> swappedInputs = Map.of("x1", 0, "x0", 1);
            final ExpressionEvaluator swapped = new ExpressionEvaluator(FUNCTIONS, swappedInputs);
            final EObject x0 = expressions.variable("x0");
            final EObject x1 = expressions.variable("x1");
            final EObject difference = functionOfTheInputs("minus");
            final double[] row = {2, 3};

            // when
            final double x0Value = valueOf(x0, 2, 3);
            final double x1Value = valueOf(x1, 2, 3);
            final double inOrder = evaluator.evaluate(difference, row);
            final double inSwappedOrder = swapped.evaluate(difference, row);

            // then
            Assertions.assertEquals(2.0, x0Value);
            Assertions.assertEquals(3.0, x1Value);
            Assertions.assertEquals(-1.0, inOrder);
            Assertions.assertEquals(1.0, inSwappedOrder);
        }

        @Test
        public void aVariableWithoutInputCannotBeCompiled() {
            // given
            final EClass variable = expressions.library("variable");
            final EObject unnamed = expressions.node(variable);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> evaluator.compile(unnamed));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("A variable names no input.", message);
        }
    }

    @Nested
    @DisplayName("given the types of terms.dl: the library, the variable and the constant c")
    class GivenTheTypesOfTheTerms {
        @Test
        public void theLibraryAndTheTerminalsHaveNoProblems() {
            // given
            final EClass root = expressions.library("expression");
            final DynamicEClassProvider classes = expressions.dynamicClasses();
            final List<EClass> types = classes.concreteSubclassesOf(root);

            // when
            final List<String> problems = evaluator.problemsOf(types);

            // then
            final int numberOfTypes = types.size();
            final boolean hasNoProblems = problems.isEmpty();
            Assertions.assertEquals(8, numberOfTypes, "six functions, the variable and a constant");
            Assertions.assertTrue(hasNoProblems, problems::toString);
        }
    }

    @Nested
    @DisplayName("given a subtype of variable and an integer constant declared in Java and the function without "
                 + "implementation of broken.dl")
    class GivenBrokenTypes {
        /**
         * The hint for the subtype of variable after its start.
         */
        private static final String HINT = " de.evoal.optimisation.gp.test.declared.x0 extends variable, but the "
                                           + "inputs are no subtypes of variable any more: declare them as attributes "
                                           + "of the type of the 'inputs' of the problem data 'symbolic-regression' "
                                           + "('given' in the OL file), and the variable names its input by its "
                                           + "'input'";

        private final Expressions broken = new Expressions("de/evoal/optimisation/gp/test/broken.dl");

        private final Map<String, Integer> brokenInputs = Map.of("x0", 0);

        private final ExpressionEvaluator brokenEvaluator = new ExpressionEvaluator(FUNCTIONS, brokenInputs);

        /**
         * A constant type with an integer {@code 'value'}, which the language rejects in a DL file.
         */
        private final EClass integerConstant = broken.declare("integer-constant", ExpressionTypes.CONSTANT,
                                                              integerValue());

        /**
         * An input declared as a subtype of {@code variable}, which the language rejects in a DL
         *   file.
         */
        private final EClass subtype = broken.declare("x0", ExpressionTypes.VARIABLE);

        @Test
        public void aConstantWithoutARealValueCannotBeCompiled() {
            // given
            final EObject constant = broken.node(integerConstant);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> brokenEvaluator.compile(constant));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The constant type de.evoal.optimisation.gp.test.declared.integer-constant needs "
                                    + "exactly one real attribute 'value'.", message);
        }

        @Test
        public void aFunctionTypeWithoutFunctionCannotBeCompiled() {
            // given
            final EClass sineType = broken.test("sine");
            final EObject sine = broken.node(sineType);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> brokenEvaluator.compile(sine));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The type de.evoal.optimisation.gp.test.broken.sine of an expression is neither "
                                    + "the variable, a constant nor a function.", message);
        }

        @Test
        public void aFunctionWithAnotherNumberOfContainmentsCannotBeCompiled() {
            // given: sine has one containment, its function here two operands
            final String sineType = "de.evoal.optimisation.gp.test.broken.sine";
            final ExpressionFunction binary = ExpressionFunction.binary(Double::sum);
            final Map<String, ExpressionFunction> functions = Map.of(sineType, binary);
            final ExpressionEvaluator binaryEvaluator = new ExpressionEvaluator(functions, brokenInputs);
            final EClass sineClass = broken.test("sine");
            final EObject sine = broken.node(sineClass);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> binaryEvaluator.compile(sine));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The function " + sineType + " has 2 operands, but 1 containments.", message);
        }

        @Test
        public void aSubtypeOfVariableCannotBeCompiled() {
            // given
            final EObject variable = broken.node(subtype);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> brokenEvaluator.compile(variable));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The type" + HINT + ".", message);
        }

        @Test
        public void aSubtypeOfVariableUnknownFunctionsAndConstantsWithoutRealValueAreProblems() {
            // given
            final EClass sine = broken.test("sine");
            final List<EClass> types = List.of(subtype, integerConstant, sine);

            // when
            final List<String> problems = brokenEvaluator.problemsOf(types);

            // then
            final List<String> expected = List.of("the type" + HINT,
                                                  "the constant type de.evoal.optimisation.gp.test.declared."
                                                  + "integer-constant needs exactly one real attribute 'value'",
                                                  "the type de.evoal.optimisation.gp.test.broken.sine is neither a "
                                                  + "variable, a constant nor a function");
            Assertions.assertEquals(expected, problems);
        }
    }
}
