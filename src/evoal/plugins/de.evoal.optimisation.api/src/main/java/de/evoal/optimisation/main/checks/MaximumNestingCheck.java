package de.evoal.optimisation.main.checks;

import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;

import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.api.builder.LimitRepairs;
import de.evoal.optimisation.api.builder.ModelBuilder;
import de.evoal.optimisation.api.builder.ModelTypes;
import de.evoal.optimisation.api.builder.NestingLimits;
import de.evoal.optimisation.api.checks.CheckReaction;
import de.evoal.optimisation.api.models.ModelCandidates;

/**
 * Fails a new candidate with a model that nests the objects of a type more often than its limit
 *   allows (DL type {@code 'maximum-nesting'}, see {@link NestingLimits}). The message names the
 *   first exceeded limit. The reaction {@code repair} uses {@link LimitRepairs#repairNesting}. The
 *   check needs no random values of the attributes, so it also tests given candidates of types that
 *   the random builder cannot build.
 */
@Dependent
@Named("de.evoal.optimisation.core.maximum-nesting")
public class MaximumNestingCheck extends AbstractModelCheck {
    /**
     * The limits.
     */
    private NestingLimits limits;

    /**
     * Creates a check that is configured by {@link #init(EObject)}.
     */
    public MaximumNestingCheck() {
    }

    /**
     * Creates a configured check, e.g., for tests.
     *
     * @param reaction The reaction to a failed candidate.
     * @param maximumAttempts The maximum number of attempts of {@code resample} or {@code repair}.
     * @param limits The limits.
     * @param fallback The reaction if the repair fails.
     * @param models The models of the search space.
     * @param randomService The source of the random numbers of the repair.
     * @throws InitializationException if the configuration cannot be used.
     */
    public MaximumNestingCheck(final CheckReaction reaction,
                               final int maximumAttempts,
                               final NestingLimits limits,
                               final CheckReaction fallback,
                               final ModelCandidates models,
                               final RandomService randomService) throws InitializationException {
        super(reaction, maximumAttempts, models, randomService);
        this.limits = limits;
        setUp(fallback);
    }

    @Override
    void checkLimits(final ModelCandidates searchSpaceModels) throws InitializationException {
        final ModelTypes types = searchSpaceModels.types();
        final List<EClass> roots = searchSpaceModels.modelFeatures()
                                                    .stream()
                                                    .map(EReference::getEReferenceType)
                                                    .toList();
        final List<String> problems = ModelCandidates.problemsOfNestingLimits(limits, types, roots);
        if(!problems.isEmpty()) {
            final String checkName = name();
            final String allProblems = String.join("; ", problems);

            throw new InitializationException("The '" + checkName + "' cannot limit the models: " + allProblems + ".");
        }
    }

    @Override
    void configureLimits(final EObject configuration, final AttributeHelper attributes) {
        limits = ModelCandidates.nestingLimitsOf(configuration);
    }

    private static String describe(final NestingLimits.Excess excess) {
        final int nesting = excess.nesting();
        final String objects = nesting == 1 ? " object" : " objects";

        return "nests " + nesting + objects + " of '" + excess.type() + "', the limit is " + excess.limit();
    }

    @Override
    Optional<String> excessOf(final EObject root) {
        return limits.excessOf(root)
                     .map(MaximumNestingCheck::describe);
    }

    @Override
    public String name() {
        return "maximum-nesting";
    }

    @Override
    boolean repairModel(final EObject root, final ModelTypes types, final ModelBuilder minimal) {
        return LimitRepairs.repairNesting(root, limits, types, minimal);
    }
}
