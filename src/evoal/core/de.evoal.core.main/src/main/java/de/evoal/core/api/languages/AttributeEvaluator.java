package de.evoal.core.api.languages;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

import jakarta.enterprise.context.ApplicationScoped;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.languages.interpreter.numeric.NumericConversions;

import de.evoal.core.api.dynamic.DynamicArrays;

/**
 * Reads the attributes of a configuration, an object of the runtime model, and converts them
 *   to the Java type the caller expects. The default values of the attributes are already
 *   applied when the runtime model is built, so a missing value is a missing required value.
 */
@ApplicationScoped
@Slf4j
public class AttributeEvaluator {
    public boolean attributeToBoolean(final EObject instance, final String attributeName) {
        final Object result = attributeToObject(instance, attributeName);
        if(!(result instanceof Boolean value)) {
            throw new IllegalStateException(notOfKind(attributeName, "a boolean value"));
        }

        return value;
    }

    public double attributeToDouble(final EObject instance, final String attributeName) {
        return convertNumber(attributeName, NumericConversions::toDouble, attributeToNumber(instance, attributeName));
    }

    public double[] attributeToDoubleArray(final EObject instance, final String attributeName) {
        final Object result = attributeToObject(instance, attributeName);

        if(!(result instanceof List<?> resultList)) {
            throw new IllegalStateException(notOfKind(attributeName, "a list"));
        }

        final boolean allNumbers = resultList.stream()
                .allMatch(Number.class::isInstance);

        if(!allNumbers) {
            throw new IllegalStateException(notOfKind(attributeName, "a list of numbers"));
        }

        return resultList.stream()
                .mapToDouble(v -> convertNumber(attributeName, NumericConversions::toDouble, v))
                .toArray();
    }

    public double[][] attributeToDoubleArrayArray(final EObject instance, final String attributeName) {
        final Object result = attributeToObject(instance, attributeName);

        if(!(result instanceof List<?> resultList)) {
            throw new IllegalStateException(notOfKind(attributeName, "a list"));
        }

        final boolean allLists = resultList.stream()
                .allMatch(List.class::isInstance);

        if(!allLists) {
            throw new IllegalStateException(notOfKind(attributeName, "a list of lists"));
        }

        final boolean allListList = resultList.stream()
                .map(l -> (List<?>)l)
                .allMatch(l -> l.stream().allMatch(Number.class::isInstance));

        if(!allListList) {
            throw new IllegalStateException(notOfKind(attributeName, "a list of lists of numbers"));
        }

        final Function<List<?>, double []> conversion = l -> l.stream()
                .mapToDouble(v -> convertNumber(attributeName, NumericConversions::toDouble, v))
                .toArray();

        return resultList.stream()
                .map(l -> (List<?>)l)
                .map(conversion)
                .toArray(double[][]::new);
    }

    /**
     * Reads an attribute whose value is a (nested) configuration, i.e., an object of the
     *   runtime model (an instance in the DSL).
     *
     * @return The configuration object.
     */
    public EObject attributeToEObject(final EObject instance, final String attributeName) {
        final Object result = attributeToObject(instance, attributeName);

        if(!(result instanceof EObject eObject)) {
            throw new IllegalStateException(notOfKind(attributeName, "an instance"));
        }

        return eObject;
    }

    /**
     * Reads an attribute whose value is an array of (nested) configurations, i.e., objects
     *   of the runtime model (instances in the DSL).
     *
     * @return The configuration objects.
     */
    public EObject [] attributeToEObjectArray(final EObject instance, final String attributeName) {
        final Object result = attributeToObject(instance, attributeName);

        if(!(result instanceof List<?> resultList)) {
            throw new IllegalStateException(notOfKind(attributeName, "a list"));
        }

        final boolean allEObjects = resultList.stream()
                .allMatch(EObject.class::isInstance);

        if(!allEObjects) {
            throw new IllegalStateException(notOfKind(attributeName, "a list of instances"));
        }

        return resultList.stream()
                .map(EObject.class::cast)
                .toArray(EObject[]::new);
    }

    public int attributeToInteger(final EObject instance, final String attributeName) {
        return convertNumber(attributeName, NumericConversions::toInteger, attributeToNumber(instance, attributeName));
    }

    /**
     * Converts a numeric attribute value using {@link NumericConversions}, e.g., to
     *   reject {@code 1.7} for an integer attribute instead of silently truncating it.
     */
    private static <T> T convertNumber(final String attributeName, final Function<Object, T> conversion, final Object value) {
        try {
            return conversion.apply(value);
        } catch(final IllegalArgumentException e) {
            throw new IllegalStateException("Invalid value for attribute '" + attributeName + "': " + e.getMessage() + " Please check your configuration.", e);
        }
    }

    private Number attributeToNumber(final EObject instance, final String attributeName) {
        final Object result = attributeToObject(instance, attributeName);

        if(!(result instanceof Number number)) {
            throw new IllegalStateException(notOfKind(attributeName, "a number"));
        }

        return number;
    }


    public String attributeToString(final EObject instance, final String attributeName) {
        final Object result = attributeToObject(instance, attributeName);

        if(!(result instanceof String string)) {
            throw new IllegalStateException(notOfKind(attributeName, "a string"));
        }

        return string;
    }

    /**
     * @return The message for an attribute whose value is not of the expected kind.
     */
    private static String notOfKind(final String attributeName, final String kind) {
        return "The value of attribute '" + attributeName + "' is not " + kind + ". Please check your configuration.";
    }

    private Object attributeToObject(final EObject instance, final String attributeName) {
        log.debug("Reading attribute {}.", attributeName);
        final EClass eClass = instance.eClass();
        final EStructuralFeature feature = eClass.getEStructuralFeature(attributeName);
        if(feature == null) {
            final String attributes = eClass.getEAllStructuralFeatures()
                                            .stream()
                                            .map(EStructuralFeature::getName)
                                            .map(name -> "'" + name + "'")
                                            .collect(Collectors.joining(", "));
            throw new IllegalArgumentException("'" + eClass.getName() + "' has no attribute '" + attributeName
                                               + "'. Its attributes are " + attributes + ".");
        }

        final Object value = instance.eGet(feature);
        if(value == null) {
            // default values are assigned when creating the runtime object, so this is a missing required value
            throw new IllegalStateException("No value for attribute '" + attributeName + "' of '" + eClass.getName()
                                            + "'. Please check your configuration.");
        }

        // converts array objects of multi-dimensional arrays into nested lists
        return DynamicArrays.toJava(value);
    }

    /**
     * Reads an attribute of a configuration as the components read it: with its default value
     *   applied, and {@code null} for a single-valued optional attribute without value and
     *   without default ({@code eIsSet}, e.g., {@code 'gene-probability'} of the mutations).
     *   An unset array is read as an empty array.
     *
     * @param configuration A configuration.
     * @param attribute One of its attributes.
     * @return The value of the attribute.
     */
    public Object readAttribute(final EObject configuration, final EStructuralFeature attribute) {
        if(isUnsetOptional(configuration, attribute)) {
            return null;
        }

        return attributeToJava(configuration, attribute.getName(), attribute.getEType());
    }

    /**
     * Tells whether the attribute is a single-valued optional attribute without default that the
     *   configuration does not set, i.e., one that {@link #readAttribute} reads as {@code null}.
     *
     * @param configuration A configuration.
     * @param attribute One of its attributes.
     * @return {@code true} if the attribute is optional, single-valued, without default and not set.
     */
    public static boolean isUnsetOptional(final EObject configuration, final EStructuralFeature attribute) {
        return attribute.getLowerBound() == 0
               && !attribute.isMany()
               && attribute.getDefaultValueLiteral() == null
               && !configuration.eIsSet(attribute);
    }

    /**
     * Reads the attribute and converts it to the Java type of the given Ecore classifier,
     *   i.e., the type of the attribute's feature. Numeric values are converted using
     *   {@link NumericConversions}, booleans and strings are checked. A multi-valued
     *   attribute (e.g., {@code array string}) is read as a list, and every element is
     *   converted or checked. All other values, e.g., instances, multi-dimensional arrays,
     *   data, and literals, are returned as they are (see {@link #attributeToObject}).
     *
     * @param instance The configuration to read from.
     * @param name The attribute name.
     * @param target The Ecore type of the attribute, e.g., {@code EDouble}.
     * @return The converted value.
     */
    public Object attributeToJava(final EObject instance, final String name, final EClassifier target) {
        final Class<?> targetClass = target.getInstanceClass();

        if(NumericConversions.isNumeric(target)) {
            return convertNumber(name, v -> NumericConversions.toType(v, target), attributeToObject(instance, name));
        } else if(targetClass == boolean.class || targetClass == Boolean.class) {
            return checkValueOrElements(name, Boolean.class, "boolean", attributeToObject(instance, name));
        } else if(targetClass == String.class) {
            return checkValueOrElements(name, String.class, "string", attributeToObject(instance, name));
        }

        return attributeToObject(instance, name);
    }

    /**
     * Checks that a value is of the expected type. For a list, i.e., the value of a
     *   multi-valued attribute, every element is checked.
     *
     * @param attributeName The attribute name for the error message.
     * @param type The expected Java type of the value or of its elements.
     * @param kind The name of the type in the error message, e.g., {@code string}.
     * @param value The value of the attribute (see {@link #attributeToObject}).
     * @return The value, a list as an unmodifiable copy.
     */
    private static Object checkValueOrElements(final String attributeName, final Class<?> type, final String kind, final Object value) {
        if(value instanceof List<?> list) {
            for(int index = 0; index < list.size(); ++index) {
                if(!type.isInstance(list.get(index))) {
                    throw new IllegalStateException("Element at index " + index + " of attribute '" + attributeName + "' is not a " + kind + " value. Please check your configuration.");
                }
            }

            return List.copyOf(list);
        }

        if(!type.isInstance(value)) {
            throw new IllegalStateException(notOfKind(attributeName, "a " + kind + " value"));
        }

        return value;
    }
}
