package de.evoal.core.api.ecore.io;

import java.io.File;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.utils.EvoalIOException;
import de.evoal.models.core.ecore.Space;

/**
 * The factory finds the reader and writer of a data file by its format, in any case and also
 *   for a compressed file (#404).
 */
public class EObjectIOFactoryTest {
    private static String readerNameOf(final String file) throws Exception {
        final EObjectReader reader = Mockito.mock(EObjectReader.class);
        final Space space = Mockito.mock(Space.class);
        final ArgumentCaptor<String> name = ArgumentCaptor.forClass(String.class);
        Mockito.when(reader.init(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(reader);

        try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
            factory.when(() -> BeanFactory.create(name.capture(), ArgumentMatchers.eq(EObjectReader.class)))
                   .thenReturn(reader);

            EObjectIOFactory.reader(new File(file), space);
        }

        return name.getValue();
    }

    private static String writerNameOf(final String file) throws Exception {
        final EObjectWriter writer = Mockito.mock(EObjectWriter.class);
        final Space space = Mockito.mock(Space.class);
        final ArgumentCaptor<String> name = ArgumentCaptor.forClass(String.class);
        Mockito.when(writer.init(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(writer);

        try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
            factory.when(() -> BeanFactory.create(name.capture(), ArgumentMatchers.eq(EObjectWriter.class)))
                   .thenReturn(writer);

            EObjectIOFactory.writer(new File(file), space);
        }

        return name.getValue();
    }

    @Nested
    @DisplayName("given a file with a format extension")
    class FormatExtension {
        @Test
        void theFormatNamesTheBean() throws Exception {
            // when
            final String reader = readerNameOf("data.arff");
            final String writer = writerNameOf("data.csv");

            // then
            Assertions.assertEquals("arff-eObject-reader", reader);
            Assertions.assertEquals("csv-eObject-writer", writer);
        }

        @Test
        void theExtensionIsCaseInsensitive() throws Exception {
            // when
            final String reader = readerNameOf("data.ARFF");
            final String writer = writerNameOf("Data.Json");

            // then
            Assertions.assertEquals("arff-eObject-reader", reader);
            Assertions.assertEquals("json-eObject-writer", writer);
        }

        @Test
        void aCompressedFileHasTheBeanOfItsFormat() throws Exception {
            // when
            final String reader = readerNameOf("data.csv.gz");
            final String writer = writerNameOf("data.JSON.GZ");

            // then
            Assertions.assertEquals("csv-eObject-reader", reader);
            Assertions.assertEquals("json-eObject-writer", writer);
        }

        @Test
        void aDotInTheFolderIsIgnored() throws Exception {
            // when
            final String reader = readerNameOf("a.b/data.csv");

            // then
            Assertions.assertEquals("csv-eObject-reader", reader);
        }
    }

    @Nested
    @DisplayName("given a file without a format extension")
    class NoFormatExtension {
        @Test
        void aFolderWithADotGivesNoFormat() {
            // when, then
            Assertions.assertThrows(EvoalIOException.class, () -> readerNameOf("a.b/data"));
        }

        @Test
        void aCompressedFileWithoutFormatIsAnError() {
            // when
            final EvoalIOException e = Assertions.assertThrows(EvoalIOException.class, () -> writerNameOf("data.gz"));

            // then
            Assertions.assertTrue(e.getMessage().contains("data.gz"), e.getMessage());
        }
    }
}
