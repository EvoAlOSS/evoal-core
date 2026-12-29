package de.evoal.optimisation.main.fitness;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.ecore.info.FeatureScales;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.languages.interpreter.numeric.ArithmeticNumberOperations;
import de.evoal.languages.interpreter.numeric.NumericConversions;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.definitions.EnumLiteralDefinition;
import de.evoal.languages.v202704.base.definitions.ScaleType;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.models.v202704.optimisation.execution.impl.OptimisationFunctionImpl;

/**
 * The distance of a candidate to a target in the search space (DL type
 *   {@code 'search-space-distance'}): every {@code mapping} writes the absolute difference
 *   between the {@code target} value of its {@code input} and the value of the candidate into
 *   its {@code output}. The difference of two literals is that of their positions in an ordinal
 *   enum, and 0 or 1 in a nominal one (the overlap metric of HEOM, Wilson and Martinez 1997). The
 *   difference of two booleans is 0 or 1 as well.
 */
@Dependent
@Named("de.evoal.optimisation.core.search-space-distance")
public class SearchSpaceDistanceFitness extends OptimisationFunctionImpl {
    @Inject
    private EAnnotationHelper annotations;

    @Inject
    private AttributeHelper attributes;

    /**
     * The output of every mapped input, set in {@link #init} and only read afterwards.
     */
    private Map<EStructuralFeature, EStructuralFeature> mappings = Map.of();

    @Inject @Named("optimisation-space")
    private Space optimisationSpace;

    @Inject @Named("search-space")
    private Space searchSpace;

    /**
     * The target value of every data of the target, set in {@link #init} and only read
     *   afterwards.
     */
    private Map<EStructuralFeature, Object> targetValues = Map.of();

    /**
     * @return The feature of the data in the given space, the data being the value of the
     *   attribute of the entry.
     */
    private EStructuralFeature dataOf(final Map<DataDescription, EStructuralFeature> space,
                                      final EObject entry,
                                      final String attribute) {
        final EStructuralFeature data = attributes.lookup(entry, attribute);

        return inSpace(space, data);
    }

    /**
     * @return The distance of the two values of the input.
     */
    private static Number distance(final EStructuralFeature input, final Object target, final Object actual) {
        final EClassifier type = input.getEType();
        final boolean isNominalEnum = type instanceof EEnum && FeatureScales.scaleOf(input) == ScaleType.NOMINAL;
        if(isNominalEnum || EClassifierHelper.isBoolean(type)) {
            return target.equals(actual) ? 0 : 1;
        }

        final Number targetNumber = EClassifierHelper.toNumber(target);
        final Number actualNumber = EClassifierHelper.toNumber(actual);
        final Number difference = ArithmeticNumberOperations.minus(targetNumber, actualNumber);

        return ArithmeticNumberOperations.abs(difference);
    }

    @Override
    public TypedEObject evaluate(final TypedEObject properties) {
        final TypedEObject result = optimisationSpace.newEObject();

        for(final Map.Entry<EStructuralFeature, EStructuralFeature> mapping : mappings.entrySet()) {
            final EStructuralFeature input = mapping.getKey();
            final Object targetValue = targetValues.get(input);
            final Object actualValue = properties.eGet(input);
            final Number distance = distance(input, targetValue, actualValue);
            final EStructuralFeature output = mapping.getValue();
            final Object value = NumericConversions.toType(distance, output.getEType());

            result.eSet(output, value);
        }

        return result;
    }

    /**
     * Reads the target and the mappings.
     *
     * @throws InitializationException if the target or the mappings name a data more than
     *   once, if a mapped input has no target value, or if a target value does not fit its data.
     */
    @Override
    public OptimisationFunction init(final EObject config) throws InitializationException {
        final Map<DataDescription, EStructuralFeature> sourceMapping = annotations.featuresOf(searchSpace);
        final Map<DataDescription, EStructuralFeature> targetMapping = annotations.featuresOf(optimisationSpace);

        final List<EObject> target = attributes.lookup(config, "target");
        final List<EObject> mapping = attributes.lookup(config, "mapping");

        requireUniqueNames(target, "var", "target");
        requireUniqueNames(mapping, "input", "mapping");
        requireUniqueNames(mapping, "output", "mapping");

        final Map<EStructuralFeature, Object> values = toValueMap(sourceMapping, target);
        final Map<EStructuralFeature, EStructuralFeature> configuredMappings =
                toMappingMap(sourceMapping, targetMapping, mapping);
        requireTargetOfEveryInput(configuredMappings, values);

        targetValues = Map.copyOf(values);
        mappings = Map.copyOf(configuredMappings);

        return this;
    }

    /**
     * Maps the feature of a {@code data} attribute to the feature of the same data in the
     *   given space (the configured feature may belong to a different space class).
     */
    private EStructuralFeature inSpace(final Map<DataDescription, EStructuralFeature> space,
                                       final EStructuralFeature feature) {
        return annotations.dataDescriptionOf(feature)
                          .map(space::get)
                          .orElseThrow(() -> new IllegalStateException("Data '" + feature.getName()
                                                                       + "' is not part of the space."));
    }

    /**
     * @return Whether the value is a number that {@link NumericConversions} converts to the numeric
     *   type, e.g. 1.0 but not 1.5 for {@code int}.
     */
    private static boolean isConvertible(final EClassifier type, final Object value) {
        if(!(value instanceof Number)) {
            return false;
        }

        try {
            NumericConversions.toType(value, type);

            return true;
        } catch(final IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * {@inheritDoc}
     * <p>
     * The target and the mappings are read in {@link #init} and only read by {@link #evaluate}.
     */
    @Override
    public boolean isThreadSafe() {
        return true;
    }

    /**
     * @return The name of the data that is the value of the attribute of the entry.
     */
    private String nameOf(final EObject entry, final String attribute) {
        final EStructuralFeature data = attributes.lookup(entry, attribute);

        return data.getName();
    }

    /**
     * @param fits Whether the value is the expected one.
     * @param expected What the value has to be, for the message.
     * @throws IllegalArgumentException if the value does not fit. The message names the value and
     *   its type, e.g. {@code 'true' (String)}.
     */
    private static void requireFit(final boolean fits, final String expected, final Object value) {
        if(fits) {
            return;
        }

        final String description = EClassifierHelper.describe(value);
        final String type = typeOf(value);
        throw new IllegalArgumentException("Expected " + expected + " but got '" + description + "' (" + type + ").");
    }

    /**
     * @throws InitializationException if a mapped input has no value in the target.
     */
    private static void requireTargetOfEveryInput(final Map<EStructuralFeature, EStructuralFeature> mappings,
                                                  final Map<EStructuralFeature, Object> values)
            throws InitializationException {
        final String inputsWithoutTarget = mappings.keySet()
                                                   .stream()
                                                   .filter(input -> !values.containsKey(input))
                                                   .map(EStructuralFeature::getName)
                                                   .sorted()
                                                   .map(name -> "'" + name + "'")
                                                   .collect(Collectors.joining(", "));

        if(!inputsWithoutTarget.isEmpty()) {
            throw new InitializationException("The 'mapping' of 'search-space-distance' maps the data "
                                              + inputsWithoutTarget + ", but its 'target' has no value for it.");
        }
    }

    /**
     * @param entries The entries of a list of the configuration.
     * @param attribute The attribute of an entry that names a data.
     * @param list The name of the list, for the message.
     * @throws InitializationException if two entries name the same data.
     */
    private void requireUniqueNames(final List<EObject> entries, final String attribute, final String list)
            throws InitializationException {
        final List<String> names = entries.stream()
                                          .map(entry -> nameOf(entry, attribute))
                                          .toList();
        final String duplicates = names.stream()
                                       .filter(name -> Collections.frequency(names, name) > 1)
                                       .distinct()
                                       .sorted()
                                       .map(name -> "'" + name + "'")
                                       .collect(Collectors.joining(", "));

        if(!duplicates.isEmpty()) {
            throw new InitializationException("The '" + list + "' of 'search-space-distance' names the data "
                                              + duplicates + " more than once as '" + attribute + "'.");
        }
    }

    /**
     * @return The target value of the entry, the literal of the feature for an enum.
     * @throws InitializationException if the value does not fit the data.
     */
    private Object targetValueOf(final EStructuralFeature feature, final EObject entry)
            throws InitializationException {
        final Object value = attributes.lookup(entry, "val");
        final EClassifier type = feature.getEType();

        try {
            return toTargetValue(type, value);
        } catch(final IllegalArgumentException e) {
            throw new InitializationException("The 'target' of 'search-space-distance' has an invalid value for the"
                                              + " data '" + feature.getName() + "': " + e.getMessage(), e);
        }
    }

    private Map<EStructuralFeature, EStructuralFeature> toMappingMap(
            final Map<DataDescription, EStructuralFeature> sources,
            final Map<DataDescription, EStructuralFeature> targets,
            final List<EObject> array) {
        return array.stream()
                    .collect(Collectors.toMap(entry -> dataOf(sources, entry, "input"),
                                              entry -> dataOf(targets, entry, "output")));
    }

    /**
     * @return The value, the literal of the type for an enum. A number keeps its own type.
     * @throws IllegalArgumentException if the value is no literal of an enum, no boolean for a
     *   boolean, no number for a real, or no whole number in the range of {@code int} for an
     *   integer. {@code evoal-lang} rejects such a value before the run as well.
     */
    private static Object toTargetValue(final EClassifier type, final Object value) {
        if(type instanceof EEnum eEnum) {
            return EClassifierHelper.toLiteral(eEnum, value);
        }

        if(EClassifierHelper.isBoolean(type)) {
            requireFit(value instanceof Boolean, "a boolean", value);
        } else if(EClassifierHelper.isReal(type)) {
            final boolean isNumber = isConvertible(type, value);
            requireFit(isNumber, "a number", value);
        } else if(EClassifierHelper.isLongOrShorter(type)) {
            final boolean isWholeNumber = isConvertible(type, value);
            requireFit(isWholeNumber, "a whole number in the range of a Java int", value);
        }

        return value;
    }

    private Map<EStructuralFeature, Object> toValueMap(final Map<DataDescription, EStructuralFeature> sources,
                                                       final List<EObject> array) throws InitializationException {
        final Map<EStructuralFeature, Object> values = new HashMap<>();
        for(final EObject entry : array) {
            final EStructuralFeature feature = dataOf(sources, entry, "var");
            final Object value = targetValueOf(feature, entry);
            values.put(feature, value);
        }

        return values;
    }

    /**
     * @return The type of the value for a message, e.g. {@code String}.
     */
    private static String typeOf(final Object value) {
        if(value instanceof EnumLiteralDefinition) {
            return "enum literal";
        }

        return value == null ? "null" : value.getClass().getSimpleName();
    }
}
