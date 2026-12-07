package de.evoal.optimisation.main.fitness;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.languages.model.base.definitions.DataDescription;
import de.evoal.languages.model.interpreter.numeric.ArithmeticNumberOperations;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.models.v202704.optimisation.execution.impl.OptimisationFunctionImpl;

/**
 * The distance of a candidate to a target in the search space (DL type
 *   {@code 'search-space-distance'}): every {@code mapping} writes the absolute difference
 *   between the {@code target} value of its {@code input} and the value of the candidate into
 *   its {@code output}.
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
    private Map<EStructuralFeature, Number> targetValues = Map.of();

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

    @Override
    public TypedEObject evaluate(final TypedEObject properties) {
        final TypedEObject result = optimisationSpace.newEObject();

        for(final Map.Entry<EStructuralFeature, EStructuralFeature> mapping : mappings.entrySet()) {
            final EStructuralFeature input = mapping.getKey();
            final Number targetValue = targetValues.get(input);
            final Number actualValue = properties.eGetAsNumber(input);
            final Number difference = ArithmeticNumberOperations.minus(targetValue, actualValue);
            final Number distance = ArithmeticNumberOperations.abs(difference);
            final EStructuralFeature output = mapping.getValue();

            result.eSet(output, distance);
        }

        return result;
    }

    /**
     * Reads the target and the mappings.
     *
     * @throws InitializationException if the target or the mappings name a data more than
     *   once, or if a mapped input has no target value.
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

        final Map<EStructuralFeature, Number> values = toValueMap(sourceMapping, target);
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
     * @throws InitializationException if a mapped input has no value in the target.
     */
    private static void requireTargetOfEveryInput(final Map<EStructuralFeature, EStructuralFeature> mappings,
                                                  final Map<EStructuralFeature, Number> values)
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

    private Map<EStructuralFeature, EStructuralFeature> toMappingMap(
            final Map<DataDescription, EStructuralFeature> sources,
            final Map<DataDescription, EStructuralFeature> targets,
            final List<EObject> array) {
        return array.stream()
                    .collect(Collectors.toMap(entry -> dataOf(sources, entry, "input"),
                                              entry -> dataOf(targets, entry, "output")));
    }

    private Map<EStructuralFeature, Number> toValueMap(final Map<DataDescription, EStructuralFeature> sources,
                                                       final List<EObject> array) {
        return array.stream()
                    .collect(Collectors.toMap(entry -> dataOf(sources, entry, "var"),
                                              entry -> attributes.<Number>lookup(entry, "val")));
    }
}
