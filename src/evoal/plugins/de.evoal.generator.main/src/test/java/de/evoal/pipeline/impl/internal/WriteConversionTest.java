package de.evoal.pipeline.impl.internal;

import java.lang.reflect.Field;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.dynamic.ValueConverter;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.expressions.Array;
import de.evoal.languages.v202704.execution.CallBuiltinFunction;
import de.evoal.languages.v202704.execution.NamedVariable;
import de.evoal.languages.v202704.execution.VariableReference;
import de.evoal.languages.v202704.generator.GeneratorModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.core.CorePackage;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.models.v202704.pipeline.PipelineModule;

/**
 * The conversion of {@code write ... with n samples} and {@code write ... with all samples}
 *   ({@link GeneratorDSLConverter}) and the finite steps of the converted pipelines
 *   ({@link FiniteSteps}).
 */
public class WriteConversionTest {
    private static CallBuiltinFunction convert(final String file) {
        final GeneratorModule module = LanguageHelper.loadFromClasspath("de/evoal/pipeline/test/" + file);
        final Space space = new Space(new EClassProvider().eClassFor(module));
        final GeneratorModelTransformer transformer = new GeneratorModelTransformer();

        // the write statement creates the configurations of 'empty', 'limit' and 'writer',
        // which needs the beans that CDI injects at run time
        final DynamicEClassProvider provider = new DynamicEClassProvider();
        final ValueConverter converter = new ValueConverter();
        inject(converter, "helper", new EAnnotationHelper());
        inject(converter, "provider", provider);
        inject(transformer, "converter", converter);
        inject(transformer, "provider", provider);
        // the @PostConstruct of the transformer
        provider.registerPackage(CorePackage.eINSTANCE);

        final PipelineModule converted = new GeneratorDSLConverter(space, transformer).convert(module);

        return (CallBuiltinFunction) converted.getProgram()
                                              .getMain()
                                              .getBody()
                                              .getStatements()
                                              .getFirst();
    }

    private static void inject(final Object target, final String name, final Object value) {
        for(Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            try {
                final Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.set(target, value);
                return;
            } catch(final NoSuchFieldException e) {
                // look in the super class
            } catch(final IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }

        throw new IllegalStateException(target.getClass() + " has no field '" + name + "'.");
    }

    private static List<PipelineDefinition> pipelinesOf(final CallBuiltinFunction call) {
        final Array pipelines = (Array) call.getParameters().getLast();

        return pipelines.getValues()
                        .stream()
                        .map(VariableReference.class::cast)
                        .map(VariableReference::getVariable)
                        .map(PipelineDefinition.class::cast)
                        .toList();
    }

    private static List<String> namesOf(final CallBuiltinFunction call) {
        return pipelinesOf(call).stream()
                                .map(NamedVariable::getName)
                                .toList();
    }

    @Test
    public void aCountCallsGenerateWithTheLimit() {
        final CallBuiltinFunction call = convert("write-count.generator");

        Assertions.assertEquals("generate", call.getDefinition().getName());
        Assertions.assertEquals(3, call.getParameters().size());
        Assertions.assertEquals(List.of(GeneratorDSLConverter.EMPTY_PIPELINE, "main", GeneratorDSLConverter.LIMIT_PIPELINE,
                                        GeneratorDSLConverter.WRITER_PIPELINE),
                                namesOf(call));
    }

    @Test
    public void allSamplesCallsGenerateAllWithoutTheLimit() {
        final CallBuiltinFunction call = convert("write-all.generator");

        Assertions.assertEquals("generate-all", call.getDefinition().getName());
        Assertions.assertEquals(2, call.getParameters().size());
        Assertions.assertEquals(List.of(GeneratorDSLConverter.EMPTY_PIPELINE, "main", GeneratorDSLConverter.WRITER_PIPELINE),
                                namesOf(call));
    }

    @Test
    public void theReaderIsAFiniteStep() {
        Assertions.assertEquals(List.of("reader"), FiniteSteps.of(pipelinesOf(convert("write-all.generator"))));
    }

    @Test
    public void aPipelineWithoutAReaderHasNoFiniteStep() {
        Assertions.assertEquals(List.of(), FiniteSteps.of(pipelinesOf(convert("write-all-without-finite.generator"))));
    }

    /**
     * @return The pipelines that a write statement of the file passes to its function.
     */
    public static List<PipelineDefinition> pipelinesOfWrite(final String file) {
        return pipelinesOf(convert(file));
    }
}
