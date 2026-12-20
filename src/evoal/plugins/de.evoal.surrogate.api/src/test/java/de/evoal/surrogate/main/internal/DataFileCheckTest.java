package de.evoal.surrogate.main.internal;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.mll.MachineLearningModule;
import de.evoal.languages.v202704.mll.MllPackage;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.pipeline.PipelineModule;
import de.evoal.pipeline.api.cdi.DefinitionModuleLoader;

import de.evoal.surrogate.api.function.PipelineSteps;

/**
 * A training with missing data files stops before its first use case. The files are those that the loaders
 *   of the use cases name.
 */
public class DataFileCheckTest {
    /**
     * The files of {@code learning from}, the line {@code testing with}, the validation steps and the use cases.
     */
    private static final String MODULE = """
            import "definitions" from 'de.evoal.pipeline.base';
            import "definitions" from 'de.evoal.pipeline.io';
            import "definitions" from 'de.evoal.surrogate.ml';
            import "definitions" from 'de.evoal.surrogate.pipeline';
            import "definitions" from 'de.evoal.surrogate.main.internal.model';

            import "data" from 'de.evoal.surrogate.main.internal.data';

            module test {
                specify learning-task {
                    input features 'x:0'
                    output features 'y:0'

                    learning from [%s]
                    %s
                    serialise to "output/model.pson"
                }

                specify validation steps [%s]

                specify model 'test-model' {}

                %s
            }
            """;

    private static final String PREFIX = "The training does not start, since data files are missing. ";

    @TempDir
    private Path folder;

    private String existing;

    private String missing;

    /**
     * Converts the module as a run does and checks its files.
     */
    private static void check(final String text) {
        final MachineLearningModule module = LanguageHelper.parse("test.mll", text);
        final DefinitionModuleLoader loader = ConfigurationModules.loaderOf(module);
        new UseCaseDerivation(loader).derive(module);
        final EClass type = new EClassProvider().eClassFor(module);
        final Space space = new Space(type);
        final List<EStructuralFeature> useCases =
                List.of(MllPackage.Literals.MACHINE_LEARNING_MODULE__LEARNING_USE_CASE,
                        MllPackage.Literals.MACHINE_LEARNING_MODULE__TESTING_USE_CASE,
                        MllPackage.Literals.MACHINE_LEARNING_MODULE__RESAMPLING_USE_CASE);
        final PipelineModule converted = new PipelineSteps().transformer()
                                                            .transform(module, space, useCases, loader,
                                                                       new EAnnotationHelper());

        new DataFileCheck().requireFiles(converted);
    }

    /**
     * @return The message of the check, which rejects the module.
     */
    private static String messageOf(final String text) {
        final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class, () -> check(text));

        return e.getMessage();
    }

    private static String learning(final String statements) {
        return "use cases specify learning begin " + statements + " end; end";
    }

    private static String loader(final String file) {
        return "step { component 'training-data-loader' { 'training-files' := [" + file + "]; } }";
    }

    private static String problem(final String file, final String step, final String problem, final String places) {
        final String path = file.replace("\"", "");

        return "The data file '" + new File(path).getAbsolutePath() + "' of the step '" + step + "' " + problem
               + ". Correct its name in " + places + " of the step.";
    }

    private static String missingTraining(final String file) {
        return problem(file, "training-data-loader", "does not exist",
                       "'learning from' of the learning task or in 'training-files'");
    }

    private static String missingTest(final String file) {
        return problem(file, "test-data-loader", "does not exist",
                       "'testing with' of the learning task or in 'testing-files'");
    }

    private static String writer(final String file) {
        return "step { component 'writer' { filename := " + file + "; } reads [data 'x:0', data 'y:0']; }";
    }

    @BeforeEach
    public void createFile() throws IOException {
        existing = quoted("data.csv");
        missing = quoted("missing.csv");
        Files.createFile(folder.resolve("data.csv"));
    }

    private String quoted(final String name) {
        return "\"" + folder.resolve(name)
                            .toString()
                            .replace('\\', '/') + "\"";
    }

    @Nested
    @DisplayName("given derived use cases")
    class DerivedUseCases {
        private String module(final String training, final String testing) {
            return MODULE.formatted(training, testing, "", "");
        }

        @Test
        public void existingFilesAreAccepted() {
            final String text = module(existing, "testing with [" + existing + "]");
            Assertions.assertDoesNotThrow(() -> check(text));
        }

        @Test
        public void everyMissingFileIsNamedOnce() {
            // given
            final String other = quoted("other.csv");
            final String text = module(existing + ", " + missing + ", " + missing, "testing with [" + other + "]");

            // when
            final String message = messageOf(text);

            // then
            Assertions.assertEquals(PREFIX + missingTraining(missing) + " " + missingTest(other), message);
        }

        @Test
        public void aFolderInPlaceOfAFileIsRejected() {
            // given
            final String directory = quoted("");
            final String text = module(directory, "");

            // when
            final String message = messageOf(text);

            // then
            final String expected = problem(directory, "training-data-loader", "is a folder",
                                            "'learning from' of the learning task or in 'training-files'");
            Assertions.assertEquals(PREFIX + expected, message);
        }

        @Test
        public void aRelativeNameStartsAtTheWorkingFolder() {
            // given: the tests run in the folder of the module
            final String text = module("\"./src/../pom.xml\", \"missing.csv\"", "");

            // when
            final String message = messageOf(text);

            // then
            Assertions.assertEquals(PREFIX + missingTraining("missing.csv"), message);
        }
    }

    @Nested
    @DisplayName("given a written-out learning use case")
    class WrittenLearning {
        private String module(final String validation, final String statements) {
            return MODULE.formatted(missing, "", validation, learning(statements));
        }

        @Test
        public void theFilesOfTheStepCountInsteadOfThoseOfTheTask() {
            final String text = module("", "'execute'([" + loader(existing) + "]);");
            Assertions.assertDoesNotThrow(() -> check(text));
        }

        @Test
        public void aMissingFileOfTheStepIsRejected() {
            // given
            final String other = quoted("other.csv");
            final String text = module("", "'execute'([" + loader(other) + "]);");

            // when
            final String message = messageOf(text);

            // then
            Assertions.assertEquals(PREFIX + missingTraining(other), message);
        }

        @Test
        public void theLoaderOfAPipelineThatTheUseCaseRunsIsChecked() {
            // given
            final String text = module(loader(missing), "'execute'('validation');");

            // when
            final String message = messageOf(text);

            // then
            Assertions.assertEquals(PREFIX + missingTraining(missing), message);
        }

        @Test
        public void theLoaderOfAPipelineThatNoUseCaseRunsIsNotChecked() {
            final String text = module(loader(missing), "'execute'([" + loader(existing) + "]);");
            Assertions.assertDoesNotThrow(() -> check(text));
        }
    }

    @Nested
    @DisplayName("given a step that writes a file of a loader")
    class WrittenFile {
        private String module(final String statements) {
            return MODULE.formatted(existing, "", "", learning(statements));
        }

        private String execute(final String... steps) {
            return "'execute'([" + String.join(", ", steps) + "]);";
        }

        @Test
        public void aFileThatAnEarlierStepWritesIsNotChecked() {
            final String text = module(execute(loader(existing), writer(quoted("sub/../missing.csv")))
                                       + execute(loader(missing)));
            Assertions.assertDoesNotThrow(() -> check(text));
        }

        @Test
        public void aFileThatAnEarlierStepWritesInALoopIsNotChecked() {
            final String text = module("for 'i' in [1 to 2 increment by 1] begin "
                                       + execute(loader(existing), writer(quoted("part-${i:2}.csv"))) + " end "
                                       + execute(loader(quoted("part-01.csv") + ", " + quoted("part-02.csv"))));
            Assertions.assertDoesNotThrow(() -> check(text));
        }

        @Test
        public void aFileThatALaterStepOfTheLoopWritesIsNotChecked() {
            final String text = module("for 'i' in [1 to 2 increment by 1] begin "
                                       + execute(loader(existing + ", " + quoted("part-01.csv")))
                                       + execute(writer(quoted("part-${i:2}.csv"))) + " end");
            Assertions.assertDoesNotThrow(() -> check(text));
        }

        @Test
        public void aFileThatNoStepOfTheLoopWritesIsRejected() {
            // given
            final String text = module("for 'i' in [1 to 2 increment by 1] begin "
                                       + execute(loader(missing)) + execute(writer(quoted("part-${i:2}.csv")))
                                       + " end");

            // when
            final String message = messageOf(text);

            // then
            Assertions.assertEquals(PREFIX + missingTraining(missing), message);
        }

        @Test
        public void aFileThatALaterStepWritesIsRejected() {
            // given
            final String text = module(execute(loader(missing)) + execute(loader(existing), writer(missing)));

            // when
            final String message = messageOf(text);

            // then
            Assertions.assertEquals(PREFIX + missingTraining(missing), message);
        }

        @Test
        public void anotherMissingFileIsRejected() {
            // given
            final String other = quoted("other.csv");
            final String text = module(execute(loader(existing), writer(missing)) + execute(loader(other)));

            // when
            final String message = messageOf(text);

            // then
            Assertions.assertEquals(PREFIX + missingTraining(other), message);
        }
    }
}
