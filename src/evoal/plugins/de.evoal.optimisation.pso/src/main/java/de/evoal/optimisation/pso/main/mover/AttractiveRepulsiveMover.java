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

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.Getter;
import lombok.Setter;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;

/**
 * The mover of the attractive and repulsive PSO (ARPSO) of Riget and Vesterstroem 2002: the
 *   {@link InertiaWeightMover} whose personal and neighbourhood best attract the particle in the
 *   direction 1 and repel it in the direction -1. The velocity of a variable is
 *   {@code w v + d (c1 r1 (p - x) + c2 r2 (g - x))} with the direction d, which the
 *   {@code 'attractive-repulsive-swarm'} switches by the diversity of the particles before the
 *   particles move.
 */
@Dependent
@Named("de.evoal.optimisation.pso.optimisation.attractive-repulsive-mover")
public class AttractiveRepulsiveMover extends InertiaWeightMover {
    /**
     * 1 if the bests attract the particles, -1 if they repel them.
     */
    @Getter @Setter
    private int direction = 1;

    /**
     * Creates the mover for CDI, which injects its fields.
     */
    public AttractiveRepulsiveMover() {
    }

    /**
     * Creates the mover with its collaborators, for tests.
     *
     * @param boundaries The boundaries of the search variables.
     * @param searchSpace The search space.
     * @param helper Reads the configuration in {@link #init}.
     */
    AttractiveRepulsiveMover(final FeatureBoundaries boundaries,
                             final Space searchSpace,
                             final AttributeHelper helper) {
        super(boundaries, searchSpace, helper);
    }

    /**
     * @return {@code inertia + direction * (towardsPersonalBest + towardsNeighbourhoodBest)}, the
     *   grouping of the attraction terms of Riget and Vesterstroem 2002.
     */
    @Override
    protected double combine(final double inertia,
                             final double towardsPersonalBest,
                             final double towardsNeighbourhoodBest) {
        return inertia + direction * (towardsPersonalBest + towardsNeighbourhoodBest);
    }
}
