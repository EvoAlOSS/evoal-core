package de.evoal.optimisation.api.statistics.writer;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.misc.EClassifierHelper;

/**
 * The types of the values in a column of a statistics file.
 */
public enum ColumnType {
    /**
     * Boolean values.
     */
    BOOLEAN,

    /**
     * Real values.
     */
    DOUBLE,

    /**
     * Integer values.
     */
    INTEGER,

    /**
     * Text values, also the names of enum literals.
     */
    STRING;

    /**
     * @param feature A feature of the search or optimisation space.
     * @return The column type matching the Ecore type of the feature.
     * @throws IllegalArgumentException if the feature has an unsupported type.
     */
    public static ColumnType of(final EStructuralFeature feature) {
        final EClassifier type = feature.getEType();

        if(EClassifierHelper.isReal(type)) {
            return DOUBLE;
        } else if(EClassifierHelper.isLongOrShorter(type)) {
            return INTEGER;
        } else if(EClassifierHelper.isBoolean(type)) {
            return BOOLEAN;
        } else if(EClassifierHelper.isString(type) || type instanceof EEnum) {
            return STRING;
        }

        throw new IllegalArgumentException("Unsupported EStructuralFeature " + feature.getName());
    }
}
