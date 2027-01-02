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
package de.evoal.optimisation.pso.api.optimiser;

import java.util.random.RandomGenerator;

import de.evoal.models.core.cdi.EvoalComponent;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.pso.api.swarm.Particle;
import de.evoal.optimisation.pso.api.swarm.State;

/**
 * The mover gives a particle its start velocity and calculates its new position in each iteration.
 */
public interface Mover extends EvoalComponent<Mover> {
    /**
     * Moves the particle.
     *
     * @param current The current state (position and velocity) of the particle.
     * @param personalBest The best state ever achieved by the particle.
     * @param neighbours The neighbours of the moved particle, at least one. The topology decides whether
     *   the particle itself is one of them.
     * @param iteration The current iteration, starting at 1.
     * @param random The random generator of the particle. Movers must not use other generators,
     *   since the particles are moved in parallel.
     * @return The personal bests the move used, recorded as influences in the memory model.
     */
    public MoveInfluences moveParticle(final State current,
                                       final State personalBest,
                                       final Particle[] neighbours,
                                       final int iteration,
                                       final RandomGenerator random);

    /**
     * Gives the velocity with which a particle starts, before its first move.
     *
     * @param position The start position of the particle.
     * @param random The random generator of the particle, the same one as for its moves.
     * @return The start velocity, one component per search variable.
     */
    double[] startVelocity(final TypedEObject position, final RandomGenerator random);
}
