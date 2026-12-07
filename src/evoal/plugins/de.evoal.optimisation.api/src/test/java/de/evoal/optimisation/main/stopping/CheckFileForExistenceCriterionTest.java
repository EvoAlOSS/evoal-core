package de.evoal.optimisation.main.stopping;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.reproducibility.ReproducibilityNote;
import de.evoal.core.api.reproducibility.ReproducibilityProtocol;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;

/**
 * The stopping criterion {@link CheckFileForExistenceCriterion}, which stops the run when a file exists.
 */
@ExtendWith(MockitoExtension.class)
public class CheckFileForExistenceCriterionTest {
    @Mock
    private EObject configuration;

    private final CheckFileForExistenceCriterion criterion = new CheckFileForExistenceCriterion();

    @Mock
    private AttributeEvaluator evaluator;

    @TempDir
    private Path folder;

    private final ReproducibilityProtocol reproducibility = new ReproducibilityProtocol();

    private Path stopFile;

    private void inject(final String name, final Object value) throws ReflectiveOperationException {
        final Field field = CheckFileForExistenceCriterion.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(criterion, value);
    }

    @Nested
    @DisplayName("given a criterion on the file evoal-stop.txt in an empty folder")
    class StopFile {
        @Test
        public void reportsThatTheResultDependsOnTheFile() {
            // when
            final List<ReproducibilityNote> notes = reproducibility.notes();

            // then
            final String reason = "checks whether the file '" + stopFile
                    + "' exists, so the result depends on something outside the run";
            final List<ReproducibilityNote> expected = List.of(new ReproducibilityNote("file-check", reason));

            Assertions.assertEquals(expected, notes);
        }

        @BeforeEach
        public void setUp() throws InitializationException, ReflectiveOperationException {
            inject("evaluator", evaluator);
            inject("reproducibility", reproducibility);

            stopFile = folder.resolve("evoal-stop.txt");
            final String fileName = stopFile.toString();
            Mockito.when(evaluator.attributeToString(configuration, "file"))
                   .thenReturn(fileName);
            criterion.init(configuration);
        }

        @Test
        public void theRunContinuesWithoutTheFile() {
            // given
            final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();

            // when
            final boolean terminates = criterion.shouldTerminate(iteration);

            // then
            Assertions.assertFalse(terminates);
        }

        @Test
        public void theRunTerminatesWhenTheFileExists() throws IOException {
            // given
            Files.createFile(stopFile);
            final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();

            // when
            final boolean terminates = criterion.shouldTerminate(iteration);

            // then
            Assertions.assertTrue(terminates);
        }
    }
}
