package de.evoal.optimisation.main.statistics.memory;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.function.BiFunction;

import lombok.NonNull;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.languages.ExpressionText;
import de.evoal.languages.v202704.base.definitions.Definition;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.models.core.utils.FQNProvider;

/**
 * Converts a configuration (an instance of a DL type, e.g., an algorithm, a target distance
 *   or a fitness step) into JSON: {@code {"type": <fully qualified DL type>, "attributes":
 *   {...}}}. All attributes of the type are written in their order, with their default
 *   values applied.
 * <p>
 * Values: numbers (non-finite ones as strings), booleans, strings, enum literals by name,
 *   arrays, nested instances as configurations, data by its name, expressions as their
 *   source text, unset optional attributes as {@code null} (arrays as empty arrays). Other
 *   values are written as their {@code toString()}.
 */
public class ConfigurationJson {
    /**
     * Creates the JSON nodes.
     */
    private static final JsonNodeFactory NODES = JsonNodeFactory.instance;

    /**
     * Reads the value of an attribute of a configuration.
     */
    private final BiFunction<EObject, EStructuralFeature, Object> reader;

    /**
     * @param reader Reads the value of an attribute of a configuration, e.g., with its
     *   default value applied.
     */
    public ConfigurationJson(final @NonNull BiFunction<EObject, EStructuralFeature, Object> reader) {
        this.reader = reader;
    }

    /**
     * @param evaluator Reads the attribute values with their defaults applied.
     * @return A converter that reads the attributes like the components do. An unset optional
     *   attribute is read as {@code null}.
     */
    public static ConfigurationJson of(final @NonNull AttributeEvaluator evaluator) {
        return new ConfigurationJson((configuration, attribute) -> readAttribute(evaluator, configuration, attribute));
    }

    /**
     * Adds the value of an attribute of the configuration to the attributes node.
     */
    private void putAttribute(final ObjectNode attributes,
                              final EObject configuration,
                              final EStructuralFeature attribute) {
        final String name = attribute.getName();
        final Object value = reader.apply(configuration, attribute);
        final JsonNode valueNode = toValue(value);
        attributes.set(name, valueNode);
    }

    /**
     * @param evaluator Reads the attribute values with their defaults applied.
     * @param configuration A configuration.
     * @param attribute One of its attributes.
     * @return The value of the attribute as the components read it, with its default value
     *   applied, {@code null} for an unset optional attribute.
     */
    public static Object readAttribute(final @NonNull AttributeEvaluator evaluator,
                                       final @NonNull EObject configuration,
                                       final @NonNull EStructuralFeature attribute) {
        return evaluator.readAttribute(configuration, attribute);
    }

    private ArrayNode toArray(final Collection<?> elements) {
        final ArrayNode array = NODES.arrayNode();
        elements.stream()
                .map(this::toValue)
                .forEach(array::add);

        return array;
    }

    /**
     * @return The elements of the array as a JSON array.
     */
    private ArrayNode toArray(final double[] array) {
        final List<Double> elements = Arrays.stream(array)
                                            .boxed()
                                            .toList();

        return toArray(elements);
    }

    /**
     * @return The elements of the array as a JSON array.
     */
    private ArrayNode toArray(final int[] array) {
        final List<Integer> elements = Arrays.stream(array)
                                             .boxed()
                                             .toList();

        return toArray(elements);
    }

    /**
     * @return The elements of the array as a JSON array.
     */
    private ArrayNode toArray(final long[] array) {
        final List<Long> elements = Arrays.stream(array)
                                          .boxed()
                                          .toList();

        return toArray(elements);
    }

    /**
     * @return The elements of the array as a JSON array.
     */
    private ArrayNode toArray(final Object[] array) {
        final List<Object> elements = Arrays.asList(array);

        return toArray(elements);
    }

    /**
     * @param configuration The configuration.
     * @return The type and the attribute values of the configuration.
     */
    public ObjectNode toConfiguration(final @NonNull EObject configuration) {
        final ObjectNode configurationNode = NODES.objectNode();
        final String type = new FQNProvider().get(configuration);
        configurationNode.put("type", type);

        final ObjectNode attributes = configurationNode.putObject("attributes");
        configuration.eClass()
                     .getEAllStructuralFeatures()
                     .forEach(attribute -> putAttribute(attributes, configuration, attribute));

        return configurationNode;
    }

    /**
     * @return The text of the expression as a JSON string.
     */
    private static JsonNode toExpressionText(final Expression expression) {
        final String text = ExpressionText.of(expression);

        return toText(text);
    }

    /**
     * @return The name of the definition as a JSON string.
     */
    private static JsonNode toNameText(final Definition definition) {
        final String name = definition.getName();

        return toText(name);
    }

    /**
     * @return The name of the feature as a JSON string.
     */
    private static JsonNode toNameText(final EStructuralFeature feature) {
        final String name = feature.getName();

        return toText(name);
    }

    /**
     * @return The name of the literal as a JSON string.
     */
    private static JsonNode toNameText(final Enumerator literal) {
        final String name = literal.getName();

        return toText(name);
    }

    /**
     * @return The text of the value as a JSON string.
     */
    private static JsonNode toObjectText(final Object value) {
        final String text = value.toString();

        return toText(text);
    }

    /**
     * @return The text as a JSON string.
     */
    private static JsonNode toText(final String text) {
        return NODES.stringNode(text);
    }

    private JsonNode toValue(final Object value) {
        return switch(value) {
            case null -> NODES.nullNode();
            case Number number -> MemoryModelJson.toNumber(number);
            case Boolean bool -> NODES.booleanNode(bool);
            case String string -> NODES.stringNode(string);
            case Enumerator literal -> toNameText(literal);
            case Definition definition -> toNameText(definition);
            case EStructuralFeature feature -> toNameText(feature);
            case Expression expression -> toExpressionText(expression);
            case EObject configuration -> toConfiguration(configuration);
            case Collection<?> collection -> toArray(collection);
            case Object[] array -> toArray(array);
            case double[] array -> toArray(array);
            case int[] array -> toArray(array);
            case long[] array -> toArray(array);
            default -> toObjectText(value);
        };
    }
}
