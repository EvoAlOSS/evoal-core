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

import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.pso.api.optimiser.MoveInfluences;
import de.evoal.optimisation.pso.api.optimiser.Mover;
import de.evoal.optimisation.pso.api.swarm.Particle;
import de.evoal.optimisation.pso.api.swarm.State;

/**
 * The start velocity of the particles ({@link VelocityInitialisation}) and the loop over the
 *   variables that every mover shares. A move first computes what is constant over the variables
 *   ({@link #prepareMove}), then for every variable the velocity of the mover ({@link #velocity}).
 *   The loop clamps every component of the velocity to {@code [-δ (u - l), δ (u - l)]}, the velocity
 *   clamping of Engelbrecht 2007 (eq. 16.18, p. 304) with the factor δ of
 *   {@code 'maximum-velocity-fraction'} and the bounds {@code l} and {@code u} of the variable, adds
 *   it to the position, and lets the boundary handling keep the particle within the bounds.
 *
 * A mover keeps no state of a move in its fields, since the swarm moves its particles in
 *   parallel.
 *
 * @param <M> The values of one move that are constant over the variables.
 */
abstract class AbstractMover<M> implements Mover {
    @Inject
    private FeatureBoundaries boundaries;

    /**
     * Keeps the particles within the boundaries, read in {@link #init}.
     */
    private BoundaryHandling boundaryHandling;

    @Inject
    private AttributeHelper helper;

    /**
     * The factor δ of the velocity limit, read in {@link #init}.
     */
    private double maximumVelocityFraction;

    @Inject
    @Named("search-space")
    private Space searchSpace;

    /**
     * The boundaries of the search variables, read in {@link #init}.
     */
    private SearchSpaceBounds searchSpaceBounds;

    /**
     * Gives the particles their start velocity, read in {@link #init}.
     */
    private VelocityInitialisation velocityInitialisation;

    /**
     * Creates the mover for CDI, which injects its fields.
     */
    AbstractMover() {
    }

    /**
     * Creates the mover with its collaborators, for tests.
     *
     * @param boundaries The boundaries of the search variables.
     * @param searchSpace The search space.
     * @param helper Reads the configuration in {@link #init}.
     */
    AbstractMover(final FeatureBoundaries boundaries, final Space searchSpace, final AttributeHelper helper) {
        this.boundaries = boundaries;
        this.searchSpace = searchSpace;
        this.helper = helper;
    }

    /**
     * Reads the values of the mover's own attributes.
     *
     * @param configuration The configuration of the mover.
     * @param helper Reads the attributes of the configuration.
     */
    protected abstract void configure(final EObject configuration, final AttributeHelper helper);

    /**
     * @param move The values of the move.
     * @param neighbours The neighbours of the particle.
     * @return The personal bests that the move used.
     */
    protected abstract MoveInfluences influences(final M move, final Particle[] neighbours);

    @Override
    public final Mover init(final EObject configuration) {
        searchSpaceBounds = SearchSpaceBounds.of(searchSpace, boundaries);
        final EEnumLiteral handling = helper.lookup(configuration, "boundary-handling");
        boundaryHandling = BoundaryHandling.of(handling);
        maximumVelocityFraction = helper.<Number>lookup(configuration, "maximum-velocity-fraction").doubleValue();
        final EEnumLiteral initialisation = helper.lookup(configuration, "velocity-initialisation");
        velocityInitialisation = VelocityInitialisation.of(initialisation);
        configure(configuration, helper);

        return this;
    }

    @Override
    public final MoveInfluences moveParticle(final State current,
                                             final State personalBest,
                                             final Particle[] neighbours,
                                             final int iteration,
                                             final RandomGenerator random) {
        final M move = prepareMove(personalBest, neighbours, iteration);

        final TypedEObject position = current.getPosition();
        final double[] velocity = current.getVelocity();

        final TypedEObject nextPosition = new TypedEObject(position);
        final double[] nextVelocity = new double[velocity.length];

        int index = 0;
        for(final EStructuralFeature feature : position.eSpace()) {
            final double x = position.eGetAsDouble(feature);
            final double minimum = searchSpaceBounds.lower(index);
            final double maximum = searchSpaceBounds.upper(index);
            final double limit = velocityLimit(index);

            final double unclamped = velocity(move, feature, x, velocity[index], random);
            final double clamped = Math.clamp(unclamped, -limit, limit);
            final double nextX = x + clamped;
            final BoundaryHandling.Moved moved = boundaryHandling.apply(nextX, clamped, minimum, maximum);
            final double movedX = moved.position();
            nextPosition.eSet(feature, movedX);
            nextVelocity[index] = moved.velocity();

            ++index;
        }
        current.setVelocity(nextVelocity);
        current.setPosition(nextPosition);

        return influences(move, neighbours);
    }

    /**
     * Computes the values of a move that are constant over the variables.
     *
     * @param personalBest The best state the particle ever reached.
     * @param neighbours The neighbours of the particle.
     * @param iteration The iteration, starting at 1.
     * @return The values of the move.
     */
    protected abstract M prepareMove(final State personalBest, final Particle[] neighbours, final int iteration);

    /**
     * Computes the start velocity of every variable with {@code 'velocity-initialisation'}, in the
     *   order of the search space.
     */
    @Override
    public final double[] startVelocity(final TypedEObject position, final RandomGenerator random) {
        final int numberOfVariables = position.eSpace().size();
        final double[] velocity = new double[numberOfVariables];

        int index = 0;
        for(final EStructuralFeature feature : position.eSpace()) {
            final double x = position.eGetAsDouble(feature);
            final double minimum = searchSpaceBounds.lower(index);
            final double maximum = searchSpaceBounds.upper(index);
            final double limit = velocityLimit(index);
            velocity[index] = velocityInitialisation.velocity(x, minimum, maximum, limit, random);

            ++index;
        }

        return velocity;
    }

    /**
     * Computes the velocity of one variable before the loop clamps it. It draws the random
     *   numbers of the variable in the order of the source of the mover.
     *
     * @param move The values of the move.
     * @param feature The variable.
     * @param position The position of the particle in the variable.
     * @param velocity The velocity of the particle in the variable before the move.
     * @param random The random numbers of the particle.
     * @return The new velocity of the particle in the variable.
     */
    protected abstract double velocity(final M move,
                                       final EStructuralFeature feature,
                                       final double position,
                                       final double velocity,
                                       final RandomGenerator random);

    /**
     * @param index The index of the search variable.
     * @return The largest velocity of the variable, {@code δ (u - l)}.
     */
    private double velocityLimit(final int index) {
        final double minimum = searchSpaceBounds.lower(index);
        final double maximum = searchSpaceBounds.upper(index);

        return maximumVelocityFraction * (maximum - minimum);
    }
}
