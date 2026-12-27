package de.evoal.core.junit.dsl;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.language.api.ExportedSources;
import de.evoal.languages.v202704.base.Module;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.languages.v202704.generator.GeneratorModule;
import de.evoal.languages.v202704.generator.WriteStatement;

public class LanguageHelperTest {
    private static final String FIXTURES = "de/evoal/core/junit/dsl/";

    /**
     * @param fileName A file name, e.g. {@code data.ddl}.
     * @return The file name without its extension, e.g. {@code data}.
     */
    private static String baseNameOf(final String fileName) {
        return fileName.substring(0, fileName.lastIndexOf('.'));
    }

    /**
     * @param name The name of the fixture below the fixture folder, e.g. {@code valid/data.ddl}.
     * @return The text of the fixture.
     */
    private static String fixture(final String name) throws IOException {
        final ClassLoader loader = LanguageHelperTest.class.getClassLoader();
        try(final InputStream input = loader.getResourceAsStream(FIXTURES + name)) {
            Assertions.assertNotNull(input, name);
            final byte[] bytes = input.readAllBytes();

            return new String(bytes, StandardCharsets.UTF_8);
        }
    }

    /**
     * @param name The name of the fixture below the fixture folder, e.g. {@code valid/data.ddl}.
     * @param module The module that the text declares instead of the module of the fixture, e.g. {@code data} for a
     *   text that a test parses as {@code data.ddl}, so that the module name matches the file name.
     * @return The text of the fixture with the other module name.
     */
    private static String fixture(final String name, final String module) throws IOException {
        final String fileName = name.substring(name.lastIndexOf('/') + 1);
        final String path = name.substring(0, name.lastIndexOf('.'));
        final String fixtureModule = "'" + (FIXTURES + path).replace('/', '.') + "'";
        final String text = fixture(name);
        Assertions.assertTrue(text.contains("module " + fixtureModule), fileName);

        return text.replace("module " + fixtureModule, "module '" + module + "'");
    }

    /**
     * @param module A DL module.
     * @return The names of its types.
     */
    private static List<String> typesOf(final EObject module) {
        return ((DefinitionModule) module).getTypes()
                                          .stream()
                                          .map(ClassDefinition::getName)
                                          .toList();
    }

    /**
     * Writes a jar with one entry.
     *
     * @param jar The jar.
     * @param name The name of the entry, e.g. {@code other/data.ddl}.
     * @param text The text of the entry.
     */
    private static void writeJar(final Path jar, final String name, final String text) throws IOException {
        try(final OutputStream output = Files.newOutputStream(jar);
            final ZipOutputStream zip = new ZipOutputStream(output)) {
            final ZipEntry entry = new ZipEntry(name);
            zip.putNextEntry(entry);
            final byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
            zip.write(bytes);
            zip.closeEntry();
        }
    }

    @Nested
    @DisplayName("given a valid file")
    class ValidFile {
        @ParameterizedTest
        @ValueSource(strings = {"data.ddl", "types.dl", "pipeline.generator", "training.mll", "search.ol"})
        public void itsModuleIsReturned(final String file) {
            // when
            final EObject module = LanguageHelper.loadFromClasspath(FIXTURES + "valid/" + file);

            // then
            Assertions.assertInstanceOf(Module.class, module);
        }

        @Test
        public void eachLoadReadsNewModels() {
            // given
            final String name = FIXTURES + "valid/types.dl";

            // when
            final EObject first = LanguageHelper.loadFromClasspath(name);
            final EObject second = LanguageHelper.loadFromClasspath(name);

            // then
            Assertions.assertNotSame(first, second);
            Assertions.assertNotSame(first.eResource().getResourceSet(), second.eResource().getResourceSet());
        }

        @Test
        public void theImportedFilesAreLoadedWithIt() {
            // when
            final EObject module = LanguageHelper.loadFromClasspath(FIXTURES + "valid/search.ol");

            // then
            final Resource resource = module.eResource();
            final List<String> imports = ExportedSources.importsOf(resource)
                                                        .orElseThrow()
                                                        .stream()
                                                        .map(Resource::getURI)
                                                        .map(URI::lastSegment)
                                                        .toList();
            Assertions.assertEquals(List.of("data.ddl"), imports);
        }

        @Test
        public void theElementsKnowTheirLines() {
            // when
            final Module module = LanguageHelper.loadFromClasspath(FIXTURES + "valid/types.dl");

            // then
            final OptionalInt line = ExportedSources.lineOf(module);
            Assertions.assertEquals(OptionalInt.of(4), line);
        }
    }

    @Nested
    @DisplayName("given a file with a syntax error")
    class SyntaxError {
        @ParameterizedTest
        @ValueSource(strings = {"ddl", "dl", "generator", "mll", "ol"})
        public void theErrorIsReportedWithFileAndLine(final String extension) {
            // given
            final String name = FIXTURES + "syntax/syntax." + extension;

            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                                                                        () -> LanguageHelper.loadFromClasspath(name));

            // then
            final String message = error.getMessage();
            final boolean namesTheFile = message.contains("'" + name + "'");
            final boolean namesTheLine = message.contains(name + ":");
            Assertions.assertTrue(namesTheFile, message);
            Assertions.assertTrue(namesTheLine, message);
        }

        @Test
        public void theMessageOfEvoalLangIsReported() {
            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                    () -> LanguageHelper.loadFromClasspath(FIXTURES + "syntax/syntax.generator"));

            // then
            final String message = error.getMessage();
            final boolean hasTheMessage = message.contains("syntax.generator:3:1: error: Expecting token of type "
                                                           + "'begin' but found `}`.");
            Assertions.assertTrue(hasTheMessage, message);
        }
    }

    @Nested
    @DisplayName("given a file with an unresolved reference")
    class LinkingError {
        @ParameterizedTest
        @ValueSource(strings = {"ddl", "dl", "generator", "mll", "ol"})
        public void theUnresolvedNameIsReported(final String extension) {
            // given
            final String name = FIXTURES + "linking/linking." + extension;

            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                                                                        () -> LanguageHelper.loadFromClasspath(name));

            // then
            final String message = error.getMessage();
            final boolean namesTheFile = message.contains("'" + name + "'");
            final boolean namesTheReference = message.contains("'unknown'");
            Assertions.assertTrue(namesTheFile, message);
            Assertions.assertTrue(namesTheReference, message);
        }

        @Test
        public void theMessageOfEvoalLangIsReported() {
            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                    () -> LanguageHelper.loadFromClasspath(FIXTURES + "linking/linking.dl"));

            // then
            final String message = error.getMessage();
            final boolean hasTheMessage = message.contains("linking.dl:2:27: error: Could not resolve reference to "
                                                           + "ClassDefinition named 'unknown'.");
            Assertions.assertTrue(hasTheMessage, message);
        }
    }

    @Nested
    @DisplayName("given a file name with an unknown extension")
    class UnknownExtension {
        @ParameterizedTest
        @ValueSource(strings = {"valid/search.OL", "valid/search.ol.txt", "valid/search", "valid.v1/search"})
        public void theFileIsRejected(final String file) {
            // given
            final String name = FIXTURES + file;

            // when
            final IllegalArgumentException error = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> LanguageHelper.loadFromClasspath(name));

            // then
            final String message = error.getMessage();
            final boolean namesTheExtension = message.contains("unknown extension");
            Assertions.assertTrue(namesTheExtension, message);
        }
    }

    @Nested
    @DisplayName("given a file that is not on the class path")
    class MissingFile {
        @Test
        public void theFileIsRejected() {
            // given
            final String name = FIXTURES + "missing.ol";

            // when
            final IllegalArgumentException error = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> LanguageHelper.loadFromClasspath(name));

            // then
            final String message = error.getMessage();
            final boolean namesTheFile = message.contains("'" + name + "'");
            Assertions.assertTrue(namesTheFile, message);
        }
    }

    @Nested
    @DisplayName("given the text of a valid file")
    class ValidText {
        @ParameterizedTest
        @ValueSource(strings = {"data.ddl", "types.dl", "pipeline.generator", "training.mll", "search.ol"})
        public void itsModuleIsReturned(final String file) throws IOException {
            // given
            final String text = fixture("valid/" + file, baseNameOf(file));

            // when
            final EObject module = LanguageHelper.parse(file, text);

            // then
            Assertions.assertInstanceOf(Module.class, module);
        }

        @Test
        public void theFileNameIsTheUriOfTheResource() throws IOException {
            // given
            final String text = fixture("valid/data.ddl", "renamed");

            // when
            final EObject module = LanguageHelper.parse("renamed.ddl", text);

            // then
            final Resource resource = module.eResource();
            final URI uri = resource.getURI();
            final String uriText = uri.toString();
            Assertions.assertEquals("renamed.ddl", uriText);
        }

        @Test
        public void theExpressionsKnowTheirTexts() {
            // given
            final String text = """
                    module test {
                        const real 'c' := 1.0 + /* the second */ 2.0;
                    }
                    """;

            // when
            final DefinitionModule module = LanguageHelper.parse("test.dl", text);

            // then
            final Expression value = module.getConstants()
                                           .getFirst()
                                           .getValue();
            final Optional<String> valueText = ExportedSources.textOf(value);
            Assertions.assertEquals(Optional.of("1.0 + 2.0"), valueText);
        }

        @Test
        public void aFileOfAFolderIsCheckedUnderItsPath() {
            // given
            final String text = """
                    module de.example.types {
                        type 'example' {}
                    }
                    """;

            // when
            final DefinitionModule module = LanguageHelper.parse("de/example/types.dl", text);

            // then
            Assertions.assertEquals("de.example.types", module.getName());
        }
    }

    @Nested
    @DisplayName("given a text with a syntax error")
    class TextWithSyntaxError {
        @ParameterizedTest
        @ValueSource(strings = {"ddl", "dl", "generator", "mll", "ol"})
        public void theErrorIsReportedWithFileAndLine(final String extension) throws IOException {
            // given
            final String text = fixture("syntax/syntax." + extension, "broken");
            final String fileName = "broken." + extension;

            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                                                                        () -> LanguageHelper.parse(fileName, text));

            // then: the file is named as the test names it, without the temporary folder
            final String message = error.getMessage();
            final boolean startsWithTheFile = message.contains("\n" + fileName + ":");
            Assertions.assertTrue(startsWithTheFile, message);
        }
    }

    @Nested
    @DisplayName("given a text with an unresolved reference")
    class TextWithLinkingError {
        @ParameterizedTest
        @ValueSource(strings = {"ddl", "dl", "generator", "mll", "ol"})
        public void theUnresolvedNameIsReported(final String extension) throws IOException {
            // given
            final String text = fixture("linking/linking." + extension, "linking");
            final String fileName = "linking." + extension;

            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                                                                        () -> LanguageHelper.parse(fileName, text));

            // then
            final String message = error.getMessage();
            final boolean namesTheReference = message.contains("'unknown'");
            Assertions.assertTrue(namesTheReference, message);
        }
    }

    @Nested
    @DisplayName("given a text whose module does not match its file name")
    class TextWithOtherModuleName {
        @Test
        public void theMessageOfEvoalLangIsReported() {
            // given
            final String text = """
                    module other {
                    }
                    """;

            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                                                                        () -> LanguageHelper.parse("test.dl", text));

            // then
            final String message = error.getMessage();
            final boolean hasTheMessage = message.contains("test.dl:1:8: error: The filename is expected to be "
                                                           + "'other.dl'.");
            Assertions.assertTrue(hasTheMessage, message);
        }
    }

    @Nested
    @DisplayName("given a text whose file name has an unknown extension")
    class TextWithUnknownExtension {
        @Test
        public void theTextIsRejected() {
            // when
            final IllegalArgumentException error = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> LanguageHelper.parse("data.txt", ""));

            // then
            final String message = error.getMessage();
            final boolean namesTheExtension = message.contains("unknown extension");
            Assertions.assertTrue(namesTheExtension, message);
        }
    }

    @Nested
    @DisplayName("given a valid file outside the class path")
    class FileOutsideTheClasspath {
        @TempDir
        Path folder;

        @Test
        public void aFileOfAFolderOfAClassLoaderIsLoaded() throws IOException {
            // given
            final Path file = folder.resolve("other/data.ddl");
            final Path parent = file.getParent();
            Files.createDirectories(parent);
            final String text = fixture("valid/data.ddl", "other.data");
            Files.writeString(file, text);
            final URL root = folder.toUri().toURL();

            // when
            final EObject module;
            try(final URLClassLoader classpath = new URLClassLoader(new URL[] {root}, null)) {
                module = LanguageHelper.loadFromClasspath("other/data.ddl", classpath);
            }

            // then
            Assertions.assertInstanceOf(Module.class, module);
        }

        @Test
        public void aDlFileOfAJarOfAClassLoaderIsLoadedAsAModule() throws IOException {
            // given
            final Path jar = folder.resolve("other.jar");
            final String text = fixture("valid/types.dl", "other.types");
            writeJar(jar, "other/types.dl", text);
            final URL url = jar.toUri().toURL();

            // when
            final EObject module;
            try(final URLClassLoader classpath = new URLClassLoader(new URL[] {url}, null)) {
                module = LanguageHelper.loadFromClasspath("other/types.dl", classpath);
            }

            // then: an entry of a jar has a class path URI, as in a run
            final String uri = module.eResource()
                                     .getURI()
                                     .toString();
            Assertions.assertInstanceOf(Module.class, module);
            Assertions.assertEquals("classpath:/other/types.dl", uri);
        }

        @Test
        public void aDdlFileOfAJarOfAClassLoaderIsLoaded() throws IOException {
            // given
            final Path jar = folder.resolve("other.jar");
            final String text = fixture("valid/data.ddl", "other.data");
            writeJar(jar, "other/data.ddl", text);
            final URL url = jar.toUri().toURL();

            // when
            final EObject module;
            try(final URLClassLoader classpath = new URLClassLoader(new URL[] {url}, null)) {
                module = LanguageHelper.loadFromClasspath("other/data.ddl", classpath);
            }

            // then
            final String uri = module.eResource()
                                     .getURI()
                                     .toString();
            Assertions.assertInstanceOf(Module.class, module);
            Assertions.assertEquals("classpath:/other/data.ddl", uri);
        }

        @Test
        public void aFileOfTheFileSystemIsLoaded() throws IOException {
            // given
            final Path file = folder.resolve("data.ddl");
            final String text = fixture("valid/data.ddl", "data");
            Files.writeString(file, text);

            // when
            final EObject module = LanguageHelper.loadFromFile(file);

            // then
            Assertions.assertInstanceOf(Module.class, module);
        }

        @Test
        public void aMissingFileOfTheFileSystemIsRejected() {
            // given
            final Path file = folder.resolve("missing.ddl");

            // when
            final IllegalArgumentException error = Assertions.assertThrows(IllegalArgumentException.class,
                                                                           () -> LanguageHelper.loadFromFile(file));

            // then
            final String message = error.getMessage();
            final boolean namesTheFile = message.contains("'" + file + "'");
            Assertions.assertTrue(namesTheFile, message);
        }
    }

    @Nested
    @DisplayName("given a DL file that a jar of the JVM and a jar of a class loader hold")
    class FileOfTwoJars {
        private static final String NAME = "other/types.dl";

        /**
         * The jar of the class loader, whose type is {@code 'of-the-loader'}.
         */
        private Path jar;

        /**
         * The jar of the JVM, whose type is {@code 'of-the-jvm'}.
         */
        private Path jvmJar;

        /**
         * The places of a JVM with the jar.
         */
        private LanguageHelper.SearchPlaces jvm;

        @TempDir
        Path folder;

        @BeforeEach
        public void writeJars() throws IOException {
            jar = folder.resolve("loader.jar");
            jvmJar = folder.resolve("jvm.jar");
            writeJar(jar, NAME, "module other.types { type 'of-the-loader' {} }");
            writeJar(jvmJar, NAME, "module other.types { type 'of-the-jvm' {} }");
            final List<Path> searchPath = List.of();
            final List<Path> entries = List.of(jvmJar);
            jvm = LanguageHelper.SearchPlaces.of(searchPath, entries);
        }

        @Test
        public void theFileOfTheClassLoaderIsLoaded() throws IOException {
            // given
            final URL url = jar.toUri().toURL();
            final List<Path> entries = List.of(jar);

            // when
            final EObject module;
            try(final URLClassLoader classpath = new URLClassLoader(new URL[] {url}, null)) {
                module = LanguageHelper.load(NAME, classpath, entries, jvm);
            }

            // then
            final List<String> types = typesOf(module);
            Assertions.assertEquals(List.of("of-the-loader"), types);
        }

        @Test
        public void anImportIsReadFromTheClassLoader() throws IOException {
            // given
            final Path classes = folder.resolve("classes");
            final Path main = classes.resolve("other/main.dl");
            final Path parent = main.getParent();
            Files.createDirectories(parent);
            Files.writeString(main, """
                    import "definitions" from 'other.types';

                    module other.main { type 'derived' extends 'of-the-loader' {} }
                    """);
            final URL classesUrl = classes.toUri().toURL();
            final URL url = jar.toUri().toURL();
            final List<Path> entries = List.of(classes, jar);

            // when
            final EObject module;
            try(final URLClassLoader classpath = new URLClassLoader(new URL[] {classesUrl, url}, null)) {
                module = LanguageHelper.load("other/main.dl", classpath, entries, jvm);
            }

            // then
            final List<String> types = typesOf(module);
            Assertions.assertEquals(List.of("derived"), types);
        }

        @Test
        public void theFileOfTheJvmIsLoadedIfTheClassLoaderAsksItsParentFirst() throws IOException {
            // given
            final URL url = jar.toUri().toURL();
            final URL jvmUrl = jvmJar.toUri().toURL();
            final List<Path> entries = List.of(jar);

            // when
            final EObject module;
            try(final URLClassLoader parent = new URLClassLoader(new URL[] {jvmUrl}, null);
                final URLClassLoader classpath = new URLClassLoader(new URL[] {url}, parent)) {
                module = LanguageHelper.load(NAME, classpath, entries, jvm);
            }

            // then
            final List<String> types = typesOf(module);
            Assertions.assertEquals(List.of("of-the-jvm"), types);
        }
    }

    @Nested
    @DisplayName("given a file that changes between two loads")
    class ChangedFile {
        @TempDir
        Path folder;

        /**
         * @param name The name of a file on the class path.
         * @param urls The folders and jars of the class path.
         * @return The module of the file, loaded with a new class loader.
         */
        private static EObject loadFrom(final String name, final URL... urls) throws IOException {
            try(final URLClassLoader classpath = new URLClassLoader(urls, null)) {
                return LanguageHelper.loadFromClasspath(name, classpath);
            }
        }

        @Test
        public void theChangedFileIsExportedAgain() throws IOException {
            // given
            final Path file = folder.resolve("types.dl");
            Files.writeString(file, "module types { type 'first' {} }");
            final EObject before = LanguageHelper.loadFromFile(file);

            // when
            Files.writeString(file, "module types { type 'second' {} }");
            final EObject after = LanguageHelper.loadFromFile(file);

            // then
            Assertions.assertEquals(List.of("first"), typesOf(before));
            Assertions.assertEquals(List.of("second"), typesOf(after));
        }

        @Test
        public void aChangedImportIsExportedAgain() throws IOException {
            // given
            final Path base = folder.resolve("other/base.dl");
            final Path main = folder.resolve("other/main.dl");
            Files.createDirectories(base.getParent());
            Files.writeString(base, "module other.base { type 'first' {} }");
            Files.writeString(main, """
                    import "definitions" from 'other.base';

                    module other.main { type 'derived' extends 'first' {} }
                    """);
            final URL root = folder.toUri().toURL();

            // when
            final EObject before;
            final EObject after;
            try(final URLClassLoader classpath = new URLClassLoader(new URL[] {root}, null)) {
                before = LanguageHelper.loadFromClasspath("other/main.dl", classpath);
                Files.writeString(base, "module other.base { type 'first' {} type 'second' {} }");
                after = LanguageHelper.loadFromClasspath("other/main.dl", classpath);
            }

            // then
            final EObject importedBefore = ExportedSources.importsOf(before.eResource())
                                                          .orElseThrow()
                                                          .getFirst()
                                                          .getContents()
                                                          .getFirst();
            final EObject importedAfter = ExportedSources.importsOf(after.eResource())
                                                         .orElseThrow()
                                                         .getFirst()
                                                         .getContents()
                                                         .getFirst();
            Assertions.assertEquals(List.of("first"), typesOf(importedBefore));
            Assertions.assertEquals(List.of("first", "second"), typesOf(importedAfter));
        }

        @Test
        public void aChangedDlFileOfAJarIsExportedAgain() throws IOException {
            // given
            final Path jar = folder.resolve("other.jar");
            final URL url = jar.toUri().toURL();

            // when
            writeJar(jar, "other/types.dl", "module other.types { type 'first' {} }");
            final EObject before = loadFrom("other/types.dl", url);
            writeJar(jar, "other/types.dl", "module other.types { type 'second' {} }");
            final EObject after = loadFrom("other/types.dl", url);

            // then
            Assertions.assertEquals(List.of("first"), typesOf(before));
            Assertions.assertEquals(List.of("second"), typesOf(after));
        }

        @Test
        public void aJarThatGetsItsFirstDslFileIsSearched() throws IOException {
            // given
            final Path main = folder.resolve("classes/other/main.dl");
            final Path parent = main.getParent();
            Files.createDirectories(parent);
            Files.writeString(main, "module other.main { type 'first' {} }");
            final URL classes = folder.resolve("classes").toUri().toURL();
            final Path jar = folder.resolve("other.jar");
            final URL url = jar.toUri().toURL();
            writeJar(jar, "other/readme.txt", "no DSL file");
            loadFrom("other/main.dl", classes, url);

            // when
            writeJar(jar, "other/base.dl", "module other.base { type 'base' {} }");
            Files.writeString(main, """
                    import "definitions" from 'other.base';

                    module other.main { type 'second' extends 'base' {} }
                    """);
            final EObject after = loadFrom("other/main.dl", classes, url);

            // then
            Assertions.assertEquals(List.of("second"), typesOf(after));
        }

        @Test
        public void aChangedDdlFileOfAJarIsExportedAgain() throws IOException {
            // given
            final Path jar = folder.resolve("other.jar");
            final URL url = jar.toUri().toURL();
            final String text = fixture("valid/data.ddl", "other.data");
            writeJar(jar, "other/data.ddl", text);
            loadFrom("other/data.ddl", url);

            // when
            writeJar(jar, "other/data.ddl", "module other.data { broken }");

            // then
            Assertions.assertThrows(IllegalStateException.class, () -> loadFrom("other/data.ddl", url));
        }

        @Test
        public void theExportDoesNotReadTheModelsOfAnEcoreType() throws IOException {
            // given: the cache does not compare the .ecore files, as evoal-lang does not even miss them
            final Path ecore = folder.resolve("de/evoal/core/ecore.dl");
            final Path data = folder.resolve("other/data.ddl");
            final Path ecoreParent = ecore.getParent();
            final Path dataParent = data.getParent();
            Files.createDirectories(ecoreParent);
            Files.createDirectories(dataParent);
            Files.writeString(ecore, """
                    module 'de.evoal.core.ecore' {
                        abstract type 'ecore-model' {}
                        type EcoreType { files : array string; root : string; }
                    }
                    """);
            Files.writeString(data, """
                    import "definitions" from 'de.evoal.core.ecore';

                    module 'other.data' {
                        data:
                            @EcoreType { files := [ "missing.ecore" ]; root := "missing.ecore#//Missing"; }
                            data 'model' of instance 'ecore-model';
                    }
                    """);
            final URL root = folder.toUri().toURL();

            // when
            final EObject module = loadFrom("other/data.ddl", root);

            // then
            Assertions.assertInstanceOf(Module.class, module);
        }
    }

    @Nested
    @DisplayName("given a file with overrides")
    class FileWithOverrides {
        private static final String GENERATOR = """
                module run {
                    pipeline 'p' [ ]
                    begin
                        write "a.csv" with 10 samples from executing ['p'];
                    end
                }
                """;

        @TempDir
        Path folder;

        /**
         * @return The text of the count of the first statement of the generator, e.g. {@code 10}.
         */
        private static Optional<String> countOf(final GeneratorModule module) {
            final WriteStatement write = (WriteStatement) module.getBody()
                                                                .getStatements()
                                                                .getFirst();
            final Expression count = write.getCount();

            return ExportedSources.textOf(count);
        }

        @Test
        public void theOverridesChangeTheValuesOfTheFile() throws IOException {
            // given
            final Path file = folder.resolve("run.generator");
            Files.writeString(file, GENERATOR);
            final List<String> overrides = List.of("/body/statements[1]/count := 20");

            // when
            final GeneratorModule module = LanguageHelper.loadFromFile(file, overrides);

            // then
            Assertions.assertEquals(Optional.of("20"), countOf(module));
        }

        @Test
        public void theSameFileWithOtherOverridesIsExportedAgain() throws IOException {
            // given
            final Path file = folder.resolve("run.generator");
            Files.writeString(file, GENERATOR);
            final List<String> twenty = List.of("/body/statements[1]/count := 20");
            final List<String> thirty = List.of("/body/statements[1]/count := 30");

            // when
            final GeneratorModule withTwenty = LanguageHelper.loadFromFile(file, twenty);
            final GeneratorModule withThirty = LanguageHelper.loadFromFile(file, thirty);
            final GeneratorModule withoutOverrides = LanguageHelper.loadFromFile(file);

            // then
            Assertions.assertEquals(Optional.of("20"), countOf(withTwenty));
            Assertions.assertEquals(Optional.of("30"), countOf(withThirty));
            Assertions.assertEquals(Optional.of("10"), countOf(withoutOverrides));
        }
    }

    @Nested
    @DisplayName("given no EVOAL_LANG_HOME")
    class MissingHome {
        @Test
        public void theMessageNamesTheVariableAndTheScript() {
            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                                                                        () -> LanguageHelper.homeOf(null));

            // then
            final String message = error.getMessage();
            final boolean namesTheVariable = message.contains("The environment variable EVOAL_LANG_HOME is not set");
            final boolean namesTheScript = message.contains("ci/setup-evoal-lang.sh <folder>");
            Assertions.assertTrue(namesTheVariable, message);
            Assertions.assertTrue(namesTheScript, message);
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " "})
        public void aBlankVariableIsNotSet(final String value) {
            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                                                                        () -> LanguageHelper.homeOf(value));

            // then
            Assertions.assertEquals(LanguageHelper.MISSING_HOME, error.getMessage());
        }
    }

    @Nested
    @DisplayName("given an EVOAL_LANG_HOME without Node.js or evoal-lang")
    class IncompleteHome {
        @TempDir
        Path home;

        @Test
        public void aFolderWithoutEvoalLangIsRejected() throws IOException {
            // given
            final Path node = home.resolve("node/bin/node");
            Files.createDirectories(node.getParent());
            Files.writeString(node, "");

            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                    () -> LanguageHelper.homeOf(home.toString()));

            // then
            final String message = error.getMessage();
            final boolean namesTheFolder = message.contains("The folder " + home.toAbsolutePath().normalize()
                                                            + " of the environment variable EVOAL_LANG_HOME");
            final boolean namesTheScript = message.contains("ci/setup-evoal-lang.sh <folder>");
            Assertions.assertTrue(namesTheFolder, message);
            Assertions.assertTrue(namesTheScript, message);
        }

        @Test
        public void aFolderWithoutNodeIsRejected() throws IOException {
            // given
            final Path tool = home.resolve("language-server/evoal-lang.cjs");
            Files.createDirectories(tool.getParent());
            Files.writeString(tool, "");

            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                    () -> LanguageHelper.homeOf(home.toString()));

            // then
            final String message = error.getMessage();
            final boolean namesNode = message.contains("has no Node.js (node/bin/node)");
            Assertions.assertTrue(namesNode, message);
        }

        @Test
        public void aCompleteFolderIsAccepted() throws IOException {
            // given
            final Path node = home.resolve("node/bin/node");
            final Path tool = home.resolve("language-server/evoal-lang.cjs");
            Files.createDirectories(node.getParent());
            Files.createDirectories(tool.getParent());
            Files.writeString(node, "");
            Files.writeString(tool, "");

            // when
            final Path folder = LanguageHelper.homeOf(home.toString());

            // then
            Assertions.assertEquals(home.toAbsolutePath().normalize(), folder);
        }
    }
}
