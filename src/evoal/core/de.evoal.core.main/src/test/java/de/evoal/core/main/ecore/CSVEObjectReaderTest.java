package de.evoal.core.main.ecore;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.core.api.ecore.io.EObjectReader;
import de.evoal.core.api.ecore.io.EObjectWriter;

/**
 * The CSV reader reads every cell as a whole, so that a number is never read as its prefix and a
 *   cell that cannot be read is an error that names the line, the column and the cell.
 */
public class CSVEObjectReaderTest {
    @TempDir
    Path folder;

    /**
     * @return An attribute as {@code EClassProvider} creates it for a data description.
     */
    private static EAttribute attribute(final String name, final EDataType type) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(type);
        attribute.setUnsettable(true);

        return attribute;
    }

    /**
     * @return The rows of the file, read with the space.
     */
    private static List<TypedEObject> read(final File file, final Space space) throws Exception {
        final List<TypedEObject> result = new ArrayList<>();
        try(final EObjectReader testee = new CSVEObjectReader().init(file, space)) {
            while(testee.hasNext()) {
                result.add(testee.next());
            }
        }

        return result;
    }

    private static Space space(final EAttribute... features) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        final List<EAttribute> list = List.of(features);
        eClass.getEStructuralFeatures().addAll(list);
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    /**
     * Writes a file with the column {@code v} and the cell, and reads it.
     *
     * @return The value of the single row.
     */
    private Object readCell(final String cell, final EDataType type) throws Exception {
        final EAttribute value = attribute("v", type);
        final Space space = space(value);
        final Path file = folder.resolve("cell.csv");
        Files.writeString(file, "v\r\n" + cell + "\r\n");

        final List<TypedEObject> rows = read(file.toFile(), space);

        return rows.get(0).eGet(value);
    }

    /**
     * @return The exception for reading the cell.
     */
    private IllegalArgumentException readBadCell(final String cell, final EDataType type) {
        return Assertions.assertThrows(IllegalArgumentException.class, () -> readCell(cell, type));
    }

    @Nested
    @DisplayName("given a double column")
    class DoubleColumn {
        @Test
        public void anExponentIsRead() throws Exception {
            // when
            final Object value = readCell("1e-05", EcorePackage.Literals.EDOUBLE);

            // then
            Assertions.assertEquals(1e-05, value);
        }

        @Test
        public void spacesAroundTheNumberAreIgnored() throws Exception {
            // when
            final Object value = readCell(" 2.5 ", EcorePackage.Literals.EDOUBLE);

            // then
            Assertions.assertEquals(2.5, value);
        }

        @Test
        public void theSpecialValuesOfTheWriterAreRead() throws Exception {
            // then
            Assertions.assertEquals(Double.NEGATIVE_INFINITY, readCell("-Infinity", EcorePackage.Literals.EDOUBLE));
            Assertions.assertEquals(Double.POSITIVE_INFINITY, readCell("Infinity", EcorePackage.Literals.EDOUBLE));
            Assertions.assertEquals(Double.NaN, readCell("NaN", EcorePackage.Literals.EDOUBLE));
        }

        @ParameterizedTest
        @ValueSource(strings = {"601µ", "1d", "1f", "0x1p3", "1 5", "abc", "1e400"})
        public void aCellThatIsNotADecimalNumberInRangeIsAnError(final String cell) {
            // when
            final IllegalArgumentException e = readBadCell(cell, EcorePackage.Literals.EDOUBLE);

            // then
            Assertions.assertTrue(e.getMessage().contains("'" + cell + "'"), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given an int column")
    class IntColumn {
        @Test
        public void anIntegralDecimalIsRead() throws Exception {
            // then
            Assertions.assertEquals(3, readCell("3.0", EcorePackage.Literals.EINT));
            Assertions.assertEquals(300, readCell("3E2", EcorePackage.Literals.EINT));
            Assertions.assertEquals(0, readCell("-0.0", EcorePackage.Literals.EINT));
        }

        @ParameterizedTest
        @ValueSource(strings = {"1.7", "1E-1", "3000000000", "Infinity", "NaN", "1d"})
        public void aCellThatIsNotAWholeNumberInRangeIsAnError(final String cell) {
            // when
            final IllegalArgumentException e = readBadCell(cell, EcorePackage.Literals.EINT);

            // then
            Assertions.assertTrue(e.getMessage().contains("'" + cell + "'"), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a long column")
    class LongColumn {
        @Test
        public void aNumberBeyondTheIntRangeIsRead() throws Exception {
            // when
            final Object value = readCell("3000000000", EcorePackage.Literals.ELONG);

            // then
            Assertions.assertEquals(3000000000L, value);
        }

        @Test
        public void aNumberBeyondTheLongRangeIsAnError() {
            // when
            final IllegalArgumentException e = readBadCell("9223372036854775808", EcorePackage.Literals.ELONG);

            // then
            Assertions.assertTrue(e.getMessage().contains("whole number"), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a float column")
    class FloatColumn {
        @Test
        public void anExponentIsRead() throws Exception {
            // when
            final Object value = readCell("2.5E-3", EcorePackage.Literals.EFLOAT);

            // then
            Assertions.assertEquals(2.5E-3f, value);
        }

        @Test
        public void aNumberBeyondTheFloatRangeIsAnError() {
            // when
            final IllegalArgumentException e = readBadCell("1e39", EcorePackage.Literals.EFLOAT);

            // then
            Assertions.assertTrue(e.getMessage().contains("range of a float"), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a boolean column")
    class BooleanColumn {
        @Test
        public void trueAndFalseAreReadInAnyCase() throws Exception {
            // then
            Assertions.assertEquals(true, readCell("True", EcorePackage.Literals.EBOOLEAN));
            Assertions.assertEquals(false, readCell("FALSE", EcorePackage.Literals.EBOOLEAN));
        }

        @ParameterizedTest
        @ValueSource(strings = {"1", "0", "yes", "t"})
        public void aCellThatIsNeitherTrueNorFalseIsAnError(final String cell) {
            // when
            final IllegalArgumentException e = readBadCell(cell, EcorePackage.Literals.EBOOLEAN);

            // then
            Assertions.assertTrue(e.getMessage().contains("true or false"), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a file with a bad cell in its second row")
    class BadCell {
        @Test
        public void theMessageNamesTheLineTheColumnAndTheCell() throws Exception {
            // given
            final EAttribute x = attribute("x:0", EcorePackage.Literals.EDOUBLE);
            final Path file = folder.resolve("data.csv");
            Files.writeString(file, "x:0\r\n1.0\r\n601µ\r\n");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> read(file.toFile(), space(x)));

            // then
            Assertions.assertEquals("Cannot read the cell '601µ' of column 'x:0' in line 3: not a decimal number.",
                                    e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a file without a column of the space")
    class MissingColumn {
        @Test
        public void theMessageNamesTheColumnAndTheColumnsOfTheFile() throws Exception {
            // given
            final EAttribute x = attribute("x:0", EcorePackage.Literals.EDOUBLE);
            final EAttribute y = attribute("y:0", EcorePackage.Literals.EDOUBLE);
            final Path file = folder.resolve("data.csv");
            Files.writeString(file, "x:0\r\n1.0\r\n");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> read(file.toFile(), space(x, y)));

            // then
            Assertions.assertEquals("The file has no column 'y:0'. Its columns are [x:0].", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a file with an empty line between two rows")
    class EmptyLine {
        @Test
        public void theEmptyLineIsSkipped() throws Exception {
            // given
            final EAttribute x = attribute("x:0", EcorePackage.Literals.EDOUBLE);
            final EAttribute y = attribute("y:0", EcorePackage.Literals.EDOUBLE);
            final Path file = folder.resolve("data.csv");
            Files.writeString(file, "x:0,y:0\r\n1,2\r\n\r\n3,4\r\n");

            // when
            final List<TypedEObject> rows = read(file.toFile(), space(x, y));

            // then
            Assertions.assertEquals(2, rows.size());
            Assertions.assertEquals(3.0, rows.get(1).eGet(x));
        }
    }

    @Nested
    @DisplayName("given a row with a different number of cells than the header")
    class RowLength {
        @ParameterizedTest
        @ValueSource(strings = {"3", "3,4,5"})
        public void theMessageNamesTheLineAndBothCounts(final String row) throws Exception {
            // given
            final EAttribute x = attribute("x:0", EcorePackage.Literals.EDOUBLE);
            final EAttribute y = attribute("y:0", EcorePackage.Literals.EDOUBLE);
            final Path file = folder.resolve("data.csv");
            Files.writeString(file, "x:0,y:0\r\n1,2\r\n" + row + "\r\n");
            final int cells = row.split(",").length;

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> read(file.toFile(), space(x, y)));

            // then
            Assertions.assertEquals("Line 3 has " + cells + " cells, but the header has 2.", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given values the CSV writer wrote")
    class RoundTrip {
        private final EAttribute b = attribute("b", EcorePackage.Literals.EBOOLEAN);
        private final EAttribute d = attribute("d", EcorePackage.Literals.EDOUBLE);
        private final EAttribute f = attribute("f", EcorePackage.Literals.EFLOAT);
        private final EAttribute i = attribute("i", EcorePackage.Literals.EINT);
        private final EAttribute l = attribute("l", EcorePackage.Literals.ELONG);
        private final EAttribute s = attribute("s", EcorePackage.Literals.ESTRING);
        private final Space space = space(b, d, f, i, l, s);

        private TypedEObject row(final boolean bValue, final double dValue, final float fValue, final int iValue,
                                 final long lValue, final String sValue) {
            final TypedEObject row = space.newEObject();
            row.eSet(b, bValue);
            row.eSet(d, dValue);
            row.eSet(f, fValue);
            row.eSet(i, iValue);
            row.eSet(l, lValue);
            row.eSet(s, sValue);

            return row;
        }

        private List<TypedEObject> rows() {
            return List.of(row(true, Double.MAX_VALUE, Float.MAX_VALUE, Integer.MAX_VALUE, Long.MAX_VALUE, "a"),
                           row(false, -Double.MIN_VALUE, -Float.MIN_VALUE, Integer.MIN_VALUE, Long.MIN_VALUE, "1e-05"),
                           row(true, Double.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY, 0, 0L, " b "),
                           row(false, Double.NaN, Float.NaN, -1, -1L, "x, y"),
                           row(true, 1e-05, 1e-05f, 3, 3L, ""));
        }

        @Test
        public void everyValueIsReadBackUnchanged() throws Exception {
            // given
            final File file = folder.resolve("data.csv").toFile();
            final List<TypedEObject> expected = rows();
            try(final EObjectWriter writer = new CSVEObjectWriter().init(file, space)) {
                for(final TypedEObject row : expected) {
                    writer.add(row);
                }
            }

            // when
            final List<TypedEObject> read = read(file, space);

            // then
            Assertions.assertEquals(expected.size(), read.size());
            for(int index = 0; index < expected.size(); ++index) {
                for(final EStructuralFeature feature : space) {
                    final String where = "row " + index + ", " + feature.getName();
                    Assertions.assertEquals(expected.get(index).eGet(feature), read.get(index).eGet(feature), where);
                }
            }
        }
    }
}
