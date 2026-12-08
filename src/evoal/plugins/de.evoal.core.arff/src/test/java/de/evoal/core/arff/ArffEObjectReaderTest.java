package de.evoal.core.arff;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.ecore.io.EObjectReader;
import de.evoal.core.api.utils.EvoalIOException;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.core.junit.resources.ResourceUtils;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.core.arff.io.ArffEObjectReader;

/**
 * Reading ARFF files into the objects of a space (#356, #404).
 */
public class ArffEObjectReaderTest {
    private MissingValuesData data;

    @TempDir
    private Path folder;

    private IllegalArgumentException initFails(final File file, final Space space) {
        return Assertions.assertThrows(IllegalArgumentException.class,
                                       () -> new ArffEObjectReader().init(file, space));
    }

    private static IllegalArgumentException nextFails(final File file, final Space space) throws Exception {
        try(final EObjectReader reader = new ArffEObjectReader().init(file, space)) {
            return Assertions.assertThrows(IllegalArgumentException.class, reader::next);
        }
    }

    private static List<TypedEObject> readAll(final File file, final Space space) throws Exception {
        final List<TypedEObject> rows = new ArrayList<>();
        try(final EObjectReader reader = new ArffEObjectReader().init(file, space)) {
            while(reader.hasNext()) {
                final TypedEObject row = reader.next();
                rows.add(row);
            }
        }

        return rows;
    }

    @BeforeEach
    void setUp() throws IOException {
        data = new MissingValuesData(folder);
    }

    @Nested
    @DisplayName("given the iris data")
    class Iris {
        @Test
        void everyRowIsRead() throws Exception {
            // given
            final ClassLoader classLoader = getClass().getClassLoader();
            final List<Path> copies = ResourceUtils.copyFromClasspath(classLoader, folder, "simple/input.arff");
            final DataDescriptionModule model = LanguageHelper.loadFromClasspath("simple/specification.ddl");
            final EClass eClass = new EClassProvider().eClassFor(model);
            final Space space = new Space(eClass);
            final EStructuralFeature sepalLength = space.find("sepallength").orElseThrow();
            final EStructuralFeature petalWidth = space.find("petalwidth").orElseThrow();
            final EStructuralFeature category = space.find("class").orElseThrow();
            final File file = copies.getFirst().toFile();

            // when
            final List<TypedEObject> rows = readAll(file, space);

            // then
            final List<Object> sepalLengths = rows.stream().map(row -> row.eGet(sepalLength)).toList();
            final List<Object> petalWidths = rows.stream().map(row -> row.eGet(petalWidth)).toList();
            Assertions.assertEquals(List.of(5.1, 4.9, 4.7, 4.6), sepalLengths);
            Assertions.assertEquals(List.of(0.2, 0.2, 0.2, 0.2), petalWidths);
            Assertions.assertEquals("Iris-setosa", rows.getFirst().eGet(category));
        }

        @Test
        void theClassIsReadAsAnEnum() throws Exception {
            // given
            final ClassLoader classLoader = getClass().getClassLoader();
            final List<Path> copies = ResourceUtils.copyFromClasspath(classLoader, folder, "simple/input.arff");
            final DataDescriptionModule model = LanguageHelper.loadFromClasspath("simple/enums.ddl");
            final EClass eClass = new EClassProvider(new DynamicEClassProvider()).eClassFor(model);
            final Space space = new Space(eClass);
            final EStructuralFeature category = space.find("class").orElseThrow();
            final EEnum type = (EEnum) category.getEType();
            final File file = copies.getFirst().toFile();

            // when
            final List<TypedEObject> rows = readAll(file, space);

            // then
            final EEnumLiteral setosa = type.getEEnumLiteral("Iris-setosa");
            Assertions.assertSame(setosa, rows.getFirst().eGet(category));
        }
    }

    @Nested
    @DisplayName("given an ARFF file with missing values")
    class MissingValues {
        @Test
        void everyAttributeSetsItsFeatureAndAZeroIsAValue() throws Exception {
            // when
            final TypedEObject row = readAll(data.input(), data.space).getFirst();

            // then
            Assertions.assertTrue(row.eIsSet(data.x));
            Assertions.assertEquals(0.0, row.eGet(data.x));
            Assertions.assertEquals(3, row.eGet(data.n));
            Assertions.assertEquals(true, row.eGet(data.b));
            Assertions.assertEquals("a b", row.eGet(data.s));
        }

        @Test
        void aMissingValueLeavesItsFeatureUnset() throws Exception {
            // when
            final TypedEObject row = readAll(data.input(), data.space).get(1);

            // then
            for(final EStructuralFeature feature : data.space) {
                Assertions.assertFalse(row.eIsSet(feature), feature.getName());
            }
        }

        @Test
        void falseAndTheEmptyStringAreValues() throws Exception {
            // when
            final List<TypedEObject> rows = readAll(data.input(), data.space);

            // then
            final TypedEObject row = rows.get(2);
            Assertions.assertEquals(3, rows.size());
            Assertions.assertEquals(1.5, row.eGet(data.x));
            Assertions.assertEquals(-2, row.eGet(data.n));
            Assertions.assertTrue(row.eIsSet(data.b));
            Assertions.assertEquals(false, row.eGet(data.b));
            Assertions.assertTrue(row.eIsSet(data.s));
            Assertions.assertEquals("", row.eGet(data.s));
        }

        @Test
        void attributesWithoutAFeatureAreSkipped() throws Exception {
            // given
            final File file = data.file("more.arff", """
                    @relation more
                    @attribute extra numeric
                    @attribute 'x:0' numeric
                    @attribute n numeric
                    @attribute b {false,true}
                    @attribute s string
                    @data
                    7,1.5,2,true,a
                    """);

            // when
            final TypedEObject row = readAll(file, data.space).getFirst();

            // then
            Assertions.assertEquals(1.5, row.eGet(data.x));
            Assertions.assertEquals(2, row.eGet(data.n));
        }
    }

    @Nested
    @DisplayName("given a file that cannot be read")
    class UnreadableFiles {
        @Test
        void aMissingFileIsNamed() {
            // given
            final File file = folder.resolve("nothing.arff").toFile();

            // when
            final EvoalIOException e = Assertions.assertThrows(EvoalIOException.class,
                                                               () -> new ArffEObjectReader().init(file, data.space));

            // then
            Assertions.assertTrue(e.getMessage().contains("There is no ARFF file " + file), e.getMessage());
        }

        @Test
        void anUnreadableFileIsNamed() throws Exception {
            // given
            final File file = data.arff("locked.arff", "1.0,2,true,a");
            final boolean locked = file.setReadable(false) && !file.canRead();
            Assumptions.assumeTrue(locked, "the file system cannot lock the file");

            // when
            final EvoalIOException e = Assertions.assertThrows(EvoalIOException.class,
                                                               () -> new ArffEObjectReader().init(file, data.space));

            // then
            Assertions.assertTrue(e.getMessage().contains("Failed to read the ARFF file " + file), e.getMessage());
        }

        @Test
        void anUndeclaredNominalValueNamesTheFileAndTheLine() throws Exception {
            // given
            final File file = data.arff("undeclared.arff", "1.0,2,true,a", "1.0,2,maybe,a");

            // when
            final EvoalIOException e = Assertions.assertThrows(EvoalIOException.class,
                                                               () -> new ArffEObjectReader().init(file, data.space));

            // then
            Assertions.assertTrue(e.getMessage().contains(file.toString()), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("line"), e.getMessage());
        }

        @Test
        void aPathIsNotExpanded() throws Exception {
            // given: Weka's setFile would replace ${HOME}
            final File file = data.arff("${HOME}.arff", "1.0,2,true,a");

            // when
            final List<TypedEObject> rows = readAll(file, data.space);

            // then
            Assertions.assertEquals(1, rows.size());
        }
    }

    @Nested
    @DisplayName("given attributes that do not fit the space")
    class Mapping {
        @Test
        void aFeatureWithoutAnAttributeFailsInit() throws Exception {
            // given
            final File file = data.file("partial.arff", """
                    @relation partial
                    @attribute 'x:0' numeric
                    @attribute b {false,true}
                    @data
                    1.0,true
                    """);

            // when
            final IllegalArgumentException e = initFails(file, data.space);

            // then
            Assertions.assertEquals("The file has no attribute 'n', 's'. Its attributes are [x:0, b].", e.getMessage());
        }

        @Test
        void anAttributeThatDoesNotFitItsFeatureFailsInitWithItsOwnMessage() throws Exception {
            // given
            final String header = MissingValuesData.HEADER.replace("'x:0' numeric", "'x:0' string");
            final File file = data.file("string-as-real.arff", header + "a,2,true,a\n");

            // when
            final IllegalArgumentException e = initFails(file, data.space);

            // then
            final String expected = "Cannot read the string attribute 'x:0' into the feature 'x:0'";
            Assertions.assertTrue(e.getMessage().contains(expected), e.getMessage());
        }

        @Test
        void aDateAttributeDoesNotFillARealFeature() throws Exception {
            // given
            final String header = MissingValuesData.HEADER.replace("'x:0' numeric", "'x:0' date yyyy-MM-dd");
            final File file = data.file("date.arff", header + "2026-12-05,2,true,a\n");

            // when
            final IllegalArgumentException e = initFails(file, data.space);

            // then
            Assertions.assertTrue(e.getMessage().contains("Cannot read the date attribute 'x:0'"), e.getMessage());
        }

        @Test
        void anIntegerFeatureRejectsAFraction() throws Exception {
            // given
            final File file = data.arff("fraction.arff", "1.0,2.5,true,a");

            // when
            final IllegalArgumentException e = nextFails(file, data.space);

            // then
            Assertions.assertTrue(e.getMessage().contains("'n' has the value 2.5"), e.getMessage());
        }

        @Test
        void aBooleanFeatureRejectsOtherValues() throws Exception {
            // given
            final String header = MissingValuesData.HEADER.replace("{false,true}", "{no,yes}");
            final File file = data.file("yes.arff", header + "1.0,2,yes,a\n");

            // when
            final IllegalArgumentException e = nextFails(file, data.space);

            // then
            Assertions.assertTrue(e.getMessage().contains("'b' has the value 'yes'"), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given an enum feature")
    class EnumFeature {
        private final EnumData enums = new EnumData();

        @Test
        void aMissingValueIsNotTheFirstLiteral() throws Exception {
            // given
            final File file = data.file("missing.arff", "@relation r\n@attribute c {green,red}\n@data\n?\n");

            // when
            final TypedEObject row = readAll(file, enums.space).getFirst();

            // then
            Assertions.assertFalse(row.eIsSet(enums.colour));
        }

        @Test
        void anUnknownLiteralIsRejected() throws Exception {
            // given
            final File file = data.file("pink.arff", "@relation r\n@attribute c string\n@data\npink\n");

            // when
            final IllegalArgumentException e = nextFails(file, enums.space);

            // then
            Assertions.assertEquals("Cannot read the value 'pink' of the attribute 'c': Enum 'colour' has no literal "
                                    + "'pink'.", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given features of the types float, long, short and byte")
    class NumberTypes {
        private final NumberTypesData numbers = new NumberTypesData();

        private IllegalArgumentException rowFails(final String row) throws Exception {
            final File file = data.file("range.arff", NumberTypesData.HEADER + row + "\n");

            return nextFails(file, numbers.space);
        }

        @Test
        void theValuesAreReadInTheirTypes() throws Exception {
            // given
            final File file = data.file("numbers.arff", NumberTypesData.HEADER + "0.5,9007199254740992,-32768,127\n");

            // when
            final TypedEObject row = readAll(file, numbers.space).getFirst();

            // then
            Assertions.assertEquals(0.5f, row.eGet(numbers.f));
            Assertions.assertEquals(9007199254740992L, row.eGet(numbers.l));
            Assertions.assertEquals((short) -32768, row.eGet(numbers.h));
            Assertions.assertEquals((byte) 127, row.eGet(numbers.y));
        }

        @Test
        void theLargestFloatsAsTheWriterWritesThemAreRead() throws Exception {
            // given: 3.4028235E38 is slightly above Float.MAX_VALUE as a double
            final String rows = "3.4028235E38,1,1,1\n-3.4028235E38,1,1,1\n";
            final File file = data.file("max.arff", NumberTypesData.HEADER + rows);

            // when
            final List<TypedEObject> read = readAll(file, numbers.space);

            // then
            Assertions.assertEquals(Float.MAX_VALUE, read.get(0).eGet(numbers.f));
            Assertions.assertEquals(-Float.MAX_VALUE, read.get(1).eGet(numbers.f));
        }

        @Test
        void aFloatOutsideTheRangeIsRejected() throws Exception {
            // when
            final IllegalArgumentException e = rowFails("1e39,1,1,1");

            // then
            Assertions.assertTrue(e.getMessage().contains("'f' has the value 1.0E39"), e.getMessage());
        }

        @Test
        void aLongOf2To63IsRejected() throws Exception {
            // when
            final IllegalArgumentException e = rowFails("1,9223372036854775808,1,1");

            // then
            Assertions.assertTrue(e.getMessage().contains("'l' has the value 9.223372036854776E18"), e.getMessage());
        }

        @Test
        void aShortOutsideTheRangeIsRejected() throws Exception {
            // when
            final IllegalArgumentException e = rowFails("1,1,32768,1");

            // then
            Assertions.assertTrue(e.getMessage().contains("'h' has the value 32768.0"), e.getMessage());
        }

        @Test
        void aByteOutsideTheRangeIsRejected() throws Exception {
            // when
            final IllegalArgumentException e = rowFails("1,1,1,-129");

            // then
            Assertions.assertTrue(e.getMessage().contains("'y' has the value -129.0"), e.getMessage());
        }

        @Test
        void aFractionForAByteIsRejected() throws Exception {
            // when
            final IllegalArgumentException e = rowFails("1,1,1,0.5");

            // then
            Assertions.assertTrue(e.getMessage().contains("'y' has the value 0.5"), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a reader at the end of the file")
    class End {
        @Test
        void nextThrowsNoSuchElementException() throws Exception {
            // given
            final File file = data.arff("one.arff", "1.0,2,true,a");

            try(final EObjectReader testee = new ArffEObjectReader().init(file, data.space)) {
                testee.next();

                // when, then
                Assertions.assertFalse(testee.hasNext());
                Assertions.assertThrows(NoSuchElementException.class, testee::next);
            }
        }
    }
}
