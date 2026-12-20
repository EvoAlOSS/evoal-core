package de.evoal.surrogate.api.function;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import jakarta.inject.Inject;

import lombok.NonNull;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.ValueConverter;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.core.CorePackage;
import de.evoal.models.v202704.pipeline.ConcreteStep;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.models.v202704.pipeline.PipelineFactory;
import de.evoal.models.v202704.pipeline.PipelineStep;
import de.evoal.models.v202704.pipeline.Step;
import de.evoal.pipeline.api.cdi.DefinitionModuleLoader;
import de.evoal.pipeline.api.model.PipelineComponentImpl;

import de.evoal.surrogate.main.internal.SurrogateModelTransformer;
import de.evoal.surrogate.main.pipeline.MinMaxNormalisationComponent;
import de.evoal.surrogate.main.pipeline.ModelPredictionComponent;
import de.evoal.surrogate.main.pipeline.ZScoreNormalisationComponent;

/**
 * Builds prediction pipelines of the DL types of EvoAl and runs them without CDI. The type
 *   {@code 'test-preparation'} is a preparation step without parameters, as a plugin can add it, and
 *   {@code 'test-logarithm'} a non-linear step that can be undone.
 */
public final class PipelineSteps {
    public static final String MIN_MAX = "de.evoal.surrogate.pipeline.min-max-normalisation";

    public static final String PREDICTION = "de.evoal.surrogate.pipeline.model-prediction";

    public static final String TEST_LOGARITHM = "de.evoal.surrogate.main.internal.model.test-logarithm";

    public static final String TEST_PREPARATION = "de.evoal.surrogate.main.internal.model.test-preparation";

    public static final String Z_SCORE = "de.evoal.surrogate.pipeline.z-score-normalisation";

    private final Map<Class<?>, Object> beans = new HashMap<>();

    /**
     * The module of {@code 'test-preparation'}, loaded with the modules that it imports.
     */
    private final DefinitionModule module;

    private final SurrogateModelTransformer transformer = new SurrogateModelTransformer();

    /**
     * Loads the DL types.
     */
    public PipelineSteps() {
        module = LanguageHelper.loadFromClasspath("de/evoal/surrogate/main/internal/model.dl");

        final DynamicEClassProvider provider = new DynamicEClassProvider();
        provider.registerPackage(CorePackage.eINSTANCE);
        final ValueConverter converter = new ValueConverter();
        final AttributeHelper helper = new AttributeHelper();
        beans.put(AttributeEvaluator.class, new AttributeEvaluator());
        beans.put(AttributeHelper.class, helper);
        beans.put(DefinitionModuleLoader.class, loader());
        beans.put(DynamicEClassProvider.class, provider);
        beans.put(EAnnotationHelper.class, new EAnnotationHelper());
        beans.put(SurrogateModelTransformer.class, transformer);
        beans.put(ValueConverter.class, converter);
        inject(converter);
        inject(helper);
        inject(transformer);
    }

    /**
     * @return The step that calls the given pipeline.
     */
    public static PipelineStep call(final PipelineDefinition pipeline) {
        final PipelineStep step = PipelineFactory.eINSTANCE.createPipelineStep();
        step.setDefinition(pipeline);

        return step;
    }

    /**
     * Replaces the creation of the components by CDI until the result is closed.
     */
    public MockedStatic<BeanFactory> components() {
        final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class);
        factory.when(() -> BeanFactory.createComponent(ArgumentMatchers.eq(PipelineComponentImpl.class),
                                                       ArgumentMatchers.any(EObject.class),
                                                       ArgumentMatchers.<Consumer<PipelineComponentImpl>>any()))
               .thenAnswer(invocation -> createComponent(invocation.getArgument(1), invocation.getArgument(2)));

        return factory;
    }

    private PipelineComponentImpl createComponent(final EObject configuration,
                                                  final Consumer<PipelineComponentImpl> preInit)
            throws InitializationException {
        final String type = DynamicEClassProvider.dlTypeOf(configuration);
        final PipelineComponentImpl component = switch(type) {
            case MIN_MAX -> new MinMaxNormalisationComponent();
            case PREDICTION -> new ModelPredictionComponent();
            case TEST_LOGARITHM -> new Logarithm();
            case TEST_PREPARATION -> new Unchanged();
            case Z_SCORE -> new ZScoreNormalisationComponent();
            default -> throw new IllegalArgumentException("The tests have no component for '" + type + "'.");
        };
        inject(component);
        preInit.accept(component);

        return component.init(configuration);
    }

    /**
     * Sets the fields that CDI sets in a run.
     */
    public void inject(final Object bean) {
        for(Class<?> type = bean.getClass(); type != null; type = type.getSuperclass()) {
            for(final Field field : type.getDeclaredFields()) {
                final Object value = beans.get(field.getType());
                if(value == null || !field.isAnnotationPresent(Inject.class)) {
                    continue;
                }

                try {
                    field.setAccessible(true);
                    field.set(bean, value);
                } catch(final IllegalAccessException e) {
                    throw new IllegalStateException("Cannot set the field '" + field.getName() + "'.", e);
                }
            }
        }
    }

    /**
     * @return A loader that finds the modules of the DL types of this class.
     */
    public DefinitionModuleLoader loader() {
        final DefinitionModuleLoader loader = Mockito.mock(DefinitionModuleLoader.class);
        Mockito.when(loader.load(ArgumentMatchers.any(URI.class)))
               .thenAnswer(invocation -> {
                   final URI uri = invocation.getArgument(0);
                   final String name = uri.trimFileExtension()
                                          .path()
                                          .substring(1)
                                          .replace('/', '.');

                   return module(name);
               });

        return loader;
    }

    private DefinitionModule module(final String name) {
        return module.eResource()
                     .getResourceSet()
                     .getResources()
                     .stream()
                     .flatMap(resource -> resource.getContents().stream())
                     .filter(DefinitionModule.class::isInstance)
                     .map(DefinitionModule.class::cast)
                     .filter(candidate -> name.equals(candidate.getName()))
                     .findFirst()
                     .orElseThrow();
    }

    /**
     * @return A pipeline with the steps.
     */
    public static PipelineDefinition pipeline(final String name, final Step... steps) {
        final PipelineDefinition pipeline = PipelineFactory.eINSTANCE.createPipelineDefinition();
        pipeline.setName(name);
        pipeline.getSteps()
                .addAll(List.of(steps));

        return pipeline;
    }

    /**
     * @return The step {@code 'model-prediction'}.
     */
    public ConcreteStep prediction() {
        return step(PREDICTION, Map.of());
    }

    /**
     * @param type The qualified name of the DL type of a preparation step.
     * @param features The features that the step transforms.
     * @param parameters The stated parameters.
     * @return The preparation step.
     */
    public ConcreteStep preparation(final String type, final List<EStructuralFeature> features,
                                    final Map<String, List<Double>> parameters) {
        final Map<String, Object> values = new HashMap<>(parameters);
        values.put("features", features);

        return step(type, values);
    }

    private ConcreteStep step(final String type, final Map<String, ?> values) {
        final ClassDefinition definition = typeOf(type);
        final Configuration configuration = transformer.createDynamic(definition, values);
        final ConcreteStep step = PipelineFactory.eINSTANCE.createConcreteStep();
        step.setConfiguration(configuration);

        return step;
    }

    /**
     * @return The transformer that creates the configurations of the steps.
     */
    public SurrogateModelTransformer transformer() {
        return transformer;
    }

    private ClassDefinition typeOf(final String name) {
        final int separator = name.lastIndexOf('.');
        final String moduleName = name.substring(0, separator);
        final String typeName = name.substring(separator + 1);

        return module(moduleName).getTypes()
                                 .stream()
                                 .filter(type -> typeName.equals(type.getName()))
                                 .findFirst()
                                 .orElseThrow();
    }

    /**
     * The component of {@code 'test-logarithm'}: the natural logarithm of its features, or the
     *   exponential if it undoes the step.
     */
    private static final class Logarithm extends PipelineComponentImpl {
        @Inject
        private AttributeHelper attributes;

        @Inject
        private AttributeEvaluator evaluator;

        private List<EStructuralFeature> features;

        private boolean inverse;

        @Override
        public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
            for(final EStructuralFeature feature : features) {
                final double value = object.eGetAsDouble(feature);
                final double result = inverse ? Math.exp(value) : Math.log(value);
                object.eSet(feature, result);
            }

            return object;
        }

        @Override
        public PipelineComponentImpl init(final EObject configuration) {
            features = List.copyOf(attributes.<List<EStructuralFeature>>lookup(configuration, "features"));
            inverse = evaluator.attributeToBoolean(configuration, "inverse");

            return this;
        }
    }

    /**
     * The component of {@code 'test-preparation'}, which changes nothing.
     */
    private static final class Unchanged extends PipelineComponentImpl {
        @Override
        public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
            return object;
        }
    }
}
