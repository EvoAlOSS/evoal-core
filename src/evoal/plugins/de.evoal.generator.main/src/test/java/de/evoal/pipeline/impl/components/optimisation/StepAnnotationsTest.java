package de.evoal.pipeline.impl.components.optimisation;

import java.util.List;
import java.util.Optional;

import lombok.NonNull;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.validation.constraints.ConfigurationChecker;
import de.evoal.core.api.validation.constraints.ConfiguredChecker;
import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.api.validation.constraints.ConstraintCheckerComponent;
import de.evoal.core.api.validation.constraints.ConstraintCheckers;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.core.main.validation.constraints.MultiVariateChecker;
import de.evoal.core.main.validation.constraints.RequiresRepresentationChecker;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.generator.ConcreteStep;
import de.evoal.languages.v202704.generator.GeneratorModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.impl.internal.GeneratorModelTransformer;
import de.evoal.pipeline.impl.internal.WriteConversionTest;

/**
 * The annotations of the DL types {@code 'memory-model-reader'} and {@code 'tree-measures'}, which
 *   the configuration is checked with before a run.
 */
public class StepAnnotationsTest {
    private static final String MODULE = """
            import "definitions" from 'de.evoal.optimisation.core';
            import "definitions" from 'de.evoal.pipeline.base';
            import "definitions" from 'de.evoal.pipeline.optimisation';
            import "data" from 'de.evoal.pipeline.test.tree-data';

            module test {
                pipeline 'main' [
                    step { component '%s' { %s } reads [data 'f', data 'i', data 'error']; }
                ]

                begin
                end
            }
            """;

    private static final String READER = "folder := \"x\"; candidates := 'model-candidates.all'; ";

    /**
     * @return The messages of the violated annotations of the type of the step.
     */
    private static List<String> problemsOf(final String type, final String attributes) {
        final String text = MODULE.formatted(type, attributes);
        final GeneratorModule module = LanguageHelper.parse("test.generator", text);
        final ConcreteStep step = (ConcreteStep) module.getPipelines()
                                                       .getFirst()
                                                       .getSteps()
                                                       .getFirst();
        final Instance component = step.getInstance();
        final ClassDefinition definition = component.getDefinition();

        final DynamicEClassProvider provider = new DynamicEClassProvider();
        final EClass space = new EClassProvider(provider).eClassFor(module);
        final ConstraintCheckers checkers = new StepCheckers(new Space(space), provider);

        return definition.getConstraints()
                         .stream()
                         .map(annotation -> checkerOf(checkers, annotation))
                         .flatMap(Optional::stream)
                         .map(checker -> checker.checker().check(component))
                         .filter(ConstraintCheck.Violated.class::isInstance)
                         .map(ConstraintCheck.Violated.class::cast)
                         .map(ConstraintCheck.Violated::message)
                         .toList();
    }

    private static Optional<ConfiguredChecker<ConfigurationChecker>> checkerOf(final ConstraintCheckers checkers,
                                                                               final Instance annotation) {
        try {
            return checkers.forConfiguration(annotation);
        } catch(final InitializationException e) {
            throw new IllegalStateException(e);
        }
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "'iteration' | iteration := data 'error'; | needs integer data, but 'error' is real data",
            "'individual' | individual := data 'error'; | needs integer data, but 'error' is real data",
            "'repetition' | repetition := data 'f'; | needs integer data, but 'f' is structured data",
            "'target' | target := data 'error'; | needs integer data, but 'error' is real data"})
    public void thePositionsOfACandidateAreIntegerData(final String name, final String attribute,
                                                       final String expected) {
        Assertions.assertEquals(List.of(expected), problemsOf("memory-model-reader", READER + attribute), name);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
            "memory-model-reader | folder := 'x'; candidates := 'model-candidates.all';",
            "memory-model-reader | folder := 'x'; candidates := 'model-candidates.all'; iteration := data 'i';",
            "tree-measures | model := data 'f'; size := data 'i';",
            "tree-measures | model := data 'f'; depth := data 'error';"})
    public void correctAttributesHaveNoProblem(final String type, final String attributes) {
        // the quotes of strings cannot be in a quoted value
        final String given = attributes.replace("folder := 'x'", "folder := \"x\"");

        Assertions.assertEquals(List.of(), problemsOf(type, given));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
            "model := data 'f'; size := data 'f'; | needs real or integer data, but 'f' is structured data",
            "model := data 'f'; | violates 'exists(path 'size') OR exists(path 'depth')'"})
    public void theMeasuresAreNumbersAndAtLeastOneIsSet(final String attributes, final String expected) {
        // the quotes of strings cannot be in a quoted value
        final String message = expected.replace("path 'size'", "path \"size\"")
                                       .replace("path 'depth'", "path \"depth\"");

        Assertions.assertEquals(List.of(message), problemsOf("tree-measures", attributes));
    }

    /**
     * Creates the checkers without CDI.
     */
    private static final class StepCheckers extends ConstraintCheckers {
        private final GeneratorModelTransformer transformer;

        StepCheckers(final Space space, final DynamicEClassProvider provider) {
            transformer = WriteConversionTest.transformer(space, provider);
        }

        @Override
        protected Optional<ConstraintCheckerComponent> componentNamed(final @NonNull String name) {
            return switch(name) {
                case "de.evoal.core.constraints.MultiVariateConstraint" -> Optional.of(new MultiVariateChecker());
                case "de.evoal.core.constraints.RequiresRepresentation" ->
                        Optional.of(new RequiresRepresentationChecker());
                default -> Optional.empty();
            };
        }

        @Override
        protected EObject configurationOf(final @NonNull Instance annotation) {
            return transformer.createDynamic(annotation);
        }
    }
}
