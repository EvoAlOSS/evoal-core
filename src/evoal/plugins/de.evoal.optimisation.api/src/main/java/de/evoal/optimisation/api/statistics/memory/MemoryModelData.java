package de.evoal.optimisation.api.statistics.memory;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.models.EcoreModels;
import de.evoal.core.api.utils.EvoalIOException;

/**
 * The description of search data or of an objective of a run.
 *
 * @param name The name of the data.
 * @param type The type of its values ({@link MemoryModelFormat#typeOf}).
 * @param modelType The type of the models of structured data, {@code null} for other data.
 * @param literals The names of the literals of an enum, empty for other data.
 */
record MemoryModelData(String name, String type, String modelType, List<String> literals) {
    /**
     * @return The differences between the data of the run and the feature, empty if the feature can hold
     *   the values of the run.
     */
    List<String> differences(final EStructuralFeature feature) {
        final String expectedType = MemoryModelFormat.typeOf(feature);
        if(!expectedType.equals(type)) {
            return List.of("'" + name + "' is of the type " + expectedType + ", but the run has values of the type "
                           + type);
        }

        if(feature instanceof EReference reference) {
            final String expectedModelType = EcoreModels.typeNameOf(reference.getEReferenceType());

            return expectedModelType.equals(modelType)
                   ? List.of()
                   : List.of("'" + name + "' holds models of '" + expectedModelType + "', but the run has models of '"
                             + modelType + "'");
        }

        if(feature.getEType() instanceof EEnum eEnum) {
            final List<String> missing = new ArrayList<>(literals);
            eEnum.getELiterals()
                 .stream()
                 .map(EEnumLiteral::getName)
                 .forEach(missing::remove);

            return missing.isEmpty()
                   ? List.of()
                   : List.of("the enum of '" + name + "' lacks the literals " + missing + " of the run");
        }

        return List.of();
    }

    /**
     * Reads the description of data.
     *
     * @param description The element of the space.
     * @param space The name of the space, for the messages.
     * @throws EvoalIOException if the description lacks a property or has one of the wrong kind.
     */
    static MemoryModelData read(final MemoryModelDocument description, final String space) throws EvoalIOException {
        final String element = "an element of '" + space + "'";
        final String name = description.text("name", element);
        final String owner = "the data '" + name + "'";
        final String type = description.text("type", owner);
        final String modelType = MemoryModelFormat.MODEL.equals(type) ? description.text("modelType", owner) : null;
        final List<String> literals = MemoryModelFormat.ENUM.equals(type) ? description.texts("literals", owner)
                                                                          : List.of();

        return new MemoryModelData(name, type, modelType, literals);
    }
}
