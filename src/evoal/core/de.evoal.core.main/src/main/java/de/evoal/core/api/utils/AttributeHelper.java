package de.evoal.core.api.utils;

import java.util.Arrays;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import lombok.extern.slf4j.Slf4j;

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
            try {
                if(current == null) {
                    log.error("Unable to select child on null value.");
                    throw new IllegalStateException("Unable to select child on null value.");
                } else if(!(current instanceof EObject)) {
                    log.error("Failed to lookup part '{}' of path '{}' in '{}'.", part, path, current);
                    throw new IllegalStateException("Configuration is not valid.");
                }

                final EObject currentAsEObject = (EObject)current;

                if("name".equals(part)) {
                    current = currentAsEObject.eClass().getName();
                } else {
                    final EStructuralFeature definition = currentAsEObject.eClass().getEStructuralFeature(part);

                    if(definition == null) {
                        log.warn("Failed to lookup part '{}' of path '{}'. Returning null.", part, path);
                        log.warn("Current instance is: {}", ((EObject) current).eClass().getName());
                        log.warn("Available attributes:");
                        for(final EStructuralFeature f : ((EObject) current).eClass().getEAllStructuralFeatures()) {
                            log.warn("  {}",f.getName());
                        }

                        log.error("Selecting non-existing path '{}'.", path);
                        throw new IllegalStateException("Selecting non-existing field: " + part);
                    }

                    current = evaluator.attributeToJava(currentAsEObject, part, definition.getEType());
                }
            } catch(final NullPointerException e) {
                log.error("Failed to lookup part '{}' of path '{}'.", part, path);
                throw e;
            }
        }

        log.debug("Mapping '{}' to '{}'.", path, current);
        return (T) current;
    }

    private void requirePathIsNotNull(final Object path) {
        if(path == null) {
            log.warn("Asking for a null-path.");
            throw new IllegalArgumentException("Path is not allowed to be null");
        }
    }
}
