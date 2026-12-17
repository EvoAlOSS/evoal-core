package de.evoal.pipeline.impl.internal;

import java.util.List;
import java.util.function.Function;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;

import de.evoal.languages.v202704.dl.DefinitionModule;

/**
 * Looks up DL modules for the {@link GeneratorDSLConverter} of a test, whose generator module Xtext parsed
 *   ({@code LanguageHelper}): each module is loaded from the class path into the resource set of the
 *   generator module, so that it shares the definitions with it, as the modules of a run do.
 */
final class XtextDefinitions {
    private XtextDefinitions() {
    }

    /**
     * @param resourceSet The resource set of the generator module.
     * @return The lookup of the modules by their names.
     */
    static Function<List<String>, List<DefinitionModule>> in(final ResourceSet resourceSet) {
        return names -> names.stream()
                             .map(name -> URI.createURI("classpath:/" + name.replace('.', '/') + ".dl"))
                             .map(uri -> resourceSet.getResource(uri, true))
                             .map(Resource::getContents)
                             .map(contents -> (DefinitionModule) contents.getFirst())
                             .toList();
    }
}
