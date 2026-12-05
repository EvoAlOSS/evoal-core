package de.evoal.core.main.ecore;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.core.api.ecore.io.EObjectReader;
import de.evoal.core.api.ecore.io.EObjectWriter;

/**
 * The JSON reader converts a value to the type of its feature, reads back what EvoAl's JSON
 *   writer writes, and a value of the wrong kind is an error that names the feature, the value and
 *   the number of the object.
 */
public class JsonEObjectReaderTest {
    private final EAttribute b = attribute("b", EcorePackage.Literals.EBOOLEAN);
    private final EAttribute f = attribute("f", EcorePackage.Literals.EFLOAT);
    private final EAttribute s = attribute("s", EcorePackage.Literals.ESTRING);
    private final EAttribute x = attribute("x:0", EcorePackage.Literals.EDOUBLE);
    private final Space space = space(b, f, s, x);

    @TempDir
    Path folder;

    private static EAttribute attribute(final String name, final EDataType type) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(type);
        attribute.setUnsettable(true);

        return attribute;
    }

    /**
     * Writes the JSON text to a file and reads its first object.
     */
    private TypedEObject read(final String json) throws Exception {
        final Path file = folder.resolve("data.json");
        Files.writeString(file, json);

        try(final EObjectReader testee = new JsonEObjectReader().init(file.toFile(), space)) {
            return testee.next();
        }
    }

    /**
     * Writes the JSON text to a file and reads all its objects.
     */
    private List<TypedEObject> readAll(final String json) throws Exception {
        final Path file = folder.resolve("data.json");
        Files.writeString(file, json);

        final List<TypedEObject> result = new ArrayList<>();
        try(final EObjectReader testee = new JsonEObjectReader().init(file.toFile(), space)) {
            while(testee.hasNext()) {
                result.add(testee.next());
            }
        }

        return result;
    }

    /**
     * @return The exception of reading the JSON text.
     */
    private IllegalArgumentException readingFails(final String json) {
        return Assertions.assertThrows(IllegalArgumentException.class, () -> read(json));
    }

    /**
     * Writes the object with EvoAl's JSON writer and reads it back.
     */
    private TypedEObject roundTrip(final TypedEObject written) throws Exception {
        final Path file = folder.resolve("round-trip.json");

        try(final EObjectWriter writer = new JsonPropertiesWriter().init(file.toFile(), space)) {
            writer.add(written);
        }

        try(final EObjectReader reader = new JsonEObjectReader().init(file.toFile(), space)) {
            return reader.next();
        }
    }

    private static Space space(final EAttribute... features) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        final List<EAttribute> list = List.of(features);
        eClass.getEStructuralFeatures().addAll(list);
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    @Nested
    @DisplayName("given an integer value of a real feature")
    class IntegerOfARealFeature {
        @Test
        public void theValueIsReadAsADouble() throws Exception {
            // when
            final TypedEObject row = read("[[{\"name\":\"x:0\",\"value\":3}]]");

            // then
            Assertions.assertEquals(3.0, row.eGet(x));
        }
    }

    @Nested
    @DisplayName("given a value of the wrong kind")
    class WrongKind {
        @Test
        public void aStringForANumberIsAnError() {
            // when
            final IllegalArgumentException e = readingFails("[[{\"name\":\"x:0\",\"value\":\"1.5\"}]]");

            // then
            Assertions.assertEquals("Cannot read the value 1.5 of feature 'x:0' in object 1: a number is expected.",
                                    e.getMessage());
        }

        @Test
        public void aNumberForABooleanIsAnError() {
            // when
            final IllegalArgumentException e = readingFails("[[{\"name\":\"b\",\"value\":1}]]");

            // then
            Assertions.assertTrue(e.getMessage().contains("true or false is expected"), e.getMessage());
        }

        @Test
        public void aNumberForAStringIsAnError() {
            // when
            final IllegalArgumentException e = readingFails("[[{\"name\":\"s\",\"value\":1}]]");

            // then
            Assertions.assertTrue(e.getMessage().contains("a string is expected"), e.getMessage());
        }

        @Test
        public void anArrayIsAnErrorThatNamesTheFeature() {
            // when
            final IllegalArgumentException e = readingFails("[[{\"name\":\"x:0\",\"value\":[1]}]]");

            // then
            Assertions.assertTrue(e.getMessage().contains("feature 'x:0' in object 1"), e.getMessage());
        }

        @Test
        public void theErrorNamesTheNumberOfTheObject() {
            // when
            final String json = "[[{\"name\":\"x:0\",\"value\":1.0}],[{\"name\":\"x:0\",\"value\":\"a\"}]]";
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> readAll(json));

            // then
            Assertions.assertTrue(e.getMessage().contains("in object 2"), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given an entry that is no feature of the space")
    class UnknownEntry {
        @Test
        public void anArrayValueIsIgnored() throws Exception {
            // when
            final TypedEObject row = read("[[{\"name\":\"other\",\"value\":[1,2]},{\"name\":\"x:0\",\"value\":2.5}]]");

            // then
            Assertions.assertEquals(2.5, row.eGet(x));
        }
    }

    @Nested
    @DisplayName("given the special values of a real feature")
    class SpecialValues {
        @Test
        public void theWriterOutputIsReadBack() throws Exception {
            // given
            final TypedEObject written = space.newEObject();
            written.eSet(x, Double.NaN);
            written.eSet(f, Float.NEGATIVE_INFINITY);

            // when
            final TypedEObject read = roundTrip(written);

            // then
            Assertions.assertTrue(Double.isNaN((Double) read.eGet(x)));
            Assertions.assertEquals(Float.NEGATIVE_INFINITY, read.eGet(f));
        }

        @Test
        public void infinityIsReadBack() throws Exception {
            // given
            final TypedEObject written = space.newEObject();
            written.eSet(x, Double.POSITIVE_INFINITY);

            // when
            final TypedEObject read = roundTrip(written);

            // then
            Assertions.assertEquals(Double.POSITIVE_INFINITY, read.eGet(x));
        }

        @Test
        public void aSpecialValueOfAStringFeatureStaysAString() throws Exception {
            // when
            final TypedEObject row = read("[[{\"name\":\"s\",\"value\":\"NaN\"}]]");

            // then
            Assertions.assertEquals("NaN", row.eGet(s));
        }
    }

    @Nested
    @DisplayName("given a number outside the range of its feature")
    class Overflow {
        @Test
        public void aRealOverflowIsAnError() {
            // when
            final IllegalArgumentException e = readingFails("[[{\"name\":\"x:0\",\"value\":1e400}]]");

            // then
            Assertions.assertTrue(e.getMessage().contains("outside the range of a double"), e.getMessage());
        }

        @Test
        public void anIntegerBeyondTheRangeOfADoubleIsAnError() {
            // given
            final String digits = "1" + "0".repeat(400);

            // when
            final IllegalArgumentException e = readingFails("[[{\"name\":\"x:0\",\"value\":" + digits + "}]]");

            // then
            Assertions.assertTrue(e.getMessage().contains("outside the range of a double"), e.getMessage());
        }
    }
}
