package de.evoal.surrogate.main.internal;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.emf.ecore.resource.Resource;

import org.mockito.Mockito;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.api.languages.DefinitionModules;
import de.evoal.languages.v202704.mll.MachineLearningModule;
import de.evoal.pipeline.api.cdi.DefinitionModuleLoader;

/**
 * Creates the loader of the DL modules of a run that has loaded an MLL file: a {@link DefinitionModuleLoader}
 *   with {@link DefinitionModules} that know the resources of the file and its imports. The tests run on the
 *   class path, so its folders are the search path of the run, as the folders of the module path are missing.
 */
final class ConfigurationModules {
    private ConfigurationModules() {
    }

    /**
     * Sets a field that CDI sets in a run.
     */
    private static void inject(final Class<?> type, final Object bean, final String name, final Object value) {
        try {
            final Field field = type.getDeclaredField(name);
            field.setAccessible(true);
            field.set(bean, value);
        } catch(final ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot set the field '" + name + "' of " + type.getName() + ".", e);
        }
    }

    /**
     * @param module The module of a loaded MLL file.
     * @return The loader of a run with this file.
     */
    static DefinitionModuleLoader loaderOf(final MachineLearningModule module) {
        final String searchPath = searchPath();
        final Blackboard board = Mockito.mock(Blackboard.class);
        Mockito.when(board.getOrNull(CoreBlackboardEntries.SEARCH_PATH))
               .thenReturn(searchPath);

        final List<Resource> configuration = module.eResource()
                                                   .getResourceSet()
                                                   .getResources();
        final DefinitionModules modules = new DefinitionModules();
        inject(DefinitionModules.class, modules, "board", board);
        modules.addConfiguration(configuration);

        final DefinitionModuleLoader loader = new DefinitionModuleLoader();
        inject(DefinitionModuleLoader.class, loader, "modules", modules);

        return loader;
    }

    /**
     * @return The folders of the class path.
     */
    private static String searchPath() {
        final String classPath = System.getProperty("java.class.path");

        return Arrays.stream(classPath.split(File.pathSeparator))
                     .filter(entry -> Files.isDirectory(Path.of(entry)))
                     .collect(Collectors.joining(File.pathSeparator));
    }
}
