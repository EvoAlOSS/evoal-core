package de.evoal.optimisation.api.models;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.enterprise.context.ApplicationScoped;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.info.AnnotationSources;
import de.evoal.core.api.ecore.info.ConstraintAnnotations;
import de.evoal.core.api.ecore.models.EcoreModels;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.models.v202704.dynamic.AttributeMapping;
import de.evoal.models.v202704.dynamic.DynamicPackage;

/**
 * Reads the marking of a string attribute whose values name attributes of a type given with the
 *   problem ({@link AttributeNames}), on both routes of a model class:
 * <ul>
 *   <li>an attribute of a DL type carries {@code @AttributeName { 'problem-data' := "inputs"; }}
 *     of the DL module {@code de.evoal.optimisation.core}. It is read from the parsed DL
 *     attribute, which the attribute mapping of the generated attribute refers to,</li>
 *   <li>an attribute of a class of an Ecore metamodel carries the annotation {@link #SOURCE} with
 *     the detail {@link #PROBLEM_DATA}. A source of an earlier version is accepted.</li>
 * </ul>
 * The marking names the attribute of the problem data whose structured data gives the names.
 *   The markings are cached per attribute, so the cache is safe for several threads.
 */
@ApplicationScoped
public class AttributeNameMarks {
    /**
     * The name of the DL annotation type.
     */
    public static final String ANNOTATION = "AttributeName";

    /**
     * The DL module of the annotation type.
     */
    public static final String MODULE = "de.evoal.optimisation.core";

    /**
     * The attribute of the DL annotation type and the detail of the Ecore annotation that name
     *   the attribute of the problem data.
     */
    public static final String PROBLEM_DATA = "problem-data";

    /**
     * The source of the Ecore annotation, with the detail {@link #PROBLEM_DATA}. Core knows it,
     *   so it logs no warning about an unknown source.
     */
    public static final String SOURCE = EcoreModels.ATTRIBUTE_NAME_SOURCE;

    /**
     * The markings read so far, per attribute.
     */
    private final Map<EAttribute, Optional<String>> cache = new ConcurrentHashMap<>();

    /**
     * @return The parsed DL attribute of an attribute of a DL type, empty for every other
     *   feature.
     */
    static Optional<AttributeDefinition> definitionOf(final EStructuralFeature attribute) {
        return attribute.getEAnnotations()
                        .stream()
                        .filter(annotation -> DynamicPackage.eNS_URI.equals(annotation.getSource()))
                        .flatMap(annotation -> annotation.getContents().stream())
                        .filter(AttributeMapping.class::isInstance)
                        .map(AttributeMapping.class::cast)
                        .map(AttributeMapping::getSource)
                        .filter(Objects::nonNull)
                        .findFirst();
    }

    /**
     * @return {@code true} if the attribute is marked.
     * @throws IllegalStateException if the marking is invalid (see {@link #problemDataOf}).
     */
    public boolean isMarked(final @NonNull EAttribute attribute) {
        return problemDataOf(attribute).isPresent();
    }

    /**
     * @return The name of the attribute for a message, e.g. {@code 'variable.input'}.
     */
    static String nameOf(final EStructuralFeature attribute) {
        final String className = attribute.getEContainingClass() == null ? "?"
                                                                          : attribute.getEContainingClass().getName();

        return "'" + className + "." + attribute.getName() + "'";
    }

    /**
     * @param attribute An attribute of a model class.
     * @return The attribute of the problem data that the marking names, empty if the attribute
     *   is not marked.
     * @throws IllegalStateException if the attribute carries several markings with different
     *   attributes, or a marking without or with an empty attribute.
     */
    public Optional<String> problemDataOf(final @NonNull EAttribute attribute) {
        return cache.computeIfAbsent(attribute, AttributeNameMarks::read);
    }

    private static Optional<String> read(final EAttribute attribute) {
        final Optional<AttributeDefinition> definition = definitionOf(attribute);
        if(definition.isPresent()) {
            return readDl(attribute, definition.get());
        }

        return readEcore(attribute);
    }

    private static Optional<String> readDl(final EAttribute attribute, final AttributeDefinition definition) {
        final List<Instance> annotations = ConstraintAnnotations.annotationsOf(definition.getConstraints(), MODULE,
                                                                               ANNOTATION);
        final List<Object> values = annotations.stream()
                                               .map(annotation -> ConstraintAnnotations.valueOf(annotation,
                                                                                                PROBLEM_DATA))
                                               .distinct()
                                               .toList();

        return single(attribute, values, "@" + ANNOTATION);
    }

    private static Optional<String> readEcore(final EAttribute attribute) {
        final Optional<EAnnotation> annotation = AnnotationSources.annotationOf(attribute, SOURCE);
        if(annotation.isEmpty()) {
            return Optional.empty();
        }

        final String value = annotation.get()
                                       .getDetails()
                                       .get(PROBLEM_DATA);
        final List<Object> values = Collections.singletonList(value);

        return single(attribute, values, "the annotation " + SOURCE);
    }

    /**
     * @return The single attribute of the problem data among the values of the markings.
     */
    private static Optional<String> single(final EAttribute attribute, final List<Object> values,
                                           final String marking) {
        if(values.isEmpty()) {
            return Optional.empty();
        }

        final String name = nameOf(attribute);
        if(values.size() > 1) {
            throw new IllegalStateException(name + " has several " + marking + " with different '" + PROBLEM_DATA
                                            + "': " + values + ".");
        }

        final Object value = values.getFirst();
        if(!(value instanceof String problemData) || problemData.isBlank()) {
            throw new IllegalStateException(name + " has " + marking + " without '" + PROBLEM_DATA + "'.");
        }

        return Optional.of(problemData);
    }
}
