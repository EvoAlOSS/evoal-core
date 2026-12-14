package de.evoal.optimisation.ea.main.operators.model;

import java.util.List;
import java.util.random.RandomGenerator;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;

import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.api.builder.BuildSettings;
import de.evoal.optimisation.api.builder.ModelBuilder;
import de.evoal.optimisation.api.builder.ModelTrees;
import de.evoal.optimisation.api.builder.ModelTypes;
import de.evoal.optimisation.api.builder.TreeMethod.Plan;
import de.evoal.optimisation.api.models.ModelCandidates;
import de.evoal.optimisation.ea.api.genotype.ModelGenes;

/**
 * Builds the new subtrees of the structural mutations with the configured {@code method}: the
 *   depth limit of the method counts from the root of the model, as for the random population,
 *   and its {@code 'maximum-size'} limits the whole model, so a new subtree may use what the
 *   rest of the model leaves. The plans of the method are used in turn, one per subtree
 *   (ramped half-and-half alternates full and grow over its depth limits). The
 *   {@code 'subtype-weights'} of the method choose the classes of the new subtrees.
 * <p>
 * The {@code 'nesting-limits'} of the method hold for the whole model: the objects above the place of
 *   a subtree are counted first, and the subtree gets what they leave. They may leave no tree for a
 *   place ({@link #canBuild}). If the objects above already exceed a limit, the subtree gets no object
 *   that counts for it.
 */
@Slf4j
final class SubtreeFactory {
    /**
     * The number of subtrees built so far; it selects the plan of the method.
     */
    private int built;

    /**
     * The method, the size limit, the optional probability, the weights and the nesting limits.
     */
    private final BuildSettings settings;

    /**
     * @param method The configuration of the {@code 'tree-method'}.
     */
    SubtreeFactory(final EObject method) {
        this(ModelCandidates.settingsOf(method));
    }

    /**
     * @param settings The method, the size limit, the optional probability, the weights and the
     *   nesting limits.
     */
    SubtreeFactory(final BuildSettings settings) {
        this.settings = settings;
    }

    /**
     * @param context The context of the models.
     * @param type The type of the place of the subtree.
     * @param root The root of the model.
     * @param container The object of the model that gets the subtree, {@code null} for a new root.
     * @param restSize The number of objects of the model without the subtree.
     * @param random The random numbers of the mutation.
     * @return The new subtree.
     * @throws IllegalStateException if the nesting limits leave no tree ({@link #canBuild}).
     */
    EObject build(final ModelGenes.Context context, final EClass type, final EObject root, final EObject container,
                  final long restSize, final RandomGenerator random) {
        final Plan plan = settings.method().planFor(built++);
        final long free = settings.maximumSize() - restSize;
        final ModelTypes place = tablesOf(context, root, container);
        final long smallest = place.minimumSizeOfType(type);
        final long sizeLimit = Math.max(smallest, free);
        final int depth = container == null ? 0 : ModelTrees.depthOf(container, root) + 1;
        final ModelBuilder builder = new ModelBuilder(context.types(), context.values(), settings, random);

        return builder.build(place, type, depth, plan, sizeLimit);
    }

    /**
     * @param context The context of the models.
     * @param type The type of the place of the subtree.
     * @param root The root of the model.
     * @param container The object of the model that gets the subtree, {@code null} for a new root.
     * @return Whether the nesting limits of the method leave a tree for the place, always
     *   {@code true} without limits.
     */
    boolean canBuild(final ModelGenes.Context context, final EClass type, final EObject root, final EObject container) {
        if(settings.nestingLimits().isEmpty()) {
            return true;
        }

        return tablesOf(context, root, container).canBuildType(type);
    }

    /**
     * @throws InitializationException if the method cannot build the models of the context.
     */
    void check(final ModelGenes.Context context, final String owner) throws InitializationException {
        final ModelTypes types = context.types();
        final List<EClass> roots = context.rootTypes();
        final List<String> problems = ModelCandidates.problemsOfSettings(settings, types, roots);
        if(!problems.isEmpty()) {
            throw new InitializationException("The 'method' of the '" + owner + "' cannot build the models: "
                                              + String.join("; ", problems) + ".");
        }

        final List<String> excludedClasses = ModelCandidates.excludedClassesOfRepairs(settings, types);
        warnAboutExcludedClasses(excludedClasses, "the 'method' of the '" + owner + "'");
    }

    /**
     * @return The tables of the place inside the container, with the weights and the nesting limits of
     *   the method.
     */
    private ModelTypes tablesOf(final ModelGenes.Context context, final EObject root, final EObject container) {
        final ModelTypes types = context.types();

        return settings.tablesOf(types)
                       .below(container, root);
    }

    /**
     * Logs that the repairs of the checks can still create the excluded classes.
     *
     * @param classes The names of the excluded classes that a repair can insert.
     * @param where The configuration of the weights, for the message.
     */
    private static void warnAboutExcludedClasses(final List<String> classes, final String where) {
        if(classes.isEmpty()) {
            return;
        }

        final String excluded = String.join(", ", classes);
        log.warn("The 'subtype-weights' of {} exclude {}, but the repairs of 'maximum-depth', 'maximum-size' and "
                 + "'maximum-nesting' can still insert them.", where, excluded);
    }
}
