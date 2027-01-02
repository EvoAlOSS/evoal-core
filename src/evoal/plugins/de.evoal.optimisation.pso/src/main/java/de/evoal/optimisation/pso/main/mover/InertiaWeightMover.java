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
package de.evoal.optimisation.pso.main.mover;

import java.util.random.RandomGenerator;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;

import de.evoal.optimisation.pso.api.optimiser.MoveInfluences;
import de.evoal.optimisation.pso.api.swarm.Particle;
import de.evoal.optimisation.pso.api.swarm.State;

/**
 * The particle swarm optimisation with an inertia weight w of Shi and Eberhart 1998, the "PSO
 *   with inertia" of Poli, Kennedy and Blackwell 2007 (pp. 37-38). The velocity of a variable is
 *   {@code w v + c1 r1 (p - x) + c2 r2 (g - x)} with the position x, the velocity v, the personal
 *   best p, the neighbourhood best g and two random numbers r1 and r2 from [0, 1) that are drawn
 *   for every variable, r1 before r2. The weight follows the {@link InertiaSchedule}.
 */
@Dependent
@Named("de.evoal.optimisation.pso.optimisation.inertia-weight-mover")
public class InertiaWeightMover extends AbstractMover<InertiaWeightMover.Move> {
    /**
     * The acceleration coefficient of the personal best, read in {@link #init}.
     */
    private double c1;

    /**
     * The acceleration coefficient of the neighbourhood best, read in {@link #init}.
     */
    private double c2;

    /**
     * The inertia weight over the iterations, read in {@link #init}.
     */
    private InertiaSchedule inertia;

    /**
     * Creates the mover for CDI, which injects its fields.
     */
    public InertiaWeightMover() {
    }

    /**
     * Creates the mover with its collaborators, for tests.
     *
     * @param boundaries The boundaries of the search variables.
     * @param searchSpace The search space.
     * @param helper Reads the configuration in {@link #init}.
     */
    InertiaWeightMover(final FeatureBoundaries boundaries, final Space searchSpace, final AttributeHelper helper) {
        super(boundaries, searchSpace, helper);
    }

    /**
     * Combines the three terms of the velocity of a variable.
     *
     * @param inertia The inertia term {@code w v}.
     * @param towardsPersonalBest The term {@code c1 r1 (p - x)}.
     * @param towardsNeighbourhoodBest The term {@code c2 r2 (g - x)}.
     * @return The velocity of the variable, here the sum of the terms from left to right.
     */
    protected double combine(final double inertia,
                             final double towardsPersonalBest,
                             final double towardsNeighbourhoodBest) {
        return inertia + towardsPersonalBest + towardsNeighbourhoodBest;
    }

    @Override
    protected void configure(final EObject configuration, final AttributeHelper helper) {
        final double start = helper.<Number>lookup(configuration, "inertia-start").doubleValue();
        final double end = helper.<Number>lookup(configuration, "inertia-end").doubleValue();
        final int iterations = helper.<Number>lookup(configuration, "inertia-iterations").intValue();
        inertia = new InertiaSchedule(start, end, iterations);
        c1 = helper.<Number>lookup(configuration, "c1").doubleValue();
        c2 = helper.<Number>lookup(configuration, "c2").doubleValue();
    }

    @Override
    protected MoveInfluences influences(final Move move, final Particle[] neighbours) {
        return move.attractors().influences();
    }

    @Override
    protected Move prepareMove(final State personalBest, final Particle[] neighbours, final int iteration) {
        final double weight = inertia.weight(iteration);
        final Attractors attractors = Attractors.of(personalBest, neighbours);

        return new Move(weight, attractors);
    }

    @Override
    protected double velocity(final Move move,
                              final EStructuralFeature feature,
                              final double position,
                              final double velocity,
                              final RandomGenerator random) {
        final double personalBest = move.attractors().personalBest().eGetAsDouble(feature);
        final double neighbourhoodBest = move.attractors().neighbourhoodBestPosition().eGetAsDouble(feature);
        final double towardsPersonalBest = c1 * random.nextDouble() * (personalBest - position);
        final double towardsNeighbourhoodBest = c2 * random.nextDouble() * (neighbourhoodBest - position);
        final double inertiaTerm = move.weight() * velocity;

        return combine(inertiaTerm, towardsPersonalBest, towardsNeighbourhoodBest);
    }

    /**
     * The values of one move that are constant over the variables.
     *
     * @param weight The inertia weight of the iteration.
     * @param attractors The personal best and the neighbourhood best of the particle.
     */
    record Move(double weight, Attractors attractors) {
    }
}
