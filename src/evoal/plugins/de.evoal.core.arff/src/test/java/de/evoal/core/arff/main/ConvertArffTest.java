package de.evoal.core.arff.main;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.ecore.io.EObjectReader;
import de.evoal.core.api.ecore.io.EObjectWriter;
import de.evoal.core.api.literature.CitationList;
import de.evoal.core.api.provenance.RunRecord;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.core.arff.MissingValuesData;
import de.evoal.core.arff.io.ArffEObjectReader;
import de.evoal.core.arff.io.ArffEObjectWriter;

/**
 * The conversion of an ARFF file and the provenance of the ARFF applications (#404). The JSON
 *   and CSV writers are not exported by core.main, the example {@code core.arff-conversion}
 *   covers them.
 */
public class ConvertArffTest {
    private MissingValuesData data;

    @TempDir
    private Path folder;

    private static Path normalised(final File file) {
        final Path path = file.toPath();

        return path.toAbsolutePath().normalize();
    }

    private static List<TypedEObject> readAll(final File file, final MissingValuesData data) throws Exception {
        final List<TypedEObject> rows = new ArrayList<>();
        try(final EObjectReader reader = new ArffEObjectReader().init(file, data.space)) {
            while(reader.hasNext()) {
                final TypedEObject row = reader.next();
                rows.add(row);
            }
        }

        return rows;
    }

    @BeforeEach
    void setUp() throws Exception {
        data = new MissingValuesData(folder);
    }

    @Nested
    @DisplayName("given an ARFF file with missing values")
    class Conversion {
        @Test
        void theValuesAndTheMissingValuesAreKept() throws Exception {
            // given
            final File input = data.input();
            final File output = folder.resolve("out.arff").toFile();
            final ArffEObjectReader reader = new ArffEObjectReader();
            final ArffEObjectWriter writer = new ArffEObjectWriter();

            // when
            try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
                factory.when(() -> BeanFactory.create(ArgumentMatchers.eq("arff-eObject-reader"),
                                                      ArgumentMatchers.eq(EObjectReader.class)))
                       .thenReturn(reader);
                factory.when(() -> BeanFactory.create(ArgumentMatchers.eq("arff-eObject-writer"),
                                                      ArgumentMatchers.eq(EObjectWriter.class)))
                       .thenReturn(writer);

                ConvertArff.convert(input, data.space, output);
            }

            // then
            final List<TypedEObject> expected = readAll(input, data);
            final List<TypedEObject> actual = readAll(output, data);
            Assertions.assertEquals(expected.size(), actual.size());
            for(int i = 0; i < expected.size(); ++i) {
                for(final EStructuralFeature feature : data.space) {
                    Assertions.assertEquals(expected.get(i).eIsSet(feature), actual.get(i).eIsSet(feature));
                    Assertions.assertEquals(expected.get(i).eGet(feature), actual.get(i).eGet(feature));
                }
            }

            // and: the record of the run has the input and the output, among the files of other tests
            final Map<Path, RunRecord.Role> files = RunRecord.current().files();
            final Path inputPath = normalised(input);
            final Path outputPath = normalised(output);
            Assertions.assertEquals(RunRecord.Role.INPUT, files.get(inputPath));
            Assertions.assertEquals(RunRecord.Role.OUTPUT, files.get(outputPath));
        }
    }

    @Nested
    @DisplayName("given an ARFF application")
    class Record {
        @Test
        void theRecordIsNamedAfterTheOutputAndHasTheLiterature() throws Exception {
            // given
            final File output = new File("out/measurements.csv");

            // when
            final Path record = ArffRunRecord.start(folder, output);

            // then
            final Path expected = folder.resolve("provenance/measurements.csv");
            final Path named = RunRecord.current().folder().orElseThrow();
            final Path citationsFile = record.resolve(CitationList.FILE_NAME);
            final String citations = Files.readString(citationsFile);
            Assertions.assertEquals(expected, record);
            Assertions.assertEquals(record.toAbsolutePath().normalize(), named);
            Assertions.assertTrue(citations.contains("@misc{frank2016weka,"), citations);
        }
    }
}
