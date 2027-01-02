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
 * The fully informed particle swarm (FIPS) of Mendes, Kennedy and Neves 2004 (eqs. 5-8, pp. 204-205):
 *   every neighbour attracts the particle, not only the best one. The particle's own personal best
 *   attracts it only if the topology includes the particle itself. The velocity of a variable is
 *   {@code χ (v + φ/K Σ r_k (p_k - x))} over the K neighbours with their personal bests p_k, the
 *   position x, the velocity v and one random number r_k from [0, 1) per neighbour and variable,
 *   drawn in the order of the neighbours. χ is the
 *   {@link ConstrictionFactorMover#constriction constriction factor} of φ.
 */
@Dependent
@Named("de.evoal.optimisation.pso.optimisation.fips-mover")
public class FIPSMover extends AbstractMover<Particle[]> {
    /**
     * The constriction factor of {@link #phi}, computed in {@link #init}.
     */
    private double constriction;

    /**
     * The sum φ of the acceleration coefficients of all neighbours, read in {@link #init}.
     */
    private double phi;

    /**
     * Creates the mover for CDI, which injects its fields.
     */
    public FIPSMover() {
    }

    /**
     * Creates the mover with its collaborators, for tests.
     *
     * @param boundaries The boundaries of the search variables.
     * @param searchSpace The search space.
     * @param helper Reads the configuration in {@link #init}.
     */
    FIPSMover(final FeatureBoundaries boundaries, final Space searchSpace, final AttributeHelper helper) {
        super(boundaries, searchSpace, helper);
    }

    @Override
    protected void configure(final EObject configuration, final AttributeHelper helper) {
        phi = helper.<Number>lookup(configuration, "phi").doubleValue();
        constriction = ConstrictionFactorMover.constriction(phi);
    }

    @Override
    protected MoveInfluences influences(final Particle[] move, final Particle[] neighbours) {
        return MoveInfluences.allNeighbours(neighbours);
    }

    /**
     * @return The neighbours, since every neighbour attracts the particle.
     */
    @Override
    protected Particle[] prepareMove(final State personalBest, final Particle[] neighbours, final int iteration) {
        return neighbours;
    }

    @Override
    protected double velocity(final Particle[] move,
                              final EStructuralFeature feature,
                              final double position,
                              final double velocity,
                              final RandomGenerator random) {
        double attraction = 0.;
        for(final Particle neighbour : move) {
            attraction += random.nextDouble() * (neighbour.getBestPosition().eGetAsDouble(feature) - position);
        }
        attraction *= phi / move.length;

        return constriction * (velocity + attraction);
    }
}
