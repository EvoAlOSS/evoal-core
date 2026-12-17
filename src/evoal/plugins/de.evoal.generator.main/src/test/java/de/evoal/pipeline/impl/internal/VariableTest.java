package de.evoal.pipeline.impl.internal;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.dynamic.ModelTransformer;
import de.evoal.core.api.interpreter.ExpressionInterpreter;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.core.api.interpreter.ProgramExecutionSwitch;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.execution.CallStatement;
import de.evoal.languages.v202704.generator.GeneratorModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.models.v202704.pipeline.PipelineModule;

/**
 * Loop variables and pipelines in the expressions of a generator module (#397): which references
 *   find them, and the values they have while the program runs.
 */
public class VariableTest {
    /**
     * An import of a module with the constant {@code i}, whose value is 42.
     */
    private static final String CONSTANTS = "import \"definitions\" from 'de.evoal.pipeline.test.constants';\n";

    private static final String MODULE = """
            import "definitions" from 'de.evoal.pipeline.base';
            import "definitions" from 'de.evoal.pipeline.test.probe';
            import "data" from 'de.evoal.pipeline.test.data';

            module test {
                pipeline 'main' [
                ]

                begin
                    %s
                end
            }
            """;

    private static PipelineModule convert(final String text) {
        final GeneratorModule module = LanguageHelper.parse("test.generator", text);
        final EClass type = new EClassProvider().eClassFor(module);
        final Space space = new Space(type);
        final ModelTransformer transformer = new ModelTransformer() {
            @Override
            protected Collection<EPackage> mappedPackages() {
                return List.of();
            }
        };

        final ResourceSet resourceSet = module.eResource().getResourceSet();
        final GeneratorDSLConverter converter = new GeneratorDSLConverter(space, transformer,
                                                                          XtextDefinitions.in(resourceSet));

        return converter.convert(module);
    }

    /**
     * @return The messages of the syntax and linking errors of the statements.
     */
    private static List<String> errorsOf(final String statements) {
        final String text = MODULE.formatted(statements);
        final EObject module = LanguageHelper.parseAllowingErrors("test.generator", text);

        return module.eResource()
                     .getErrors()
                     .stream()
                     .map(Resource.Diagnostic::getMessage)
                     .toList();
    }

    /**
     * @return The arguments of every call in the order in which the program calls it.
     */
    private static List<List<Object>> run(final String text) {
        final PipelineModule module = convert(text);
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
        interpreter.doSwitch(module.getProgram());

        return calls;
    }

    private static List<List<Object>> runStatements(final String statements) {
        final String text = MODULE.formatted(statements);

        return run(text);
    }

    @Nested
    @DisplayName("given a loop variable in its loop")
    public class GivenALoop {
        @Test
        public void anArgumentIsComputedWithTheVariable() {
            // when
            final List<List<Object>> calls = runStatements("for i in [1, 2] begin probe(2 * i, \"a\" + i); end");

            // then
            Assertions.assertEquals(List.of(List.of(2, "a1"), List.of(4, "a2")), calls);
        }

        @Test
        public void anInnerRangeDependsOnTheVariable() {
            // when
            final List<List<Object>> calls = runStatements("""
                    for i in [1 to 2 increment by 1] begin
                        for j in [i to 2 increment by 1] begin
                            probe(i, j);
                        end
                    end
                    """);

            // then
            Assertions.assertEquals(List.of(List.of(1, 1), List.of(1, 2), List.of(2, 2)), calls);
        }

        @Test
        public void theVariableHidesAnImportedConstant() {
            // when
            final List<List<Object>> calls = run(CONSTANTS + MODULE.formatted("for i in [1] begin probe(i); end"));

            // then
            Assertions.assertEquals(List.of(List.of(1)), calls);
        }
    }

    @Nested
    @DisplayName("given two loops with the same variable")
    public class GivenTheSameVariable {
        @Test
        public void anInnerLoopHidesTheVariableOfTheOuterLoop() {
            // when
            final List<List<Object>> calls = runStatements("""
                    for i in [1, 2] begin
                        for i in [10 * i] begin
                            probe(i);
                        end
                        probe(i);
                    end
                    """);

            // then
            Assertions.assertEquals(List.of(List.of(10), List.of(1), List.of(20), List.of(2)), calls);
        }

        @Test
        public void everyLoopHasItsOwnValues() {
            // when
            final List<List<Object>> calls = runStatements("""
                    for i in [1] begin probe(i); end
                    for i in [2] begin probe(i); end
                    """);

            // then
            Assertions.assertEquals(List.of(List.of(1), List.of(2)), calls);
        }
    }

    @Nested
    @DisplayName("given a loop variable outside its loop")
    public class GivenNoLoop {
        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"for i in [1] begin end probe(i);",
                                "probe(i); for i in [1] begin end",
                                "for i in [1, i] begin end",
                                "for i in [0 to i increment by 1] begin end",
                                "for i in [1] begin end for j in [i] begin end"})
        public void theReferenceIsALinkingError(final String statements) {
            // when
            final List<String> errors = errorsOf(statements);

            // then
            Assertions.assertEquals(1, errors.size(), errors::toString);
            Assertions.assertTrue(errors.getFirst().contains("'i'"), errors::toString);
        }

        @Test
        public void anImportedConstantWithItsNameIsFound() {
            // when
            final List<List<Object>> calls = run(CONSTANTS
                                                 + MODULE.formatted("for i in [1] begin probe(i); end probe(i);"));

            // then
            Assertions.assertEquals(List.of(List.of(1), List.of(42)), calls);
        }

        @Test
        public void anImportedConstantWithItsNameIsFoundInTheRange() {
            // when
            final List<List<Object>> calls = run(CONSTANTS
                                                 + MODULE.formatted("for i in [i] begin probe(i); end"));

            // then
            Assertions.assertEquals(List.of(List.of(42)), calls);
        }
    }

    @Nested
    @DisplayName("given a loop variable where no loop variable is allowed")
    public class GivenAnotherPlace {
        @Test
        public void executeRejectsItWithItsName() {
            // given
            final String text = MODULE.formatted("for i in [1] begin execute(i); end");

            // when
            final IllegalArgumentException error = Assertions.assertThrows(IllegalArgumentException.class,
                                                                           () -> convert(text));

            // then
            Assertions.assertTrue(error.getMessage().contains("'i'"), error.getMessage());
        }

        @Test
        public void executingRejectsIt() {
            // when
            final List<String> errors = errorsOf(
                    "for i in [1] begin write \"f\" with 1 samples from executing [i]; end");

            // then
            Assertions.assertEquals(1, errors.size(), errors::toString);
            Assertions.assertTrue(errors.getFirst().contains("PipelineDefinition 'i'"), errors::toString);
        }
    }

    @Nested
    @DisplayName("given the name of a pipeline")
    public class GivenAPipeline {
        @Test
        public void itsValueIsTheConvertedPipeline() {
            // when
            final List<List<Object>> calls = runStatements("probe('main');");

            // then
            final Object value = calls.getFirst()
                                      .getFirst();
            final PipelineDefinition pipeline = Assertions.assertInstanceOf(PipelineDefinition.class, value);
            Assertions.assertEquals("main", pipeline.getName());
        }
    }

    @Nested
    @DisplayName("given a reference with self")
    public class GivenSelf {
        @Test
        public void theReferenceIsALinkingError() {
            // when
            final List<String> errors = errorsOf("probe(self.'x');");

            // then
            Assertions.assertEquals(1, errors.size(), errors::toString);
            Assertions.assertTrue(errors.getFirst().contains("AttributeDefinition 'x'"), errors::toString);
        }
    }
}
