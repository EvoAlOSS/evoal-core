package de.evoal.core.api.languages;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import lombok.NonNull;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceFactoryImpl;

import de.evoal.languages.v202704.base.BasePackage;
import de.evoal.languages.v202704.base.definitions.DefinitionsPackage;
import de.evoal.languages.v202704.base.expressions.ExpressionsPackage;
import de.evoal.languages.v202704.base.types.TypesPackage;
import de.evoal.languages.v202704.ddl.DdlPackage;
import de.evoal.languages.v202704.dl.DlPackage;
import de.evoal.languages.v202704.execution.ExecutionPackage;
import de.evoal.languages.v202704.generator.GeneratorPackage;
import de.evoal.languages.v202704.mll.MllPackage;
import de.evoal.languages.v202704.ol.OLPackage;
import de.evoal.models.v202704.core.CorePackage;
import de.evoal.models.v202704.dynamic.DynamicPackage;
import de.evoal.models.v202704.optimisation.OptimisationPackage;
import de.evoal.models.v202704.pipeline.PipelinePackage;

/**
 * Reads the models that {@code evoal-lang export} writes into a folder: {@value #INDEX} lists the files of a
 *   configuration, each with a model in XMI, the lines and texts of its elements in JSON, the file it comes
 *   from and the files that its imports name. The models are loaded with plain EMF.
 * <p>
 * After the references between the models are resolved, each resource gets the URI of its file: a file
 *   keeps its {@code file:} URI, and an entry of a jar becomes {@code classpath:/<entry>}, as when Xtext
 *   parsed the files of a run. The lines and texts are attached to the objects and the imports to the
 *   resources ({@link ExportedSources}).
 */
public final class ExportedModels {
    /**
     * The name of the file that lists the files of the configuration.
     */
    public static final String INDEX = "index.json";

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    /**
     * How many references to objects that are in no model the message of {@link #read} names at most.
     */
    private static final int UNRESOLVED_IN_MESSAGE = 3;

    /**
     * The version of the folder's format that this reader reads.
     */
    public static final int VERSION = 1;

    static {
        registerPackages();
    }

    private ExportedModels() {
    }

    /**
     * Attaches the lines and texts of the file to the objects of the resource.
     */
    private static void attachSources(final Resource resource, final Path texts) {
        final JsonNode elements = readJson(texts);
        for(final Map.Entry<String, JsonNode> entry : elements.properties()) {
            final EObject element = resource.getEObject(entry.getKey());
            final JsonNode source = entry.getValue();
            if(element == null || !source.isArray() || source.isEmpty()) {
                continue;
            }

            final int line = source.get(0).asInt();
            final String text = source.size() > 1 ? source.get(1).asString() : null;
            ExportedSources.attach(element, line, text);
        }
    }

    /**
     * @param proxy An object that is in no model, a proxy, with the references to it.
     * @param sources The files of the loaded resources.
     * @return The file of the first reference and the object it names, e.g.
     *   {@code 'file:/work/main.ddl' refers to '//@types.2' of '0.xmi'}.
     */
    private static String describeProxy(final Map.Entry<EObject, Collection<EStructuralFeature.Setting>> proxy,
                                        final Map<Resource, URI> sources) {
        final EStructuralFeature.Setting setting = proxy.getValue()
                                                        .iterator()
                                                        .next();
        final Resource resource = setting.getEObject().eResource();
        final URI source = sources.get(resource);
        final URI target = ((InternalEObject) proxy.getKey()).eProxyURI();

        return "'" + source + "' refers to '" + target.fragment() + "' of '" + target.lastSegment() + "'";
    }

    private static Resource load(final ResourceSet resourceSet, final URI modelUri, final URI source) {
        try {
            return resourceSet.getResource(modelUri, true);
        } catch(final RuntimeException e) {
            final Throwable cause = e.getCause() == null ? e : e.getCause();

            throw new IllegalArgumentException("Cannot read the model of '" + source + "' in '" + modelUri + "': "
                                               + cause.getMessage(), e);
        }
    }

    /**
     * Reads the models of a folder into a new resource set.
     *
     * @param folder The folder of an export.
     * @return The resources in the order of {@value #INDEX}: each after the files that it imports, as far
     *   as cycles allow, and the configuration last.
     * @throws IllegalArgumentException If the folder cannot be read or has another version of the format.
     */
    public static List<Resource> read(final @NonNull Path folder) {
        return read(folder, new ResourceSetImpl(), Map.of());
    }

    /**
     * Reads the models of a folder into a resource set. A file whose model is known already is not loaded
     *   again: the other models refer to the known one.
     *
     * @param folder The folder of an export.
     * @param resourceSet The resource set that gets the loaded resources.
     * @param known Resources by the URI of their file ({@link #uriOf(String)}), e.g. of an earlier export.
     * @return The resources in the order of {@value #INDEX}, the known ones at their places.
     * @throws IllegalArgumentException If the folder cannot be read or has another version of the format.
     */
    public static List<Resource> read(final @NonNull Path folder, final @NonNull ResourceSet resourceSet,
                                      final @NonNull Map<URI, Resource> known) {
        final Path indexFile = folder.resolve(INDEX);
        final JsonNode index = readJson(indexFile);
        final int version = index.path("version").asInt(-1);
        if(version != VERSION) {
            throw new IllegalArgumentException("The export in '" + folder + "' has the version " + index.path("version")
                                               + " of the format, but EvoAl reads the version " + VERSION + ".");
        }

        resourceSet.getResourceFactoryRegistry()
                   .getExtensionToFactoryMap()
                   .put("xmi", new XMIResourceFactoryImpl());

        // the models refer to each other by the names of their files, also to the known ones
        final Map<URI, Resource> byModel = new HashMap<>();
        if(resourceSet instanceof final ResourceSetImpl implementation) {
            implementation.setURIResourceMap(byModel);
        }

        final Map<String, Resource> byName = new LinkedHashMap<>();
        final Map<Resource, URI> sources = new HashMap<>();
        final List<Resource> loaded = new ArrayList<>();
        for(final JsonNode file : index.path("files")) {
            final String model = file.path("model").asString();
            final Path modelFile = folder.resolve(model);
            final String modelPath = modelFile.toAbsolutePath()
                                              .toString();
            final URI modelUri = URI.createFileURI(modelPath);
            final String sourceText = file.path("source").asString();
            final URI source = uriOf(sourceText);
            final Resource knownResource = known.get(source);
            if(knownResource != null) {
                byModel.put(modelUri, knownResource);
                byName.put(model, knownResource);
                continue;
            }

            final Resource resource = load(resourceSet, modelUri, source);
            byName.put(model, resource);
            sources.put(resource, source);
            loaded.add(resource);
            final String texts = file.path("texts").asString();
            final Path textsFile = folder.resolve(texts);
            attachSources(resource, textsFile);
        }

        EcoreUtil.resolveAll(resourceSet);
        if(resourceSet instanceof final ResourceSetImpl implementation) {
            implementation.setURIResourceMap(null);
        }

        requireResolved(folder, loaded, sources);

        for(final JsonNode file : index.path("files")) {
            final String model = file.path("model").asString();
            final Resource resource = byName.get(model);
            if(!loaded.contains(resource)) {
                continue;
            }

            final List<Resource> imports = new ArrayList<>();
            file.path("imports").forEach(name -> imports.add(byName.get(name.asString())));
            ExportedSources.attachImports(resource, imports);
        }

        sources.forEach(Resource::setURI);

        return List.copyOf(byName.values());
    }

    private static JsonNode readJson(final Path file) {
        try {
            final String content = Files.readString(file);

            return MAPPER.readTree(content);
        } catch(final IOException | JacksonException e) {
            throw new IllegalArgumentException("Cannot read '" + file + "' of the export: " + e.getMessage(), e);
        }
    }

    /**
     * Registers the packages of the languages and of the runtime models, so that EMF finds them by their
     *   namespace URIs. An export contains every language that the imports reach, not only the language of
     *   the configuration.
     */
    private static void registerPackages() {
        BasePackage.eINSTANCE.eClass();
        DefinitionsPackage.eINSTANCE.eClass();
        ExpressionsPackage.eINSTANCE.eClass();
        TypesPackage.eINSTANCE.eClass();
        DlPackage.eINSTANCE.eClass();
        DdlPackage.eINSTANCE.eClass();
        OLPackage.eINSTANCE.eClass();
        MllPackage.eINSTANCE.eClass();
        GeneratorPackage.eINSTANCE.eClass();
        ExecutionPackage.eINSTANCE.eClass();
        CorePackage.eINSTANCE.eClass();
        DynamicPackage.eINSTANCE.eClass();
        OptimisationPackage.eINSTANCE.eClass();
        PipelinePackage.eINSTANCE.eClass();
    }

    /**
     * Checks that every reference of the loaded resources names an object of a model. The check does not
     *   resolve proxies, so that it cannot load a model of the folder a second time, e.g. that of a known
     *   resource.
     *
     * @throws IllegalArgumentException If a reference names an object that is in no model, e.g. since a model
     *   of the folder is missing. The message names the files and the fragments of the first such objects.
     */
    private static void requireResolved(final Path folder, final List<Resource> loaded,
                                        final Map<Resource, URI> sources) {
        final Map<EObject, Collection<EStructuralFeature.Setting>> unresolved
                = EcoreUtil.ProxyCrossReferencer.find(loaded);
        if(unresolved.isEmpty()) {
            return;
        }

        final String first = unresolved.entrySet()
                                       .stream()
                                       .limit(UNRESOLVED_IN_MESSAGE)
                                       .map(entry -> describeProxy(entry, sources))
                                       .collect(Collectors.joining(", "));

        final int others = unresolved.size() - UNRESOLVED_IN_MESSAGE;
        final String more = others > 0 ? " and " + others + " more" : "";

        throw new IllegalArgumentException("The export in '" + folder + "' refers to objects that are in no model: "
                                           + first + more + ".");
    }

    /**
     * @param source The file of a model as {@value #INDEX} names it, e.g.
     *   {@code jar:file:/opt/evoal/modules/core.main.jar!/de/evoal/core/math.dl}.
     * @return The URI that the resource of the file gets: a {@code jar:} URI becomes
     *   {@code classpath:/<entry>}, e.g. {@code classpath:/de/evoal/core/math.dl}, any other stays.
     */
    public static URI uriOf(final @NonNull String source) {
        final int separator = source.lastIndexOf("!/");
        if(source.startsWith("jar:") && separator >= 0) {
            return URI.createURI("classpath:/" + source.substring(separator + 2));
        }

        return URI.createURI(source);
    }
}
