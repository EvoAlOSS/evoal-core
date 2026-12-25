package de.evoal.pipeline.impl.internal;

import java.lang.reflect.Field;
import java.util.List;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.resource.ResourceSet;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.dynamic.ValueConverter;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.execution.CallStatement;
import de.evoal.languages.v202704.generator.GeneratorModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.core.CorePackage;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.models.v202704.pipeline.PipelineModule;

/**
 * Converts generator modules of the tests with the {@link GeneratorDSLConverter} and a
 *   {@link GeneratorModelTransformer} whose beans are injected as CDI injects them during a run, so that the
 *   configurations of steps and those that the write statements create are transformed.
 */
public final class GeneratorConversions {
    private GeneratorConversions() {
    }

    /**
     * @param file The file of a generator module in {@code de/evoal/pipeline/test/} whose first statement is a
     *   write statement.
     * @return The call of the function that the converted write statement calls.
     */
    public static Call callOfWrite(final String file) {
        final PipelineModule converted = convert(file);
        final CallStatement statement = (CallStatement) converted.getProgram()
                                                                 .getMain()
                                                                 .getBody()
                                                                 .getStatements()
                                                                 .getFirst();

        return statement.getCall();
    }

    /**
     * Converts a generator module, with a space of the data of the module.
     *
     * @param module The generator module.
     * @return The converted module.
     */
    public static PipelineModule convert(final GeneratorModule module) {
        final DynamicEClassProvider provider = new DynamicEClassProvider();
        final EClass type = new EClassProvider(provider).eClassFor(module);
        final Space space = new Space(type);

        return convert(module, space, provider);
    }

    /**
     * Converts a generator module.
     *
     * @param module The generator module.
     * @param space The space of the module.
     * @param provider Created the classes of the structured data of the space.
     * @return The converted module.
     */
    public static PipelineModule convert(final GeneratorModule module, final Space space,
                                         final DynamicEClassProvider provider) {
        final GeneratorModelTransformer transformer = transformer(space, provider);

        final ResourceSet resourceSet = module.eResource().getResourceSet();
        final GeneratorDSLConverter converter = new GeneratorDSLConverter(space, transformer,
                                                                          LoadedDefinitions.in(resourceSet));

        return converter.convert(module);
    }

    /**
     * Converts a generator module of the test resources.
     *
     * @param file The file of the module in {@code de/evoal/pipeline/test/}, e.g. {@code write-all.generator}.
     * @return The converted module.
     */
    public static PipelineModule convert(final String file) {
        final GeneratorModule module = LanguageHelper.loadFromClasspath("de/evoal/pipeline/test/" + file);

        return convert(module);
    }

    /**
     * Sets a field as CDI injects it, also a field of a super class.
     */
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

    /**
     * @param call The call of a converted write statement.
     * @return The pipelines that the write statement passes to its function, its last argument.
     */
    public static List<PipelineDefinition> pipelinesOf(final Call call) {
        final ArrayExpression pipelines = (ArrayExpression) call.getParameters().getLast();

        return pipelines.getValues()
                        .stream()
                        .map(ValueDefinitionReference.class::cast)
                        .map(ValueDefinitionReference::getDefinition)
                        .map(PipelineDefinition.class::cast)
                        .toList();
    }

    /**
     * @param file The file of a generator module in {@code de/evoal/pipeline/test/} whose first statement is a
     *   write statement.
     * @return The pipelines that the write statement passes to its function.
     */
    public static List<PipelineDefinition> pipelinesOfWrite(final String file) {
        final Call call = callOfWrite(file);

        return pipelinesOf(call);
    }

    /**
     * Creates the transformer of configurations. Steps have configurations, and the write statement
     *   creates those of 'empty', 'limit' and 'writer', which needs the beans that CDI injects at run
     *   time.
     *
     * @param space The space of the module.
     * @param provider Creates the classes of the configurations.
     * @return The transformer.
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
}
