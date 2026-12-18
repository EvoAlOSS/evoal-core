package de.evoal.pipeline.impl.internal;

import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.resource.ResourceSet;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.dynamic.ModelTransformer;
import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.core.api.interpreter.ProgramExecutionSwitch;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.execution.ForStatement;
import de.evoal.languages.v202704.execution.Range;
import de.evoal.languages.v202704.generator.GeneratorModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.pipeline.PipelineModule;

/**
 * The conversion of loops ({@link ExecutionDSLConverter}): a range keeps its bounds and its
 *   increment, its bounds and elements are expressions (#332), and a loop variable may be a
 *   single letter (#395).
 */
public class LoopConversionTest {
    private static PipelineModule convert(final String file) {
        final GeneratorModule module = LanguageHelper.loadFromClasspath("de/evoal/pipeline/test/" + file);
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
                                                                          LoadedDefinitions.in(resourceSet));

        return converter.convert(module);
    }

    /**
     * @return The loop with the given index in the converted main program.
     */
    private static ForStatement loopOf(final PipelineModule module, final int index) {
        return (ForStatement) module.getProgram()
                                    .getMain()
                                    .getBody()
                                    .getStatements()
                                    .get(index);
    }

    /**
     * @return The values of the range of the given loop of the converted main program.
     */
    @SuppressWarnings("unchecked")
    private static List<Object> valuesOfLoop(final PipelineModule module, final int index) {
        final Range range = loopOf(module, index).getRange();
        final InterpreterState state = new InterpreterState();
        final ProgramExecutionSwitch interpreter = new ProgramExecutionSwitch(state);

        return ((Stream<Object>) interpreter.doSwitch(range)).toList();
    }

    @Nested
    @DisplayName("given the loops of counter-loop.generator")
    class CounterLoop {
        private PipelineModule module;

        @BeforeEach
        public void convertTheModule() {
            module = convert("counter-loop.generator");
        }

        @Test
        public void aCounterRangeKeepsItsIncrement() {
            // when
            final List<Object> values = valuesOfLoop(module, 0);

            // then
            Assertions.assertEquals(List.of(2, 0, -2, -4), values);
        }

        @Test
        public void aLoopVariableMayBeASingleLetter() {
            // when
            final String name = loopOf(module, 2).getVar().getName();

            // then
            Assertions.assertEquals("k", name);
        }

        @Test
        public void prefixesAndExponentsScaleTheValuesOfARange() {
            // when
            final List<Object> values = valuesOfLoop(module, 2);

            // then
            Assertions.assertEquals(List.of(1000, 2000, 1000.0, 0.5), values);
        }

        @Test
        public void theElementsOfAValueRangeAreExpressions() {
            // when
            final List<Object> values = valuesOfLoop(module, 1);

            // then
            Assertions.assertEquals(List.of(-1, 6, 0.5), values);
        }
    }
}
