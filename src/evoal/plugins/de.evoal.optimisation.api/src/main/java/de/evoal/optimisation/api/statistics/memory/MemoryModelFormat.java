package de.evoal.optimisation.api.statistics.memory;

import lombok.NonNull;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.misc.EClassifierHelper;

/**
 * The version, the file names and the names of the data types of the memory model format (schemas in
 *   {@code de/evoal/optimisation/schemas/memory-model}), which the writer and the reader share.
 * <p>
 * Readers in TypeScript take the same facts from the subpath {@code @evoal/models/memory-model} of the npm
 *   package {@code @evoal/models}, which also holds the types generated from the schemas. A test of that
 *   package compares its names with the strings of this class, so a change here needs the same change there
 *   ({@code src/languages-ts/models/src/memory-model/}).
 */
public final class MemoryModelFormat {
    /**
     * The type of the data of an enum, whose values are the names of literals.
     */
    public static final String ENUM = "enum";

    /**
     * The file that is written after the last iteration. Without it, the run was aborted or is
     *   still running.
     */
    public static final String EXECUTION_FINISHED = "execution-finished.json";

    /**
     * The file with the description of the run, written before iteration 0.
     */
    public static final String EXECUTION_INFORMATION = "execution-information.json";

    /**
     * The name of the folder in the output folder.
     */
    public static final String FOLDER_NAME = "memory-model";

    /**
     * The type of structured data, whose values are models.
     */
    public static final String MODEL = "model";

    /**
     * The version of the format, the EvoAl release that defined it.
     */
    public static final String VERSION = "2027.4.0";

    private MemoryModelFormat() {
    }

    /**
     * @param number The number of the iteration, starting at 0.
     * @return The name of the file of the iteration.
     */
    public static String iterationFile(final int number) {
        return "iteration-" + number + ".json";
    }

    /**
     * @return The type of the feature in the format: boolean, integer, real, string, enum, or
     *   {@value #MODEL} for structured data.
     * @throws IllegalStateException if the format has no such type.
     */
    public static String typeOf(final @NonNull EStructuralFeature feature) {
        final EClassifier type = feature.getEType();

        if(feature instanceof EReference) {
            return MODEL;
        } else if(EClassifierHelper.isBoolean(type)) {
            return "boolean";
        } else if(EClassifierHelper.isLongOrShorter(type)) {
            return "integer";
        } else if(EClassifierHelper.isReal(type)) {
            return "real";
        } else if(EClassifierHelper.isString(type)) {
            return "string";
        } else if(type instanceof EEnum) {
            return ENUM;
        }

        throw new IllegalStateException("The data '" + feature.getName() + "' has the unsupported type "
                                        + type.getName() + ".");
    }
}
