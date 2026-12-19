package de.evoal.models.codegen;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;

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
     * The folder with the generated code, as the genmodels name it ({@code modelDirectory}).
     */
    static final String CODE_FOLDER = "src-gen";

    /**
     * The genmodels, each before those that use its packages.
     */
    private static final List<String> GENMODELS = List.of("languages.genmodel", "models.genmodel");

    /**
     * The folder with the metamodels and genmodels.
     */
    private static final String MODEL_FOLDER = "model";

    /**
     * The name of the project in the genmodels.
     */
    private static final String PROJECT = "de.evoal.languages.models";

    private ModelCodeGenerator() {
    }

    /**
     * Generates the code of all models. The generator of EMF also writes files of an Eclipse plugin (e.g.
     *   {@code plugin.xml}) next to the code, so it works on a copy of the metamodels and genmodels.
     *
     * @param models The folder of the module {@code de.evoal.languages.models}, which stays unchanged.
     * @param work The folder for the copy and the generated files. Its content is deleted first.
     * @return The text of each generated Java file by its path in the folder of the code.
     */
    static SortedMap<String, String> generate(final Path models, final Path work) throws IOException {
        final Path source = models.resolve(MODEL_FOLDER);
        final Path copy = work.resolve(MODEL_FOLDER);
        final SortedMap<String, String> modelFiles = TextFiles.read(source);
        TextFiles.delete(work);
        TextFiles.write(copy, modelFiles);

        final String projectFolder = work.toAbsolutePath() + "/";
        final URI project = URI.createFileURI(projectFolder);
        EcorePlugin.getPlatformResourceMap().put(PROJECT, project);
        GENMODELS.forEach(ModelCodeGenerator::generate);

        final Path code = work.resolve(CODE_FOLDER);

        return TextFiles.read(code);
    }

    /**
     * Generates the code of one genmodel into the project.
     */
    private static void generate(final String name) {
        final GenModel genModel = load(name);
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
            throw new IllegalStateException("EMF could not generate the code of " + name + ": " + result);
        }
    }

    private static GenModel load(final String name) {
        // registers the metamodel of the genmodels
        GenModelPackage.eINSTANCE.eClass();

        final ResourceSet resources = new ResourceSetImpl();
        final Map<String, Object> factories = resources.getResourceFactoryRegistry().getExtensionToFactoryMap();
        factories.put(Resource.Factory.Registry.DEFAULT_EXTENSION, new EcoreResourceFactoryImpl());

        final String path = PROJECT + "/" + MODEL_FOLDER + "/" + name;
        final URI uri = URI.createPlatformResourceURI(path, true);
        final Resource resource = resources.getResource(uri, true);

        return (GenModel) resource.getContents().getFirst();
    }

    /**
     * Writes the generated code into the folder {@code src-gen} of the module, instead of the files that are there.
     *
     * @param arguments The folder of the module {@code de.evoal.languages.models} and a folder for temporary files.
     */
    public static void main(final String[] arguments) throws IOException {
        final Path models = Path.of(arguments[0]);
        final Path work = Path.of(arguments[1]);
        final SortedMap<String, String> code = generate(models, work);

        final Path folder = models.resolve(CODE_FOLDER);
        TextFiles.delete(folder);
        TextFiles.write(folder, code);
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
}
