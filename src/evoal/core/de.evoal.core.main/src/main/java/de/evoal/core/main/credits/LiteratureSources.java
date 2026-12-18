package de.evoal.core.main.credits;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * The literature of a module that the credits check needs besides its own credits files: the
 *   keys that its DL types and declarations name ({@code @Literature}) and the BibTeX entries
 *   of the modules it depends on.
 *
 * @param dlCitations The keys of the module's DL files, each with the DL definitions that name
 *   it ({@code '<module>.<name>'}), in the order of the files.
 * @param dependencyEntries The keys of the {@value CreditsFiles#CITATIONS_FILE} files of the
 *   dependencies, each with the file that defines it.
 * @param problems The DL files that could not be read, e.g. since a brace is not closed.
 */
public record LiteratureSources(Map<String, List<String>> dlCitations,
                                Map<String, String> dependencyEntries,
                                List<String> problems) {
    /**
     * No DL files and no dependencies.
     */
    public static final LiteratureSources NONE = new LiteratureSources(Map.of(), Map.of(), List.of());

    public LiteratureSources {
        dlCitations = Collections.unmodifiableMap(new LinkedHashMap<>(dlCitations));
        dependencyEntries = Collections.unmodifiableMap(new LinkedHashMap<>(dependencyEntries));
        problems = List.copyOf(problems);
    }

    /**
     * Reads the DL files of the module and the citations of its dependencies.
     *
     * @param classesFolder The output folder of the module ({@code target/classes}). Its DL
     *   files are read, its own {@value CreditsFiles#CITATIONS_FILE} is not a dependency.
     * @param classpath The class loader with the module and its dependencies, which finds the citations
     *   of the dependencies.
     */
    public static LiteratureSources read(final Path classesFolder, final ClassLoader classpath) throws IOException {
        final Map<String, List<String>> dlCitations = new LinkedHashMap<>();
        final List<String> problems = new ArrayList<>();
        readDlFiles(classesFolder, dlCitations, problems);

        return new LiteratureSources(dlCitations, readDependencyEntries(classesFolder, classpath), problems);
    }

    /**
     * Reads the DL files in the folder with {@link LiteratureTextReader}.
     *
     * @param dlCitations Gets the keys with the definitions that name them.
     * @param problems Gets a message for each file that the reader cannot follow. Its keys would be
     *   lost silently otherwise.
     */
    private static void readDlFiles(final Path classesFolder,
                                    final Map<String, List<String>> dlCitations,
                                    final List<String> problems) throws IOException {
        for(final Path file : dlFilesIn(classesFolder)) {
            final byte[] content = Files.readAllBytes(file);
            final String text = new String(content, StandardCharsets.UTF_8);
            final List<LiteratureTextReader.Citation> citations;
            try {
                citations = LiteratureTextReader.read(text);
            } catch(final IllegalArgumentException e) {
                final Path name = classesFolder.relativize(file);
                problems.add("Cannot read the @Literature of the DL file " + name + ": " + e.getMessage() + ".");
                continue;
            }

            for(final LiteratureTextReader.Citation citation : citations) {
                final String citer = "'" + citation.definition() + "'";
                citation.keys()
                        .forEach(key -> dlCitations.computeIfAbsent(key, newKey -> new ArrayList<>())
                                                   .add(citer));
            }
        }
    }

    /**
     * @return The DL files in the folder and its subfolders, sorted.
     */
    private static List<Path> dlFilesIn(final Path folder) throws IOException {
        if(!Files.isDirectory(folder)) {
            return List.of();
        }

        try(Stream<Path> files = Files.walk(folder)) {
            return files.filter(Files::isRegularFile)
                        .filter(file -> file.getFileName().toString().endsWith(".dl"))
                        .sorted()
                        .toList();
        }
    }

    /**
     * @return The keys of the citations files on the class path except the module's own one,
     *   each with the file. The first file wins if two define the same key.
     */
    private static Map<String, String> readDependencyEntries(final Path classesFolder, final ClassLoader classpath) throws IOException {
        final Map<String, String> entries = new LinkedHashMap<>();
        final Path ownFile = classesFolder.resolve(CreditsFiles.FOLDER).resolve(CreditsFiles.CITATIONS_FILE).toAbsolutePath().normalize();

        final Enumeration<URL> files = classpath.getResources(CreditsFiles.FOLDER + "/" + CreditsFiles.CITATIONS_FILE);
        while(files.hasMoreElements()) {
            final URL file = files.nextElement();
            if(isFile(file, ownFile)) {
                continue;
            }

            final String text;
            try(InputStream stream = file.openStream()) {
                text = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            }

            try {
                BibTeXParser.parse(text)
                            .forEach(entry -> entries.putIfAbsent(entry.key(), file.toString()));
            } catch(final IllegalArgumentException e) {
                // checked by the build of the dependency
            }
        }

        return entries;
    }

    private static boolean isFile(final URL url, final Path file) {
        if(!"file".equals(url.getProtocol())) {
            return false;
        }

        try {
            return Path.of(url.toURI()).toAbsolutePath().normalize().equals(file);
        } catch(final URISyntaxException e) {
            return false;
        }
    }
}
