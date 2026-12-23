package de.evoal.pipeline.impl.components.split;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.languages.v202704.base.definitions.DataDescription;

/**
 * Reads the optional {@code data} attributes of a split scheme, e.g. {@code groups := data 'trace';}.
 */
final class SplitData {
    private SplitData() {
    }

    /**
     * @param configuration The configuration of the scheme.
     * @param attribute The name of the attribute, e.g. {@code groups}.
     * @return The name of the data that the attribute names, {@code null} if it is not set.
     */
    static String nameOf(final EObject configuration, final String attribute) {
        final EStructuralFeature feature = configuration.eClass()
                                                        .getEStructuralFeature(attribute);
        if(feature == null || !configuration.eIsSet(feature)) {
            return null;
        }

        final Object value = configuration.eGet(feature);

        return switch(value) {
            case EStructuralFeature data -> data.getName();
            case DataDescription description -> description.getName();
            case null, default -> null;
        };
    }
}
