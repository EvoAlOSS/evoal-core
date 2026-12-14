package de.evoal.surrogate.main.internal;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

import lombok.NonNull;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.xtext.resource.XtextSyntaxDiagnostic;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.dynamic.ModelTransformer;
import de.evoal.core.api.interpreter.ExpressionInterpreter;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.core.api.interpreter.ProgramExecutionSwitch;
import de.evoal.core.api.validation.components.MetaValidationComponent;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.execution.CallStatement;
import de.evoal.languages.v202704.execution.ModelFunction;
import de.evoal.languages.v202704.mll.MachineLearningModule;
import de.evoal.languages.v202704.mll.MllPackage;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.core.CoreFactory;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.models.v202704.pipeline.PipelineModule;
import de.evoal.models.v202704.pipeline.Step;
import de.evoal.pipeline.api.cdi.DefinitionModuleLoader;
import de.evoal.pipeline.api.executor.StreamExecutor;
import de.evoal.pipeline.api.model.PipelineComponentImpl;
import de.evoal.pipeline.api.model.PipelineComposite;
import de.evoal.pipeline.api.model.PipelineSource;
import de.evoal.pipeline.impl.internal.PipelineInstantiator;

import de.evoal.surrogate.main.cdi.MachineLearningModuleLoader;

/**
 * The sections {@code validation}, {@code preparation} and {@code gof} of a machine-learning
 *   module are optional (#399): a missing section is an empty one, also for the use cases that
 *   refer to it.
 */
public class OptionalSectionsTest {
    private static final String EMPTY_SECTIONS = "specify validation steps [] specify preparation steps []";

    private static final String GOF = "specify gof begin rmse(); end";

    /**
     * The sections before the model, and the goodness of fit with the use cases.
     */
    private static final String MODULE = """
            import "definitions" from 'de.evoal.pipeline.base';
            import "definitions" from 'de.evoal.surrogate.ml';
            import "definitions" from 'de.evoal.surrogate.pipeline';
            import "definitions" from 'de.evoal.surrogate.main.internal.model';

            import "data" from 'de.evoal.surrogate.main.internal.data';

            module test {
                specify learning-task {
                    input features 'x:0'
                    output features 'y:0'

                    learning from ["training.json"]
                    testing with ["test.json"]
                    assessing with ['leave-one-out-cross-validation' {}]
                    serialise to "output/model.pson"
                }

                %s

                specify model 'test-model' {}

                %s
            }
            """;

    private static final String USE_CASES = """

            use cases
              specify learning
              begin
                %s
              end;

              specify predicting
              begin
                pipeline 'preparation'
              end;
            end
            """;

    /**
     * @return The module whose program runs the learning use case.
     */
    private static PipelineModule convert(final MachineLearningModule module, final Space space) {
        final List<EStructuralFeature> useCases =
                List.of(MllPackage.Literals.MACHINE_LEARNING_MODULE__LEARNING_USE_CASE);
        final DefinitionModuleLoader loader = Mockito.mock(DefinitionModuleLoader.class);
        final EAnnotationHelper helper = new EAnnotationHelper();
        final ModelTransformer transformer = Mockito.mock(ModelTransformer.class);
        Mockito.when(transformer.createDynamic(ArgumentMatchers.any(Instance.class)))
               .thenAnswer(invocation -> CoreFactory.eINSTANCE.createConfiguration());

        return new MLLModelConverter(loader, helper, space, useCases, transformer).convert(module);
    }

    private static MachineLearningModule derive(final String sections) {
        final String text = MODULE.formatted(sections, GOF);
        final MachineLearningModule module = LanguageHelper.parse("test.mll", text);
        final DefinitionModuleLoader loader = Mockito.mock(DefinitionModuleLoader.class);
        new UseCaseDerivation(loader).derive(module);

        return module;
    }

    /**
     * @param argument The argument of {@code execute}, a pipeline or an array of steps.
     * @param variables The state with the variables of the program.
     */
    private static PipelineComposite instantiate(final Object argument, final Space space,
                                                 final InterpreterState variables) {
        final PipelineInstantiator instantiator = new PipelineInstantiator(space, variables);

        if(argument instanceof PipelineDefinition pipeline) {
            return instantiator.definitionsToComposite(List.of(pipeline));
        }

        final List<Step> steps = ((List<?>) argument).stream()
                                                     .map(Step.class::cast)
                                                     .toList();

        return instantiator.stepsToComposite(steps);
    }

    /**
     * @return How many rows every {@code execute} of the learning use case processes.
     */
    private static List<Long> run(final MachineLearningModule module) {
        return run(module, TwoRows::new);
    }

    /**
     * @param components Creates the component of every step.
     * @return How many rows every {@code execute} of the learning use case processes.
     */
    private static List<Long> run(final MachineLearningModule module,
                                  final Supplier<PipelineComponentImpl> components) {
        final EClass type = new EClassProvider().eClassFor(module);
        final Space space = new Space(type);
        final PipelineModule converted = convert(module, space);

        final List<Long> rows = new ArrayList<>();
        final InterpreterState state = new InterpreterState();
        final ProgramExecutionSwitch interpreter = new ProgramExecutionSwitch(state) {
            @Override
            public Object caseCallStatement(final CallStatement statement) {
                final Expression parameter = statement.getCall()
                                                      .getParameters()
                                                      .getFirst();
                final Object argument = new ExpressionInterpreter(context).execute(parameter);
                final PipelineComposite pipeline = instantiate(argument, space, context);
                final long executed = new StreamExecutor().execute(pipeline);
                rows.add(executed);

                return Optional.empty();
            }
        };

        try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
            factory.when(() -> BeanFactory.createComponent(ArgumentMatchers.eq(PipelineComponentImpl.class),
                                                           ArgumentMatchers.any(EObject.class),
                                                           ArgumentMatchers.<Consumer<PipelineComponentImpl>>any()))
                   .thenAnswer(invocation -> {
                       final PipelineComponentImpl component = components.get();
                       final Consumer<PipelineComponentImpl> preInit = invocation.getArgument(2);
                       preInit.accept(component);

                       return component.init(invocation.getArgument(1));
                   });

            interpreter.doSwitch(converted.getProgram());
        }

        return rows;
    }

    @Nested
    @DisplayName("given a module without empty sections")
    public class GivenMissingSections {
        @ParameterizedTest(name = "\"{0}\"")
        @ValueSource(strings = {"", "specify validation steps []", "specify preparation steps []"})
        public void theEffectiveUseCasesAreThoseWithTheSections(final String sections) {
            // given
            final MachineLearningModule complete = derive(EMPTY_SECTIONS);
            final String expected = new UseCasePrinter().print(complete);

            // when
            final MachineLearningModule module = derive(sections);

            // then
            final String useCases = new UseCasePrinter().print(module);
            Assertions.assertEquals(expected, useCases);
        }

        @Test
        public void theOrderOfTheSectionsIsFixed() {
            // given
            final String text = MODULE.formatted("specify preparation steps [] specify validation steps []", GOF);

            // when
            final EObject module = LanguageHelper.parseAllowingErrors("test.mll", text);

            // then
            final List<Resource.Diagnostic> errors = module.eResource()
                                                           .getErrors();
            final boolean hasSyntaxError = errors.stream()
                                                 .anyMatch(XtextSyntaxDiagnostic.class::isInstance);
            Assertions.assertTrue(hasSyntaxError, errors::toString);
        }
    }

    @Nested
    @DisplayName("given a use case that runs a missing section")
    public class GivenAUseCase {
        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
                " | 'execute'('validation'); | 0",
                " | 'execute'('preparation'); | 0",
                " | 'execute'([pipeline 'validation']); | 0",
                " | 'execute'([pipeline 'validation', SOURCE]); | 2",
                " | 'execute'([SOURCE, pipeline 'validation']); | 2",
                "specify preparation steps [pipeline 'validation'] | 'execute'('preparation'); | 0",
                "specify validation steps [pipeline 'preparation'] | 'execute'('validation'); | 0",
                "specify preparation steps [pipeline 'validation' SOURCE] | 'execute'('preparation'); | 2",
                "specify validation steps [pipeline 'preparation' SOURCE] | 'execute'('validation'); | 2"
        })
        public void itLinksAndRuns(final String sections, final String statements, final long expected,
                                   final @TempDir Path folder) throws IOException {
            // given
            final String loadingStep = "step { component 'training-data-loader' {} writes [data 'x:0', data 'y:0']; }";
            final String useCases = USE_CASES.formatted(statements);
            final String givenSections = sections == null ? "" : sections;
            final String text = MODULE.formatted(givenSections, GOF + useCases)
                                      .replace("SOURCE", loadingStep);
            final Path file = folder.resolve("test.mll");
            Files.writeString(file, text);

            // when
            final MachineLearningModule testModule = LanguageHelper.parse("test.mll", text);
            final MachineLearningModule evoalModule = new MachineLearningModuleLoader() {
                {
                    validator = Mockito.mock(MetaValidationComponent.class);
                }
            }.load(file.toString());

            // then
            Assertions.assertEquals(List.of(), evoalModule.eResource().getErrors());
            Assertions.assertEquals(List.of(expected), run(testModule));
            Assertions.assertEquals(List.of(expected), run(evoalModule));
        }
    }

    @Nested
    @DisplayName("given a step with a variable in its file name")
    public class GivenAVariableInAFileName {
        private static final String EXECUTE = "'execute'([step { component 'training-data-loader' {} }]);";

        private final List<String> files = new ArrayList<>();

        @Test
        public void itHasItsValueInALoop() {
            // when
            final List<Long> rows = runWith("", "for 'n' in [7, 12] begin " + EXECUTE + " end");

            // then
            Assertions.assertEquals(List.of(2L, 2L), rows);
            Assertions.assertEquals(List.of("data-7.csv", "data-12.csv"), files);
        }

        @Test
        public void itHasItsValueInTheGoodnessOfFitThatALoopCalls() {
            // when
            final List<Long> rows = runWith(EXECUTE, "for 'n' in [7, 12] begin 'gof-calculator'(); end");

            // then
            Assertions.assertEquals(List.of(2L, 2L), rows);
            Assertions.assertEquals(List.of("data-7.csv", "data-12.csv"), files);
        }

        @Test
        public void itIsUnknownInTheGoodnessOfFitWithoutALoop() {
            // when
            final InitializationException e =
                    Assertions.assertThrows(InitializationException.class,
                                            () -> runWith(EXECUTE, "'gof-calculator'();"));

            // then
            final String expected = "The file name 'data-${n}.csv' uses the variable 'n', which has no value here.";
            Assertions.assertTrue(e.getMessage().startsWith(expected), e.getMessage());
        }

        @Test
        public void itIsUnknownWithoutALoop() {
            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                                                                      () -> runWith("", EXECUTE));

            // then
            final String expected = "The file name 'data-${n}.csv' uses the variable 'n', which has no value here.";
            Assertions.assertTrue(e.getMessage().startsWith(expected), e.getMessage());
        }

        /**
         * @param goodnessOfFit The statements of {@code specify gof}.
         * @param statements The statements of the learning use case.
         */
        private List<Long> runWith(final String goodnessOfFit, final String statements) {
            final String useCases = USE_CASES.formatted(statements);
            final String text = MODULE.formatted("", "specify gof begin " + goodnessOfFit + " end" + useCases);
            final MachineLearningModule module = LanguageHelper.parse("test.mll", text);

            return run(module, () -> new FileOfAVariable(files));
        }
    }

    @Nested
    @DisplayName("given a module without goodness of fit")
    public class GivenNoGoodnessOfFit {
        @Test
        public void theGoodnessOfFitComputesNothing() {
            // given
            final String text = MODULE.formatted("", "");
            final MachineLearningModule module = LanguageHelper.parse("test.mll", text);
            final DefinitionModuleLoader loader = Mockito.mock(DefinitionModuleLoader.class);
            new UseCaseDerivation(loader).derive(module);
            final EClass type = new EClassProvider().eClassFor(module);
            final Space space = new Space(type);

            // when
            final PipelineModule converted = convert(module, space);

            // then
            final ModelFunction gof = (ModelFunction) converted.getProgram()
                                                               .getFunctions()
                                                               .getFirst();
            Assertions.assertEquals("goodness-of-fit", gof.getName());
            Assertions.assertEquals(List.of(), gof.getBody().getStatements());
        }
    }

    /**
     * Uses a variable in the name of a file, as the step 'writer' of a module can.
     */
    private static final class FileOfAVariable extends TwoRows {
        private final List<String> files;

        /**
         * @param files Gets the name of the file.
         */
        FileOfAVariable(final List<String> files) {
            this.files = files;
        }

        @Override
        public PipelineComponentImpl init(final EObject configuration) throws InitializationException {
            super.init(configuration);
            final String file = resolveFileName("data-${n}.csv");
            files.add(file);

            return this;
        }
    }

    /**
     * Delivers two rows, in place of the 'training-data-loader'.
     */
    private static class TwoRows extends PipelineComponentImpl implements PipelineSource {
        @Override
        public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
            return object;
        }

        @Override
        public @NonNull Stream<@NonNull TypedEObject> toStream() {
            return Stream.generate(getPipelineSpace()::newEObject)
                         .limit(2);
        }
    }
}
