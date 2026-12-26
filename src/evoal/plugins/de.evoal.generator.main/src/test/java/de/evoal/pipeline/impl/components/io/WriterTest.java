package de.evoal.pipeline.impl.components.io;

import java.io.File;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.core.api.ecore.io.EObjectWriter;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.exceptions.InitializationException;

/**
 * The step {@code writer} writes the features of its {@code reads} (#357) and closes its file at the end of the
 *   stream.
 */
class WriterTest {
    /**
     * @return A space with the real data {@code x:0}.
     */
    private static Space space() {
        final EAttribute x = EcoreFactory.eINSTANCE.createEAttribute();
        x.setName("x:0");
        x.setEType(EcorePackage.Literals.EDOUBLE);
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.getEStructuralFeatures().add(x);
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    @Nested
    @DisplayName("given a step without reads")
    class StepWithoutReads {
        private final Writer writer = new Writer();

        @Test
        void itIsAnError() {
            // given
            final Space space = space();
            writer.setFeatures(space, space.subSpace(List.of()), space.subSpace(List.of()));

            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                                                                      () -> writer.init(null));

            // then
            Assertions.assertTrue(e.getMessage().contains("Add reads"), e.getMessage());
        }

        @Test
        void itHasNothingToCloseAfterTheFailedInit() {
            // given
            final Space space = space();
            writer.setFeatures(space, space.subSpace(List.of()), space.subSpace(List.of()));
            Assertions.assertThrows(InitializationException.class, () -> writer.init(null));

            // when / then
            Assertions.assertDoesNotThrow(writer::close);
        }
    }

    @Nested
    @DisplayName("given a writer with an open file")
    class OpenFile {
        private final EObjectWriter file = Mockito.mock(EObjectWriter.class);

        private final Space space = space();

        private final Writer writer = new Writer();

        OpenFile() throws ReflectiveOperationException {
            writer.setFeatures(space, space, space.subSpace(List.of()));
            set("file", new File("out.csv"));
            set("writer", file);
        }

        private void set(final String name, final Object value) throws ReflectiveOperationException {
            final Field field = Writer.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(writer, value);
        }

        @Test
        void aFileThatIsStillOpenAtTheCloseGetsAWarningWithTheNumberOfRows() throws Exception {
            // given
            writer.apply(space.newEObject());
            writer.apply(space.newEObject());

            // when
            final Optional<String> warning = writer.unfinishedWarning();
            writer.close();

            // then
            Assertions.assertEquals(Optional.of("The run stopped before 'writer' finished '"
                                                + new File("out.csv").getAbsolutePath() + "'. The file holds the "
                                                + "rows written before: 2."),
                                    warning);
            Mockito.verify(file).close();
        }

        @Test
        void aRowAfterTheEndOfTheStreamIsAnError() throws Exception {
            // given
            writer.streamEnded();

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> writer.apply(space.newEObject()));

            // then
            Assertions.assertTrue(e.getMessage().contains("cannot write another row"), e.getMessage());
        }

        @Test
        void theEndOfTheStreamClosesTheFileAndALaterCloseHasNothingToDo() throws Exception {
            // when
            writer.streamEnded();
            final Optional<String> warning = writer.unfinishedWarning();
            writer.close();

            // then
            Assertions.assertEquals(Optional.empty(), warning);
            Mockito.verify(file, Mockito.times(1)).close();
        }
    }
}
