package de.evoal.pipeline.impl.internal;

import java.util.List;
import java.util.function.Function;

import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.dl.DefinitionModule;

/**
 * Looks up DL modules for the {@link GeneratorDSLConverter} of a test, whose generator module {@link LanguageHelper}
 *   read: a module that the generator module imports comes from its resource set, so that it shares the
 *   definitions with it, as the modules of a run do. Any other module is loaded from the class path with
 *   {@link LanguageHelper}.
 */
final class LoadedDefinitions {
    private LoadedDefinitions() {
    }

    /**
     * @param resourceSet The resource set of the generator module.
     * @return The lookup of the modules by their names.
     */
    static Function<List<String>, List<DefinitionModule>> in(final ResourceSet resourceSet) {
        return names -> names.stream()
                             .map(name -> moduleOf(resourceSet, name))
                             .toList();
    }

    /**
     * @param resourceSet The resource set of the generator module.
     * @param name The qualified name of a DL module, e.g. {@code de.evoal.pipeline.base}.
     * @return The module of the resource set, otherwise the module of the class path.
     */
    private static DefinitionModule moduleOf(final ResourceSet resourceSet, final String name) {
        final String path = name.replace('.', '/') + ".dl";

        return resourceSet.getResources()
                          .stream()
                          .map(Resource::getContents)
                          .flatMap(List::stream)
                          .filter(DefinitionModule.class::isInstance)
                          .map(DefinitionModule.class::cast)
                          .filter(module -> name.equals(module.getName()))
                          .findFirst()
                          .orElseGet(() -> LanguageHelper.loadFromClasspath(path));
    }
}
