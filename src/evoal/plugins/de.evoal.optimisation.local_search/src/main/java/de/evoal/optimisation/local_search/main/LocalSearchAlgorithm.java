package de.evoal.optimisation.local_search.main;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.cdi.BeanFactory;

import de.evoal.optimisation.api.checks.CheckPoint;
import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.api.model.InitialCandidatesProvider;
import de.evoal.optimisation.api.steps.EvaluateCandidates;
import de.evoal.optimisation.api.steps.FitnessCalculation;
import de.evoal.optimisation.api.steps.ReplacePopulation;
import de.evoal.optimisation.api.steps.SampleCandidates;
import de.evoal.optimisation.api.steps.Step;
import de.evoal.optimisation.api.steps.Template;
import de.evoal.optimisation.api.steps.TemplateAlgorithm;

import de.evoal.optimisation.local_search.api.accepting.AcceptingStrategy;
import de.evoal.optimisation.local_search.api.evaluation.NeighbourEvaluation;
import de.evoal.optimisation.local_search.api.neighbour.NeighbourChoosingStrategy;

/**
 * A local search (DL type {@code 'local-search'}) as a template of steps. It holds a single
 *   candidate.
 * <p>
 * Initialisation:
 * <ol>
 *   <li>Initialization: take the first candidate of the {@code 'initialisation'},</li>
 *   <li>FitnessCalculation: evaluate it,</li>
 *   <li>Acceptance: it becomes the current candidate.</li>
 * </ol>
 * Every iteration:
 * <ol>
 *   <li>Adaption: offer the neighbours of the current candidate ({@link OfferNeighbours}),</li>
 *   <li>FitnessCalculation: evaluate them until the accepting strategy accepts one, one after
 *     the other or in blocks as the {@code 'neighbour-evaluation'} says
 *     ({@link NeighbourEvaluation}),</li>
 *   <li>Acceptance: move to the accepted neighbour, or end the search
 *     ({@link AcceptNeighbour}),</li>
 *   <li>ParameterAdjustment: pass the iteration to the accepting strategy
 *     ({@link AdjustAcceptingStrategy}),</li>
 *   <li>Check: apply the population checks of {@code 'candidate-checks'} to the current
 *     candidate, if any are configured, e.g., a random restart of simulated annealing by
 *     {@code 'maximum-age'}.</li>
 * </ol>
 */
@Dependent
@Named("de.evoal.optimisation.local_search.optimisation.local-search")
public class LocalSearchAlgorithm extends TemplateAlgorithm {
    /**
     * Decides about the neighbours.
     */
    private AcceptingStrategy acceptingStrategy;

    /**
     * Evaluates the candidates.
     */
    @Inject
    private Evaluator evaluator;

    /**
     * Evaluates the offered neighbours.
     */
    private NeighbourEvaluation neighbourEvaluation;

    /**
     * Creates the neighbours of the current candidate.
     */
    private NeighbourChoosingStrategy neighbourStrategy;

    /**
     * Provides the first candidate.
     */
    @Inject @Named("initial")
    private InitialCandidatesProvider provider;

    /**
     * @return The population: the current candidate is checked at the end of every
     *   iteration.
     */
    @Override
    protected Set<CheckPoint> checkPoints() {
        return Set.of(CheckPoint.POPULATION);
    }

    @Override
    protected void configure(final EObject configuration) {
        acceptingStrategy = BeanFactory.createComponentForAttribute(AcceptingStrategy.class,
                                                                    configuration,
                                                                    "accepting-strategy");
        neighbourStrategy = BeanFactory.createComponentForAttribute(NeighbourChoosingStrategy.class,
                                                                    configuration,
                                                                    "neighbour-choosing-strategy");
        neighbourEvaluation = BeanFactory.createComponentForAttribute(NeighbourEvaluation.class,
                                                                      configuration,
                                                                      "neighbour-evaluation");
    }

    /**
     * @return {@code true}: the current candidate is carried over and evaluated once more at
     *   the start of every iteration with the strategy {@code 're-evaluation'}.
     */
    @Override
    protected boolean supportsReEvaluation() {
        return true;
    }

    @Override
    protected Template template() {
        final List<Step> initialisation = List.of(new SampleCandidates(provider, 1),
                                                  new EvaluateCandidates(evaluator),
                                                  new ReplacePopulation());

        final AcceptNeighbour acceptance = new AcceptNeighbour(acceptingStrategy);
        final FitnessCalculation evaluation = neighbourEvaluation.evaluationStep(evaluator, acceptance::isAcceptable);
        final List<Step> iteration = new ArrayList<>(reEvaluation(evaluator));
        iteration.addAll(List.of(new OfferNeighbours(neighbourStrategy, acceptingStrategy),
                                 evaluation,
                                 acceptance,
                                 new AdjustAcceptingStrategy(acceptingStrategy)));
        iteration.addAll(populationChecks(evaluator));

        return new Template(initialisation, iteration);
    }
}
