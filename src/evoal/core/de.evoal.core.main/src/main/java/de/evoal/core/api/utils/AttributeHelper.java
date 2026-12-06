package de.evoal.core.api.utils;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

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
     * @return The found value or the default value if no value is present.
     *
     * @param <T> The type of the target value.
     */
    public <T> T lookup(final EObject instance, final String path) {
        requirePathIsNotNull(path);

        if(path.isEmpty()) {
            return (T)instance;
        }

        return lookup(instance, Arrays.asList(path.split("\\.")));
    }

    private <T> T lookup(final EObject instance, final List<String> path) {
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
                current = valueOf(currentAsEObject, part, path);
            }
        }

        log.debug("Mapping '{}' to '{}'.", path, current);
        return (T) current;
    }

    /**
     * @return The value of the attribute {@code part} of the configuration.
     * @throws IllegalStateException if the configuration has no such attribute.
     */
    private Object valueOf(final EObject configuration, final String part, final List<String> path) {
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

        final EClassifier type = definition.getEType();

        return evaluator.attributeToJava(configuration, part, type);
    }

    private void requirePathIsNotNull(final Object path) {
        if(path == null) {
            throw new IllegalArgumentException("Path is not allowed to be null");
        }
    }
}
