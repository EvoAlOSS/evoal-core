package de.evoal.core.api.languages;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.languages.v202704.base.definitions.BaseDataDescription;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.languages.v202704.dl.DefinitionModule;

/**
 * Reading the models of an export of {@code evoal-lang} ({@link ExportedModels}) from the checked-in folder
 *   {@code de/evoal/core/exported/ddl-imports}: {@code main.ddl} imports the DL module
 *   {@code de.evoal.core.constraints} of core.main's jar and {@code data.ddl}, which imports the DL module
 *   as well.
 */
public class ExportedModelsTest {
    /**
     * Copies the files of an export into a folder.
     */
    private static void copy(final Path export, final Path folder) throws IOException {
        try(Stream<Path> files = Files.list(export)) {
            for(final Path file : files.toList()) {
                final String name = file.getFileName().toString();
                final Path target = folder.resolve(name);
                Files.copy(file, target);
            }
        }
    }

    /**
     * @return The folder of a checked-in export.
     */
    static Path exportOf(final String name) {
        try {
            final String resource = "de/evoal/core/exported/" + name + "/export/index.json";
            final URL index = ExportedModelsTest.class.getClassLoader()
                                                      .getResource(resource);

            return Path.of(index.toURI()).getParent();
        } catch(final URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Replaces a text in a file.
     */
    private static void replaceIn(final Path file, final String text, final String replacement) throws IOException {
        final String content = Files.readString(file);
        final String replaced = content.replace(text, replacement);
        Files.writeString(file, replaced);
    }

    @Nested
    @DisplayName("given the export of a DDL file with imports")
    class DdlWithImports {
        private final List<Resource> resources = ExportedModels.read(exportOf("ddl-imports"));

        private DataDescriptionModule main() {
            return (DataDescriptionModule) resources.getLast().getContents().getFirst();
        }

        @Test
        void theFilesComeInTheOrderOfTheIndexWithTheConfigurationLast() {
            // when
            final List<URI> uris = resources.stream()
                                            .map(Resource::getURI)
                                            .toList();

            // then
            final List<URI> expected = List.of(URI.createURI("classpath:/de/evoal/core/constraints.dl"),
                                               URI.createURI("file:/work/data.ddl"),
                                               URI.createURI("file:/work/main.ddl"));
            Assertions.assertEquals(expected, uris);
        }

        @Test
        void theResourcesAreInOneResourceSet() {
            // when
            final long resourceSets = resources.stream()
                                               .map(Resource::getResourceSet)
                                               .distinct()
                                               .count();

            // then
            Assertions.assertEquals(1, resourceSets);
            Assertions.assertEquals(resources, resources.getFirst().getResourceSet().getResources());
        }

        @Test
        void theImportsOfAFileAreItsImportedResources() {
            // when
            final List<Resource> imports = ExportedSources.importsOf(resources.getLast()).orElseThrow();

            // then
            Assertions.assertEquals(List.of(resources.get(0), resources.get(1)), imports);
        }

        @Test
        void aReferenceToAnotherFileIsResolved() {
            // given
            final Instance boundary = ((BaseDataDescription) main().getDescriptions().getFirst()).getConstraints()
                                                                                                .getFirst();

            // when
            final EObject definition = boundary.getDefinition();

            // then
            Assertions.assertFalse(definition.eIsProxy());
            Assertions.assertSame(resources.getFirst(), definition.eResource());
        }

        @Test
        void noReferenceIsAProxy() {
            // when
            final ResourceSet resourceSet = resources.getFirst().getResourceSet();
            final Map<EObject, ?> unresolved = EcoreUtil.UnresolvedProxyCrossReferencer.find(resourceSet);

            // then
            Assertions.assertEquals(Map.of(), unresolved);
        }

        @Test
        void anElementHasItsLineAndAnExpressionItsText() {
            // given
            final Instance boundary = ((BaseDataDescription) main().getDescriptions().getFirst()).getConstraints()
                                                                                                .getFirst();
            final Attribute attribute = boundary.getAttributes().getFirst();

            // when
            final int line = ExportedSources.lineOf(attribute).orElseThrow();
            final String text = ExportedSources.textOf(attribute.getValue()).orElseThrow();

            // then
            Assertions.assertEquals(6, line);
            Assertions.assertEquals("2 * 0.5", text);
            Assertions.assertTrue(ExportedSources.textOf(attribute).isEmpty());
        }

        @Test
        void theTextOfAnExpressionIsTheTextOfExpressionText() {
            // given
            final Instance boundary = ((BaseDataDescription) main().getDescriptions().getFirst()).getConstraints()
                                                                                                .getFirst();

            // when
            final String text = ExpressionText.of(boundary.getAttributes().getFirst().getValue());

            // then
            Assertions.assertEquals("2 * 0.5", text);
        }
    }

    @Nested
    @DisplayName("given resources that are known already")
    class KnownResources {
        @TempDir
        private Path folder;

        @Test
        void aKnownFileIsNotLoadedAgainAndTheOthersReferToIt() {
            // given
            final List<Resource> first = ExportedModels.read(exportOf("module-first"));
            final Map<URI, Resource> known = Map.of(first.getFirst().getURI(), first.getFirst());

            // when
            final List<Resource> second = ExportedModels.read(exportOf("module-second"), new ResourceSetImpl(), known);

            // then
            final DefinitionModule module = (DefinitionModule) second.getLast().getContents().getFirst();
            final EObject superType = module.getTypes().getFirst().getSuperType();
            Assertions.assertSame(first.getFirst(), second.getFirst());
            Assertions.assertSame(first.getFirst(), superType.eResource());
            Assertions.assertEquals(1, second.getLast().getResourceSet().getResources().size());
        }

        @Test
        void aReferenceThatTheKnownModelLacksIsRejectedWithoutLoadingTheModelOfTheFolder() throws IOException {
            // given: the model of the folder has the type that the known model lacks
            final List<Resource> first = ExportedModels.read(exportOf("module-first"));
            final Map<URI, Resource> known = Map.of(first.getFirst().getURI(), first.getFirst());
            final Path export = exportOf("module-second");
            copy(export, folder);
            replaceIn(folder.resolve("0.xmi"), "<types name=\"shared\"/>",
                      "<types name=\"shared\"/><types name=\"other\"/>");
            replaceIn(folder.resolve("1.xmi"), "0.xmi#//@types.0\"", "0.xmi#//@types.1\"");
            final ResourceSet resourceSet = new ResourceSetImpl();

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> ExportedModels.read(folder, resourceSet,
                                                                                                 known));

            // then
            Assertions.assertTrue(e.getMessage().endsWith("'file:/work/de/evoal/test/second.dl' refers to "
                                                          + "'//@types.1' of '0.xmi'."), e.getMessage());
            Assertions.assertEquals(1, resourceSet.getResources().size());
        }
    }

    @Nested
    @DisplayName("given another version of the format")
    class OtherVersion {
        @TempDir
        private Path folder;

        @Test
        void theReadFailsNamingBothVersions() throws IOException {
            // given
            Files.writeString(folder.resolve("index.json"), "{\"version\": 2, \"files\": []}");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> ExportedModels.read(folder));

            // then
            Assertions.assertTrue(e.getMessage().contains("has the version 2 of the format, but EvoAl reads the "
                                                          + "version 1"), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a reference to an object that is in no model")
    class UnresolvedReference {
        @TempDir
        private Path folder;

        @Test
        void theReadFailsNamingTheFileAndTheFragment() throws IOException {
            // given
            final Path export = exportOf("ddl-imports");
            copy(export, folder);
            replaceIn(folder.resolve("2.xmi"), "0.xmi#//@types.2\"", "0.xmi#//@types.99\"");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> ExportedModels.read(folder));

            // then
            Assertions.assertTrue(e.getMessage().endsWith("refers to objects that are in no model: "
                                                          + "'file:/work/main.ddl' refers to '//@types.99' of "
                                                          + "'0.xmi'."), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given the namespaces of the languages")
    class Namespaces {
        @ParameterizedTest
        @ValueSource(strings = {"base", "base/definitions", "base/expressions", "base/types", "dl", "ddl", "ol", "mll",
                                "generator", "execution"})
        void everyLanguageIsRegistered(final String language) {
            // given
            ExportedModels.uriOf("file:/x");

            // when
            final EPackage registered = EPackage.Registry.INSTANCE.getEPackage("https://evoal.de/v202704/languages/"
                                                                               + language);

            // then
            Assertions.assertNotNull(registered, language);
        }
    }

    @Nested
    @DisplayName("given the source of a file")
    class Sources {
        @ParameterizedTest
        @ValueSource(strings = {"jar:file:/opt/evoal/modules/core.main.jar!/de/evoal/core/math.dl",
                                "jar:file:/C:/evoal%20x/modules/core.main.jar!/de/evoal/core/math.dl"})
        void anEntryOfAJarIsOnTheClassPath(final String source) {
            // when
            final URI uri = ExportedModels.uriOf(source);

            // then
            Assertions.assertEquals(URI.createURI("classpath:/de/evoal/core/math.dl"), uri);
        }

        @Test
        void aFileKeepsItsUri() {
            // when
            final URI uri = ExportedModels.uriOf("file:/home/a%20b/search.ol");

            // then
            Assertions.assertEquals("/home/a b/search.ol", uri.toFileString());
        }
    }
}
