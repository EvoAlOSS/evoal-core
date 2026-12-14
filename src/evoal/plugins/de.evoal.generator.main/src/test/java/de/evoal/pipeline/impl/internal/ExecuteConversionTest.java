package de.evoal.pipeline.impl.internal;

import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.xtext.resource.XtextSyntaxDiagnostic;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.execution.Block;
import de.evoal.languages.v202704.execution.CallStatement;
import de.evoal.languages.v202704.execution.NamedVariable;
import de.evoal.languages.v202704.generator.GeneratorModule;
import de.evoal.models.v202704.pipeline.ConcreteStep;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.models.v202704.pipeline.PipelineModule;
import de.evoal.models.v202704.pipeline.PipelineStep;

/**
 * The conversion of {@code execute} statements ({@link ExecutionDSLConverter}): a pipeline and its
 *   name become a reference to the converted pipeline, steps are converted, and anything else is
 *   rejected.
 */
public class ExecuteConversionTest {
    private static final String MODULE = """
            import "definitions" from 'de.evoal.pipeline.base';
            import "definitions" from 'de.evoal.pipeline.misc';
            import "data" from 'de.evoal.pipeline.test.data';

            module test {
                pipeline 'main' [
                ]

                begin
                    %s
                end
            }
            """;

    /**
     * @return The argument of the first statement, a call of {@code execute}.
     */
    private static Expression argumentOf(final PipelineModule module) {
        final Block body = module.getProgram()
                                 .getMain()
                                 .getBody();
        final CallStatement statement = (CallStatement) body.getStatements()
                                                            .getFirst();
        final Call call = statement.getCall();
        Assertions.assertEquals("execute", call.getFunction().getName());
        Assertions.assertEquals(1, call.getParameters().size());

        return call.getParameters()
                   .getFirst();
    }

    private static PipelineModule convert(final String file) {
        final GeneratorModule module = LanguageHelper.loadFromClasspath("de/evoal/pipeline/test/" + file);

        return WriteConversionTest.convert(module);
    }

    private static PipelineModule convertStatements(final String statements) {
        final String text = MODULE.formatted(statements);
        final GeneratorModule module = LanguageHelper.parse("test.generator", text);

        return WriteConversionTest.convert(module);
    }

    private static IllegalArgumentException assertRejected(final String statements) {
        return Assertions.assertThrows(IllegalArgumentException.class, () -> convertStatements(statements));
    }

    /**
     * Asserts that the expression is a reference to the converted pipeline.
     */
    private static void assertPipeline(final String name, final Expression expression) {
        final ValueDefinitionReference reference = Assertions.assertInstanceOf(ValueDefinitionReference.class,
                                                                               expression);
        final NamedVariable pipeline = Assertions.assertInstanceOf(PipelineDefinition.class,
                                                                   reference.getDefinition());
        Assertions.assertEquals(name, pipeline.getName());
    }

    @Nested
    @DisplayName("given the name of a pipeline as a string")
    public class GivenAName {
        @Test
        public void anUnknownNameIsRejected() {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> convert("unknown-pipeline.generator"));

            // then
            Assertions.assertTrue(e.getMessage().contains("'missing'"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("'main'"), e.getMessage());
        }

        @Test
        public void itBecomesAReferenceToTheConvertedPipeline() {
            // when
            final PipelineModule module = convert("execute.generator");

            // then
            final Expression argument = argumentOf(module);
            assertPipeline("other", argument);
        }

        @Test
        public void itMayBeComputed() {
            // when
            final PipelineModule module = convert("execute-computed.generator");

            // then
            final Expression argument = argumentOf(module);
            assertPipeline("main", argument);
        }
    }

    @Nested
    @DisplayName("given a pipeline")
    public class GivenAPipeline {
        @Test
        public void theReferenceIsToTheConvertedPipeline() {
            // when
            final PipelineModule module = convertStatements("execute('main');");

            // then
            final Expression argument = argumentOf(module);
            assertPipeline("main", argument);
        }
    }

    @Nested
    @DisplayName("given an array of steps")
    public class GivenSteps {
        @Test
        public void aLoopVariableInAnAttributeIsRejectedWithItsName() {
            // when
            final IllegalArgumentException e = assertRejected("""
                    for i in [1] begin
                        execute([step { component 'limit' { count := i; } }]);
                    end
                    """);

            // then
            Assertions.assertEquals("The variable 'i' has no value here. Variables and pipelines can only be used in "
                                    + "statements, not in the attributes of their steps.", e.getMessage());
        }

        @Test
        public void theDataOfTheStepsBelongsToTheSpace() {
            // when
            final PipelineModule module = convertStatements(
                    "execute([step { component 'limit' { count := 5; } reads [data 'y']; }]);");

            // then
            final ArrayExpression steps = (ArrayExpression) argumentOf(module);
            final ConcreteStep step = (ConcreteStep) steps.getValues()
                                                          .getFirst();
            Assertions.assertEquals(1, step.getReads().size());
            Assertions.assertEquals("y", step.getReads().getFirst().getName());
        }

        @Test
        public void theyCanReadAndWriteStructuredData() {
            // given
            final String text = """
                    import "definitions" from 'de.evoal.pipeline.base';
                    import "definitions" from 'de.evoal.pipeline.misc';
                    import "data" from 'de.evoal.pipeline.test.tree-data';

                    module test {
                        pipeline 'main' [
                            step {
                                component 'limit' { count := 5; }
                                reads [data 'f', data 'error'];
                                writes [data 'f'];
                            }
                        ]

                        begin
                            execute('main');
                        end
                    }
                    """;
            final GeneratorModule module = LanguageHelper.parse("test.generator", text);

            // when
            final PipelineModule converted = WriteConversionTest.convert(module);

            // then
            final ValueDefinitionReference reference = (ValueDefinitionReference) argumentOf(converted);
            final PipelineDefinition pipeline = (PipelineDefinition) reference.getDefinition();
            final ConcreteStep step = (ConcreteStep) pipeline.getSteps()
                                                             .getFirst();
            final EStructuralFeature written = step.getWrites()
                                                   .getFirst();
            Assertions.assertInstanceOf(EReference.class, written);
            Assertions.assertEquals("f", written.getName());
            Assertions.assertSame(written, step.getReads().getFirst());
            Assertions.assertInstanceOf(EAttribute.class, step.getReads().getLast());
        }

        @Test
        public void theStepsAreConverted() {
            // when
            final PipelineModule module = convertStatements(
                    "execute([pipeline 'main', step { component 'limit' { count := 5; } }]);");

            // then
            final ArrayExpression steps = Assertions.assertInstanceOf(ArrayExpression.class, argumentOf(module));
            Assertions.assertEquals(2, steps.getValues().size());

            final PipelineStep pipeline = Assertions.assertInstanceOf(PipelineStep.class, steps.getValues().get(0));
            Assertions.assertEquals("main", pipeline.getDefinition().getName());

            final ConcreteStep step = Assertions.assertInstanceOf(ConcreteStep.class, steps.getValues().get(1));
            Assertions.assertEquals("limit", step.getConfiguration().eClass().getName());
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"execute([step { component 'limit' { count := [pipeline 'main']; } }]);",
                                "execute([[pipeline 'main']]);",
                                "execute(pipeline 'main');",
                                "for i in [pipeline 'main'] begin end"})
        public void theStepsOfAnythingButAnArgumentAreASyntaxError(final String statements) {
            // given
            final String text = MODULE.formatted(statements);

            // when
            final EObject module = LanguageHelper.parseAllowingErrors("test.generator", text);

            // then
            final List<Resource.Diagnostic> errors = module.eResource()
                                                           .getErrors();
            final boolean hasSyntaxError = errors.stream()
                                                 .anyMatch(XtextSyntaxDiagnostic.class::isInstance);
            Assertions.assertTrue(hasSyntaxError, errors::toString);
        }
    }

    @Nested
    @DisplayName("given anything else")
    public class GivenAnythingElse {
        @Test
        public void aNumberIsRejected() {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> convert("execute-number.generator"));

            // then
            Assertions.assertTrue(e.getMessage().startsWith("'1' is no pipeline, name of a pipeline"), e.getMessage());
        }

        @Test
        public void anArrayOfPipelinesIsRejected() {
            // when
            final IllegalArgumentException e = assertRejected("execute(['main']);");

            // then
            Assertions.assertTrue(e.getMessage().startsWith("'['main']' is no pipeline"), e.getMessage());
        }

        @Test
        public void twoArgumentsAreRejected() {
            // when
            final IllegalArgumentException e = assertRejected("execute('main', 'main');");

            // then
            Assertions.assertTrue(e.getMessage().startsWith("execute needs one pipeline"), e.getMessage());
        }
    }
}
