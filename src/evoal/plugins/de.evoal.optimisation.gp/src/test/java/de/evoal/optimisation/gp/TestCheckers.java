package de.evoal.optimisation.gp;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.api.validation.constraints.ConstraintCheckerComponent;
import de.evoal.core.api.validation.constraints.ConstraintCheckers;
import de.evoal.core.api.validation.constraints.RuntimeChecker;
import de.evoal.core.main.validation.constraints.MultiVariateChecker;
import de.evoal.core.main.validation.constraints.RequiresChecker;
import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.EnumLiteralDefinition;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.types.ExpressionType;
import de.evoal.languages.v202704.base.types.PathType;

/**
 * Creates the checkers of the annotations of the test types without CDI: a test checker of
 *   {@code @LowerBoundary} and {@code @UpperBoundary} and the checkers of core for
 *   {@code @MultiVariateConstraint} and {@code @Requires}, as the tests of
 *   {@code 'constraint-validation'} do.
 */
public final class TestCheckers extends ConstraintCheckers {
    @Override
    protected Optional<ConstraintCheckerComponent> componentNamed(final @NonNull String name) {
        return switch(name) {
            case "de.evoal.core.constraints.LowerBoundary" -> Optional.of(new TestBoundary(true));
            case "de.evoal.core.constraints.UpperBoundary" -> Optional.of(new TestBoundary(false));
            case "de.evoal.core.constraints.MultiVariateConstraint" -> Optional.of(new MultiVariateChecker());
            case "de.evoal.core.constraints.Requires" -> Optional.of(new RequiresChecker());
            default -> Optional.empty();
        };
    }

    /**
     * Converts an annotation into a configuration as a run does for the checkers used here: an
     *   object with one feature per attribute of the annotation type that has a value or a
     *   default. Expressions and paths stay unevaluated, an enum literal becomes its name.
     */
    @Override
    protected EObject configurationOf(final @NonNull Instance annotation) {
        final EClass type = EcoreFactory.eINSTANCE.createEClass();
        type.setName(annotation.getDefinition().getName());
        final EPackage types = EcoreFactory.eINSTANCE.createEPackage();
        types.getEClassifiers().add(type);

        final Map<EStructuralFeature, Object> values = new LinkedHashMap<>();
        for(final AttributeDefinition attribute : annotation.getDefinition().getAllAttributes()) {
            final Attribute assigned = annotation.findAttribute(attribute.getName());
            final Expression expression = assigned != null ? assigned.getValue() : attribute.getInitialisation();
            final boolean isHandled = type.getEStructuralFeature(attribute.getName()) != null;
            if(expression == null || isHandled) {
                continue;
            }

            final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
            feature.setName(attribute.getName());
            feature.setEType(EcorePackage.Literals.EJAVA_OBJECT);
            type.getEStructuralFeatures().add(feature);
            values.put(feature, valueOf(attribute, expression));
        }

        final EObject configuration = EcoreUtil.create(type);
        values.forEach(configuration::eSet);

        return configuration;
    }

    /**
     * @return The value of an attribute of an annotation: the expression itself for an
     *   expression or a path, the name of an enum literal, otherwise the computed value.
     */
    private static Object valueOf(final AttributeDefinition attribute, final Expression expression) {
        final boolean isUnevaluated = attribute.getType() instanceof ExpressionType
                                      || attribute.getType() instanceof PathType;
        if(isUnevaluated) {
            return expression;
        }

        final Object value = new ConstantEvaluator().doSwitch(expression);

        return value instanceof EnumLiteralDefinition literal ? literal.getName() : value;
    }

    /**
     * A checker of {@code @LowerBoundary} and {@code @UpperBoundary} on numbers, which needs no
     *   CDI.
     */
    private static final class TestBoundary implements RuntimeChecker {
        private double boundary;

        private final boolean isLower;

        private TestBoundary(final boolean isLower) {
            this.isLower = isLower;
        }

        @Override
        public ConstraintCheck checkRuntimeValue(final Object value) {
            if(!(value instanceof Number number)) {
                throw new IllegalArgumentException("A boundary checks numbers, but the value is " + value + ".");
            }

            final double actual = number.doubleValue();
            final boolean violates = isLower ? actual < boundary : actual > boundary;
            if(violates) {
                final String operator = isLower ? ">=" : "<=";

                return ConstraintCheck.violated("is " + value + ", but must be " + operator + " " + boundary);
            }

            return ConstraintCheck.satisfied();
        }

        @Override
        public ConstraintCheckerComponent init(final EObject configuration) {
            final EStructuralFeature feature = configuration.eClass().getEStructuralFeature("boundary");
            boundary = ((Number) configuration.eGet(feature)).doubleValue();

            return this;
        }
    }
}
