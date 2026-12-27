package de.evoal.core.arff.main;

import java.io.File;
import java.lang.reflect.Field;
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

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.ecore.io.EObjectReader;
import de.evoal.core.api.ecore.io.EObjectWriter;
import de.evoal.core.api.languages.DataDescriptionModuleLoader;
import de.evoal.core.api.literature.CitationList;
import de.evoal.core.api.provenance.RunRecord;
import de.evoal.core.api.utils.EvoAlShutDownException;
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

    private static void inject(final Object target, final String field, final Object value)
            throws ReflectiveOperationException {
        final Field declared = target.getClass().getDeclaredField(field);
        declared.setAccessible(true);
        declared.set(target, value);
    }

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

    @Nested
    @DisplayName("given overrides on the command line")
    class Overrides {
        @Test
        void theOverridesArePassedWithTheDdlFileToTheLoader() throws Exception {
            // given
            final Blackboard board = Mockito.mock(Blackboard.class);
            final List<String> overrides = List.of("/data[1]/name := 'x'");
            Mockito.when(board.getOrNull(CoreBlackboardEntries.OVERRIDES)).thenReturn(overrides);
            final DataDescriptionModuleLoader loader = Mockito.mock(DataDescriptionModuleLoader.class);
            final File ddl = folder.resolve("data.ddl").toFile();
            final String ddlPath = ddl.getPath();
            Mockito.when(loader.load(ddlPath, overrides)).thenThrow(new EvoAlShutDownException(3));
            final File output = folder.resolve("out.arff").toFile();
            final ConvertArff application = new ConvertArff();
            inject(application, "board", board);
            inject(application, "ddlFile", ddl);
            inject(application, "loader", loader);
            inject(application, "outputFile", output);

            // when: the record of the run is not written into the module folder
            final EvoAlShutDownException e;
            try(final MockedStatic<ArffRunRecord> record = Mockito.mockStatic(ArffRunRecord.class)) {
                e = Assertions.assertThrows(EvoAlShutDownException.class, application::run);
            }

            // then
            Assertions.assertEquals(3, e.getErrorCode());
            Mockito.verify(loader).load(ddlPath, overrides);
        }
    }
}
