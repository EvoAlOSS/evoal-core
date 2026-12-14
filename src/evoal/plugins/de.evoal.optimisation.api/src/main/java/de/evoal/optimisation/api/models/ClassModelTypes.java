package de.evoal.optimisation.api.models;

import java.util.List;

import lombok.NonNull;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.models.EcoreModels;

import de.evoal.optimisation.api.builder.ModelTypeSource;

/**
 * The front-end of both kinds of classes: it asks the front-end of each class, the DL front-end for
 *   a class of a DL type and the Ecore front-end for every other class.
 *
 * @param dl The front-end of the DL types.
 * @param ecore The front-end of the Ecore metamodels.
 */
public record ClassModelTypes(@NonNull ModelTypeSource dl, @NonNull ModelTypeSource ecore) implements ModelTypeSource {
    @Override
    public List<EClass> concreteSubtypesOf(final EClass type) {
        return sourceOf(type).concreteSubtypesOf(type);
    }

    @Override
    public boolean isOptional(final EStructuralFeature feature) {
        final EClass containingClass = feature.getEContainingClass();

        return sourceOf(containingClass).isOptional(feature);
    }

    /**
     * @param dynamicClasses The classes of the DL types.
     * @param ecoreModels The classes of the Ecore metamodels.
     * @return The front-end of the classes of both.
     */
    public static ClassModelTypes of(final @NonNull DynamicEClassProvider dynamicClasses,
                                     final @NonNull EcoreModels ecoreModels) {
        final ModelTypeSource dlTypes = new DlModelTypes(dynamicClasses);
        final ModelTypeSource ecoreTypes = new EcoreModelTypes(ecoreModels);

        return new ClassModelTypes(dlTypes, ecoreTypes);
    }

    private ModelTypeSource sourceOf(final EClass eClass) {
        final boolean isDlClass = DynamicEClassProvider.toClassDefinition(eClass)
                                                       .isPresent();

        return isDlClass ? dl : ecore;
    }
}
