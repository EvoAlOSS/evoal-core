package de.evoal.optimisation.api.models;

import java.util.List;

import lombok.NonNull;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.DynamicEClassProvider;

import de.evoal.optimisation.api.builder.ModelTypeSource;

/**
 * The front-end of the classes of DL types: the DL types answer which subtypes a type has and which
 *   attributes are optional.
 *
 * @param provider The provider of the classes of the DL types.
 */
public record DlModelTypes(@NonNull DynamicEClassProvider provider) implements ModelTypeSource {
    @Override
    public List<EClass> concreteSubtypesOf(final EClass type) {
        return provider.concreteSubclassesOf(type);
    }

    @Override
    public boolean isOptional(final EStructuralFeature feature) {
        return DynamicEClassProvider.isOptional(feature);
    }
}
