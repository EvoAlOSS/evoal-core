package de.evoal.optimisation.random_search.main;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.optimisation.api.checks.CheckPoint;
import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.api.model.InitialCandidatesProvider;
import de.evoal.optimisation.api.steps.EvaluateCandidates;
import de.evoal.optimisation.api.steps.ReplacePopulation;
import de.evoal.optimisation.api.steps.SampleCandidates;
import de.evoal.optimisation.api.steps.Step;
import de.evoal.optimisation.api.steps.Template;
import de.evoal.optimisation.api.steps.TemplateAlgorithm;

/**
 * Random search (DL type {@code 'random-search'}) as a template of steps. The
 *   initialisation and every iteration consist of the same steps:
 * <ol>
 *   <li>Initialization: sample the next candidates from the {@code 'initialisation'},</li>
 *   <li>Check: the checks of new candidates, if any are configured,</li>
 *   <li>FitnessCalculation: evaluate them,</li>
 *   <li>Acceptance: they replace the population.</li>
 * </ol>
 * The run kernel keeps the best candidate found so far.
 * <p>
 * The check reaction {@code resample} takes the next candidate of the same stream as the
 *   samples.
 */
@Dependent
@Named("de.evoal.optimisation.random_search.optimisation.random-search")
public class RandomSearchAlgorithm extends TemplateAlgorithm {
    /**
     * Evaluates the candidates.
     */
    @Inject
    private Evaluator evaluator;

    /**
     * Reads the configuration.
     */
    @Inject
    private AttributeHelper helper;

    /**
     * Provides the candidates of the {@code 'initialisation'}.
     */
    @Inject @Named("initial")
    private InitialCandidatesProvider provider;

    /**
     * The number of candidates per iteration.
     */
    private int samplesPerIteration;

    /**
     * @return The check points: new candidates, before their evaluation.
     */
    @Override
    protected Set<CheckPoint> checkPoints() {
        return Set.of(CheckPoint.NEW_CANDIDATES);
    }

    @Override
    protected void configure(final EObject configuration) {
        samplesPerIteration = helper.<Integer>lookup(configuration, "samples-per-iteration");
    }

    /**
     * @return {@code true}: the next sample takes the place of a failed candidate.
     */
    @Override
    protected boolean resamples() {
        return true;
    }

    @Override
    protected Template template() {
        final SampleCandidates sampling = new SampleCandidates(provider, samplesPerIteration);
        final List<Step> checks = newCandidateChecks(sampling);

        final List<Step> steps = new ArrayList<>();
        steps.add(sampling);
        steps.addAll(checks);
        steps.add(new EvaluateCandidates(evaluator));
        steps.add(new ReplacePopulation());

        return new Template(steps, steps);
    }
}
