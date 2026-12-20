package de.evoal.optimisation.api.models;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.enterprise.context.ApplicationScoped;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.info.AnnotationSources;
import de.evoal.core.api.ecore.info.ConstraintAnnotations;
import de.evoal.core.api.ecore.models.EcoreModels;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.expressions.AttributeReference;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.models.core.utils.FQNProvider;

/**
 * Reads which features of a model refer to data of the problem ({@code @OneOf}) and which numbers stay
 *   within the boundaries of such data ({@code @WithinBoundariesOf}), on both routes of a model class:
 * <ul>
 *   <li>an attribute of a DL type carries the annotation of the DL module
 *     {@code de.evoal.optimisation.core}, e.g. {@code @OneOf { values := 'stl-problem'.signals; }}. It is
 *     read from the parsed DL attribute and never evaluated, since it names an attribute and not a
 *     value,</li>
 *   <li>a feature of a class of an Ecore metamodel carries the annotation {@link #ONE_OF_SOURCE} with the
 *     detail {@link #VALUES}, or {@link #WITHIN_BOUNDARIES_OF_SOURCE} with the detail {@link #FEATURE}.
 *     The detail is {@code <full name of the DL type>.<attribute>} or {@code self.<feature>}. A source of
 *     an earlier version is accepted.</li>
 * </ul>
 * What the annotations name is cached per feature, so the cache is safe for several threads.
 */
@ApplicationScoped
public class DataReferenceMarks {
    /**
     * The attribute of {@code @WithinBoundariesOf} that names the data with the boundaries.
     */
    public static final String FEATURE = "feature";

    /**
     * The DL module of the annotation types.
     */
    public static final String MODULE = AttributeNameMarks.MODULE;

    /**
     * The name of the DL annotation type of a reference to data.
     */
    public static final String ONE_OF = "OneOf";

    /**
     * The source of the Ecore annotation of a reference to data, with the detail {@link #VALUES}.
     */
    public static final String ONE_OF_SOURCE = EcoreModels.ONE_OF_SOURCE;

    /**
     * The attribute of {@code @OneOf} that names the list of the data.
     */
    public static final String VALUES = "values";

    /**
     * The name of the DL annotation type of a number within the boundaries of data.
     */
    public static final String WITHIN_BOUNDARIES_OF = "WithinBoundariesOf";

    /**
     * The source of the Ecore annotation of a number within the boundaries of data, with the detail
     *   {@link #FEATURE}.
     */
    public static final String WITHIN_BOUNDARIES_OF_SOURCE = EcoreModels.WITHIN_BOUNDARIES_OF_SOURCE;

    private static final String OWN = "self.";

    /**
     * What {@code @WithinBoundariesOf} names, per feature.
     */
    private final Map<EStructuralFeature, Optional<Target>> boundaries = new ConcurrentHashMap<>();

    /**
     * What {@code @OneOf} names, per feature.
     */
    private final Map<EStructuralFeature, Optional<Target>> lists = new ConcurrentHashMap<>();

    /**
     * @param feature A feature of a model class.
     * @return The attribute that gives the data whose boundaries the feature keeps, empty without
     *   {@code @WithinBoundariesOf}.
     * @throws IllegalStateException if the annotation names nothing.
     */
    public Optional<Target> boundariesOf(final @NonNull EStructuralFeature feature) {
        return boundaries.computeIfAbsent(feature, DataReferenceMarks::readBoundaries);
    }

    /**
     * @param feature A feature of a model class.
     * @return The attribute of the problem data that lists the data the feature can refer to, empty without
     *   {@code @OneOf}.
     * @throws IllegalStateException if the annotation names nothing.
     */
    public Optional<Target> listOf(final @NonNull EStructuralFeature feature) {
        return lists.computeIfAbsent(feature, DataReferenceMarks::readList);
    }

    /**
     * @param annotation The name of the DL annotation type.
     * @param source The source of the Ecore annotation.
     * @param detail The attribute or the detail of the annotation.
     * @return What the annotation of the feature names.
     */
    private static Optional<Target> read(final EStructuralFeature feature, final String annotation,
                                         final String source, final String detail) {
        final Optional<AttributeDefinition> definition = AttributeNameMarks.definitionOf(feature);
        if(definition.isPresent()) {
            final AttributeDefinition attribute = definition.get();

            return readDl(attribute, annotation, detail);
        }

        return readEcore(feature, source, detail);
    }

    private static Optional<Target> readBoundaries(final EStructuralFeature feature) {
        return read(feature, WITHIN_BOUNDARIES_OF, WITHIN_BOUNDARIES_OF_SOURCE, FEATURE);
    }

    private static Optional<Target> readDl(final AttributeDefinition attribute, final String annotation,
                                           final String detail) {
        final List<Instance> constraints = attribute.getConstraints();
        final List<Instance> annotations = ConstraintAnnotations.annotationsOf(constraints, MODULE, annotation);
        if(annotations.isEmpty()) {
            return Optional.empty();
        }

        final Instance first = annotations.getFirst();
        final String message = "'" + detail + "' of @" + annotation + " of the attribute '" + attribute.getName()
                               + "' names no attribute.";
        final Target target = ConstraintAnnotations.expressionOf(first, detail)
                                                   .flatMap(DataReferenceMarks::toTarget)
                                                   .orElseThrow(() -> new IllegalStateException(message));

        return Optional.of(target);
    }

    private static Optional<Target> readEcore(final EStructuralFeature feature, final String source,
                                              final String detail) {
        final Optional<EAnnotation> annotation = AnnotationSources.annotationOf(feature, source);
        if(annotation.isEmpty()) {
            return Optional.empty();
        }

        final String value = annotation.get()
                                       .getDetails()
                                       .get(detail);
        final String text = value == null ? "" : value.trim();
        if(text.isEmpty() || OWN.equals(text)) {
            final String name = AttributeNameMarks.nameOf(feature);

            throw new IllegalStateException(name + " has the annotation " + source + " without '" + detail + "'.");
        }

        final boolean isOwn = text.startsWith(OWN);
        final int startOfName = isOwn ? OWN.length() : 0;
        final String named = text.substring(startOfName);

        return Optional.of(new Target(isOwn, named));
    }

    private static Optional<Target> readList(final EStructuralFeature feature) {
        return read(feature, ONE_OF, ONE_OF_SOURCE, VALUES);
    }

    /**
     * @return The attribute that the expression names, empty for an expression of another kind.
     */
    private static Optional<Target> toTarget(final Expression expression) {
        if(expression instanceof AttributeReference reference && reference.getTarget() == null) {
            final String name = reference.getAttribute()
                                         .getName();

            return Optional.of(new Target(true, name));
        }

        if(expression instanceof ValueDefinitionReference reference
           && reference.getDefinition() instanceof AttributeDefinition attribute
           && attribute.eContainer() instanceof ClassDefinition type) {
            final String typeName = new FQNProvider().get(type);
            final String name = typeName + "." + attribute.getName();

            return Optional.of(new Target(false, name));
        }

        return Optional.empty();
    }

    /**
     * The attribute that an annotation names.
     *
     * @param isOwn Whether it is a feature of the same object ({@code self.signal}), otherwise an attribute
     *   of the data of the problem.
     * @param name The name of the feature, or the full name of the DL type and the name of its attribute,
     *   e.g. {@code de.example.stl.stl-problem.signals}.
     */
    public record Target(boolean isOwn, @NonNull String name) {
        @Override
        public String toString() {
            return isOwn ? OWN + name : name;
        }
    }
}
