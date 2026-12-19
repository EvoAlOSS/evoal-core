package de.evoal.models.codegen;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeSet;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Compares the committed code of the models with the code that EMF generates from the metamodels and genmodels.
 */
public class ModelCodeGeneratorTest {
    private static final String COMMAND
            = "mvn -f src/evoal/pom.xml -pl models/de.evoal.models.codegen -P regenerate process-classes";

    /**
     * @return One line for each file that differs, with its path.
     */
    private static List<String> differences(final SortedMap<String, String> committed,
                                            final SortedMap<String, String> generated) {
        final SortedSet<String> names = new TreeSet<>(committed.keySet());
        names.addAll(generated.keySet());

        final List<String> differences = new ArrayList<>();
        for(final String name : names) {
            final String committedText = committed.get(name);
            final String generatedText = generated.get(name);
            if(committedText == null) {
                differences.add("missing: " + name);
            } else if(generatedText == null) {
                differences.add("no longer generated: " + name);
            } else if(!committedText.equals(generatedText)) {
                differences.add("different: " + name);
            }
        }

        return differences;
    }

    private static Path folderOf(final String property) {
        final String folder = System.getProperty(property);

        return Path.of(folder);
    }

    @Nested
    @DisplayName("given the metamodels and genmodels of the models")
    class Models {
        @Test
        public void committedCodeIsTheGeneratedCode() throws IOException {
            // given
            final Path models = folderOf("evoal.models.folder");
            final Path work = folderOf("evoal.models.work");
            final Path codeFolder = models.resolve(ModelCodeGenerator.CODE_FOLDER);
            final SortedMap<String, String> committed = TextFiles.read(codeFolder);

            // when
            final SortedMap<String, String> generated = ModelCodeGenerator.generate(models, work);

            // then
            final List<String> differences = differences(committed, generated);
            final String message = "The code in src-gen of de.evoal.languages.models differs from the code that EMF "
                                   + "generates from its metamodels. The generated code is in " + work
                                   + ". To take it over, run: " + COMMAND + "\n" + String.join("\n", differences);
            Assertions.assertTrue(differences.isEmpty(), message);
        }
    }
}
