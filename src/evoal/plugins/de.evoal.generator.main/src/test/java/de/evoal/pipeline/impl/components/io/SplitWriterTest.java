package de.evoal.pipeline.impl.components.io;

import java.nio.file.Path;
import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.execution.CallStatement;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.pipeline.ConcreteStep;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.models.v202704.pipeline.PipelineModule;

import de.evoal.pipeline.SplitRows;
import de.evoal.pipeline.impl.internal.GeneratorConversions;

/**
 * The checks of the step {@code 'split-writer'} when it is created ({@link SplitWriter#init}), which cover its
 *   targets in {@code execute} as well as those of {@code write ... split with}. Its configuration is the one that
 *   the conversion of a {@code write} creates, with the files and the shares of each test.
 */
public class SplitWriterTest {
    /**
     * The configuration of the step.
     */
    private EObject configuration;

    private final SplitRows data = new SplitRows();

    @TempDir
    private Path folder;

    /**
     * The targets of the configuration.
     */
    private List<EObject> targets;

    @BeforeEach
    public void convertWrite() {
        final PipelineModule converted = GeneratorConversions.convert(data.module);
        final CallStatement statement = (CallStatement) converted.getProgram()
                                                                 .getMain()
                                                                 .getBody()
                                                                 .getStatements()
                                                                 .getFirst();
        final ArrayExpression pipelines = (ArrayExpression) statement.getCall()
                                                                     .getParameters()
                                                                     .getLast();
        final ValueDefinitionReference last = (ValueDefinitionReference) pipelines.getValues()
                                                                                  .getLast();
        final PipelineDefinition writer = (PipelineDefinition) last.getDefinition();
        final ConcreteStep step = (ConcreteStep) writer.getSteps()
                                                       .getFirst();
        configuration = step.getConfiguration();
        final List<?> configured = (List<?>) valueOf(configuration, "targets");
        targets = configured.stream()
                            .map(EObject.class::cast)
                            .toList();
    }

    /**
     * @return The message of the error of {@code init}.
     */
    private String initError() {
        final SplitWriter writer = new SplitWriter();
        final Space space = data.space;
        writer.setFeatures(space, space, space.subSpace(List.of()));
        final InitializationException e = Assertions.assertThrows(InitializationException.class,
                                                                  () -> writer.init(configuration));

        return e.getMessage();
    }

    private static void set(final EObject object, final String attribute, final Object value) {
        final EStructuralFeature feature = object.eClass()
                                                 .getEStructuralFeature(attribute);
        object.eSet(feature, value);
    }

    /**
     * Sets the files and the shares of the targets.
     */
    private void target(final int index, final String file, final double share) {
        final EObject target = targets.get(index);
        final Path path = folder.resolve(file);
        set(target, "filename", path.toString());
        set(target, "share", share);
    }

    private static Object valueOf(final EObject object, final String attribute) {
        final EStructuralFeature feature = object.eClass()
                                                 .getEStructuralFeature(attribute);

        return object.eGet(feature);
    }

    @Nested
    @DisplayName("given the shares of the targets")
    public class GivenShares {
        @Test
        public void sharesThatDoNotAddUpToOneAreAnError() {
            // given
            target(0, "a.csv", 0.5);
            target(1, "b.csv", 0.6);

            // when
            final String message = initError();

            // then
            final Path first = folder.resolve("a.csv");
            final Path second = folder.resolve("b.csv");
            Assertions.assertEquals("The shares of the files '" + first + "' (0.5) and '" + second + "' (0.6) add up "
                                    + "to 1.1, but they have to add up to 1.", message);
        }

        @Test
        public void aShareOutsideTheRangeIsAnError() {
            // given
            target(0, "a.csv", 0.0);
            target(1, "b.csv", 1.0);

            // when
            final String message = initError();

            // then
            final Path file = folder.resolve("a.csv");
            Assertions.assertEquals("The share of the file '" + file + "' has to be a number in (0, 1], but it is "
                                    + "'0.0'.", message);
        }
    }

    @Nested
    @DisplayName("given the files of the targets")
    public class GivenFiles {
        @Test
        public void namesThatDifferOnlyInCaseAreTheSameFile() {
            // given
            target(0, "out/Data.csv", 0.5);
            target(1, "out/x/../data.csv", 0.5);

            // when
            final String message = initError();

            // then
            final Path first = folder.resolve("out/Data.csv");
            final Path second = folder.resolve("out/x/../data.csv");
            Assertions.assertEquals("The targets 1 and 2 of 'split-writer' are both the file '" + second + "' (\""
                                    + first + "\" and \"" + second + "\"). Every target needs a file of its own.",
                                    message);
        }
    }
}
