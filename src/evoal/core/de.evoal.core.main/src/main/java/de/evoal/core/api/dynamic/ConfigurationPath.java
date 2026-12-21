package de.evoal.core.api.dynamic;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import lombok.NonNull;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;

/**
 * The path of a runtime configuration object in its configuration tree, e.g.
 *   {@code /algorithm/problem/function/parts[1]/function}. Each step is the name of the
 *   containment feature that holds the object, followed by the index of the object if the
 *   feature holds a list. The root of the tree has the path {@code /}.
 * <p>
 * The path names a component instance, e.g., in the name of its random stream. It changes when
 *   an attribute on the path is renamed or the configuration is restructured.
 * <p>
 * In an MLL file, a path through the arguments of a statement also changes when a statement is
 *   added before it. This concerns the learners in the steps of the arguments, e.g. gradient
 *   boosting or the random tie-breaking of kNN, and the built-in functions, e.g. the resampling
 *   schemes, which have no runtime configuration and name their instance in the program of the MLL
 *   file instead. An instance of a constant has the path of the place that uses the constant.
 */
public final class ConfigurationPath {
    /**
     * The separator of the steps, also the path of the root.
     */
    public static final String SEPARATOR = "/";

    private ConfigurationPath() {
    }

    private static boolean isContained(final EObject object) {
        return object.eContainer() != null;
    }

    /**
     * @param configuration A runtime configuration object or an object of a parsed file.
     * @return The path of the object from the root of its tree.
     */
    public static String of(final @NonNull EObject configuration) {
        final List<String> steps = Stream.iterate(configuration, ConfigurationPath::isContained, EObject::eContainer)
                                         .map(ConfigurationPath::stepOf)
                                         .collect(Collectors.toCollection(ArrayList::new));
        final List<String> fromRoot = steps.reversed();

        return SEPARATOR + String.join(SEPARATOR, fromRoot);
    }

    /**
     * @return The step from the container to the object.
     */
    private static String stepOf(final EObject object) {
        final EReference feature = object.eContainmentFeature();
        final String name = feature.getName();
        if(!feature.isMany()) {
            return name;
        }

        final EObject container = object.eContainer();
        final List<?> siblings = (List<?>) container.eGet(feature);
        final int index = siblings.indexOf(object);

        return name + "[" + index + "]";
    }
}
