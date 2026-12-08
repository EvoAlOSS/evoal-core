package de.evoal.core.api.ecore.misc;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;

import de.evoal.languages.v202704.base.Module;
import de.evoal.languages.v202704.base.definitions.EnumDefinition;
import de.evoal.languages.v202704.base.definitions.EnumLiteralDefinition;
import de.evoal.models.core.utils.FQNProvider;

/**
 * Tells the kind of value a data type holds. A data type is recognised by its instance class, so
 *   the Ecore types ({@code EInt}, {@code EIntegerObject}, ...) and data types of a metamodel
 *   that restrict them (e.g. a {@code Direction} with instance class {@code int} and the facets
 *   {@code minInclusive 0} and {@code maxInclusive 3}) are treated alike. Enums and classes are
 *   none of these kinds. The literals of an enum are found by their name or their definition.
 */
public final class EClassifierHelper {
    private EClassifierHelper() {}

    /**
     * @param value The value of an expression.
     * @return The value for a message, a literal as e.g. {@code colour.red}.
     */
    public static String describe(final Object value) {
        return value instanceof EnumLiteralDefinition literal
               ? enumOf(literal).getName() + "." + literal.getName()
               : String.valueOf(value);
    }

    private static EnumDefinition enumOf(final EnumLiteralDefinition literal) {
        return (EnumDefinition) literal.eContainer();
    }

    /**
     * @return {@code true} if the type is a data type (no enum) whose instance class is the
     *   primitive class or its wrapper.
     */
    private static boolean hasInstanceClass(final EClassifier type, final Class<?> primitive, final Class<?> wrapper) {
        if(!(type instanceof EDataType) || type instanceof EEnum) {
            return false;
        }

        final Class<?> instanceClass = type.getInstanceClass();

        return instanceClass == primitive || instanceClass == wrapper;
    }

    public static boolean isBoolean(final EClassifier type) {
        return hasInstanceClass(type, boolean.class, Boolean.class);
    }

    public static boolean isByte(final EClassifier type) {
        return hasInstanceClass(type, byte.class, Byte.class);
    }

    /**
     * @return Whether the enum was created from the definition. A file can be loaded twice, so
     *   the qualified names decide.
     */
    public static boolean isCreatedFrom(final EEnum type, final EnumDefinition definition) {
        final Module module = (Module) definition.eContainer();
        final String qualifiedName = module.getName() + "." + definition.getName();
        final String typeName = new FQNProvider().get(type);

        return qualifiedName.equals(typeName);
    }

    public static boolean isDouble(final EClassifier type) {
        return hasInstanceClass(type, double.class, Double.class);
    }

    public static boolean isFloat(final EClassifier type) {
        return hasInstanceClass(type, float.class, Float.class);
    }

    public static boolean isInteger(final EClassifier type) {
        return hasInstanceClass(type, int.class, Integer.class);
    }

    public static boolean isIntegerOrShorter(final EClassifier type) {
        return isInteger(type)
                || isShortOrShorter(type);
    }

    public static boolean isLong(final EClassifier type) {
        return hasInstanceClass(type, long.class, Long.class);
    }

    public static boolean isLongOrShorter(final EClassifier type) {
        return isLong(type) || isIntegerOrShorter(type);
    }

    public static boolean isNumeric(final EClassifier type) {
        return isLongOrShorter(type) || isReal(type);
    }

    public static boolean isReal(final EClassifier type) {
        return isDouble(type) || isFloat(type);
    }

    public static boolean isShort(final EClassifier type) {
        return hasInstanceClass(type, short.class, Short.class);
    }

    public static boolean isShortOrShorter(final EClassifier type) {
        return isShort(type) || isByte(type);
    }

    public static boolean isString(final EClassifier type) {
        return hasInstanceClass(type, String.class, String.class);
    }

    /**
     * @param type The enum.
     * @param value The value of an expression.
     * @return The literal of the enum that the value stands for.
     * @throws IllegalArgumentException if the value is no literal of the enum.
     */
    public static EEnumLiteral toLiteral(final EEnum type, final Object value) {
        if(!(value instanceof EnumLiteralDefinition literal) || !isCreatedFrom(type, enumOf(literal))) {
            throw new IllegalArgumentException("Expected a literal of enum '" + type.getName() + "' but got '"
                                               + describe(value) + "'.");
        }

        return toNamedLiteral(type, literal.getName());
    }

    /**
     * @param type The enum.
     * @param name The name of the literal, e.g. the text in a data file.
     * @return The literal of the enum with the name.
     * @throws IllegalArgumentException if the enum has no such literal. The message has no
     *   period, since the readers embed it into theirs.
     */
    public static EEnumLiteral toNamedLiteral(final EEnum type, final String name) {
        final EEnumLiteral literal = type.getEEnumLiteral(name);
        if(literal == null) {
            throw new IllegalArgumentException("Enum '" + type.getName() + "' has no literal '" + name + "'");
        }

        return literal;
    }

    /**
     * @param value The value of a numeric or enum feature.
     * @return The number, or the position of the enum literal in its enum.
     */
    public static Number toNumber(final Object value) {
        return value instanceof EEnumLiteral literal ? literal.getValue() : (Number) value;
    }
}
