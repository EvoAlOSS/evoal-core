package de.evoal.core.api.languages.base;

import java.util.Objects;

import de.evoal.languages.v202704.base.expressions.AddOrSubtractExpression;
import de.evoal.languages.v202704.base.expressions.AndExpression;
import de.evoal.languages.v202704.base.expressions.BooleanLiteral;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.ComparisonExpression;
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

public class StringSwitch extends ExpressionsSwitch<String> {
    @Override
    public String caseOrExpression(final OrExpression object) {
        Objects.equals(object.getSubExpressions().size(), 1);

        return this.doSwitch(object.getSubExpressions().get(0));
    }

    @Override
    public String caseXorExpression(final XorExpression object) {
        Objects.equals(object.getSubExpressions().size(), 1);

        return this.doSwitch(object.getSubExpressions().get(0));
    }

    @Override
    public String caseAndExpression(final AndExpression object) {
        Objects.equals(object.getSubExpressions().size(), 1);

        return this.doSwitch(object.getSubExpressions().get(0));
    }

    @Override
    public String caseNotExpression(final NotExpression object) {
        return this.doSwitch(object.getOperand());
    }

    @Override
    public String caseComparisonExpression(final ComparisonExpression object) {
        Objects.equals(object.getComparison().size(), 0);

        return this.doSwitch(object.getLeftOperand());
    }

    @Override
    public String caseAddOrSubtractExpression(AddOrSubtractExpression object) {
        Objects.equals(object.getOperators().size(), 0);

        return this.doSwitch(object.getLeftOperand());
    }

    @Override
    public String caseMultiplyDivideModuloExpression(MultiplyDivideModuloExpression object) {
        Objects.equals(object.getOperators().size(), 0);

        return this.doSwitch(object.getLeftOperand());
    }

    @Override
    public String casePowerOfExpression(PowerOfExpression object) {
        Objects.isNull(object.getRightOperand());

        return this.doSwitch(object.getLeftOperand());
    }

    @Override
    public String caseUnaryAddOrSubtractExpression(UnaryAddOrSubtractExpression object) {
        Objects.equals(object.getOperators().size(), 0);

        return this.doSwitch(object.getSubExpression());
    }
    /*
        @Override
        public String caseCallOrLiteralOrReferenceOrParentheses(CallOrLiteralOrReferenceOrParentheses object) {
            return super.caseCallOrLiteralOrReferenceOrParentheses(object);
        }
    */

    @Override
    public String caseIntegerLiteral(final IntegerLiteral object) {
        throw new IllegalStateException("Searching for String but found a integer literal.");
    }

    @Override
    public String caseRealLiteral(final RealLiteral object) {
        throw new IllegalStateException("Searching for String but found a double literal.");
    }

    @Override
    public String caseStringLiteral(StringLiteral object) {
        return object.getLiteral();
    }

    @Override
    public String caseBooleanLiteral(BooleanLiteral object) {
        throw new IllegalStateException("Searching for String but found a boolean literal.");
    }

    @Override
    public String caseCall(final Call object) {
        throw new IllegalStateException("Searching for String but found a call.");
    }

    @Override
    public String caseParentheses(Parentheses object) {
        return this.doSwitch(object.getSubExpression());
    }
}
