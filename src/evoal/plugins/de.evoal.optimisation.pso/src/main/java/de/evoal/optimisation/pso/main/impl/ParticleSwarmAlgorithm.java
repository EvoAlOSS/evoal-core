package de.evoal.optimisation.pso.main.impl;

import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;
import de.evoal.optimisation.api.steps.Step;
import de.evoal.optimisation.api.steps.Template;
import de.evoal.optimisation.api.steps.TemplateAlgorithm;

import de.evoal.optimisation.pso.api.optimiser.Mover;
import de.evoal.optimisation.pso.api.optimiser.Swarm;
import de.evoal.optimisation.pso.api.optimiser.Topology;
import de.evoal.optimisation.pso.api.swarm.Particle;

/**
 * Particle swarm optimisation (DL type {@code 'particle-swarm-optimisation'}) as a template
 *   of steps ({@link SwarmSteps}). The particles of the swarm are its strategy state.
 * <p>
 * Initialisation: create and evaluate the particles (Initialization).
 * <p>
 * Every iteration:
 * <ol>
 *   <li>ParameterAdjustment: adjust the swarm, e.g., the direction of ARPSO,</li>
 *   <li>Adaption: move the particles,</li>
 *   <li>FitnessCalculation: evaluate their new positions,</li>
 *   <li>Acceptance: update the personal bests.</li>
 * </ol>
 * The population of an iteration consists of the particles ({@link SwarmPopulation}).
 */
@Dependent
@Named("de.evoal.optimisation.pso.optimisation.particle-swarm-optimisation")
public class ParticleSwarmAlgorithm extends TemplateAlgorithm {
    @Inject
    private AttributeHelper helper;

    /**
     * Records the execution.
     */
    @Inject
    private ExecutionRecorder recorder;

    /**
     * The swarm, created from its configuration.
     */
    private Swarm swarm;

    /**
     * Creates the swarm, the mover and the topology from their configurations and gives the
     *   swarm the mover, the topology and the size of the swarm. The search variables are real
     *   and at least cardinal: the DL type requires it ({@code @RequiresRepresentation},
     *   {@code @RequiresScale}), which is checked when the configuration is loaded.
     */
    @Override
    protected void configure(final EObject configuration) throws InitializationException {
        final EObject swarmConfiguration = helper.lookup(configuration, "swarm");
        final EObject moverConfiguration = helper.lookup(configuration, "mover");
        final EObject topologyConfiguration = helper.lookup(configuration, "topology");
        final int sizeOfPopulation = helper.<Number>lookup(configuration, "size-of-population")
                                           .intValue();

        swarm = BeanFactory.createComponent(Swarm.class, swarmConfiguration);
        final Mover mover = BeanFactory.createComponent(Mover.class, moverConfiguration);
        final Topology topology = BeanFactory.createComponent(Topology.class, topologyConfiguration);
        swarm.connect(mover, topology, sizeOfPopulation);

        Lineage.defineInfluenceRole(recorder);
    }

    @Override
    protected Template template() {
        final Step initialisation = SwarmSteps.initialise(swarm);
        final Step adjustment = SwarmSteps.adjust(swarm);
        final Step move = SwarmSteps.move(swarm);
        final Step evaluation = SwarmSteps.evaluate(swarm);
        final Step personalBests = SwarmSteps.updatePersonalBests(swarm);
        final List<Step> initialisationSteps = List.of(initialisation);
        final List<Step> iterationSteps = List.of(adjustment, move, evaluation, personalBests);

        return new SwarmTemplate(initialisationSteps, iterationSteps);
    }

    /**
     * The template of particle swarm optimisation. Its population describes the particles.
     */
    private final class SwarmTemplate extends Template {
        /**
         * Describes the particles as members.
         */
        private final SwarmPopulation population = new SwarmPopulation();

        /**
         * @param initialisationSteps The steps of the initialisation.
         * @param iterationSteps The steps of an iteration.
         */
        private SwarmTemplate(final List<Step> initialisationSteps, final List<Step> iterationSteps) {
            super(initialisationSteps, iterationSteps);
        }

        @Override
        protected List<Candidate> members() {
            final Particle[] particles = swarm.getParticles();

            return population.toMembers(particles);
        }
    }
}
