package de.evoal.pipeline.impl.internal;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.languages.v202704.base.Module;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.models.v202704.pipeline.ConcreteStep;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.models.v202704.pipeline.PipelineStep;
import de.evoal.models.v202704.pipeline.Step;

/**
 * Finds the steps of pipelines whose DL type is annotated with {@code @Finite} of
 *   {@code de.evoal.pipeline.base}, directly or through a super type.
 */
public final class FiniteSteps {
    /**
     * The module of the annotation type.
     */
    private static final String MODULE = "de.evoal.pipeline.base";

    /**
     * The name of the annotation type.
     */
    private static final String TYPE = "Finite";

    private FiniteSteps() {
    }

    /**
     * @param pipelines Pipeline definitions, also those that other pipelines include.
     * @return The names of the DL types with {@code @Finite} of the steps, in pipeline order.
     */
    public static List<String> of(final List<PipelineDefinition> pipelines) {
        final List<String> result = new ArrayList<>();

        for(final PipelineDefinition pipeline : pipelines) {
            collect(pipeline, result);
        }

        return result;
    }

    /**
     * @param type A DL type.
     * @return Whether the type or one of its super types is annotated with {@code @Finite}.
     */
    public static boolean isFinite(final ClassDefinition type) {
        for(ClassDefinition current = type; current != null; current = current.getSuperType()) {
            for(final Expression constraint : current.getConstraints()) {
                if(constraint instanceof Instance annotation && isFiniteAnnotation(annotation)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static void collect(final PipelineDefinition pipeline, final List<String> result) {
        for(final Step step : pipeline.getSteps()) {
            if(step instanceof PipelineStep included) {
                collect(included.getDefinition(), result);
            } else if(step instanceof ConcreteStep concrete) {
                typeOf(concrete.getConfiguration())
                        .filter(FiniteSteps::isFinite)
                        .map(ClassDefinition::getName)
                        .ifPresent(result::add);
            }
        }
    }

    private static Optional<ClassDefinition> typeOf(final EObject configuration) {
        return configuration == null ? Optional.empty() : DynamicEClassProvider.toClassDefinition(configuration.eClass());
    }

    private static boolean isFiniteAnnotation(final Instance annotation) {
        final ClassDefinition type = annotation.getDefinition();

        return type != null
               && TYPE.equals(type.getName())
               && type.eContainer() instanceof Module module
               && MODULE.equals(module.getName());
    }
}
