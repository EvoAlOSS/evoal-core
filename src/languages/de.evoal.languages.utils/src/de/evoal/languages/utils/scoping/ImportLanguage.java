package de.evoal.languages.utils.scoping;

import java.util.HashMap;
import java.util.Map;

import org.eclipse.emf.common.util.URI;
import org.eclipse.xtext.resource.IResourceServiceProvider;

/**
 * The name of a language in an import, e.g. {@code data} in {@code import "data" from 'a.b.c';}.
 *   A language whose files can be imported binds its name in its runtime module.
 *
 * @param name The name.
 */
public record ImportLanguage(String name) {
    /**
     * @return The file extension of each language that is set up and can be imported, by its name.
     */
    public static Map<String, String> extensions() {
        final IResourceServiceProvider.Registry registry = IResourceServiceProvider.Registry.INSTANCE;
        final Map<String, String> result = new HashMap<>();
        for(final String extension : registry.getExtensionToFactoryMap().keySet()) {
            final URI file = URI.createURI("module." + extension);
            final IResourceServiceProvider services = registry.getResourceServiceProvider(file);
            final ImportLanguage language = services.get(ImportLanguage.class);
            if(language != null) {
                result.put(language.name(), extension);
            }
        }

        return result;
    }
}
