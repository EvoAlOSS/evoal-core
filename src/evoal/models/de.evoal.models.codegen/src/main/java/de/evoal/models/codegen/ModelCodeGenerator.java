package de.evoal.models.codegen;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

import org.eclipse.emf.codegen.ecore.generator.Generator;
import org.eclipse.emf.codegen.ecore.generator.GeneratorAdapterFactory;
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.emf.codegen.ecore.genmodel.GenModelPackage;
import org.eclipse.emf.codegen.ecore.genmodel.generator.GenBaseGeneratorAdapter;
import org.eclipse.emf.codegen.ecore.genmodel.generator.GenModelGeneratorAdapterFactory;
import org.eclipse.emf.codegen.merge.java.JControlModel;
import org.eclipse.emf.common.util.BasicMonitor;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.plugin.EcorePlugin;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.xmi.impl.EcoreResourceFactoryImpl;

/**
 * Generates the Java code of EvoAl's EMF models from their metamodels and genmodels with the code generator of
 *   EMF, outside Eclipse.
 */
public final class ModelCodeGenerator {
    /**
     * The folder of a project with the generated code, as the genmodels name it ({@code modelDirectory}).
     */
    private static final String CODE_FOLDER = "src-gen";

    /**
     * The folder of a project with the metamodels and the genmodel.
     */
    private static final String MODEL_FOLDER = "model";

    /**
     * The projects whose code is generated, each before those that use its packages.
     */
    private static final List<Project> PROJECTS = List.of(new Project("de.evoal.languages", "languages.genmodel"),
                                                          new Project("de.evoal.models", "models.genmodel"));

    private ModelCodeGenerator() {
    }

    /**
     * Generates the code of all models. The generator of EMF also writes files of an Eclipse plugin (e.g.
     *   {@code plugin.xml}) next to the code, so it works on a copy of the metamodels and genmodels.
     *
     * @param models The folder with the modules of the models, which stay unchanged.
     * @param work The folder for the copy and the generated files. Its content is deleted first.
     * @return The generated code, as {@link #readCode} returns it.
     */
    static SortedMap<String, String> generate(final Path models, final Path work) throws IOException {
        TextFiles.delete(work);

        // the metamodels refer to those of other projects, so all of them are copied before the first is loaded
        for(final Project project : PROJECTS) {
            final Path source = models.resolve(project.name());
            final Path copy = work.resolve(project.name());
            final Path sourceModels = source.resolve(MODEL_FOLDER);
            final Path copiedModels = copy.resolve(MODEL_FOLDER);
            final SortedMap<String, String> modelFiles = TextFiles.read(sourceModels);
            TextFiles.write(copiedModels, modelFiles);

            final String projectFolder = copy.toAbsolutePath() + "/";
            final URI uri = URI.createFileURI(projectFolder);
            EcorePlugin.getPlatformResourceMap().put(project.name(), uri);
        }

        PROJECTS.forEach(ModelCodeGenerator::generate);

        return readCode(work);
    }

    /**
     * Generates the code of the genmodel into its project.
     */
    private static void generate(final Project project) {
        final GenModel genModel = load(project);
        genModel.setCanGenerate(true);
        // adds the classifiers and features of the metamodels that the genmodel does not name
        genModel.reconcile();

        final Generator generator = new OverwritingGenerator();
        final GeneratorAdapterFactory.Descriptor.Registry registry = generator.getAdapterFactoryDescriptorRegistry();
        registry.addDescriptor(GenModelPackage.eNS_URI, GenModelGeneratorAdapterFactory.DESCRIPTOR);
        generator.setInput(genModel);

        final BasicMonitor monitor = new BasicMonitor();
        final Diagnostic result = generator.generate(genModel, GenBaseGeneratorAdapter.MODEL_PROJECT_TYPE, monitor);
        if(result.getSeverity() != Diagnostic.OK) {
            throw new IllegalStateException("EMF could not generate the code of " + project.name() + ": " + result);
        }
    }

    private static GenModel load(final Project project) {
        // registers the metamodel of the genmodels
        GenModelPackage.eINSTANCE.eClass();

        final ResourceSet resources = new ResourceSetImpl();
        final Map<String, Object> factories = resources.getResourceFactoryRegistry().getExtensionToFactoryMap();
        factories.put(Resource.Factory.Registry.DEFAULT_EXTENSION, new EcoreResourceFactoryImpl());

        final String path = project.name() + "/" + MODEL_FOLDER + "/" + project.genModel();
        final URI uri = URI.createPlatformResourceURI(path, true);
        final Resource resource = resources.getResource(uri, true);

        return (GenModel) resource.getContents().getFirst();
    }

    /**
     * Writes the generated code into the folders {@code src-gen} of the modules, instead of the files that are there.
     *
     * @param arguments The folder with the modules of the models and a folder for temporary files.
     */
    public static void main(final String[] arguments) throws IOException {
        final Path models = Path.of(arguments[0]);
        final Path work = Path.of(arguments[1]);
        final SortedMap<String, String> code = generate(models, work);

        for(final Project project : PROJECTS) {
            final Path folder = models.resolve(project.name());
            final Path codeFolder = folder.resolve(CODE_FOLDER);
            TextFiles.delete(codeFolder);
        }
        TextFiles.write(models, code);
    }

    /**
     * Reads the code of all models.
     *
     * @param folder The folder with the projects.
     * @return The text of each Java file by its path in the folder, e.g. {@code de.evoal.models/src-gen/...}.
     */
    static SortedMap<String, String> readCode(final Path folder) throws IOException {
        final SortedMap<String, String> code = new TreeMap<>();
        for(final Project project : PROJECTS) {
            final String codeFolder = project.name() + "/" + CODE_FOLDER;
            final Path codePath = folder.resolve(codeFolder);
            final SortedMap<String, String> files = TextFiles.read(codePath);
            files.forEach((name, text) -> {
                final String path = codeFolder + "/" + name;
                code.put(path, text);
            });
        }

        return code;
    }

    /**
     * Writes each file anew. The generator would otherwise merge the code with a file that exists and format it in
     *   another way.
     */
    private static final class OverwritingGenerator extends Generator {
        @Override
        public JControlModel getJControlModel() {
            return new JControlModel() {
                @Override
                public boolean canMerge() {
                    return false;
                }
            };
        }
    }

    /**
     * A project with models.
     *
     * @param name The name of the project in the genmodels, which is also the name of the folder of its module.
     * @param genModel The name of the genmodel.
     */
    private record Project(String name, String genModel) {
    }
}
