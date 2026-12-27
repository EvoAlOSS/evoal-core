package de.evoal.core.api.utils;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.languages.AttributeEvaluator;

/**
 * Helper component for doing attribute lookups. It is a slightly advanced version of
 *   {@link de.evoal.core.api.languages.AttributeEvaluator}.
 */
@ApplicationScoped
@Slf4j
public class AttributeHelper {
    /**
     * We need the attribute evaluator for the actual attribute lookup
     */
    @Inject
    private AttributeEvaluator evaluator;

    /**
     * Looks up the attribute reachable by following the given path. The instance is an object
     *   of the runtime model, e.g. the configuration of the optimisation or a component's
     *   configuration: each step follows the feature of that name of the object's class. A
     *   parsed module is no runtime object and has no such features.
     *
     * @param instance The instance to use.
     * @param path A attribute path, such as "name" or "attribute1.name".
     * @return The found value or the default value if no value is present, {@code null} for an
     *   optional feature without value and without default, which is logged as a warning.
     *
     * @param <T> The type of the target value.
     */
    public <T> T lookup(final EObject instance, final String path) {
        return lookup(instance, path, Absence.WARN);
    }

    private <T> T lookup(final EObject instance, final String path, final Absence absence) {
        requirePathIsNotNull(path);

        if(path.isEmpty()) {
            return (T)instance;
        }

        final List<String> parts = Arrays.asList(path.split("\\."));

        return lookup(instance, parts, absence);
    }

    private <T> T lookup(final EObject instance, final List<String> path, final Absence absence) {
        log.debug("Looking up '{}':", path);

        requirePathIsNotNull(path);

        if(path.isEmpty()) {
            return (T)instance;
        }

        Object current = instance;

        for(final String part : path) {
            if(current == null) {
                throw new IllegalStateException("The part '" + part + "' of the path " + path + " follows no value.");
            }
            if(!(current instanceof EObject currentAsEObject)) {
                throw new IllegalStateException("The part '" + part + "' of the path " + path
                                                + " follows the value '" + current
                                                + "', which is no configuration.");
            }

            if("name".equals(part)) {
                current = currentAsEObject.eClass().getName();
            } else {
                current = valueOf(currentAsEObject, part, path, absence);
            }
        }

        log.debug("Mapping '{}' to '{}'.", path, current);
        return (T) current;
    }

    /**
     * Looks up the attribute reachable by following the given path, as {@link #lookup} does, but
     *   for an optional attribute that a configuration may leave out, e.g. an optional number
     *   whose absence the component handles itself.
     *
     * @param instance The instance to use.
     * @param path A attribute path, such as "name" or "attribute1.name".
     * @return The found value, the default value if no value is present, or {@code null} without
     *   a warning for an optional attribute without value and without default. An optional
     *   attribute with a default gives its default.
     *
     * @param <T> The type of the target value.
     */
    public <T> T lookupOptional(final EObject instance, final String path) {
        return lookup(instance, path, Absence.NULL);
    }

    /**
     * Looks up the attribute reachable by following the given path, as {@link #lookup} does, but
     *   for a value that has to be there, e.g. a value that is injected into a primitive field or
     *   that a component cannot do without.
     *
     * @param instance The instance to use.
     * @param path A attribute path, such as "name" or "attribute1.name".
     * @return The found value or the default value if no value is present.
     * @throws IllegalStateException if an attribute of the path has no value, also an optional one
     *   without default, with the attribute and the type of its configuration in the message.
     *
     * @param <T> The type of the target value.
     */
    public <T> T lookupRequired(final EObject instance, final String path) {
        return lookup(instance, path, Absence.FAIL);
    }

    private void requirePathIsNotNull(final Object path) {
        if(path == null) {
            throw new IllegalArgumentException("Path is not allowed to be null");
        }
    }

    /**
     * @return The value of the attribute {@code part} of the configuration, read as
     *   {@link AttributeEvaluator#readAttribute} does: {@code null} for an optional feature without
     *   value and without default, with {@link Absence#WARN} with a warning that names the path,
     *   the attribute and the type of the configuration.
     * @throws IllegalStateException if the configuration has no such attribute, a required
     *   attribute has no value, or the absence is {@link Absence#FAIL} and the optional feature
     *   has no value.
     */
    private Object valueOf(final EObject configuration,
                           final String part,
                           final List<String> path,
                           final Absence absence) {
        final EClass eClass = configuration.eClass();
        final EStructuralFeature definition = eClass.getEStructuralFeature(part);
        if(definition == null) {
            final String attributes = eClass.getEAllStructuralFeatures()
                                            .stream()
                                            .map(EStructuralFeature::getName)
                                            .collect(Collectors.joining(", "));
            throw new IllegalStateException("The path " + path + " selects '" + part + "', which '" + eClass.getName()
                                            + "' does not have. Its attributes are " + attributes + ".");
        }

        final boolean unsetOptional = AttributeEvaluator.isUnsetOptional(configuration, definition);
        if(unsetOptional && absence == Absence.FAIL) {
            throw new IllegalStateException("No value for attribute '" + part + "' of '" + eClass.getName()
                                            + "'. Please check your configuration.");
        }
        if(unsetOptional && absence == Absence.WARN) {
            final String type = DynamicEClassProvider.dlTypeOf(configuration);
            final String joinedPath = String.join(".", path);
            log.warn("No value for the optional attribute '{}' of '{}' (path '{}'), using null.",
                     part, type, joinedPath);

            return null;
        }

        return evaluator.readAttribute(configuration, definition);
    }

    /**
     * What a lookup does with an optional attribute without value and without default.
     */
    private enum Absence {
        /**
         * It fails: the value has to be there.
         */
        FAIL,

        /**
         * It gives {@code null} without a warning: the attribute may be left out.
         */
        NULL,

        /**
         * It gives {@code null} with a warning.
         */
        WARN
    }
}
