package de.evoal.core.api.ecore.info;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import lombok.NonNull;

import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.interpreter.numeric.NumericConversions;
import de.evoal.languages.v202704.base.Module;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.EnumLiteralDefinition;
import de.evoal.languages.v202704.base.definitions.ScaleType;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.types.Type;

/**
 * Reads the annotations of the DL module {@code de.evoal.core.constraints} that describe a
 *   value, e.g. {@code @MaximumNumberOfElements { bound := 4; }} or
 *   {@code @Scale { scale := 'measurement-scale.cardinal'; }}, from the parsed model. Other
 *   annotations of the element are ignored.
 */
public final class ConstraintAnnotations {
    /**
     * Name of the DL type of the maximum number of elements.
     */
    public static final String MAXIMUM_NUMBER_OF_ELEMENTS = "MaximumNumberOfElements";

    /**
     * Name of the DL type of the minimum number of elements.
     */
    public static final String MINIMUM_NUMBER_OF_ELEMENTS = "MinimumNumberOfElements";

    /**
     * Name of the DL type of the scale of an attribute.
     */
    public static final String SCALE = "Scale";

    private ConstraintAnnotations() {
    }

    /**
     * @return The annotations of the given DL type of {@code de.evoal.core.constraints} among the
     *   constraints, in their order.
     *
     * @param constraints The constraints of an element, e.g. of an attribute.
     * @param typeName The name of the annotation type, e.g. {@code LowerBoundary}.
     */
    public static List<Instance> annotationsOf(final @NonNull List<Instance> constraints,
                                               final @NonNull String typeName) {
        return annotationsOf(constraints, BoundaryExtractor.CONSTRAINTS_MODULE, typeName);
    }

    /**
     * @return The annotations of the given DL type of the given module among the constraints, in
     *   their order.
     *
     * @param constraints The constraints of an element, e.g. of a data description.
     * @param moduleName The module of the annotation type, e.g. {@code de.evoal.core.ecore}.
     * @param typeName The name of the annotation type, e.g. {@code EcoreType}.
     */
    public static List<Instance> annotationsOf(final @NonNull List<Instance> constraints,
                                               final @NonNull String moduleName,
                                               final @NonNull String typeName) {
        return constraints.stream()
                          .filter(instance -> isConstraintType(instance, moduleName, typeName))
                          .toList();
    }

    private static int boundOf(final Instance annotation) {
        final Object bound = valueOf(annotation, "bound");
        if(bound == null) {
            throw new IllegalStateException("@" + annotation.getDefinition().getName() + " has no 'bound'.");
        }

        return NumericConversions.toInteger(bound);
    }

    /**
     * Returns the value of an attribute of an annotation as it is written, e.g. for an annotation
     *   that names an attribute ({@code self.signal}), which has no value.
     *
     * @param annotation The annotation.
     * @param name The name of the attribute.
     * @return The expression or, if the attribute is not specified, its default value, or empty if it
     *   has neither.
     */
    public static Optional<Expression> expressionOf(final @NonNull Instance annotation, final @NonNull String name) {
        for(final Attribute attribute : annotation.getAttributes()) {
            final String attributeName = attribute.getDefinition()
                                                  .getName();
            if(name.equals(attributeName)) {
                final Expression value = attribute.getValue();

                return Optional.of(value);
            }
        }

        final AttributeDefinition definition = annotation.getDefinition()
                                                         .findAttribute(name);

        return Optional.ofNullable(definition)
                       .map(AttributeDefinition::getInitialisation);
    }

    private static boolean isConstraintType(final Instance instance, final String moduleName, final String typeName) {
        final ClassDefinition definition = instance.getDefinition();
        if(definition == null || !typeName.equals(definition.getName())) {
            return false;
        }

        return definition.eContainer() instanceof Module module
            && moduleName.equals(module.getName());
    }

    /**
     * @return The largest number of elements of the attribute ({@code @MaximumNumberOfElements}),
     *   the smallest one if it is annotated several times.
     */
    public static OptionalInt maximumNumberOfElements(final @NonNull AttributeDefinition attribute) {
        final List<Instance> annotations = annotationsOf(attribute.getConstraints(), MAXIMUM_NUMBER_OF_ELEMENTS);

        return annotations.stream()
                          .mapToInt(ConstraintAnnotations::boundOf)
                          .min();
    }

    /**
     * @return The smallest number of elements of the attribute ({@code @MinimumNumberOfElements}),
     *   the largest one if it is annotated several times.
     */
    public static OptionalInt minimumNumberOfElements(final @NonNull AttributeDefinition attribute) {
        final List<Instance> annotations = annotationsOf(attribute.getConstraints(), MINIMUM_NUMBER_OF_ELEMENTS);

        return annotations.stream()
                          .mapToInt(ConstraintAnnotations::boundOf)
                          .max();
    }

    /**
     * @return The scale of the attribute's {@code @Scale} annotation, or empty if it has none.
     *
     * @throws IllegalStateException if the attribute has several scales.
     */
    public static Optional<ScaleType> scaleOf(final @NonNull AttributeDefinition attribute) {
        final List<Instance> annotations = annotationsOf(attribute.getConstraints(), SCALE);
        final List<ScaleType> scales = annotations.stream()
                                                  .map(ConstraintAnnotations::toScale)
                                                  .distinct()
                                                  .toList();
        if(scales.size() > 1) {
            throw new IllegalStateException("The attribute '" + attribute.getName() + "' has several scales: "
                                            + scales + ".");
        }

        return scales.stream()
                     .findFirst();
    }

    private static ScaleType toScale(final Instance annotation) {
        final Object value = valueOf(annotation, "scale");
        if(!(value instanceof EnumLiteralDefinition literal)) {
            throw new IllegalStateException("@Scale needs a literal of 'measurement-scale', but got " + value + ".");
        }

        final ScaleType scale = ScaleType.get(literal.getName());
        if(scale == null) {
            throw new IllegalStateException("@Scale has the unknown scale '" + literal.getName() + "'.");
        }

        return scale;
    }

    /**
     * @return The value of the attribute of the annotation or, if it is not specified, its
     *   default value, or {@code null} if it has neither.
     *
     * @param annotation The annotation.
     * @param name The name of the attribute.
     */
    public static Object valueOf(final @NonNull Instance annotation, final @NonNull String name) {
        final Optional<Expression> expression = expressionOf(annotation, name);
        if(expression.isEmpty()) {
            return null;
        }

        final Expression written = expression.get();
        final AttributeDefinition attribute = annotation.getDefinition()
                                                        .findAttribute(name);
        final Type type = attribute.getType();

        return new ConstantEvaluator().evaluateAs(written, type);
    }
}
