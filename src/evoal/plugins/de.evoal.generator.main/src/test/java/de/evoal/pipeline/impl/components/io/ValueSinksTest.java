package de.evoal.pipeline.impl.components.io;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.pipeline.api.values.PipelineValues;

/**
 * The sinks that write named pipeline values: {@link TemplateSink} and {@link CsvValueWriter}.
 */
public class ValueSinksTest {
    private final InterpreterState context = new InterpreterState();

    @TempDir
    private Path folder;

    /**
     * Publishes the value {@code correlations}, two rows with a comma in a value, a negative small
     *   number and a missing lower bound.
     */
    @BeforeEach
    public void publishValues() {
        final Map<String, Object> first = row("first", "x:0", "second", "x:1", "n", 1000,
                                              "coefficient", 0.8031, "lower", null);
        final Map<String, Object> second = row("first", "x:0", "second", "x,2", "n", 12,
                                               "coefficient", -1.0E-4, "lower", 0.5);
        final List<Map<String, Object>> correlations = List.of(first, second);
        final PipelineValues values = PipelineValues.of(context);
        values.beginExecution();
        values.put("correlations", correlations);
    }

    private String read(final File file) throws IOException {
        final Path path = file.toPath();

        return Files.readString(path, StandardCharsets.UTF_8);
    }

    private static Map<String, Object> row(final Object... keysAndValues) {
        final Map<String, Object> row = new LinkedHashMap<>();
        for(int i = 0; i < keysAndValues.length; i += 2) {
            row.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }

        return row;
    }

    @Nested
    @DisplayName("given a template sink in a folder of templates")
    class Template {
        @Test
        public void aMissingValueIsAnError() {
            // given
            final List<String> correlations = List.of("correlations");
            final List<String> unknown = List.of("unknown");

            // when
            final Executable renderingAMissingValue = () -> render("<#list correlations as c>${c.lower}\n</#list>",
                                                                   correlations);
            final Executable renderingAnUnknownValue = () -> render("x", unknown);

            // then
            Assertions.assertThrows(IllegalStateException.class, renderingAMissingValue);
            Assertions.assertThrows(IllegalArgumentException.class, renderingAnUnknownValue);
        }

        @Test
        public void anIncludeIsFoundByItsExactNameAfterTheTemplateSetsALocale() throws IOException {
            // given
            final List<String> noValues = List.of();
            final Map<String, String> includes = Map.of("common.ftl", "common", "common_de.ftl", "localized");

            // when
            final String text = render("<#setting locale=\"de\"><#include \"common.ftl\">", noValues, includes);

            // then
            Assertions.assertEquals("common", text);
        }

        @Test
        public void anIncludeIsFoundByItsExactNameAtTheRootLocale() throws IOException {
            // given
            final List<String> noValues = List.of();
            final Map<String, String> includes = Map.of("common.ftl", "common", "common_.ftl", "stray");

            // when
            final String text = render("<#include \"common.ftl\">", noValues, includes);

            // then
            Assertions.assertEquals("common", text);
        }

        private String render(final String text, final List<String> values) throws IOException {
            final Map<String, String> noIncludes = Map.of();

            return render(text, values, noIncludes);
        }

        /**
         * Renders the template {@code t.ftl} after writing the given files into its folder.
         */
        private String render(final String text, final List<String> values, final Map<String, String> files)
                throws IOException {
            for(final Map.Entry<String, String> file : files.entrySet()) {
                final String name = file.getKey();
                final String content = file.getValue();
                final Path path = folder.resolve(name);
                Files.writeString(path, content, StandardCharsets.UTF_8);
            }

            final Path templatePath = folder.resolve("t.ftl");
            Files.writeString(templatePath, text, StandardCharsets.UTF_8);
            final File template = templatePath.toFile();
            final File output = folder.resolve("out/result.ddl")
                                      .toFile();

            final TemplateSink sink = new TemplateSink(template, output, values);
            sink.setContext(context);
            sink.streamEnded();

            return read(output);
        }

        @Test
        public void templatesCannotCreateJavaObjects() {
            // given
            final List<String> correlations = List.of("correlations");

            // when
            final Executable rendering = () -> render("<#assign e = \"freemarker.template.utility.Execute\"?new()>"
                                                      + "${e(\"id\")}", correlations);

            // then
            Assertions.assertThrows(IllegalStateException.class, rendering);
        }

        @Test
        public void theTemplateIsFoundByItsExactNameAtTheRootLocale() throws IOException {
            // given
            final List<String> noValues = List.of();
            final Map<String, String> strayVariant = Map.of("t_.ftl", "stray");

            // when
            final String text = render("template", noValues, strayVariant);

            // then
            Assertions.assertEquals("template", text);
        }

        @Test
        public void theValuesAreRenderedWithLocaleIndependentNumbers() throws IOException {
            // given
            final List<String> correlations = List.of("correlations");

            // when
            final String text = render("<#list correlations as c>"
                                       + "${c.first}/${c.second}: ${c.coefficient} (${c.n})\n"
                                       + "</#list>", correlations);

            // then
            Assertions.assertEquals("x:0/x:1: 0.8031 (1000)\nx:0/x,2: -0.0001 (12)\n", text);
        }
    }

    @Nested
    @DisplayName("given a CSV value writer")
    class Csv {
        @Test
        public void anEmptyListWritesAnEmptyFile() throws IOException {
            // given
            final List<Map<String, Object>> noRows = List.of();
            final PipelineValues values = PipelineValues.of(context);
            values.put("empty", noRows);

            // when
            final File output = write("empty");

            // then
            final String text = read(output);
            Assertions.assertEquals("", text);
        }

        @Test
        public void everyMapIsARowWithTheKeysAsColumns() throws IOException {
            // when
            final File output = write("correlations");

            // then
            final String text = read(output);
            Assertions.assertEquals("first,second,n,coefficient,lower\n"
                                    + "x:0,x:1,1000,0.8031,\n"
                                    + "x:0,\"x,2\",12,-1.0E-4,0.5\n",
                                    text);
        }

        @Test
        public void rowsWithDifferentKeysOrNestedValuesAreRejected() {
            // given
            final Map<String, Object> rowWithA = row("a", 1);
            final Map<String, Object> rowWithB = row("b", 2);
            final List<Map<String, Object>> different = List.of(rowWithA, rowWithB);
            final List<Integer> listValue = List.of(1);
            final Map<String, Object> rowWithAList = new HashMap<>();
            rowWithAList.put("a", listValue);
            final List<Map<String, Object>> nested = new ArrayList<>();
            nested.add(rowWithAList);
            final PipelineValues values = PipelineValues.of(context);
            values.put("different", different);
            values.put("nested", nested);

            // when
            final Executable writingDifferentKeys = () -> write("different");
            final Executable writingNestedValues = () -> write("nested");

            // then
            Assertions.assertThrows(IllegalStateException.class, writingDifferentKeys);
            Assertions.assertThrows(IllegalStateException.class, writingNestedValues);
        }

        /**
         * @return The CSV file of the named value.
         */
        private File write(final String name) {
            final File output = folder.resolve("out/values.csv")
                                      .toFile();
            final CsvValueWriter writer = new CsvValueWriter(name, output);
            writer.setContext(context);
            writer.streamEnded();

            return output;
        }
    }
}
