package de.evoal.core.api.ecore.stream;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.core.api.utils.EvoalIOException;
import de.evoal.core.main.ecore.CSVEObjectReader;

/**
 * A data file that cannot be read ends the run with the file named, instead of a data set that is
 *   cut off without an error.
 */
public class FileBasedEObjectStreamSupplierTest {
    private final EAttribute x = attribute("x:0");
    private final EAttribute y = attribute("y:0");
    private final Space space = space(x, y);

    @TempDir
    Path folder;

    private static EAttribute attribute(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);
        attribute.setUnsettable(true);

        return attribute;
    }

    /**
     * @return The supplier of the file, read with the CSV reader.
     */
    private FileBasedEObjectStreamSupplier supplierOf(final File file) {
        return new FileBasedEObjectStreamSupplier(file, space, (f, s) -> new CSVEObjectReader().init(f, s));
    }

    private static Space space(final EAttribute... features) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        final List<EAttribute> list = List.of(features);
        eClass.getEStructuralFeatures().addAll(list);
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    /**
     * @return The exception of reading the file.
     */
    private IllegalArgumentException readingFails(final File file) {
        return Assertions.assertThrows(IllegalArgumentException.class, () -> supplierOf(file));
    }

    @Nested
    @DisplayName("given a readable file")
    class ReadableFile {
        @Test
        public void everyRowIsSupplied() throws Exception {
            // given
            final Path file = folder.resolve("data.csv");
            Files.writeString(file, "x:0,y:0\r\n1.0,2.0\r\n3.0,4.0\r\n");

            // when
            final List<TypedEObject> rows = supplierOf(file.toFile()).get().toList();

            // then
            Assertions.assertEquals(2, rows.size());
            Assertions.assertEquals(3.0, rows.get(1).eGet(x));
        }
    }

    @Nested
    @DisplayName("given a file that does not exist")
    class MissingFile {
        @Test
        public void theMessageNamesTheFile() {
            // given
            final File file = folder.resolve("missing.csv").toFile();

            // when
            final IllegalArgumentException e = readingFails(file);

            // then
            Assertions.assertEquals("The data file '" + file.getAbsoluteFile() + "' does not exist.", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a directory")
    class Directory {
        @Test
        public void theMessageNamesTheDirectory() {
            // given
            final File file = folder.toFile();

            // when
            final IllegalArgumentException e = readingFails(file);

            // then
            Assertions.assertTrue(e.getMessage().endsWith("' is a directory."), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a file without a column of the space")
    class MissingColumn {
        @Test
        public void theMessageNamesTheFileAndTheColumn() throws Exception {
            // given
            final Path file = folder.resolve("data.csv");
            Files.writeString(file, "x:0\r\n1.0\r\n");

            // when
            final IllegalArgumentException e = readingFails(file.toFile());

            // then
            Assertions.assertEquals("The data file '" + file + "' cannot be read: The file has no column 'y:0'."
                                    + " Its columns are [x:0].", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a file with a bad cell after a good row")
    class BadCell {
        @Test
        public void theDataAreNotCutOffButTheFileLineAndCellAreNamed() throws Exception {
            // given
            final Path file = folder.resolve("data.csv");
            Files.writeString(file, "x:0,y:0\r\n1.0,2.0\r\n1e-05,2.0\r\n3.0,4.0abc\r\n");

            // when
            final IllegalArgumentException e = readingFails(file.toFile());

            // then
            Assertions.assertEquals("The data file '" + file + "' cannot be read: Cannot read the cell '4.0abc'"
                                    + " of column 'y:0' in line 4: not a decimal number.", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a reader that fails with an input/output error")
    class InputOutputError {
        @Test
        public void theErrorIsKeptAsTheCause() throws Exception {
            // given
            final Path file = folder.resolve("data.csv");
            Files.writeString(file, "x:0,y:0\r\n");
            final EvoalIOException failure = new EvoalIOException("disk failure");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> new FileBasedEObjectStreamSupplier(file.toFile(), space, (f, s) -> {
                        throw failure;
                    }));

            // then
            Assertions.assertSame(failure, e.getCause());
            Assertions.assertTrue(e.getMessage().endsWith("cannot be read: disk failure"), e.getMessage());
        }
    }
}
