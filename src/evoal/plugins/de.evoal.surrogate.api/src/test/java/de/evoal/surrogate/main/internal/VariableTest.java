package de.evoal.surrogate.main.internal;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.Mockito;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.interpreter.ExpressionInterpreter;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.core.api.interpreter.ProgramExecutionSwitch;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.execution.CallStatement;
import de.evoal.languages.v202704.mll.MachineLearningModule;
import de.evoal.languages.v202704.mll.MllPackage;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.models.v202704.pipeline.PipelineModule;
import de.evoal.models.v202704.pipeline.PipelineStep;
import de.evoal.pipeline.api.cdi.DefinitionModuleLoader;

/**
 * Loop variables, pipelines and what {@code execute} accepts in the use cases of a
 *   machine-learning module (#397).
 */
public class VariableTest {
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
                    serialise to "output/model.pson"
                }

                specify validation steps []

                specify preparation steps []

                specify model 'test-model' {}

                specify gof begin
                end

                use cases
                  specify learning
                  begin
                    %s
                  end;

                  specify predicting
                  begin
                  end;
                end
            }
            """;

    /**
     * @return The module whose program runs the learning use case.
     */
    private static PipelineModule convert(final String statements) {
        final String text = MODULE.formatted(statements);
        final MachineLearningModule module = LanguageHelper.parse("test.mll", text);
        final EClass type = new EClassProvider().eClassFor(module);
        final Space space = new Space(type);
        final List<EStructuralFeature> useCases =
                List.of(MllPackage.Literals.MACHINE_LEARNING_MODULE__LEARNING_USE_CASE);
        final DefinitionModuleLoader loader = Mockito.mock(DefinitionModuleLoader.class);
        final EAnnotationHelper helper = new EAnnotationHelper();

        return new SurrogateModelTransformer().transform(module, space, useCases, loader, helper);
    }

    /**
     * @return The messages of the syntax and linking errors of the learning use case.
     */
    private static List<String> errorsOf(final String statements) {
        final String text = MODULE.formatted(statements);
        final EObject module = LanguageHelper.parseAllowingErrors("test.mll", text);

        return module.eResource()
                     .getErrors()
                     .stream()
                     .map(Resource.Diagnostic::getMessage)
                     .toList();
    }

    /**
     * @return The arguments of every call in the order in which the learning use case calls it.
     */
    private static List<List<Object>> run(final String statements) {
        final PipelineModule converted = convert(statements);

        final List<List<Object>> calls = new ArrayList<>();
        final InterpreterState state = new InterpreterState();
        final ProgramExecutionSwitch interpreter = new ProgramExecutionSwitch(state) {
            @Override
            public Object caseCallStatement(final CallStatement statement) {
                final ExpressionInterpreter expressions = new ExpressionInterpreter(context);
                final List<Object> arguments = statement.getCall()
                                                        .getParameters()
                                                        .stream()
                                                        .map(expressions::execute)
                                                        .toList();
                calls.add(arguments);

                return Optional.empty();
            }
        };
        interpreter.doSwitch(converted.getProgram());

        return calls;
    }

    @Nested
    @DisplayName("given loop variables")
    public class GivenLoopVariables {
        @Test
        public void anArgumentAndAnInnerRangeDependOnThem() {
            // when
            final List<List<Object>> calls = run("""
                    for i in [1 to 2 increment by 1] begin
                        for j in [i to 2 increment by 1] begin
                            rmse(10 * i + j);
                        end
                    end
                    """);

            // then
            Assertions.assertEquals(List.of(List.of(11), List.of(12), List.of(22)), calls);
        }

        @Test
        public void anInnerLoopHidesTheVariableOfTheOuterLoop() {
            // when
            final List<List<Object>> calls = run("""
                    for i in [1, 2] begin
                        for i in [10 * i] begin
                            rmse(i);
                        end
                        rmse(i);
                    end
                    """);

            // then
            Assertions.assertEquals(List.of(List.of(10), List.of(1), List.of(20), List.of(2)), calls);
        }

        @Test
        public void aLoopVariableIsUnknownOutsideItsLoop() {
            // when
            final List<String> errors = errorsOf("for i in [1] begin end rmse(i);");

            // then
            Assertions.assertEquals(1, errors.size(), errors::toString);
            Assertions.assertTrue(errors.getFirst().contains("'i'"), errors::toString);
        }
    }

    @Nested
    @DisplayName("given the names of pipelines")
    public class GivenPipelines {
        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"validation", "preparation", "predicting"})
        public void theValueIsTheConvertedPipeline(final String name) {
            // when
            final List<List<Object>> calls = run("'execute'('" + name + "');");

            // then
            final Object value = calls.getFirst()
                                      .getFirst();
            final PipelineDefinition pipeline = Assertions.assertInstanceOf(PipelineDefinition.class, value);
            Assertions.assertEquals(name, pipeline.getName());
        }

        @Test
        public void anArrayContainsTheConvertedPipelines() {
            // when
            final List<List<Object>> calls = run("rmse(['validation']);");

            // then
            final Object value = calls.getFirst()
                                      .getFirst();
            final List<?> pipelines = Assertions.assertInstanceOf(List.class, value);
            Assertions.assertEquals(1, pipelines.size());
            Assertions.assertInstanceOf(PipelineDefinition.class, pipelines.getFirst());
        }
    }

    @Nested
    @DisplayName("given steps")
    public class GivenSteps {
        @Test
        public void anArrayContainsTheConvertedSteps() {
            // when
            final List<List<Object>> calls = run("'execute'([pipeline 'validation']);");

            // then
            final Object value = calls.getFirst()
                                      .getFirst();
            final List<?> steps = Assertions.assertInstanceOf(List.class, value);
            Assertions.assertEquals(1, steps.size());

            final PipelineStep step = Assertions.assertInstanceOf(PipelineStep.class, steps.getFirst());
            Assertions.assertEquals("validation", step.getDefinition().getName());
        }
    }

    @Nested
    @DisplayName("given anything but a pipeline or an array of steps")
    public class GivenAnythingElse {
        @Test
        public void anotherFunctionAcceptsIt() {
            // when
            final List<List<Object>> calls = run("rmse(\"validation\");");

            // then
            Assertions.assertEquals(List.of(List.of("validation")), calls);
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"i", "1", "[]", "['validation']", "[\"validation\"]", "rmse()",
                                "\"validation\"", "\"vali\" + \"dation\"", "\"validation\" + i",
                                "i + \"validation\"", "'pipeline-name'"})
        public void executeRejectsItBeforeTheRun(final String parameter) {
            // when
            final IllegalArgumentException error =
                    Assertions.assertThrows(IllegalArgumentException.class,
                                            () -> convert("for i in [1] begin 'execute'(" + parameter + "); end"));

            // then
            Assertions.assertEquals(parameter + " is no pipeline or array of steps, e.g. 'validation' or "
                                    + "[pipeline 'validation'].", error.getMessage());
        }
    }

    @Nested
    @DisplayName("given no or two parameters")
    public class GivenAnotherNumberOfParameters {
        @ParameterizedTest(name = "({0})")
        @ValueSource(strings = {"", "'validation', 'validation'"})
        public void executeRejectsThemBeforeTheRun(final String parameters) {
            // when
            final IllegalArgumentException error =
                    Assertions.assertThrows(IllegalArgumentException.class,
                                            () -> convert("'execute'(" + parameters + ");"));

            // then
            Assertions.assertEquals("execute needs one pipeline or array of steps, e.g. 'validation' or "
                                    + "[pipeline 'validation'].", error.getMessage());
        }
    }

    @Nested
    @DisplayName("given the name of the learning task")
    public class GivenTheLearningTask {
        @Test
        public void theReferenceIsALinkingError() {
            // when
            final List<String> errors = errorsOf("rmse('learning-task');");

            // then
            Assertions.assertEquals(1, errors.size(), errors::toString);
            Assertions.assertTrue(errors.getFirst().contains("learning-task"), errors::toString);
        }
    }
}
