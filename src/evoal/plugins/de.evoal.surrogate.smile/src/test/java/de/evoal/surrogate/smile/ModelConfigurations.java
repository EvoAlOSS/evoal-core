package de.evoal.surrogate.smile;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

import jakarta.inject.Inject;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.ValueConverter;
import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.mll.MachineLearningModule;
import de.evoal.models.v202704.core.CorePackage;

import de.evoal.surrogate.main.internal.SurrogateModelTransformer;

/**
 * The model configurations of machine-learning files as a run creates them, and learners whose fields are set as CDI
 *   sets them in a run, so that tests train the models of DSL files without CDI.
 */
public final class ModelConfigurations {
    private ModelConfigurations() {
    }

    /**
     * Loads a machine-learning file of the class path and converts its model into the runtime configuration that a
     *   learner gets in a run.
     *
     * @param path The path of the file on the class path, e.g. {@code de/evoal/surrogate/smile/kernels/x.mll}.
     * @return The configuration of {@code specify model}.
     */
    public static EObject modelOf(final String path) {
        final MachineLearningModule module = LanguageHelper.loadFromClasspath(path);
        final Instance model = module.getModel();
        final Map<Class<?>, Object> beans = beans();
        final SurrogateModelTransformer transformer = (SurrogateModelTransformer) beans.get(
                SurrogateModelTransformer.class);

        return transformer.createDynamic(model);
    }

    /**
     * Sets the fields of a learner that CDI sets in a run.
     *
     * @param bean The learner.
     */
    public static void inject(final Object bean) {
        final Map<Class<?>, Object> beans = beans();
        inject(bean, beans);
    }

    private static Map<Class<?>, Object> beans() {
        final DynamicEClassProvider provider = new DynamicEClassProvider();
        provider.registerPackage(CorePackage.eINSTANCE);

        final AttributeHelper helper = new AttributeHelper();
        final ValueConverter converter = new ValueConverter();
        final SurrogateModelTransformer transformer = new SurrogateModelTransformer();

        final Map<Class<?>, Object> beans = new HashMap<>();
        beans.put(AttributeEvaluator.class, new AttributeEvaluator());
        beans.put(AttributeHelper.class, helper);
        beans.put(DynamicEClassProvider.class, provider);
        beans.put(EAnnotationHelper.class, new EAnnotationHelper());
        beans.put(SurrogateModelTransformer.class, transformer);
        beans.put(ValueConverter.class, converter);

        inject(helper, beans);
        inject(converter, beans);
        inject(transformer, beans);

        return beans;
    }

    private static void inject(final Object bean, final Map<Class<?>, Object> beans) {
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
}
