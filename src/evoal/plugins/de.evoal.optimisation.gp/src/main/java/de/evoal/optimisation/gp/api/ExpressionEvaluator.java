package de.evoal.optimisation.gp.api;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.languages.interpreter.numeric.NumericConversions;

/**
 * Evaluates expressions, trees of DL objects of the module {@value ExpressionTypes#MODULE}, with
 *   the reflective EMF API. A variable node takes the value of the input that its
 *   {@code 'input'} names, a constant node the value of its attribute {@code 'value'}, a
 *   function node applies the function of its DL type to the values of its containments, without
 *   an array for one or two operands. A tree is compiled once and then evaluated for many rows of
 *   input values. The evaluator only reads the trees, so threads can share it.
 */
public final class ExpressionEvaluator {
    /**
     * The functions by the qualified names of their DL types.
     */
    private final Map<String, ExpressionFunction> functions;

    /**
     * The names of the inputs with the positions of their values in a row.
     */
    private final Map<String, Integer> inputs;

    /**
     * @param functions The functions by the qualified names of their DL types, e.g.
     *   {@link ExpressionFunctions#standard()}.
     * @param inputs The names of the inputs with the positions of their values in a row, e.g.
     *   {@code {x0=0, x1=1}}.
     */
    public ExpressionEvaluator(final Map<String, ExpressionFunction> functions, final Map<String, Integer> inputs) {
        this.functions = Map.copyOf(functions);
        this.inputs = Map.copyOf(inputs);
    }

    /**
     * Applies a function of neither one nor two operands to the values of its operands in a row.
     */
    private static double applyTo(final ExpressionFunction function, final CompiledExpression[] operands,
                                  final double[] row) {
        final double[] values = new double[operands.length];
        for(int i = 0; i < operands.length; ++i) {
            values[i] = operands[i].evaluate(row);
        }

        return function.apply(values);
    }

    /**
     * Compiles the tree.
     *
     * @param root The root of the tree.
     * @return The expression of the tree.
     * @throws IllegalArgumentException if a node is neither a variable that names an input, a
     *   constant nor a function with an operand per containment.
     */
    public CompiledExpression compile(final EObject root) {
        final EClass type = root.eClass();

        if(ExpressionTypes.isVariable(type)) {
            return compileVariable(root);
        }

        if(ExpressionTypes.isConstant(type)) {
            return compileConstant(root);
        }

        if(ExpressionTypes.isVariableSubtype(type)) {
            final String problem = subtypeProblemOf("The type", type);
            throw new IllegalArgumentException(problem + ".");
        }

        return compileFunction(root);
    }

    private CompiledExpression compileConstant(final EObject constant) {
        final EClass type = constant.eClass();
        final EAttribute attribute = ExpressionTypes.valueAttributeOf(type)
                                                    .orElseThrow(() -> new IllegalArgumentException(
                                                            "The constant type " + nameOf(type)
                                                            + " needs exactly one real attribute 'value'."));
        final Object stored = constant.eGet(attribute);
        final double value = NumericConversions.toDouble(stored);

        return row -> value;
    }

    private CompiledExpression compileFunction(final EObject node) {
        final EClass type = node.eClass();
        final String dlType = DynamicEClassProvider.dlTypeOf(type);
        final ExpressionFunction function = functions.get(dlType);
        if(function == null) {
            throw new IllegalArgumentException("The type " + nameOf(type) + " of an expression is neither the "
                                               + "variable, a constant nor a function.");
        }

        final List<EReference> containments = type.getEAllContainments();
        if(containments.size() != function.arity()) {
            throw new IllegalArgumentException("The function " + nameOf(type) + " has " + function.arity()
                                               + " operands, but " + containments.size() + " containments.");
        }

        final CompiledExpression[] operands = new CompiledExpression[containments.size()];
        for(int i = 0; i < operands.length; ++i) {
            final EReference containment = containments.get(i);
            final EObject operand = (EObject) node.eGet(containment);
            if(operand == null) {
                throw new IllegalArgumentException("The operand '" + containment.getName() + "' of the function "
                                                   + nameOf(type) + " is missing.");
            }
            operands[i] = compile(operand);
        }

        return switch(operands.length) {
            case 1 -> {
                final CompiledExpression operand = operands[0];
                yield row -> function.apply(operand.evaluate(row));
            }
            case 2 -> {
                final CompiledExpression left = operands[0];
                final CompiledExpression right = operands[1];
                yield row -> function.apply(left.evaluate(row), right.evaluate(row));
            }
            default -> row -> applyTo(function, operands, row);
        };
    }

    private CompiledExpression compileVariable(final EObject variable) {
        final EClass type = variable.eClass();
        final EAttribute attribute = ExpressionTypes.inputAttributeOf(type)
                                                    .orElseThrow(() -> new IllegalArgumentException(
                                                            "The type " + nameOf(type) + " has no attribute '"
                                                            + ExpressionTypes.INPUT + "'."));
        final Object name = variable.eGet(attribute);
        if(name == null) {
            throw new IllegalArgumentException("A variable names no input.");
        }

        final Integer position = inputs.get(name.toString());
        if(position == null) {
            final String known = String.join(", ", new TreeSet<>(inputs.keySet()));
            throw new IllegalArgumentException("A variable names the input '" + name + "', but the inputs are " + known
                                               + ".");
        }

        final int column = position;

        return row -> row[column];
    }

    /**
     * Compiles and evaluates the tree for one row.
     *
     * @param root The root of the tree.
     * @param row The values of the inputs.
     * @return The value of the tree.
     */
    public double evaluate(final EObject root, final double[] row) {
        final CompiledExpression expression = compile(root);

        return expression.evaluate(row);
    }

    private static String nameOf(final EClass type) {
        final String dlType = DynamicEClassProvider.dlTypeOf(type);

        return dlType == null ? type.getName() : dlType;
    }

    private Optional<String> problemOf(final EClass type) {
        if(ExpressionTypes.isVariable(type)) {
            return ExpressionTypes.inputAttributeOf(type).isPresent()
                   ? Optional.empty()
                   : Optional.of("the type " + nameOf(type) + " has no attribute '" + ExpressionTypes.INPUT + "'");
        }

        if(ExpressionTypes.isVariableSubtype(type)) {
            final String problem = subtypeProblemOf("the type", type);

            return Optional.of(problem);
        }

        if(ExpressionTypes.isConstant(type)) {
            return ExpressionTypes.valueAttributeOf(type).isPresent()
                   ? Optional.empty()
                   : Optional.of("the constant type " + nameOf(type) + " needs exactly one real attribute 'value'");
        }

        final String dlType = DynamicEClassProvider.dlTypeOf(type);
        final ExpressionFunction function = functions.get(dlType);
        if(function == null) {
            return Optional.of("the type " + nameOf(type) + " is neither a variable, a constant nor a function");
        }

        final List<EReference> containments = type.getEAllContainments();
        final boolean hasOperandPerContainment = containments.size() == function.arity()
                                                 && containments.stream().noneMatch(EReference::isMany);

        return hasOperandPerContainment
               ? Optional.empty()
               : Optional.of("the function " + nameOf(type) + " needs " + function.arity() + " single operands");
    }

    /**
     * Collects why trees of the types could not be evaluated: a subtype of {@code variable}, a
     *   constant type without exactly one real {@code 'value'}, a function type without a
     *   function or with another number of containments than operands.
     *
     * @param types The concrete types a tree can contain.
     * @return The problems, empty if every tree of the types can be evaluated.
     */
    public List<String> problemsOf(final Collection<EClass> types) {
        final List<String> problems = new ArrayList<>();
        for(final EClass type : types) {
            problemOf(type).ifPresent(problems::add);
        }

        return problems;
    }

    /**
     * @param start The start of the message, e.g. {@code The type} at the start of a sentence.
     * @param type The subtype of {@code variable}.
     * @return Why a subtype of {@code variable} cannot be evaluated, with the hint to declare the
     *   inputs as attributes of the type of the problem data.
     */
    private static String subtypeProblemOf(final String start, final EClass type) {
        final String name = nameOf(type);

        return start + " " + name + " extends variable, but the inputs are no subtypes of variable any more: "
               + "declare them as attributes of the type of the 'inputs' of the problem data 'symbolic-regression' "
               + "('given' in the OL file), and the variable names its input by its '" + ExpressionTypes.INPUT + "'";
    }

    /**
     * A compiled expression.
     */
    @FunctionalInterface
    public interface CompiledExpression {
        /**
         * @param row The values of the inputs, by their positions.
         * @return The value of the expression.
         */
        double evaluate(double[] row);
    }
}
