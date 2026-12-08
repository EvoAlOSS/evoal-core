package de.evoal.core.arff;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.io.EObjectReader;
import de.evoal.core.api.ecore.io.EObjectWriter;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.core.arff.io.ArffEObjectReader;
import de.evoal.core.arff.io.ArffEObjectWriter;

/**
 * Writing an ARFF file and reading it back gives the same values, and a feature without a
 *   value is missing again (#356, #404).
 */
public class ArffEObjectWriterTest {
    private MissingValuesData data;

    @TempDir
    private Path folder;

    private void assertSameValues(final TypedEObject expected, final TypedEObject actual) {
        for(final EStructuralFeature feature : data.space) {
            final String name = feature.getName();
            Assertions.assertEquals(expected.eIsSet(feature), actual.eIsSet(feature), name);
            Assertions.assertEquals(expected.eGet(feature), actual.eGet(feature), name);
        }
    }

    private TypedEObject row(final Double x, final Integer n, final Boolean b, final String s) {
        final TypedEObject row = data.space.newEObject();
        if(x != null) row.eSet(data.x, x);
        if(n != null) row.eSet(data.n, n);
        if(b != null) row.eSet(data.b, b);
        if(s != null) row.eSet(data.s, s);

        return row;
    }

    @BeforeEach
    void setUp() throws Exception {
        data = new MissingValuesData(folder);
    }

    private List<TypedEObject> writeAndRead(final List<TypedEObject> rows) throws Exception {
        return writeAndRead(rows, data.space);
    }

    private List<TypedEObject> writeAndRead(final List<TypedEObject> rows, final Space space) throws Exception {
        final File file = data.folder.resolve("out.arff").toFile();

        try(final EObjectWriter writer = new ArffEObjectWriter().init(file, space)) {
            for(final TypedEObject row : rows) {
                writer.add(row);
            }
        }

        final List<TypedEObject> result = new ArrayList<>();
        try(final EObjectReader reader = new ArffEObjectReader().init(file, space)) {
            while(reader.hasNext()) {
                final TypedEObject row = reader.next();
                result.add(row);
            }
        }

        return result;
    }

    @Nested
    @DisplayName("given rows of values")
    class Values {
        @Test
        void theRowsOfAnArffFileAreWrittenAgain() throws Exception {
            // given
            final List<TypedEObject> rows = new ArrayList<>();
            try(final EObjectReader reader = new ArffEObjectReader().init(data.input(), data.space)) {
                while(reader.hasNext()) {
                    rows.add(reader.next());
                }
            }

            // when
            final List<TypedEObject> read = writeAndRead(rows);

            // then: the row of missing values is missing again, 0, false and "" are values
            Assertions.assertEquals(3, read.size());
            for(int i = 0; i < rows.size(); ++i) {
                assertSameValues(rows.get(i), read.get(i));
            }
        }

        @Test
        void realsKeepAllDigitsAndInfinity() throws Exception {
            // given
            final List<TypedEObject> rows = List.of(row(0.1 + 0.2, 1, true, "x"),
                                                    row(Double.POSITIVE_INFINITY, 3, true, "x"),
                                                    row(Double.NEGATIVE_INFINITY, 3, true, "x"),
                                                    row(-1.0E-300, 4, true, "x"));

            // when
            final List<TypedEObject> read = writeAndRead(rows);

            // then
            for(int i = 0; i < rows.size(); ++i) {
                assertSameValues(rows.get(i), read.get(i));
            }
        }

        @Test
        void floatLongShortAndByteAreReadBack() throws Exception {
            // given: longs within 2^53, since Weka holds every number as a double
            final NumberTypesData numbers = new NumberTypesData();
            final long limit = 1L << 53;
            final List<TypedEObject> rows = List.of(numbers.row(0.1f, limit, Short.MIN_VALUE, Byte.MAX_VALUE),
                                                    numbers.row(-3.4e38f, -limit, Short.MAX_VALUE, Byte.MIN_VALUE),
                                                    numbers.row(Float.POSITIVE_INFINITY, 0L, (short) 0, (byte) 0));

            // when
            final List<TypedEObject> read = writeAndRead(rows, numbers.space);

            // then
            for(int i = 0; i < rows.size(); ++i) {
                for(final EStructuralFeature feature : numbers.space) {
                    Assertions.assertEquals(rows.get(i).eGet(feature), read.get(i).eGet(feature), feature.getName());
                }
            }
        }

        @Test
        void aNaNIsMissingBecauseWekaStoresMissingValuesAsNaN() throws Exception {
            // when
            final List<TypedEObject> read = writeAndRead(List.of(row(Double.NaN, 2, true, "x")));

            // then
            Assertions.assertFalse(read.getFirst().eIsSet(data.x));
            Assertions.assertEquals(2, read.getFirst().eGet(data.n));
        }

        @Test
        void stringsAreQuoted() throws Exception {
            // given
            final List<TypedEObject> rows = List.of(row(1.0, 1, false, "it's, quoted"),
                                                    row(1.0, 1, false, "?"),
                                                    row(1.0, 1, false, "%"));

            // when
            final List<TypedEObject> read = writeAndRead(rows);

            // then
            for(int i = 0; i < rows.size(); ++i) {
                assertSameValues(rows.get(i), read.get(i));
            }
        }
    }

    @Nested
    @DisplayName("given rows of an enum")
    class EnumRows {
        private final EnumData enums = new EnumData();

        @Test
        void theAttributeIsNominal() throws Exception {
            // given
            final File file = data.folder.resolve("colours.arff").toFile();

            // when
            try(final EObjectWriter writer = new ArffEObjectWriter().init(file, enums.space)) {
                writer.add(enums.row("light blue"));
            }

            // then
            final String text = Files.readString(file.toPath());
            Assertions.assertTrue(text.contains("@attribute c {red,'light blue',green}"), text);
            Assertions.assertTrue(text.endsWith("'light blue'\n"), text);
        }

        @Test
        void theLiteralsAreReadBack() throws Exception {
            // given
            final List<TypedEObject> rows = List.of(enums.row("green"), enums.row("light blue"), enums.row(null),
                                                    enums.row("red"));

            // when
            final List<TypedEObject> read = writeAndRead(rows, enums.space);

            // then
            Assertions.assertEquals(rows.size(), read.size());
            for(int i = 0; i < rows.size(); ++i) {
                Assertions.assertEquals(rows.get(i).eIsSet(enums.colour), read.get(i).eIsSet(enums.colour));
                Assertions.assertSame(rows.get(i).eGet(enums.colour), read.get(i).eGet(enums.colour));
            }
        }
    }

    @Nested
    @DisplayName("given a file name")
    class FileNames {
        @Test
        void theFileNamesTheRelationAndMarksMissingValues() throws Exception {
            // given
            final File file = data.folder.resolve("points.arff").toFile();

            // when
            try(final EObjectWriter writer = new ArffEObjectWriter().init(file, data.space)) {
                writer.add(row(0.5, null, null, null));
            }

            // then
            Assertions.assertEquals("""
                                    @relation points

                                    @attribute x:0 numeric
                                    @attribute n numeric
                                    @attribute b {false,true}
                                    @attribute s string

                                    @data
                                    0.5,?,?,?
                                    """, Files.readString(file.toPath()));
        }

        @Test
        void theRelationLeavesOutTheExtensionInAnyCase() throws Exception {
            // given
            final File file = data.folder.resolve("points.ARFF").toFile();

            // when
            try(final EObjectWriter writer = new ArffEObjectWriter().init(file, data.space)) {
                writer.add(row(0.5, null, null, null));
            }

            // then
            Assertions.assertTrue(Files.readString(file.toPath()).startsWith("@relation points\n"));
        }

        @Test
        void aGzippedFileIsCompressedAndReadBack() throws Exception {
            // given
            final File file = data.folder.resolve("points.arff.gz").toFile();
            final List<TypedEObject> rows = List.of(row(0.5, 1, true, "a"), row(null, 2, false, ""));

            // when
            try(final EObjectWriter writer = new ArffEObjectWriter().init(file, data.space)) {
                for(final TypedEObject row : rows) {
                    writer.add(row);
                }
            }

            // then
            final String text;
            try(final InputStream input = new GZIPInputStream(Files.newInputStream(file.toPath()))) {
                text = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            }
            Assertions.assertTrue(text.startsWith("@relation points\n"), text);

            final List<TypedEObject> read = new ArrayList<>();
            try(final EObjectReader reader = new ArffEObjectReader().init(file, data.space)) {
                while(reader.hasNext()) {
                    read.add(reader.next());
                }
            }
            Assertions.assertEquals(rows.size(), read.size());
            for(int i = 0; i < rows.size(); ++i) {
                assertSameValues(rows.get(i), read.get(i));
            }
        }
    }
}
