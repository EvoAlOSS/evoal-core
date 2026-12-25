package de.evoal.pipeline.impl.internal;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.ResourceSet;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.dynamic.ValueConverter;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.execution.CallStatement;
import de.evoal.languages.v202704.execution.ForStatement;
import de.evoal.languages.v202704.execution.NamedVariable;
import de.evoal.languages.v202704.execution.Statement;
import de.evoal.languages.v202704.generator.GeneratorModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.core.CorePackage;
import de.evoal.models.v202704.pipeline.ConcreteStep;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.models.v202704.pipeline.PipelineModule;

/**
 * The conversion of {@code write ... with n samples}, {@code write ... with all samples} and the split into several
 *   files ({@link GeneratorDSLConverter}) and the finite steps of the converted pipelines
 *   ({@link FiniteSteps}).
 */
public class WriteConversionTest {
    private static Call convert(final String file) {
        final GeneratorModule module = LanguageHelper.loadFromClasspath("de/evoal/pipeline/test/" + file);
        final PipelineModule converted = convert(module);
        final CallStatement statement = (CallStatement) converted.getProgram()
                                                                 .getMain()
                                                                 .getBody()
                                                                 .getStatements()
                                                                 .getFirst();

        return statement.getCall();
    }

    /**
     * Converts a module whose configurations have to be transformed, e.g. those of steps.
     */
    public static PipelineModule convert(final GeneratorModule module) {
        final DynamicEClassProvider provider = new DynamicEClassProvider();
        final EClass type = new EClassProvider(provider).eClassFor(module);
        final Space space = new Space(type);

        return convert(module, space, provider);
    }

    /**
     * Converts a module whose configurations have to be transformed.
     *
     * @param space The space of the module.
     * @param provider Created the classes of the structured data of the space.
     */
    public static PipelineModule convert(final GeneratorModule module, final Space space,
                                         final DynamicEClassProvider provider) {
        final GeneratorModelTransformer transformer = transformer(space, provider);

        final ResourceSet resourceSet = module.eResource().getResourceSet();
        final GeneratorDSLConverter converter = new GeneratorDSLConverter(space, transformer,
                                                                          LoadedDefinitions.in(resourceSet));

        return converter.convert(module);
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

    private static List<String> namesOf(final Call call) {
        return pipelinesOf(call).stream()
                                .map(NamedVariable::getName)
                                .toList();
    }

    private static List<PipelineDefinition> pipelinesOf(final Call call) {
        final ArrayExpression pipelines = (ArrayExpression) call.getParameters().getLast();

        return pipelines.getValues()
                        .stream()
                        .map(ValueDefinitionReference.class::cast)
                        .map(ValueDefinitionReference::getDefinition)
                        .map(PipelineDefinition.class::cast)
                        .toList();
    }

    /**
     * @return The pipelines that a write statement of the file passes to its function.
     */
    public static List<PipelineDefinition> pipelinesOfWrite(final String file) {
        return pipelinesOf(convert(file));
    }

    /**
     * Creates the transformer of configurations. Steps have configurations, and the write statement
     *   creates those of 'empty', 'limit' and 'writer', which needs the beans that CDI injects at run
     *   time.
     *
     * @param space The space of the module.
     * @param provider Creates the classes of the configurations.
     */
    public static GeneratorModelTransformer transformer(final Space space, final DynamicEClassProvider provider) {
        final GeneratorModelTransformer transformer = new GeneratorModelTransformer();

        final ValueConverter converter = new ValueConverter();
        inject(converter, "helper", new EAnnotationHelper());
        inject(converter, "provider", provider);
        inject(transformer, "converter", converter);
        inject(transformer, "provider", provider);
        inject(transformer, "space", space);
        // the @PostConstruct of the transformer
        provider.registerPackage(CorePackage.eINSTANCE);

        return transformer;
    }

    @Nested
    @DisplayName("given a write statement with a number of samples")
    public class WriteWithANumberOfSamples {
        @Test
        public void aPipelineMayBeExecutedTwice() {
            // when
            final Call call = convert("write-twice.generator");

            // then
            Assertions.assertEquals(List.of(GeneratorDSLConverter.EMPTY_PIPELINE, "main", "main",
                                            GeneratorDSLConverter.LIMIT_PIPELINE,
                                            GeneratorDSLConverter.WRITER_PIPELINE),
                                    namesOf(call));
        }

        @Test
        public void generateIsCalledWithTheLimit() {
            // when
            final Call call = convert("write-count.generator");

            // then
            Assertions.assertEquals("generate", call.getFunction().getName());
            Assertions.assertEquals(3, call.getParameters().size());
            Assertions.assertEquals(List.of(GeneratorDSLConverter.EMPTY_PIPELINE, "main",
                                            GeneratorDSLConverter.LIMIT_PIPELINE,
                                            GeneratorDSLConverter.WRITER_PIPELINE),
                                    namesOf(call));
        }
    }

    @Nested
    @DisplayName("given a write statement of all samples")
    public class WriteOfAllSamples {
        @Test
        public void aPipelineWithoutAReaderHasNoFiniteStep() {
            // given
            final Call call = convert("write-all-without-finite.generator");

            // when
            final List<String> finiteSteps = FiniteSteps.of(pipelinesOf(call));

            // then
            Assertions.assertEquals(List.of(), finiteSteps);
        }

        @Test
        public void generateAllIsCalledWithoutTheLimit() {
            // when
            final Call call = convert("write-all.generator");

            // then
            Assertions.assertEquals("generate-all", call.getFunction().getName());
            Assertions.assertEquals(2, call.getParameters().size());
            Assertions.assertEquals(List.of(GeneratorDSLConverter.EMPTY_PIPELINE, "main",
                                            GeneratorDSLConverter.WRITER_PIPELINE),
                                    namesOf(call));
        }

        @Test
        public void theReaderIsAFiniteStep() {
            // given
            final Call call = convert("write-all.generator");

            // when
            final List<String> finiteSteps = FiniteSteps.of(pipelinesOf(call));

            // then
            Assertions.assertEquals(List.of("reader"), finiteSteps);
        }
    }

    @Nested
    @DisplayName("given a write statement that splits its rows")
    public class WriteIntoSeveralFiles {
        private static List<CallStatement> calls() {
            final GeneratorModule module =
                    LanguageHelper.loadFromClasspath("de/evoal/pipeline/test/split-write.generator");
            final PipelineModule converted = convert(module);
            final List<Statement> statements = converted.getProgram()
                                                        .getMain()
                                                        .getBody()
                                                        .getStatements();
            final CallStatement all = (CallStatement) statements.getFirst();
            final ForStatement loop = (ForStatement) statements.get(1);
            final CallStatement inLoop = (CallStatement) loop.getBody()
                                                             .getStatements()
                                                             .getFirst();

            return List.of(all, inLoop);
        }

        @Test
        public void allSamplesCallGenerateAllSplitWithTheSplitWriterLast() {
            // when
            final Call call = calls().getFirst()
                                     .getCall();

            // then
            Assertions.assertEquals("generate-all-split", call.getFunction().getName());
            Assertions.assertEquals(3, call.getParameters().size());
            Assertions.assertEquals(List.of(GeneratorDSLConverter.EMPTY_PIPELINE, "main",
                                            GeneratorDSLConverter.SPLIT_WRITER_PIPELINE),
                                    namesOf(call));
        }

        @Test
        public void nSamplesInALoopCallGenerateSplitWithTheLimitAndTheSplitWriterLast() {
            // when
            final Call call = calls().getLast()
                                     .getCall();

            // then
            Assertions.assertEquals("generate-split", call.getFunction().getName());
            Assertions.assertEquals(4, call.getParameters().size());
            Assertions.assertEquals(List.of(GeneratorDSLConverter.EMPTY_PIPELINE, "main",
                                            GeneratorDSLConverter.LIMIT_PIPELINE,
                                            GeneratorDSLConverter.SPLIT_WRITER_PIPELINE),
                                    namesOf(call));
        }

        @Test
        public void theSplitWriterHasTheFilesAndTheSchemeAndReadsAllData() {
            // given
            final Call call = calls().getFirst()
                                     .getCall();

            // when
            final PipelineDefinition writer = pipelinesOf(call).getLast();

            // then
            final ConcreteStep step = (ConcreteStep) writer.getSteps()
                                                           .getFirst();
            final EObject configuration = step.getConfiguration();
            final EStructuralFeature targetsFeature = configuration.eClass()
                                                                   .getEStructuralFeature("targets");
            final List<?> targets = (List<?>) configuration.eGet(targetsFeature);
            final List<Object> files = new ArrayList<>();
            for(final Object target : targets) {
                final EObject object = (EObject) target;
                final EStructuralFeature filename = object.eClass()
                                                          .getEStructuralFeature("filename");
                files.add(object.eGet(filename));
            }

            final EStructuralFeature schemeFeature = configuration.eClass()
                                                                  .getEStructuralFeature("scheme");
            final EObject scheme = (EObject) configuration.eGet(schemeFeature);
            Assertions.assertEquals("split-writer", configuration.eClass().getName());
            Assertions.assertEquals(List.of("training.csv", "test.csv"), files);
            Assertions.assertEquals("random-split", scheme.eClass().getName());
            Assertions.assertEquals(4, step.getReads().size());
        }
    }
}
