package de.evoal.core.api.dynamic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import de.evoal.languages.interpreter.ComparisonOperations;
import de.evoal.languages.interpreter.Constants;
import de.evoal.languages.interpreter.IntDivisions;
import de.evoal.languages.interpreter.LogicalOperations;
import de.evoal.languages.interpreter.numeric.ArithmeticNumberOperations;
import de.evoal.languages.interpreter.numeric.NumericConversions;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.ConstantDefinition;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.definitions.EnumLiteralDefinition;
import de.evoal.languages.v202704.base.definitions.TypeDefinition;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractExpression;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractOperator;
import de.evoal.languages.v202704.base.expressions.AndExpression;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.AttributeReference;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.ComparisonExpression;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsPackage;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.expressions.Literal;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloExpression;
import de.evoal.languages.v202704.base.expressions.NotExpression;
import de.evoal.languages.v202704.base.expressions.OrExpression;
import de.evoal.languages.v202704.base.expressions.PartialComparisonExpression;
import de.evoal.languages.v202704.base.expressions.PathExpression;
import de.evoal.languages.v202704.base.expressions.PowerOfExpression;
import de.evoal.languages.v202704.base.expressions.TypeDefinitionReference;
import de.evoal.languages.v202704.base.expressions.UnaryAddOrSubtractExpression;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.base.expressions.ValueReference;
import de.evoal.languages.v202704.base.expressions.XorExpression;
import de.evoal.languages.v202704.base.expressions.util.ExpressionsSwitch;
import de.evoal.languages.v202704.base.types.ArrayType;
import de.evoal.languages.v202704.base.types.IntType;
import de.evoal.languages.v202704.base.types.Type;
import de.evoal.languages.v202704.base.types.TypesFactory;
import de.evoal.languages.v202704.execution.NamedVariable;
import de.evoal.models.core.ecore.Space;

/**
 * Converts the expressions of a configuration into the values of the runtime model. The
 *   logical operators follow {@link LogicalOperations} and the comparisons
 *   {@link ComparisonOperations}, as in the languages'
 *   {@code AbstractExpressionEvaluator}. Where an {@code integer} is expected (an attribute or a
 *   constant of type {@code integer}, each element of an array of them), the fraction of a division
 *   of integers is cut ({@link IntDivisions}).
 */
@Dependent
public class ValueConverter extends ExpressionsSwitch<Object> {
    /**
     * The DL type {@code integer}, where a feature of the runtime model expects one and the DL type is not known.
     */
    private static final IntType INT = TypesFactory.eINSTANCE.createIntType();

    /**
     * The DL type {@code array integer}, where a feature of the runtime model expects a list of {@code integer} and the
     *   DL type is not known.
     */
    private static final ArrayType INT_ARRAY = arrayOf(TypesFactory.eINSTANCE.createIntType());

    /**
     * Logger instance.
     */
    private final static Logger log = LoggerFactory.getLogger(ValueConverter.class);

    /**
     * The DL type of the target, e.g. of the attribute whose value is converted, {@code null} if it is not
     *   known. Where an {@code integer} is expected, it says which divisions of integers are cut.
     */
    private Type declaredType = null;

    @Inject
    private EAnnotationHelper helper;

    @Inject
    private DynamicEClassProvider provider;

    /**
     * The space of the optimisation problem
     */
    private Space space;

    /**
     * The target type to generate
     */
    private EStructuralFeature targetType = null;

    /**
     * Assigns the default values of all attributes of the type (including inherited ones)
     *   that are not specified. If an attribute is redefined, the most specific definition wins.
     *   The default values are converted like specified values, so each object gets its own
     *   values (e.g., new instances for defaults of type {@code instance}).
     *
     * @param object The runtime object to complete.
     * @param definition The DL type of the object.
     * @param specified Names of the attributes that have been specified explicitly.
     */
    public void applyDefaults(final EObject object, final ClassDefinition definition, final Set<String> specified) {
        final Set<String> handled = new HashSet<>(specified);

        // getAllAttributes returns the attributes of the most specific type first
        for(final AttributeDefinition attribute : definition.getAllAttributes()) {
            if(!handled.add(attribute.getName()) || attribute.getInitialisation() == null) {
                continue;
            }

            log.debug("Using default value for {}.{}", definition.getName(), attribute.getName());
            final EStructuralFeature feature = provider.getFeature(attribute);
            assign(object, feature, attribute, attribute.getInitialisation());
        }
    }

    /**
     * @return The DL type {@code array <elements>}.
     */
    private static ArrayType arrayOf(final Type elements) {
        final ArrayType array = TypesFactory.eINSTANCE.createArrayType();
        array.setElements(elements);

        return array;
    }

    /**
     * Converts the expression to the type of the feature and assigns it to the object.
     *
     * @param attribute The DL attribute of the feature, whose type says where an {@code integer} is expected.
     */
    private void assign(final EObject object, final EStructuralFeature feature, final AttributeDefinition attribute,
                        final Expression expression) {
        // for converting the attribute, we have to push the target type on the stack and overwrite it with the new
        // target type
        final EStructuralFeature targetTypeStack = this.targetType;
        final Type declaredTypeStack = this.declaredType;
        final Type attributeType = attribute == null ? null : attribute.getType();
        final Object value = setTargetType(feature, attributeType).convert(expression);
        setTargetType(targetTypeStack, declaredTypeStack);

        if(value == null) {
            return;
        }

        final boolean isContainment = feature instanceof EReference reference && reference.isContainment();

        if(feature.isMany()) {
            final List<Object> values = (List<Object>) object.eGet(feature);
            final List<?> converted = (List<?>) value;
            values.clear();
            converted.stream()
                     .map(element -> isContainment ? uncontained(element) : element)
                     .forEach(values::add);
        } else {
            object.eSet(feature, isContainment ? uncontained(value) : value);
        }
    }

    @Override
    public Object caseAddOrSubtractExpression(final AddOrSubtractExpression object) {
        Object result = this.doSwitch(object.getLeftOperand());

        for (int i = 0; i < object.getOperands().size(); ++i) {
            final Object rOp = doSwitch(object.getOperands().get(i));

            result = switch (object.getOperators().get(i)) {
                case ADD:
                    if (result instanceof Number && rOp instanceof Number) {
                        yield ArithmeticNumberOperations.add(result, rOp);
                    } else if (result instanceof String || rOp instanceof String) {
                        yield Objects.toString(result) + Objects.toString(rOp);
                    } else {
                        throw new IllegalStateException("Failed to add values " + Objects.toString(result)
                                                    + " and " + Objects.toString(rOp));
                    }

                case SUBTRACT:
                    if (result instanceof Number && rOp instanceof Number) {
                        yield ArithmeticNumberOperations.minus(result, rOp);
                    } else {
                        throw new IllegalStateException("Failed to subtract values " + Objects.toString(result)
                                                    + " and " + Objects.toString(rOp));
                    }
            };
        }

        return result;
    }

    @Override
    public Object caseAndExpression(final AndExpression object) {
        return LogicalOperations.and(object.getSubExpressions(), this::doSwitch);
    }

    @Override
    public Object caseArrayExpression(final ArrayExpression object) {
        if(targetType != null
                && targetType.getEType() instanceof EClass arrayClass
                && DynamicArrays.isArrayClass(arrayClass)) {
            return toArrayObjects(object, arrayClass);
        }

        return object.getValues()
                .stream()
                .map(this::doSwitch)
                .collect(Collectors.toList());
    }

    @Override
    public Object caseAttribute(Attribute object) {
        throw new IllegalStateException("Not yet implemented");
    }

    @Override
    public Object caseAttributeReference(final AttributeReference reference) {
        throw new IllegalArgumentException("'self' can only be part of a constraint expression.");
    }

    @Override
    public Object caseCall(Call object) {
        throw new IllegalStateException("Not yet implemented");
    }

    @Override
    public Object caseComparisonExpression(final ComparisonExpression object) {
        Object result = doSwitch(object.getLeftOperand());

        for (final PartialComparisonExpression subExpression : object.getComparison()) {
            final Object rOp = doSwitch(subExpression.getSubExpression());

            result = ComparisonOperations.compare(result, subExpression.getOperator(), rOp);
        }

        return result;
    }

    @Override
    public Object caseInstance(final Instance instance) {
        log.debug("Converting instance {}.", instance.getDefinition().getName());

        final EClass clazz = provider.toEClass(instance.getDefinition());
        final EObject object =  provider.getEObject(clazz);
        final Set<String> specified = new HashSet<>();

        for(final Attribute attribute : instance.getAttributes()) {
            final EStructuralFeature feature = provider.getFeature(attribute.getDefinition());
            assign(object, feature, attribute.getDefinition(), attribute.getValue());
            specified.add(feature.getName());
        }

        applyDefaults(object, instance.getDefinition(), specified);

        return object;
    }

    @Override
    public Object caseLiteral(final Literal object) {
        log.debug("Vising {}", object);

        return object.getValue();
    }

    @Override
    public Object caseMultiplyDivideModuloExpression(MultiplyDivideModuloExpression object) {
        Object result = doSwitch(object.getLeftOperand());

        for (int i = 0; i < object.getOperands().size(); ++i) {
            final Object rOp = doSwitch(object.getOperands().get(i));

            result = switch (object.getOperators().get(i)) {
                case DIVIDE:
                    yield ArithmeticNumberOperations.divide(result, rOp);
                case MODULO:
                    yield ArithmeticNumberOperations.modulo(result, rOp);
                case MULTIPLY:
                    yield ArithmeticNumberOperations.multiply(result, rOp);
            };
        }

        return result;
    }

    @Override
    public Object caseNotExpression(final NotExpression object) {
        final Object operand = doSwitch(object.getOperand());

        return LogicalOperations.not(operand);
    }

    @Override
    public Object caseOrExpression(final OrExpression object) {
        return LogicalOperations.or(object.getSubExpressions(), this::doSwitch);
    }

    @Override
    public Object casePathExpression(final PathExpression path) {
        throw new IllegalArgumentException("The path expression path \"" + path.getPath()
                                           + "\" can only be the value of a 'path' attribute or part of a "
                                           + "constraint expression.");
    }

    @Override
    public Object casePowerOfExpression(final PowerOfExpression object) {
        final Object base = doSwitch(object.getLeftOperand());
        final Object exponent = doSwitch(object.getRightOperand());

        return ArithmeticNumberOperations.pow(base, exponent);
    }

    @Override
    public Object caseUnaryAddOrSubtractExpression(final UnaryAddOrSubtractExpression object) {
        Object result = doSwitch(object.getSubExpression());

        if(!(result instanceof Number)) {
            throw new IllegalStateException("Cannot apply unary add/subtract to value " + result);
        }

        for(final AddOrSubtractOperator op : object.getOperators()) {
            result = switch(op) {
                case ADD:
                    yield result;
                case SUBTRACT:
                    yield ArithmeticNumberOperations.multiply(result, -1);
            };
        }

        return result;
    }

    @Override
    public Object caseValueReference(final ValueReference object) {
        if (object instanceof ValueDefinitionReference reference) {
            if (reference.getDefinition() instanceof ConstantDefinition constant) {
                // a constant of type integer cuts the fraction of a division of integers
                return IntDivisions.evaluateAs(constant.getValue(), constant.getType(), this::doSwitch);
            }

            if(reference.getDefinition() instanceof NamedVariable variable) {
                throw new IllegalArgumentException("The variable '" + variable.getName() + "' has no value here. "
                                                   + "Variables and pipelines can only be used in statements, not "
                                                   + "in the attributes of their steps.");
            }

            return reference.getDefinition();
        } else if (object instanceof TypeDefinitionReference type) {
            final TypeDefinition description = type.getDefinition();

            return helper.featureOf(space.getEClass(), (DataDescription) description);

        } else {
            throw new IllegalStateException("Not yet implemented: " + object.eClass() + " -- " + object);
        }
    }

    @Override
    public Object caseXorExpression(final XorExpression object) {
        return LogicalOperations.xor(object.getSubExpressions(), this::doSwitch);
    }

    /**
     * Converts an expression into the value of the target feature ({@link #setTargetType(EStructuralFeature)}).
     *   A target of the type {@code Expression} or {@code PathExpression} gets the expression unevaluated, a list
     *   of them for an array. Another target gets the value of the expression in the type of the target, where
     *   an {@code integer} is expected with the fraction of a division of integers cut.
     *
     * @param eObject The expression, e.g. the value of an attribute.
     * @return The value for the target feature.
     * @throws IllegalArgumentException If the value does not fit the type of the target.
     */
    public Object convert(final EObject eObject) {
        log.debug("Converting {} to {}.", eObject,  targetType);

        if(targetType != null && targetType.getEType() == ExpressionsPackage.Literals.EXPRESSION) {
            // expressions are stored unevaluated and evaluated later by the component
            if(targetType.isMany() && eObject instanceof ArrayExpression array) {
                return new ArrayList<>(array.getValues());
            }

            return eObject;
        }

        if(targetType != null && targetType.getEType() == ExpressionsPackage.Literals.PATH_EXPRESSION) {
            // paths are stored unevaluated and evaluated later from the object they are checked for
            if(targetType.isMany() && writtenValueOf(eObject) instanceof ArrayExpression array) {
                return array.getValues()
                            .stream()
                            .map(this::toPathExpression)
                            .collect(Collectors.toList());
            }

            return toPathExpression(eObject);
        }

        final Object evaluated = isIntTarget() ? valueAsInt(eObject) : doSwitch(eObject);
        final Object value = toTargetType(evaluated);
        log.debug("Converted {} ({}) to {}.", eObject, targetType, value);
        return value;
    }

    @Override
    public Object defaultCase(EObject object) {
        throw new IllegalStateException("Not yet implemented: " + object.eClass().getName());
    }

    /**
     * @return The DL type of a target that expects an {@code integer}: the declared type if it is known, otherwise
     *   {@code integer} or {@code array integer} as the target feature says.
     */
    private Type intTypeOfTarget() {
        if(declaredType != null) {
            return declaredType;
        }

        return targetType.isMany() ? INT_ARRAY : INT;
    }

    /**
     * @return Whether the target is an {@code integer} or a list of them.
     */
    private boolean isIntTarget() {
        final Class<?> type = targetType == null ? null : targetType.getEType().getInstanceClass();

        return type == int.class || type == Integer.class;
    }

    /**
     * @param space The space of the optimisation problem.
     * @return This converter.
     */
    public ValueConverter setSpace(final Space space) {
        this.space = space;
        return this;
    }

    /**
     * Sets the feature of the runtime model that gets the converted values, without a known DL type.
     *
     * @param targetType The feature, {@code null} to convert without a target.
     * @return This converter.
     */
    public ValueConverter setTargetType(final EStructuralFeature targetType) {
        this.targetType = targetType;
        this.declaredType = null;
        return this;
    }

    /**
     * @param targetType The feature of the runtime model that gets the value.
     * @param declaredType The DL type of the value, e.g. that of the attribute, {@code null} if it is not known.
     * @return This converter.
     */
    private ValueConverter setTargetType(final EStructuralFeature targetType, final Type declaredType) {
        this.targetType = targetType;
        this.declaredType = declaredType;
        return this;
    }

    /**
     * Converts a multi-dimensional array: each element of the given array is converted
     *   into an array object of the given array class (see {@link DynamicArrays}).
     */
    private List<EObject> toArrayObjects(final ArrayExpression object, final EClass arrayClass) {
        final EStructuralFeature valuesFeature = DynamicArrays.valuesFeature(arrayClass);
        final List<EObject> result = new ArrayList<>();

        final Type elementType = declaredType instanceof ArrayType array ? array.getElements() : null;
        for(final Expression element : object.getValues()) {
            // push the target type of the next dimension
            final EStructuralFeature targetTypeStack = this.targetType;
            final Type declaredTypeStack = this.declaredType;
            final Object value = setTargetType(valuesFeature, elementType).convert(element);
            setTargetType(targetTypeStack, declaredTypeStack);

            if(!(value instanceof List<?> values)) {
                throw new IllegalStateException("Expected an array for dimension " + arrayClass.getName()
                                                + " but got " + value);
            }

            final EObject array = provider.getEObject(arrayClass);
            DynamicArrays.valuesOf(array).addAll(values);
            result.add(array);
        }

        return result;
    }

    /**
     * Converts DL enum literals into the literals of the generated EEnum (element-wise for lists).
     */
    private static Object toEnumLiteral(final Object value, final EEnum eEnum) {
        if(value instanceof List<?> values) {
            return values.stream()
                         .map(v -> toEnumLiteral(v, eEnum))
                         .collect(Collectors.toList());
        }

        if(!(value instanceof EnumLiteralDefinition definition)) {
            throw new IllegalArgumentException("Expected a literal of enum '" + eEnum.getName()
                                               + "' but got '" + value + "'.");
        }

        final EEnumLiteral literal = eEnum.getEEnumLiteral(definition.getName());
        if(literal == null) {
            throw new IllegalArgumentException("Enum '" + eEnum.getName() + "' has no literal '"
                                               + definition.getName() + "'.");
        }

        return literal;
    }

    /**
     * @return The expression as a path expression, for a reference to a constant that of the constant.
     * @throws IllegalArgumentException if the expression is no path expression.
     */
    private PathExpression toPathExpression(final EObject expression) {
        if(writtenValueOf(expression) instanceof PathExpression path) {
            return path;
        }

        throw new IllegalArgumentException("Invalid value for attribute '" + targetType.getName()
                                           + "': expected a path expression, e.g. path \"../features\".");
    }

    /**
     * Converts numbers to the type of the target feature, e.g., the integer literal
     *   {@code 1} assigned to an attribute of type {@code real}. The dynamic model does
     *   not convert values on {@code eSet}, so an {@code EDouble} attribute would
     *   otherwise contain an {@link Integer}. For multi-valued features, each element
     *   is converted. See {@link NumericConversions} for the conversion rules.
     */
    private Object toTargetType(final Object value) {
        if(targetType == null) {
            return value;
        }

        try {
            if(targetType.getEType() instanceof EEnum eEnum) {
                return toEnumLiteral(value, eEnum);
            }

            return NumericConversions.toType(value, targetType.getEType());
        } catch(final IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid value for attribute '" + targetType.getName() + "': "
                                               + e.getMessage(), e);
        }
    }

    /**
     * Returns an object that can be put into a containment feature: the object itself if no
     *   other object contains it, else a copy. Adding a contained object to a containment feature
     *   would move it out of its container, e.g. a value that two attributes share.
     */
    private static Object uncontained(final Object value) {
        if(value instanceof EObject object && object.eContainer() != null) {
            return EcoreUtil.copy(object);
        }

        return value;
    }

    /**
     * @return The value of the expression where an {@code integer} is expected: the fraction of a division of
     *   integers is cut, e.g. {@code 5 / 2} is 2, as {@link IntDivisions#evaluateAs} does for the DL type of the
     *   target, each element for an array. Without a known DL type, the type is {@code integer} or
     *   {@code array integer} as the target feature says.
     */
    private Object valueAsInt(final EObject eObject) {
        if(!(eObject instanceof Expression expression)) {
            return doSwitch(eObject);
        }

        final Type type = intTypeOfTarget();

        return IntDivisions.evaluateAs(expression, type, this::doSwitch);
    }

    /**
     * @return The object, for a reference to a constant the expression of the constant.
     */
    private static EObject writtenValueOf(final EObject eObject) {
        return eObject instanceof Expression expression ? Constants.writtenValueOf(expression) : eObject;
    }
}
