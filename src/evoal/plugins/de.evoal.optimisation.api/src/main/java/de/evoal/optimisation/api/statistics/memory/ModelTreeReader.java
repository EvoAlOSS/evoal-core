package de.evoal.optimisation.api.statistics.memory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import lombok.NonNull;

import tools.jackson.databind.JsonNode;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.core.api.dynamic.DynamicArrays;
import de.evoal.core.api.ecore.io.JsonValues;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.core.api.ecore.models.EcoreModels;

import de.evoal.optimisation.api.builder.ModelFeatures;
import de.evoal.optimisation.api.builder.ModelTypeSource;

/**
 * Creates the models of structured data from their trees {@code {type, values}} in the JSON of the
 *   memory model, the counterpart of the class {@code ModelTrees} of the writer.
 * <ul>
 *   <li>{@code type} selects the class of an object among the concrete subtypes of the type of the
 *     data or of the containing attribute ({@link ModelTypeSource#concreteSubtypesOf}). Only the
 *     types of loaded modules are known.</li>
 *   <li>Every value is read as the type of its attribute ({@link JsonValues}): numbers with
 *     {@code "NaN"}, {@code "Infinity"} and {@code "-Infinity"}, booleans, strings, enum literals
 *     by name, arrays, also of several dimensions ({@link DynamicArrays}), references to data of the
 *     problem by the name of the data ({@link ReferencedData}), and contained objects.</li>
 *   <li>{@code null} leaves an attribute unset.</li>
 *   <li>The tree has to hold exactly the attributes of its class ({@link ModelFeatures}).
 *     Otherwise, the type changed after the run.</li>
 * </ul>
 * Every problem is an {@link IllegalArgumentException} whose message starts with the path of the
 *   value in the model, e.g. {@code f.operands[1].threshold}.
 */
public final class ModelTreeReader {
    /**
     * The data that the models refer to.
     */
    private final ReferencedData data;

    /**
     * The concrete classes by their type names that an attribute of a class can hold.
     */
    private final Map<EClass, Map<String, EClass>> subtypes = new HashMap<>();

    /**
     * Answers which concrete classes an attribute can hold.
     */
    private final ModelTypeSource types;

    /**
     * @param types Answers which concrete classes an attribute can hold.
     */
    public ModelTreeReader(final @NonNull ModelTypeSource types) {
        this(types, ReferencedData.NONE);
    }

    /**
     * @param types Answers which concrete classes an attribute can hold.
     * @param data The data that the models can refer to.
     */
    public ModelTreeReader(final @NonNull ModelTypeSource types, final @NonNull ReferencedData data) {
        this.types = types;
        this.data = data;
    }

    /**
     * Selects the class of an object among the concrete subtypes of the type of its attribute.
     *
     * @throws IllegalArgumentException if no concrete subtype has the name.
     */
    private EClass classOf(final EClass type, final String name, final String path) {
        final Map<String, EClass> candidates = subtypes.computeIfAbsent(type, this::subtypesByName);
        final EClass modelClass = candidates.get(name);
        if(modelClass == null) {
            final String expected = EcoreModels.typeNameOf(type);
            throw problem(path, "the type '" + name + "' is no known concrete type of '" + expected + "', the known "
                                + "ones are " + candidates.keySet() + ". Only the types of loaded modules are known, "
                                + "so usually the import of the DL module of the type is missing");
        }

        return modelClass;
    }

    private static boolean isSupported(final EClassifier type) {
        return EClassifierHelper.isNumeric(type)
            || EClassifierHelper.isBoolean(type)
            || EClassifierHelper.isString(type)
            || type instanceof EEnum;
    }

    /**
     * @return The kind of the node for a message, e.g. {@code array}. A model can be too large for one.
     */
    private static String kindOf(final JsonNode node) {
        return node.getNodeType()
                   .name()
                   .toLowerCase(Locale.ROOT);
    }

    private static IllegalArgumentException problem(final String path, final String reason) {
        return new IllegalArgumentException(path + ": " + reason + ".");
    }

    /**
     * Creates the model of a tree.
     *
     * @param tree The tree.
     * @param type The type of the structured data, the root is of one of its concrete subtypes.
     * @param path The path of the root in the messages, e.g. the name of the data.
     * @return The root of the model.
     * @throws IllegalArgumentException if the tree is no model of the type.
     */
    public EObject read(final @NonNull JsonNode tree, final @NonNull EClass type, final @NonNull String path) {
        final JsonNode typeNode = tree.get("type");
        final JsonNode values = tree.get("values");
        final boolean hasType = typeNode != null && typeNode.isString();
        final boolean hasValues = values != null && values.isObject();
        if(!hasType || !hasValues) {
            throw problem(path, "an object with 'type' and 'values' is expected");
        }

        final String typeName = typeNode.stringValue();
        final EClass modelClass = classOf(type, typeName, path);
        final List<EStructuralFeature> features = ModelFeatures.of(modelClass);
        requireKnownAttributes(values, features, typeName, path);

        final EObject object = EcoreUtil.create(modelClass);
        for(final EStructuralFeature feature : features) {
            final String name = feature.getName();
            final JsonNode value = values.get(name);
            if(value == null) {
                throw problem(path, "the attribute '" + name + "' of '" + typeName + "' is missing, so the type "
                                    + "changed after the run");
            }

            final String valuePath = path + "." + name;
            readFeature(object, feature, value, valuePath);
        }

        return object;
    }

    /**
     * Creates an object of a multi-dimensional array, whose elements are the next dimension.
     */
    private EObject readArray(final EClass arrayClass, final JsonNode node, final String path) {
        final EObject array = EcoreUtil.create(arrayClass);
        final EStructuralFeature elements = DynamicArrays.valuesFeature(arrayClass);
        readFeature(array, elements, node, path);

        return array;
    }

    /**
     * @return The data whose name is the value.
     */
    private EStructuralFeature readData(final JsonNode node, final String path) {
        if(!node.isString()) {
            final String kind = kindOf(node);

            throw problem(path, "the name of data is expected, but the value is of the kind " + kind);
        }

        final String name = node.stringValue();
        try {
            return data.featureOf(name);
        } catch(final IllegalArgumentException e) {
            final String reason = e.getMessage();

            throw problem(path, reason);
        }
    }

    private List<Object> readElements(final EStructuralFeature feature, final JsonNode node, final String path) {
        if(!node.isArray()) {
            throw problem(path, "an array is expected, but the value is of the kind " + kindOf(node));
        }

        final List<Object> elements = new ArrayList<>();
        for(int i = 0; i < node.size(); i++) {
            final JsonNode elementNode = node.get(i);
            final String elementPath = path + "[" + i + "]";
            final Object element = readValue(feature, elementNode, elementPath);
            elements.add(element);
        }

        return elements;
    }

    /**
     * Sets the value of the attribute, unless the tree has none.
     */
    private void readFeature(final EObject object, final EStructuralFeature feature, final JsonNode node,
                             final String path) {
        if(node.isNull()) {
            return;
        }

        final Object value = feature.isMany() ? readElements(feature, node, path) : readValue(feature, node, path);
        object.eSet(feature, value);
    }

    /**
     * Reads a plain value as the type.
     *
     * @param type The type of the feature that gets the value.
     * @param node The value.
     * @param path The path of the value in the messages.
     * @return The value, an enum value as the instance of its literal.
     * @throws IllegalArgumentException if the node is no value of the type.
     */
    static Object readPlainValue(final EClassifier type, final JsonNode node, final String path) {
        if(!isSupported(type)) {
            throw problem(path, "values of the type " + type.getName() + " cannot be read");
        }

        final Object plainValue;
        if(node.isNumber()) {
            plainValue = node.numberValue();
        } else if(node.isBoolean()) {
            plainValue = node.booleanValue();
        } else if(node.isString()) {
            plainValue = node.stringValue();
        } else {
            throw problem(path, "a single value is expected, but the value is of the kind " + kindOf(node));
        }

        final Object value;
        try {
            value = JsonValues.convert(type, plainValue);
        } catch(final IllegalArgumentException e) {
            final String reason = e.getMessage();
            throw new IllegalArgumentException(path + ": cannot read the value " + node + ": " + reason
                                               + (reason.endsWith(".") ? "" : "."), e);
        }

        return value instanceof EEnumLiteral literal ? literal.getInstance() : value;
    }

    private Object readValue(final EStructuralFeature feature, final JsonNode node, final String path) {
        if(ModelFeatures.isData(feature)) {
            return readData(node, path);
        }

        if(!(feature instanceof EReference reference)) {
            final EClassifier type = feature.getEType();

            return readPlainValue(type, node, path);
        }

        if(!reference.isContainment()) {
            throw problem(path, "the attribute is a reference to another object, which the memory model cannot hold");
        }

        final EClass type = reference.getEReferenceType();

        return DynamicArrays.isArrayClass(type) ? readArray(type, node, path) : read(node, type, path);
    }

    /**
     * @throws IllegalArgumentException if the tree has an attribute that the class does not have.
     */
    private static void requireKnownAttributes(final JsonNode values, final List<EStructuralFeature> features,
                                               final String typeName, final String path) {
        final Set<String> known = features.stream()
                                          .map(EStructuralFeature::getName)
                                          .collect(Collectors.toSet());
        for(final String name : values.propertyNames()) {
            if(!known.contains(name)) {
                throw problem(path, "the type '" + typeName + "' has no attribute '" + name + "', so it changed after "
                                    + "the run");
            }
        }
    }

    private Map<String, EClass> subtypesByName(final EClass type) {
        final Map<String, EClass> byName = new LinkedHashMap<>();
        for(final EClass subtype : types.concreteSubtypesOf(type)) {
            final String name = EcoreModels.typeNameOf(subtype);
            byName.put(name, subtype);
        }

        return byName;
    }
}
