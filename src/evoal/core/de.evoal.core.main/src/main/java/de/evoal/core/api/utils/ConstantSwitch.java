package de.evoal.core.api.utils;

import de.evoal.languages.interpreter.numeric.ArithmeticNumberOperations;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractExpression;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractOperator;
import de.evoal.languages.v202704.base.expressions.AndExpression;
import de.evoal.languages.v202704.base.expressions.BooleanLiteral;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.ComparisonExpression;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.IntegerLiteral;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloExpression;
import de.evoal.languages.v202704.base.expressions.NotExpression;
import de.evoal.languages.v202704.base.expressions.OrExpression;
import de.evoal.languages.v202704.base.expressions.Parentheses;
import de.evoal.languages.v202704.base.expressions.PowerOfExpression;
import de.evoal.languages.v202704.base.expressions.RealLiteral;
import de.evoal.languages.v202704.base.expressions.StringLiteral;
import de.evoal.languages.v202704.base.expressions.UnaryAddOrSubtractExpression;
import de.evoal.languages.v202704.base.expressions.XorExpression;
import de.evoal.languages.v202704.base.expressions.util.ExpressionsSwitch;

public class ConstantSwitch extends ExpressionsSwitch<Object> {
    private ConstantSwitch() {
    }

    @Override
    public Object caseOrExpression(final OrExpression object) {
        Requirements.requireSize(object.getSubExpressions(), 1);

        return this.doSwitch(object.getSubExpressions().get(0));
    }

    @Override
    public Object caseXorExpression(XorExpression object) {
        Requirements.requireSize(object.getSubExpressions(), 1);

        return this.doSwitch(object.getSubExpressions().get(0));
    }

    @Override
    public Object caseAndExpression(AndExpression object) {
        Requirements.requireSize(object.getSubExpressions(), 1);

        return this.doSwitch(object.getSubExpressions().get(0));
    }

    @Override
    public Object caseNotExpression(NotExpression object) {
        return this.doSwitch(object.getOperand());
    }

    @Override
    public Object caseComparisonExpression(ComparisonExpression object) {
        Requirements.requireSize(object.getComparison(), 0);

        return this.doSwitch(object.getLeftOperand());
    }

    @Override
    public Object caseAddOrSubtractExpression(final AddOrSubtractExpression object) {
        Requirements.requireSize(object.getOperators(), 0);

        return this.doSwitch(object.getLeftOperand());
    }

    @Override
    public Object caseMultiplyDivideModuloExpression(MultiplyDivideModuloExpression object) {
        Requirements.requireSize(object.getOperators(), 0);

        return this.doSwitch(object.getLeftOperand());
    }

    @Override
    public Object casePowerOfExpression(PowerOfExpression object) {
        Requirements.requireNull(object.getRightOperand());

        return this.doSwitch(object.getLeftOperand());
    }

    /**
     * Applies the signs to the constant: numbers have no sign of their own, so {@code -4} is a
     *   unary minus applied to 4. Each minus negates the value, a plus keeps it.
     */
    @Override
    public Object caseUnaryAddOrSubtractExpression(final UnaryAddOrSubtractExpression object) {
        Object value = this.doSwitch(object.getSubExpression());

        for(final AddOrSubtractOperator operator : object.getOperators()) {
            if(AddOrSubtractOperator.SUBTRACT.equals(operator)) {
                value = ArithmeticNumberOperations.multiply(value, -1);
            }
        }

        return value;
    }
    /*
        @Override
        public Object caseCallOrLiteralOrReferenceOrParentheses(CallOrLiteralOrReferenceOrParentheses object) {
            return super.caseCallOrLiteralOrReferenceOrParentheses(object);
        }
    */

    @Override
    public Object caseIntegerLiteral(final IntegerLiteral object) {
        return object.getValue();
    }

    @Override
    public Object caseRealLiteral(final RealLiteral object) {
        return object.getValue();
    }

    @Override
    public Object caseStringLiteral(StringLiteral object) {
        return object.getValue();
    }

    @Override
    public Object caseBooleanLiteral(BooleanLiteral object) {
        return object.isLiteral();
    }

    @Override
    public Object caseCall(final Call object) {
        throw new IllegalStateException("Searching for Object but found a call.");
    }

    @Override
    public Object caseParentheses(Parentheses object) {
        return this.doSwitch(object.getSubExpression());
    }

    public static Object findConstant(final Expression expression) {
        return new ConstantSwitch().doSwitch(expression);
    }
}
