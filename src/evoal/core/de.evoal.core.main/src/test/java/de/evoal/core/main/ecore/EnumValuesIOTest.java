package de.evoal.core.main.ecore;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EStructuralFeature;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.ecore.io.EObjectReader;
import de.evoal.core.api.ecore.io.EObjectWriter;

/**
 * Enum data in CSV and JSON files (#402): a literal is written by its name, and a missing value is
 *   not the first literal.
 */
public class EnumValuesIOTest {
    @TempDir
    private Path folder;

    private final Space space = space();

    private final EStructuralFeature colour = space.find("c").orElseThrow();

    private final EStructuralFeature x = space.find("x").orElseThrow();

    private static Space space() {
        final DataDescriptionModule module = LanguageHelper.parse("test.ddl", """
                module test {
                    types:
                        nominal enum 'colour' ( red, 'light, or pale blue', green );
                    data:
                        data 'c' of enum 'colour';
                        quotient real data 'x';
                }
                """);
        final DynamicEClassProvider types = new DynamicEClassProvider();

        return new Space(new EClassProvider(types).eClassFor(module));
    }

    private static List<TypedEObject> read(final EObjectReader reader) throws Exception {
        final List<TypedEObject> rows = new ArrayList<>();
        try(reader) {
            while(reader.hasNext()) {
                rows.add(reader.next());
            }
        }

        return rows;
    }

    private TypedEObject row(final String literal) {
        final EEnum type = (EEnum) colour.getEType();
        final TypedEObject row = space.newEObject();
        row.eSet(x, 0.5);
        if(literal != null) {
            row.eSet(colour, type.getEEnumLiteral(literal));
        }

        return row;
    }

    private File write(final String name, final String text) throws Exception {
        final Path file = folder.resolve(name);
        Files.writeString(file, text);

        return file.toFile();
    }

    /**
     * Writes the rows to a file and reads the file.
     */
    private List<TypedEObject> roundTrip(final List<TypedEObject> rows,
                                         final EObjectWriter writer,
                                         final EObjectReader reader) throws Exception {
        final File file = folder.resolve("data").toFile();
        try(final EObjectWriter initialised = writer.init(file, space)) {
            for(final TypedEObject row : rows) {
                initialised.add(row);
            }
        }

        final EObjectReader initialised = reader.init(file, space);

        return read(initialised);
    }

    /**
     * @return A row per literal and one without a value.
     */
    private List<TypedEObject> rows() {
        return List.of(row("green"), row("light, or pale blue"), row(null), row("red"));
    }

    private void assertSameLiterals(final List<TypedEObject> expected, final List<TypedEObject> actual) {
        Assertions.assertEquals(expected.size(), actual.size());
        for(int i = 0; i < expected.size(); ++i) {
            Assertions.assertEquals(expected.get(i).eIsSet(colour), actual.get(i).eIsSet(colour), "row " + i);
            Assertions.assertSame(expected.get(i).eGet(colour), actual.get(i).eGet(colour), "row " + i);
        }
    }

    @Nested
    @DisplayName("given a CSV file")
    class Csv {
        @Test
        public void theReaderReadsWhatTheWriterWrites() throws Exception {
            // given
            final List<TypedEObject> rows = rows();
            final EObjectWriter writer = new CSVEObjectWriter();
            final EObjectReader reader = new CSVEObjectReader();

            // when
            final List<TypedEObject> read = roundTrip(rows, writer, reader);

            // then
            assertSameLiterals(rows, read);
        }

        @Test
        public void anUnknownLiteralIsAnErrorWithTheData() throws Exception {
            // given
            final File file = write("data.csv", "c,x\r\nred,1\r\nRed,1\r\n");

            // when
            final IllegalArgumentException error = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> read(new CSVEObjectReader().init(file, space)));

            // then
            Assertions.assertEquals("Cannot read the cell 'Red' of column 'c' in line 3: Enum 'colour' has no literal "
                                    + "'Red'.", error.getMessage());
        }
    }

    @Nested
    @DisplayName("given a JSON file")
    class Json {
        @Test
        public void theReaderReadsWhatTheWriterWrites() throws Exception {
            // given
            final List<TypedEObject> rows = rows();
            final EObjectWriter writer = new JsonPropertiesWriter();
            final EObjectReader reader = new JsonEObjectReader();

            // when
            final List<TypedEObject> read = roundTrip(rows, writer, reader);

            // then
            assertSameLiterals(rows, read);
        }

        @Test
        public void anUnknownLiteralIsAnErrorWithTheData() throws Exception {
            // given
            final File file = write("data.json", "[[{\"name\":\"c\",\"value\":\"pink\"}]]");

            // when
            final IllegalArgumentException error = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> read(new JsonEObjectReader().init(file, space)));

            // then
            Assertions.assertEquals("Cannot read the value pink of feature 'c' in object 1: Enum 'colour' has no "
                                    + "literal 'pink'.", error.getMessage());
        }
    }
}
