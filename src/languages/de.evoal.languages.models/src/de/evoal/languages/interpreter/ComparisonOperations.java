package de.evoal.languages.interpreter;

import de.evoal.languages.interpreter.numeric.BooleanNumberOperations;
import de.evoal.languages.v202704.base.Module;
import de.evoal.languages.v202704.base.definitions.Definition;
import de.evoal.languages.v202704.base.definitions.EnumDefinition;
import de.evoal.languages.v202704.base.definitions.EnumLiteralDefinition;
import de.evoal.languages.v202704.base.definitions.ScaleType;
import de.evoal.languages.v202704.base.expressions.ComparisonOperator;

/**
 * The comparison operators of the expression language, shared by every evaluator of expressions
 *   so that they all give the same results.
 *
 * <ul>
 *   <li>An enum literal is compared only with a literal of the same enum. The literals of an
 *     ordinal enum have an order, the one of their definition. Any other comparison of a literal
 *     is an {@link InvalidComparisonException}. A file can be loaded twice, so two enums are
 *     the same if their qualified names are equal.</li>
 *   <li>A {@link MissingEnumValue} is unequal to every value, also to another missing one, and
 *     has no order.</li>
 *   <li>Other values are equal as {@link LogicalOperations#isEqual(Object, Object)} says, and
 *     only numbers have an order.</li>
 * </ul>
 */
public final class ComparisonOperations {
    private ComparisonOperations() {
    }

    /**
     * @param left The left operand.
     * @param operator The operator.
     * @param right The right operand.
     * @return Whether the comparison is true.
     * @throws InvalidComparisonException if one of the operands is an enum value and the other one
     *   cannot be compared with it.
     */
    public static boolean compare(final Object left, final ComparisonOperator operator, final Object right) {
        if(left instanceof MissingEnumValue || right instanceof MissingEnumValue) {
            return compareMissing(left, operator, right);
        }

        if(left instanceof EnumLiteralDefinition || right instanceof EnumLiteralDefinition) {
            return compareLiterals(left, operator, right);
        }

        return compareValues(left, operator, right);
    }

    private static boolean compareLiterals(final Object left, final ComparisonOperator operator, final Object right) {
        final boolean areLiterals = left instanceof EnumLiteralDefinition && right instanceof EnumLiteralDefinition;
        if(!areLiterals) {
            throw invalidComparison(left, right, "both have to be literals of the same enum");
        }

        final EnumDefinition leftEnum = enumOf(left);
        final EnumDefinition rightEnum = enumOf(right);
        final String rightName = qualifiedNameOf(rightEnum);
        if(!qualifiedNameOf(leftEnum).equals(rightName)) {
            throw invalidComparison(left, right, "both have to be literals of the same enum");
        }

        if(isOrder(operator) && leftEnum.getScale() != ScaleType.ORDINAL) {
            throw invalidComparison(left, right, "the literals of the nominal enum '" + leftEnum.getName()
                                                 + "' have no order");
        }

        final int leftPosition = leftEnum.getLiterals().indexOf(left);
        final int rightPosition = rightEnum.getLiterals().indexOf(right);

        return compareValues(leftPosition, operator, rightPosition);
    }

    private static boolean compareMissing(final Object left, final ComparisonOperator operator, final Object right) {
        if(isOrder(operator)) {
            final MissingEnumValue missing = (MissingEnumValue) (left instanceof MissingEnumValue ? left : right);

            throw invalidComparison(left, right, "the data '" + missing.data() + "' has no value");
        }

        return operator == ComparisonOperator.UNEQUAL;
    }

    private static boolean compareValues(final Object left, final ComparisonOperator operator, final Object right) {
        return switch(operator) {
            case EQUAL -> LogicalOperations.isEqual(left, right);
            case UNEQUAL -> !LogicalOperations.isEqual(left, right);
            case GREATER_EQUAL -> BooleanNumberOperations.isGreaterThanOrEqualTo(left, right);
            case GREATER_THAN -> BooleanNumberOperations.isGreaterThan(left, right);
            case LESS_EQUAL -> BooleanNumberOperations.isLesserThanOrEqualTo(left, right);
            case LESS_THAN -> BooleanNumberOperations.isLesserThan(left, right);
        };
    }

    /**
     * @return The value as an expression would state it, e.g. {@code 'colour.red'}.
     */
    private static String describe(final Object value) {
        return switch(value) {
            case EnumLiteralDefinition literal -> "'" + enumOf(literal).getName() + "." + literal.getName() + "'";
            case MissingEnumValue missing -> "data '" + missing.data() + "'";
            case Definition definition -> "'" + definition.getName() + "'";
            case String text -> "\"" + text + "\"";
            case null, default -> String.valueOf(value);
        };
    }

    private static EnumDefinition enumOf(final Object literal) {
        return (EnumDefinition) ((EnumLiteralDefinition) literal).eContainer();
    }

    private static InvalidComparisonException invalidComparison(final Object left,
                                                                final Object right,
                                                                final String reason) {
        return new InvalidComparisonException("Cannot compare " + describe(left) + " with " + describe(right) + ": "
                                              + reason + ".");
    }

    private static boolean isOrder(final ComparisonOperator operator) {
        return operator != ComparisonOperator.EQUAL && operator != ComparisonOperator.UNEQUAL;
    }

    private static String qualifiedNameOf(final EnumDefinition definition) {
        final Module module = (Module) definition.eContainer();

        return module.getName() + "." + definition.getName();
    }
}
