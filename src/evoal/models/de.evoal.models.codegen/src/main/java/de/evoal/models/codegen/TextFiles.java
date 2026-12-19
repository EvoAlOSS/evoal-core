package de.evoal.models.codegen;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Reads and writes the text files of a folder as a whole, with {@code \n} as the line end on every platform.
 */
final class TextFiles {
    private TextFiles() {
    }

    /**
     * Deletes the folder with its content, if it exists.
     */
    static void delete(final Path folder) throws IOException {
        if(!Files.exists(folder)) {
            return;
        }

        final List<Path> contentFirst;
        try(Stream<Path> paths = Files.walk(folder)) {
            contentFirst = paths.sorted(Comparator.reverseOrder())
                                .toList();
        }

        for(final Path path : contentFirst) {
            Files.delete(path);
        }
    }

    /**
     * @return The text of each file in the folder and its subfolders by its path in the folder, with {@code /}
     *   between the names.
     */
    static SortedMap<String, String> read(final Path folder) throws IOException {
        final List<Path> files;
        try(Stream<Path> paths = Files.walk(folder)) {
            files = paths.filter(Files::isRegularFile)
                         .toList();
        }

        final SortedMap<String, String> texts = new TreeMap<>();
        for(final Path file : files) {
            final String name = folder.relativize(file).toString().replace('\\', '/');
            final String text = Files.readString(file).replace("\r\n", "\n");
            texts.put(name, text);
        }

        return texts;
    }

    /**
     * Writes the texts into files of the folder.
     *
     * @param texts The text of each file by its path in the folder.
     */
    static void write(final Path folder, final Map<String, String> texts) throws IOException {
        for(final Map.Entry<String, String> entry : texts.entrySet()) {
            final String name = entry.getKey();
            final Path file = folder.resolve(name);
            final Path parent = file.getParent();
            Files.createDirectories(parent);

            final String text = entry.getValue();
            Files.writeString(file, text);
        }
    }
}
