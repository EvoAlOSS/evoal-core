package de.evoal.core.arff;

import de.evoal.core.api.ecore.io.EObjectReader;
import de.evoal.core.api.ecore.io.EObjectWriter;
import de.evoal.core.arff.io.ArffEObjectReader;
import de.evoal.core.arff.io.ArffEObjectWriter;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

/**
 * Writing an ARFF file and reading it back gives the same values, and a feature without a
 *   value is missing again (#356).
 */
public class ArffEObjectWriterTest {
    @TempDir
    private Path folder;

    private MissingValuesData data;

    @BeforeEach
    void setUp() throws Exception {
        data = new MissingValuesData(folder);
    }

    private TypedEObject row(final Double x, final Integer n, final Boolean b, final String s) {
        final TypedEObject row = data.space.newEObject();
        if(x != null) row.eSet(data.x, x);
        if(n != null) row.eSet(data.n, n);
        if(b != null) row.eSet(data.b, b);
        if(s != null) row.eSet(data.s, s);

        return row;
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
                result.add(reader.next());
            }
        }

        return result;
    }

    private void assertSameValues(final TypedEObject expected, final TypedEObject actual) {
        for(final EStructuralFeature feature : data.space) {
            Assertions.assertEquals(expected.eIsSet(feature), actual.eIsSet(feature), feature.getName());
            Assertions.assertEquals(expected.eGet(feature), actual.eGet(feature), feature.getName());
        }
    }

    @Test
    public void theRowsOfAnArffFileAreWrittenAgain() throws Exception {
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
    public void realsKeepAllDigitsAndInfinity() throws Exception {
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
    public void floatLongShortAndByteAreReadBack() throws Exception {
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
    public void aNaNIsMissingBecauseWekaStoresMissingValuesAsNaN() throws Exception {
        // when
        final List<TypedEObject> read = writeAndRead(List.of(row(Double.NaN, 2, true, "x")));

        // then
        Assertions.assertFalse(read.getFirst().eIsSet(data.x));
        Assertions.assertEquals(2, read.getFirst().eGet(data.n));
    }

    @Test
    public void stringsAreQuoted() throws Exception {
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

    @Test
    public void theFileNamesTheRelationAndMarksMissingValues() throws Exception {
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
    public void theRelationLeavesOutTheExtensionInAnyCase() throws Exception {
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
    public void aGzippedFileIsCompressedAndReadBack() throws Exception {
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
