package de.evoal.surrogate.main.internal;

import de.evoal.languages.v202704.base.definitions.ConstantDefinition;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.base.expressions.util.ExpressionsSwitch;
import de.evoal.languages.v202704.base.types.ArrayType;
import de.evoal.languages.v202704.base.types.ClassDefinitionReference;
import de.evoal.languages.v202704.base.types.Type;
import de.evoal.languages.v202704.execution.NamedVariable;
import de.evoal.languages.v202704.generator.Step;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

import java.util.Map;

/**
 * A copy converter for expressions. The implementation is similar to {@link org.eclipse.emf.ecore.util.EcoreUtil#copy}
 *   with the exception that it converts {@link Step} using the {@link MLLModelConverter} and that
 *   the copies refer to the variables of the program (loop variables and pipelines). It also copies the elements
 *   of an expression that are no expressions themselves, e.g. the attributes of an instance passed
 *   to a function.
 * <p>
 * A reference to a constant with an instance, or with a list of instances, becomes a copy of the constant's
 *   value. So each use has instances of its own in the place of the use, as in an OL file, and the path that names
 *   the random stream of an instance does not depend on the other constants of the DL module.
 */
@Slf4j
public class ExpressionConverter extends ExpressionsSwitch<Expression> {
    /**
     * Factory for creating expression instances.
     */
    private final static ExpressionsFactory exprFactory = ExpressionsFactory.eINSTANCE;

    /**
     * Factory for creating pipeline instances.
     */
    private final MLLModelConverter mllConverter;

    /**
     * The variables of the program by those of the module.
     */
    private final Map<NamedVariable, NamedVariable> variables;

    public ExpressionConverter(final @NonNull MLLModelConverter converter,
                               final @NonNull Map<NamedVariable, NamedVariable> variables) {
        mllConverter = converter;
        this.variables = variables;
    }

    @Override
    public Expression defaultCase(final EObject object) {
        return (Expression) copyElement(object);
    }

    @Override
    public Expression caseValueDefinitionReference(final ValueDefinitionReference reference) {
        if(reference.getDefinition() instanceof ConstantDefinition constant && holdsInstances(constant.getType())) {
            return doSwitch(constant.getValue());
        }

        return defaultCase(reference);
    }

    /**
     * Copies an element of an expression, e.g. an expression or an attribute of an instance.
     */
    private EObject copyElement(final EObject object) {
        final EObject result = exprFactory.create(object.eClass());

        for(final EStructuralFeature feature : object.eClass().getEAllStructuralFeatures()) {
//            log.info("  copying '{}'.", feature.getName());
            final Object value = object.eGet(feature);

            if(value == null) {
                continue;
            }

            final boolean isCrossReference = feature instanceof EReference reference && !reference.isContainment();

            if(feature.isMany()) {
                final EList<?> sourceList = (EList<?>) value;
                final EList targetList = (EList) result.eGet(feature);

                sourceList.stream()
                        .map(obj -> copy(obj, isCrossReference))
                        .forEach(targetList::add);
            } else {
                result.eSet(feature, copy(value, isCrossReference));
            }

        }

        return result;
    }

    private @NonNull Object copy(final @NonNull Object value, final boolean isCrossReference) {
        if(value instanceof Step step) {
            return mllConverter.doSwitch(step);
        } else if(value instanceof Expression expression && !isCrossReference) {
            return doSwitch(expression);
        } else if(value instanceof EObject eValue && !isCrossReference) {
            return copyElement(eValue);
        } else if(value instanceof NamedVariable variable) {
            return variables.getOrDefault(variable, variable);
        } else {
            return value;
        }
    }

    /**
     * @return Whether a value of the type is an instance or contains some.
     */
    private static boolean holdsInstances(final Type type) {
        return type instanceof ArrayType array ? holdsInstances(array.getElements())
                                               : type instanceof ClassDefinitionReference;
    }
}
