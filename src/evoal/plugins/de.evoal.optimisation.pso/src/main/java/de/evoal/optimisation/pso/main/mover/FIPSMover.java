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
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.cdi.ConfigurationValue;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.api.math.EvoalMath;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;

import de.evoal.optimisation.pso.api.optimiser.MoveInfluences;
import de.evoal.optimisation.pso.api.optimiser.Mover;
import de.evoal.optimisation.pso.api.swarm.Particle;
import de.evoal.optimisation.pso.api.swarm.State;

/**
 *  Fully informed particle swarm (FIPS) mover of Rui Mendes.
 *
 * @author Jeff Ridder
 */
@Slf4j
@Dependent  @Named("de.evoal.optimisation.pso.optimisation.fips-mover")
public class FIPSMover implements Mover {
    @Inject
    private FeatureBoundaries boundaries;

    @Inject
    @Named("search-space")
    private Space searchSpace;

    /**
     * The boundaries of the search variables, read in {@link #init}.
     */
    private SearchSpaceBounds searchSpaceBounds;

    @Inject
    private AttributeHelper helper;

    /**
     * Keeps the particles within the boundaries, read in {@link #init}.
     */
    private BoundaryHandling boundaryHandling;

    @Inject
    @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION, access = "algorithm.mover.phi")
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
        this.boundaries = boundaries;
        this.searchSpace = searchSpace;
        this.helper = helper;
    }

    @Override
    public Mover init(final EObject configuration) {
        searchSpaceBounds = SearchSpaceBounds.of(searchSpace, boundaries);
        final EEnumLiteral handling = helper.lookup(configuration, "boundary-handling");
        boundaryHandling = BoundaryHandling.of(handling);

        return this;
    }

    /**
     * Moves the particle.
     * @param current The current state (position and velocity) of the particle.
     * @param personalBest The best state ever achieved by the particle.
     * @param neighbors The neighboring particles.
     * @param iteration The current iteration, starting at 1.
     * @return The personal bests the move used.
     */
    public MoveInfluences moveParticle(final State current,
                                       final State personalBest,
                                       final Particle[] neighbors,
                                       final int iteration,
                                       final RandomGenerator random)
    {
        final TypedEObject currentPosition = current.getPosition();
        final Double[] currentVelocity = current.getVelocity();
        final TypedEObject personalBestPosition = personalBest.getPosition();

        final TypedEObject nextPosition = new TypedEObject(currentPosition);
        final Double[] next_velocity = new Double[currentVelocity.length];

        double k = 2 / Math.abs(2. - phi - Math.sqrt(EvoalMath.square(phi) - 4. * phi));

        int i = 0;
        for (final EStructuralFeature feature : currentPosition.eSpace()) {
            double x = currentPosition.eGetAsDouble(feature);
            double v = currentVelocity[i];

            final double maximum = searchSpaceBounds.upper(i);
            final double minimum = searchSpaceBounds.lower(i);

            double max_v = maximum - minimum;

            double sum = 0.;
            for (Particle n : neighbors)
            {
                sum += random.nextDouble() *
                    (n.getBestPosition().eGetAsDouble(feature) - x);
            }

            sum *= phi / neighbors.length;

            double next_v = Math.clamp(k * (v + sum), -max_v, max_v);

            final BoundaryHandling.Moved moved = boundaryHandling.apply(x + next_v, next_v, minimum, maximum);

            if (moved.position() < minimum || moved.position() > maximum)
            {
                log.error("Position {} value of {} is out of bounds [min,max]: [{}, {}].", i, moved.position(), minimum, maximum);
            }
            nextPosition.eSet(feature, moved.position());
            next_velocity[i] = moved.velocity();

            i += 1;
        }
        current.setVelocity(next_velocity);
        current.setPosition(nextPosition);

        return MoveInfluences.allNeighbours(neighbors);
    }
}
