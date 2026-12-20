package de.evoal.optimisation.api.statistics.memory;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import lombok.NonNull;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;

/**
 * The data that the models of a memory model can refer to ({@code @OneOf}). The memory model has only the
 *   names of the data, so they are looked up among the data of the DDL modules that the reading file
 *   imports. Data that no step reads or writes has no feature. It gets one when a model names it first,
 *   and every reader of the execution then uses the same feature. The spaces of the steps do not change.
 */
public final class ReferencedData {
    /**
     * Knows no data, for models without references.
     */
    public static final ReferencedData NONE = new ReferencedData(List.of(), new EClassProvider());

    /**
     * Creates the features of data without one.
     */
    private final EClassProvider classes;

    /**
     * The DDL modules that declare the data.
     */
    private final List<DataDescriptionModule> modules;

    /**
     * @param modules The DDL modules that the reading file imports.
     * @param classes Creates the features of data without one.
     */
    public ReferencedData(final @NonNull Collection<DataDescriptionModule> modules,
                          final @NonNull EClassProvider classes) {
        this.modules = List.copyOf(modules);
        this.classes = classes;
    }

    /**
     * Creates the feature of data that has none. The feature is found at the data from now on.
     */
    private EStructuralFeature createFeature(final DataDescription data) {
        final List<DataDescription> single = List.of(data);
        final EClass holder = classes.eClassForConfigurationData(single);

        return holder.getEStructuralFeatures()
                     .getFirst();
    }

    /**
     * @param name The name of data.
     * @return The feature of the data.
     * @throws IllegalArgumentException if no imported DDL module declares data with the name, or more than
     *   one does.
     */
    public synchronized EStructuralFeature featureOf(final @NonNull String name) {
        final List<DataDescription> candidates = modules.stream()
                                                        .distinct()
                                                        .map(DataDescriptionModule::getDescriptions)
                                                        .flatMap(Collection::stream)
                                                        .filter(data -> hasName(data, name))
                                                        .toList();
        if(candidates.isEmpty()) {
            final List<String> imported = namesOf(modules);

            throw new IllegalArgumentException("no imported DDL module declares the data '" + name + "' that the "
                                               + "model refers to. The file has to import the DDL module of the run "
                                               + "with this data. The imported ones are " + imported);
        }
        if(candidates.size() > 1) {
            final List<DataDescriptionModule> declaring = candidates.stream()
                                                                    .map(DataDescription::eContainer)
                                                                    .map(DataDescriptionModule.class::cast)
                                                                    .toList();
            final List<String> declaringNames = namesOf(declaring);

            throw new IllegalArgumentException("the model refers to the data '" + name + "', which several imported "
                                               + "DDL modules declare: " + declaringNames + ". The file has to "
                                               + "import only the one of the run");
        }

        final DataDescription data = candidates.getFirst();
        final Optional<EStructuralFeature> known = EAnnotationHelper.findFeatureOf(data);

        return known.orElseGet(() -> createFeature(data));
    }

    private static boolean hasName(final DataDescription data, final String name) {
        final String dataName = data.getName();

        return name.equals(dataName);
    }

    private static List<String> namesOf(final List<DataDescriptionModule> modules) {
        return modules.stream()
                      .map(DataDescriptionModule::getName)
                      .toList();
    }
}
