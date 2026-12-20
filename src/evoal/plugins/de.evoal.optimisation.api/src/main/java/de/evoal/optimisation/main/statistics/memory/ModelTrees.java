package de.evoal.optimisation.main.statistics.memory;

import java.util.Collection;
import java.util.List;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.DynamicArrays;
import de.evoal.core.api.ecore.models.EcoreModels;

import de.evoal.optimisation.api.builder.ModelFeatures;

/**
 * Converts values and the models of structured data into the JSON of the memory model: the
 *   tree {@code {type, values}} of a model, which {@link MemoryModelJson} writes into the input of
 *   an individual and from which {@link TextTemplate} builds its template data.
 * <p>
 * Numbers that JSON cannot represent ({@code NaN}, infinity) are written as the strings
 *   {@code "NaN"}, {@code "Infinity"} and {@code "-Infinity"}.
 */
final class ModelTrees {
    /**
     * Creates the JSON nodes.
     */
    private static final JsonNodeFactory NODES = JsonNodeFactory.instance;

    private ModelTrees() {
    }

    /**
     * @return The literal of a non-finite number: {@code NaN}, {@code Infinity} or {@code -Infinity}.
     */
    private static String nonFiniteLiteral(final double value) {
        return Double.toString(value);
    }

    /**
     * @return The elements of the array as a JSON array.
     */
    private static ArrayNode toArray(final Object[] array) {
        final List<Object> elements = List.of(array);

        return toArray(elements);
    }

    /**
     * @return The elements as a JSON array.
     */
    private static ArrayNode toArray(final Collection<?> elements) {
        final ArrayNode array = NODES.arrayNode();
        elements.stream()
                .map(ModelTrees::toValue)
                .forEach(array::add);

        return array;
    }

    /**
     * @return The name of the data that a model refers to as a JSON string.
     */
    private static JsonNode toDataName(final EStructuralFeature data) {
        final String name = data.getName();

        return NODES.stringNode(name);
    }

    /**
     * @return The name of the literal as a JSON string.
     */
    private static JsonNode toLiteralText(final Enumerator literal) {
        final String name = literal.getName();

        return NODES.stringNode(name);
    }

    /**
     * @return The object of a model as JSON: the name of its type ({@link EcoreModels#typeNameOf},
     *   the DL type or {@code <nsURI>#//<class>} for a class of a metamodel) and the values of its
     *   features ({@link ModelFeatures}), keyed by feature name. A contained object is written the
     *   same way (a tree). An array object of a multi-dimensional array is written as the array of
     *   its elements. {@link de.evoal.optimisation.api.statistics.memory.ModelTreeReader} creates the
     *   object of such a tree.
     */
    static JsonNode toModel(final EObject object) {
        if(DynamicArrays.isArray(object)) {
            final List<Object> elements = DynamicArrays.valuesOf(object);

            return toArray(elements);
        }

        final EClass modelClass = object.eClass();
        final ObjectNode valuesNode = NODES.objectNode();
        for(final EStructuralFeature feature : ModelFeatures.of(modelClass)) {
            final String name = feature.getName();
            final Object value = valueOf(object, feature);
            final JsonNode valueNode = toValue(value);
            valuesNode.set(name, valueNode);
        }

        final ObjectNode modelNode = NODES.objectNode();
        final String type = EcoreModels.typeNameOf(modelClass);
        modelNode.put("type", type);
        modelNode.set("values", valuesNode);

        return modelNode;
    }

    /**
     * @return The non-finite value as a JSON string.
     */
    private static JsonNode toNonFiniteText(final double value) {
        final String literal = nonFiniteLiteral(value);

        return NODES.stringNode(literal);
    }

    /**
     * @return The number as a JSON number, or as a string if it is not finite.
     */
    static JsonNode toNumber(final Number number) {
        return switch(number) {
            case Double value when !Double.isFinite(value) -> toNonFiniteText(value);
            case Float value when !Float.isFinite(value) -> toNonFiniteText(value);
            case Double value -> NODES.numberNode(value);
            case Float value -> NODES.numberNode(value);
            case Long value -> NODES.numberNode(value);
            case Integer value -> NODES.numberNode(value);
            case Short value -> NODES.numberNode(value);
            case Byte value -> NODES.numberNode(value);
            default -> throw new IllegalStateException("Unsupported number type " + number.getClass().getName()
                                                       + ".");
        };
    }

    /**
     * @return The value as JSON: numbers (non-finite ones as strings), booleans, strings, enum
     *   literals and data of the problem (its feature) by name, collections as arrays, the objects of a
     *   model as trees (see {@link #toModel}), {@code null} if there is no value.
     */
    static JsonNode toValue(final Object value) {
        return switch(value) {
            case null -> NODES.nullNode();
            case Number number -> toNumber(number);
            case Boolean bool -> NODES.booleanNode(bool);
            case String string -> NODES.stringNode(string);
            case Enumerator literal -> toLiteralText(literal);
            case Collection<?> collection -> toArray(collection);
            case Object[] array -> toArray(array);
            // a feature is an object of EMF itself, but a value of a reference to data
            case EStructuralFeature data -> toDataName(data);
            case EObject object -> toModel(object);
            default -> throw new IllegalStateException("Unsupported value type " + value.getClass().getName()
                                                       + ".");
        };
    }

    /**
     * @return The value of the feature, {@code null} if it has no value. Only an {@code unsettable}
     *   attribute of a metamodel can be unset and still return a value, its default. EMF cannot tell
     *   the unset value of an optional enum attribute of a DL type from the first literal, so it is
     *   written as this literal.
     */
    private static Object valueOf(final EObject object, final EStructuralFeature feature) {
        final boolean canBeUnset = feature.isUnsettable() && !feature.isMany();
        final boolean isUnset = canBeUnset && !object.eIsSet(feature);

        return isUnset ? null : object.eGet(feature);
    }
}
