package de.evoal.pipeline.api.cdi;

import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import lombok.NonNull;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;

import de.evoal.core.api.languages.DefinitionModules;
import de.evoal.core.api.languages.ModuleLoaderBase;
import de.evoal.core.api.utils.EvoAlShutDownException;
import de.evoal.languages.v202704.dl.DefinitionModule;

/**
 * Loads DL modules: a DL file, or a DL module by its URI on the class path, e.g.
 *   {@code classpath:/de/evoal/pipeline/base.dl} for {@code de.evoal.pipeline.base}, which
 *   {@link DefinitionModules} looks up in the configurations of the run or exports once.
 */
@ApplicationScoped
public class DefinitionModuleLoader extends ModuleLoaderBase<DefinitionModule> {
    /**
     * The scheme of the URIs of DL modules on the class path.
     */
    private static final String CLASSPATH = "classpath";

    @Inject
    private DefinitionModules modules;

    /**
     * @param modelURI The {@code file:} URI of a DL file, or the {@code classpath:} URI of a DL module, e.g.
     *   {@code classpath:/de/evoal/pipeline/base.dl}.
     * @return The module of the file, or the module of the name that {@link DefinitionModules} looks up.
     * @throws IllegalArgumentException If the URI names no file and no DL module, the file does not exist or
     *   cannot be read, or the DL module is not found. Every other failure of {@code evoal-lang} ends the run,
     *   for a file as for a DL module.
     * @throws EvoAlShutDownException With the exit code {@value ModuleLoaderBase#INVALID_CONFIGURATION} if the
     *   file or the module or a file that it imports has errors, or {@value ModuleLoaderBase#TOOL_FAILURE} if
     *   Node.js is missing or does not start, {@code evoal-lang} fails or its export cannot be read.
     */
    @Override
    public DefinitionModule load(final URI modelURI) {
        if(!CLASSPATH.equals(modelURI.scheme())) {
            return super.load(modelURI);
        }

        final String path = modelURI.path().replaceFirst("^/", "");
        if(!path.endsWith(".dl")) {
            throw new IllegalArgumentException("The URI '" + modelURI + "' names no DL module.");
        }

        final String name = path.substring(0, path.length() - ".dl".length()).replace('/', '.');

        return modules.module(name);
    }

    /**
     * Looks up several DL modules by name together, with at most one call of {@code evoal-lang}, see
     *   {@link DefinitionModules#modules(List)}.
     *
     * @param names The qualified names of the modules, e.g. {@code de.evoal.pipeline.base}.
     * @return The modules, in the order of the names.
     * @throws IllegalArgumentException Only if a module is not found. Other failures of {@code evoal-lang} end
     *   the run.
     * @throws EvoAlShutDownException With the exit code {@value ModuleLoaderBase#INVALID_CONFIGURATION} if a
     *   module or a file that it imports has errors, or {@value ModuleLoaderBase#TOOL_FAILURE} if Node.js is
     *   missing or does not start, {@code evoal-lang} fails or its export cannot be read.
     */
    public List<DefinitionModule> loadModules(final @NonNull List<String> names) {
        return modules.modules(names);
    }

    @Override
    protected DefinitionModule toModule(final Resource resource) {
        return (DefinitionModule) resource.getContents().get(0);
    }
}
