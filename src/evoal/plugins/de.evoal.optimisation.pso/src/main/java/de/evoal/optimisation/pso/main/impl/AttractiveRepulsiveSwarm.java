/* %%
 *
 * This code is based on JPSO (https://github.com/jpr86/JPSO), an Apache 2.0
 *   licensed software by Jeff Ridder.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.evoal.optimisation.pso.main.impl;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.math.EvoalMath;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.optimisation.api.evaluation.EvaluationExecutor;
import de.evoal.optimisation.api.fitness.Evaluator;
import de.evoal.optimisation.api.model.InitialCandidatesProvider;

import de.evoal.optimisation.pso.api.optimiser.Mover;
import de.evoal.optimisation.pso.api.optimiser.Swarm;
import de.evoal.optimisation.pso.api.optimiser.Topology;
import de.evoal.optimisation.pso.api.swarm.Particle;
import de.evoal.optimisation.pso.main.mover.AttractiveRepulsiveMover;

/**
 * The swarm of the attractive and repulsive PSO (ARPSO) of Riget and Vesterstroem 2002: before
 *   every move it measures the {@link #diversity} of the particles and lets the
 *   {@link AttractiveRepulsiveMover} repel the particles from their bests when the diversity
 *   falls below {@code 'diversity-low'} and attract them again when it rises above
 *   {@code 'diversity-high'}. The particles move in parallel as in the {@link DefaultSwarm}.
 */
@Dependent
@Named("de.evoal.optimisation.pso.optimisation.attractive-repulsive-swarm")
@Slf4j
public class AttractiveRepulsiveSwarm extends DefaultSwarm {
    @Inject
    private FeatureBoundaries boundaries;

    /**
     * The length of the diagonal of the search space, computed at the first {@link #adjust},
     *   {@code NaN} before.
     */
    private double diagonalLength = Double.NaN;

    /**
     * The diversity above which the swarm attracts again, read in {@link #init}.
     */
    private double diversityHigh;

    /**
     * The diversity below which the swarm repels, read in {@link #init}.
     */
    private double diversityLow;

    @Inject
    private AttributeHelper helper;

    /**
     * The mover whose direction the swarm switches.
     */
    private AttractiveRepulsiveMover switchingMover;

    /**
     * Creates the swarm for CDI, which injects its fields.
     */
    public AttractiveRepulsiveSwarm() {
    }

    /**
     * Creates the swarm with its collaborators, for tests.
     *
     * @param evaluator Evaluates the positions of the particles.
     * @param provider Provides the start positions.
     * @param randomService Gives every particle its random stream.
     * @param executor The threads that move the particles.
     * @param boundaries The boundaries of the search variables.
     * @param helper Reads the configuration in {@link #init}.
     */
    AttractiveRepulsiveSwarm(final Evaluator evaluator,
                             final InitialCandidatesProvider provider,
                             final RandomService randomService,
                             final EvaluationExecutor executor,
                             final FeatureBoundaries boundaries,
                             final AttributeHelper helper) {
        super(evaluator, provider, randomService, executor);
        this.boundaries = boundaries;
        this.helper = helper;
    }

    /**
     * Sets whether the swarm attracts or repels, by the diversity of the particles.
     */
    @Override
    public void adjust(final int iteration) {
        if(Double.isNaN(diagonalLength)) {
            final Space space = particles[0].getCurrentPosition().eSpace();
            diagonalLength = diagonalLength(space);
        }
        final double diversity = diversity(particles, diagonalLength);

        if(diversity < diversityLow && switchingMover.getDirection() > 0) {
            switchingMover.setDirection(-1);
            log.info("Repelling at iteration: {}", iteration);
        } else if(diversity > diversityHigh && switchingMover.getDirection() < 0) {
            switchingMover.setDirection(1);
            log.info("Attracting at iteration: {}", iteration);
        }
    }

    /**
     * Takes the mover, which is the {@code 'attractive-repulsive-mover'}, the only one that can
     *   switch between attraction and repulsion. The DL types of the swarm and the mover require
     *   each other ({@code @Requires}), which is checked when the configuration is loaded.
     *
     * @throws IllegalArgumentException if the mover is no {@code 'attractive-repulsive-mover'}.
     */
    @Override
    public void connect(final Mover mover, final Topology topology, final int sizeOfPopulation) {
        if(!(mover instanceof AttractiveRepulsiveMover attractiveRepulsiveMover)) {
            final String typeName = typeNameOf(mover);
            throw new IllegalArgumentException("The 'attractive-repulsive-swarm' needs the "
                                               + "'attractive-repulsive-mover', but got " + typeName + ".");
        }

        super.connect(mover, topology, sizeOfPopulation);
        switchingMover = attractiveRepulsiveMover;
    }

    /**
     * @return The length of the diagonal of the search space, i.e., of the box given by the
     *   boundaries of the variables.
     */
    private double diagonalLength(final Space space) {
        double squaredLength = 0.;
        for(final EStructuralFeature feature : space) {
            final FeatureBoundaries.Boundaries bounds = boundaries.get(feature);
            final double range = bounds.upper().doubleValue() - bounds.lower().doubleValue();
            squaredLength += EvoalMath.square(range);
        }

        return Math.sqrt(squaredLength);
    }

    /**
     * Calculates the diversity of the swarm with the equation of Riget and Vesterstroem 2002: the
     *   mean distance of the particles to their mean position, relative to the diagonal of the
     *   search space.
     *
     * @param particles The particles of the swarm.
     * @param diagonalLength The length of the diagonal of the search space.
     * @return The diversity of the swarm.
     */
    static double diversity(final Particle[] particles, final double diagonalLength) {
        final Space space = particles[0].getCurrentPosition().eSpace();

        final double[] averagePosition = new double[space.size()];
        int i = 0;
        for(final EStructuralFeature feature : space) {
            for(final Particle p : particles) {
                averagePosition[i] += p.getCurrentPosition().eGetAsDouble(feature);
            }
            averagePosition[i] /= particles.length;

            i += 1;
        }

        double diversity = 0.;
        for(final Particle p : particles) {
            double squaredDistance = 0.;
            int j = 0;
            for(final EStructuralFeature feature : space) {
                final double distance = p.getCurrentPosition().eGetAsDouble(feature) - averagePosition[j];
                squaredDistance += EvoalMath.square(distance);

                j += 1;
            }

            diversity += Math.sqrt(squaredDistance);
        }

        return diversity / (particles.length * diagonalLength);
    }

    /**
     * Names the random streams of the particles after the swarm's configuration and reads the
     *   thresholds {@code 'diversity-low'} and {@code 'diversity-high'}.
     */
    @Override
    public Swarm init(final EObject configuration) throws InitializationException {
        super.init(configuration);
        diversityLow = helper.<Number>lookup(configuration, "diversity-low").doubleValue();
        diversityHigh = helper.<Number>lookup(configuration, "diversity-high").doubleValue();

        return this;
    }

    /**
     * @return The DL type of the mover in quotes, taken from the bean name {@code <module>.<type>}
     *   of its class, or the name of its class if it has no bean name.
     */
    private static String typeNameOf(final Mover mover) {
        final Class<?> moverClass = mover.getClass();
        final Named beanName = moverClass.getAnnotation(Named.class);
        if(beanName == null) {
            return moverClass.getName();
        }

        final String qualifiedName = beanName.value();
        final int startOfType = qualifiedName.lastIndexOf('.') + 1;
        final String typeName = qualifiedName.substring(startOfType);

        return "'" + typeName + "'";
    }
}
