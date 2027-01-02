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
import de.evoal.core.api.math.EvoalMath;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;

import de.evoal.optimisation.pso.api.optimiser.MoveInfluences;
import de.evoal.optimisation.pso.api.swarm.Particle;
import de.evoal.optimisation.pso.api.swarm.State;

/**
 * The particle swarm optimisation with the constriction factor χ of Clerc and Kennedy 2002 in the
 *   form of Poli, Kennedy and Blackwell 2007 (p. 37). The velocity of a variable is
 *   {@code χ (v + c1 r1 (p - x) + c2 r2 (g - x))} with the position x, the velocity v, the
 *   personal best p, the neighbourhood best g and two random numbers r1 and r2 from [0, 1) that
 *   are drawn for every variable, r1 before r2, and χ = {@link #constriction}(c1 + c2).
 */
@Dependent
@Named("de.evoal.optimisation.pso.optimisation.constriction-factor-mover")
public class ConstrictionFactorMover extends AbstractMover<Attractors> {
    /**
     * The acceleration coefficient of the personal best, read in {@link #init}.
     */
    private double c1;

    /**
     * The acceleration coefficient of the neighbourhood best, read in {@link #init}.
     */
    private double c2;

    /**
     * The constriction factor of c1 + c2, computed in {@link #init}.
     */
    private double constriction;

    /**
     * Creates the mover for CDI, which injects its fields.
     */
    public ConstrictionFactorMover() {
    }

    /**
     * Creates the mover with its collaborators, for tests.
     *
     * @param boundaries The boundaries of the search variables.
     * @param searchSpace The search space.
     * @param helper Reads the configuration in {@link #init}.
     */
    ConstrictionFactorMover(final FeatureBoundaries boundaries, final Space searchSpace, final AttributeHelper helper) {
        super(boundaries, searchSpace, helper);
    }

    @Override
    protected void configure(final EObject configuration, final AttributeHelper helper) {
        c1 = helper.<Number>lookup(configuration, "c1").doubleValue();
        c2 = helper.<Number>lookup(configuration, "c2").doubleValue();
        constriction = constriction(c1 + c2);
    }

    /**
     * The constriction factor {@code χ = 2 / |2 - φ - sqrt(φ² - 4 φ)|} of Clerc and Kennedy 2002,
     *   which equals {@code 2 / (φ - 2 + sqrt(φ² - 4 φ))} of Poli, Kennedy and Blackwell 2007
     *   (p. 37) for φ > 4. It is Type 1'' of Clerc and Kennedy 2002 with κ = 1 (eqs. 4.9 and 4.17),
     *   whose factor is 1 for φ < 4, where this formula is not defined. φ = 4.1 gives χ ≈ 0.7298.
     *
     * @param phi The sum φ of the acceleration coefficients, greater than 4.
     * @return The constriction factor.
     */
    static double constriction(final double phi) {
        final double phiSquared = EvoalMath.square(phi);
        final double root = Math.sqrt(phiSquared - 4. * phi);
        final double denominator = Math.abs(2. - phi - root);

        return 2 / denominator;
    }

    @Override
    protected MoveInfluences influences(final Attractors move, final Particle[] neighbours) {
        return move.influences();
    }

    @Override
    protected Attractors prepareMove(final State personalBest, final Particle[] neighbours, final int iteration) {
        return Attractors.of(personalBest, neighbours);
    }

    @Override
    protected double velocity(final Attractors move,
                              final EStructuralFeature feature,
                              final double position,
                              final double velocity,
                              final RandomGenerator random) {
        final double personalBest = move.personalBest().eGetAsDouble(feature);
        final double neighbourhoodBest = move.neighbourhoodBestPosition().eGetAsDouble(feature);

        return constriction * (velocity + c1 * random.nextDouble() * (personalBest - position)
                                        + c2 * random.nextDouble() * (neighbourhoodBest - position));
    }
}
