# Particle swarm optimisation

This plugin provides particle swarm optimisation (PSO, Kennedy and Eberhart 1995) as the
algorithm `'particle-swarm-optimisation'` of the DL module
`de.evoal.optimisation.pso.optimisation`. It runs on the step model of
`de.evoal.optimisation.api` (see the README there), like the evolutionary algorithm, random
search and local search. A swarm of `'size-of-population'` particles searches real search
variables of at least cardinal scale with a lower and an upper boundary each. Every particle has
a position, a velocity and the best position it has found so far (its personal best). In every
iteration its velocity is pulled towards its personal best and the personal bests of its
neighbours, and its position moves by the velocity.

## An iteration

| Step | Kind | What happens |
|---|---|---|
| adjustment | `ParameterAdjustment` | the swarm adjusts its parameters, e.g., the attractive and repulsive swarm switches the direction of its mover |
| move | `Adaption` | every particle moves once with the mover, in parallel on the threads of the run |
| evaluation | `FitnessCalculation` | the new positions are evaluated as one batch, in parallel if the optimisation function allows it |
| personal bests | `Acceptance` | a better position becomes the personal best of its particle |

The initialisation creates `'size-of-population'` positions with the initial candidates of the
problem, evaluates them as one batch and creates a particle per position, whose start velocity comes
from the mover (`'velocity-initialisation'`). If the evaluation budget runs out during the
initialisation, the swarm consists of the particles of the first positions that it covers. If it
runs out during an evaluation, the particles whose new position it does not cover undo their move,
as in a sequential evaluation.

## DL types

The algorithm has three parts, each a configuration type of its own:

- `'swarm'`: how the swarm moves its particles. `'default-swarm'` moves every particle once per
  iteration. `'attractive-repulsive-swarm'` is the swarm of the attractive and repulsive PSO
  (ARPSO) of Riget and Vesterstroem 2002: it lets its mover repel the particles from their bests
  when the diversity of the swarm falls below `'diversity-low'` (default 0.000005) and attract them
  again when it rises above `'diversity-high'` (default 0.25), the values of the report, which took
  them from Ursem 2002. The diversity is the mean distance of the particles from their mean
  position, relative to the diagonal of the box of the boundaries. The swarm requires the
  `'attractive-repulsive-mover'`.
- `'mover'` (`'pso-mover'`): how a particle computes its velocity. Every mover reads its
  `'boundary-handling'`, its `'maximum-velocity-fraction'` δ and its `'velocity-initialisation'`,
  all without a default. It gives a particle its start velocity before the first move. In a move it
  clamps each component of the velocity to [-δ (u - l), δ (u - l)] with the boundaries l and u of
  the variable (Engelbrecht 2007, eq. 16.18), then the boundary handling keeps the particle in the
  range.

  | Mover | Velocity of a variable | Source |
  |---|---|---|
  | `'inertia-weight-mover'` | w v + c1 r1 (p - x) + c2 r2 (g - x), w falls linearly from `'inertia-start'` to `'inertia-end'` within `'inertia-iterations'` moves | Shi and Eberhart 1998 |
  | `'constriction-factor-mover'` | χ (v + c1 r1 (p - x) + c2 r2 (g - x)) with χ of phi = c1 + c2 > 4 | Clerc and Kennedy 2002 |
  | `'fips-mover'` | χ (v + phi/K Σ r_k (p_k - x)) over the K neighbours | Mendes, Kennedy and Neves 2004 |
  | `'attractive-repulsive-mover'` | w v + d (c1 r1 (p - x) + c2 r2 (g - x)) with the direction d of the swarm, requires the `'attractive-repulsive-swarm'` | Riget and Vesterstroem 2002 |

  x is the position, v the velocity, p the personal best and g the neighbourhood best, the best
  personal best of the neighbours. r1, r2 and r_k are random numbers from [0, 1), drawn for every
  variable. The report on ARPSO does not say whether they are drawn for every variable, EvoAl does it
  there as well. The weight of the move k is w(k), counted from 1, so the first move uses w(1), one
  step after `'inertia-start'`. The constriction factor is Type 1'' of Clerc and Kennedy 2002 with
  κ = 1. For `'fips-mover'` the global topology is among the worst (Mendes, Kennedy and Neves 2004,
  p. 210), the ring or the von Neumann topology is recommended.

  | `'velocity-initialisation'` | Start velocity of a variable with the boundaries l and u |
  |---|---|
  | `zero` | 0 |
  | `uniform` | uniform in [-δ (u - l), δ (u - l)] |
  | `half-diff` | (z - x) / 2 with the start position x and a position z drawn uniformly within the boundaries |

  These are the three schemes of Helwig 2010 (p. 16). The sources disagree: Eberhart and Shi 2000,
  Clerc and Kennedy 2002 and Poli, Kennedy and Blackwell 2007 start with random velocities,
  Engelbrecht 2007 (p. 297) recommends zero. The start velocity is not clamped, so `half-diff` can
  exceed the limit for δ < 0.5. The velocity of the first move is clamped as always.

  | `'boundary-handling'` | Position | Velocity component |
  |---|---|---|
  | `wrap` | enters the range from the other side | kept |
  | `bounce` | reflected at the boundary | negated |
  | `stick` | the largest or smallest valid position | 0 |

  The comment of the DL enumeration names the terms of Helwig 2010 for each of them. `wrap` is not
  the Periodic mode of Zhang and Xie 2003, which leaves the particle outside and evaluates its
  fitness at the position mapped into the range. Zhang, Xie and Bi 2004 analyse this mode, and Helwig
  2010 and Padhye et al. 2012 cite it from there. `wrap` is the repair that Padhye, Deb and Mittal
  2012 (section 2.1.2) call "Periodic", in the variant with the velocity unchanged. They also test it
  with a recomputed velocity.
- `'topology'`: which particles a particle learns from. It has no default.

  | Topology | Neighbours of a particle besides itself | Source |
  |---|---|---|
  | `'global-topology'` | the whole swarm | Kennedy and Eberhart 1995 |
  | `'ring-topology'` | its `'number-of-neighbours'` k nearest particles on a ring, k/2 on each side, k even, at least 2 and smaller than the swarm | Kennedy and Mendes 2002 |
  | `'wheel-topology'` | particle 0 learns from the whole swarm, every other particle from particle 0 | Kennedy and Mendes 2002 ("star") |
  | `'von-neumann-topology'` | its neighbours to the left, to the right, above and below on a grid that wraps around at its edges, each once | Kennedy and Mendes 2002, Mendes, Kennedy and Neves 2004 |

  Every topology has the attribute `'self-included'`. By default (`true`) the particle itself is one
  of its neighbours. With `false` it is not, the variants "U" of Mendes, Kennedy and Neves 2004 and
  "without self" of Kennedy and Mendes 2002. The movers with a neighbourhood best keep their term of
  the personal best then, and only g comes from the other particles. In `'fips-mover'` the personal
  best of the particle is no term of the move, and K is the number of the others. A swarm of one
  particle needs `'self-included' := true`. A topology of another plugin extends `AbstractTopology`,
  which reads the attribute and removes the particle.

The DL file checks the bounds of every value when the configuration is loaded, e.g., c1 + c2 > 0
for the inertia weight mover, phi > 4 for the constriction factor and FIPS, both diversity
thresholds below 0.5, the even ring and a swarm of at least two particles without
`'self-included'`.

```
'algorithm' := 'particle-swarm-optimisation' {
    'size-of-population' := 20;
    'swarm' := 'default-swarm' {};
    'topology' := 'ring-topology' { 'number-of-neighbours' := 2; };
    'mover' := 'inertia-weight-mover' {
        'boundary-handling' := 'boundary-handling.bounce';
        'maximum-velocity-fraction' := 0.5;
        'velocity-initialisation' := 'velocity-initialisation.zero';
        'inertia-start' := 0.9;
        'inertia-end' := 0.4;
        'inertia-iterations' := 100;
        'c1' := 2.0;
        'c2' := 2.0;
    };
    ...
};
```

## Parallel moves and random streams

The swarm moves its particles in parallel on the threads of the run (`EvaluationExecutor`). A move
changes only the current state of its particle and reads the personal bests of the neighbours, which
change only in the acceptance step on the loop thread. Every particle draws from its own random
stream, named after the swarm's configuration and the index of the particle, first for its start
velocity and then for its moves, and the evaluations draw from their task streams. So the particles
do not depend on the number of threads. The neighbours of every particle are computed once from the
topology before the first move.

## Memory model

The members of an iteration are the particles in swarm order (`SwarmPopulation`). From the second
iteration on, every member refers to the member of the same particle in the previous iteration, as a
`Mutation` if the particle moved and as an `Identity` if its position has the same values. A member
also records the personal bests that the last move of its particle used, as influences on the
members whose positions became these personal bests, with the roles `personal-best`,
`neighbourhood-best` (the inertia weight, constriction factor and attractive and repulsive movers)
and `neighbour` (FIPS). With `'self-included' := false` the roles `neighbourhood-best` and
`neighbour` never name the particle's own personal best, so a move of FIPS has no influence from it.
Such a member can belong to any earlier iteration. The start velocities are not recorded. An undone
move has no influences. The best individual so far is the best personal best of the swarm.

The steps version (`'memory-model' { 'steps' := true; }`) records the steps without outputs: the
particles are the state of the algorithm and stay in the swarm, and the members of an iteration
already record every particle with its lineage and influences.

## Examples

In `src/main/examples`, each with a README:

- `pso-basic`: the inertia weight mover with the global topology on the Ackley function of two
  variables.
- `pso-topologies`: the Rastrigin function of two variables with the global and the ring
  topology, how fast each swarm contracts and how often it finds the global minimum.
- `pso-arpso`: the attractive and repulsive PSO.

The examples `statistics-output` and `stopping-criteria` of `optimisation.api` and the regression
`particle-swarm-optimisation-training-population` of `surrogate.api` use PSO as well.

## Tests

- `GlobalTopologyTest`, `RingTopologyTest`, `WheelTopologyTest`, `VonNeumannTopologyTest`: the
  exact neighbour arrays of every topology with and without the particle itself, the ring with 2, 4
  and the most neighbours that a swarm allows, the von Neumann grids of 9, 6, 7 and 20 particles.
  `AbstractTopologyTest`: the removal of the particle from its neighbours and the check of a swarm of
  one particle during the run.
- `InertiaWeightMoverTest`, `ConstrictionFactorMoverTest`, `FIPSMoverTest`,
  `AttractiveRepulsiveMoverTest`: the velocity of every mover with fixed random numbers, the order
  of the draws and the grouping of the sums, the velocity clamping with δ = 1 and 0.5, the
  constriction factor χ(4.1) = 0.7298437881283576, the direction -1 of the attractive and repulsive
  mover and what a particle learns without itself in the inertia weight mover and FIPS.
  `VelocityInitialisationTest`: the three start velocities with fixed random numbers, their bounds
  and a variable with a single value. `InertiaScheduleTest`: the linear inertia weight.
  `BoundaryHandlingTest`: the three boundary handlings with included and excluded bounds and the
  literals under a Turkish default locale.
- `DefaultSwarmTest`: the initialisation and the evaluation as one batch, the start velocities of
  the mover from the random streams of the particles, the undone moves beyond the budget, the moves
  on the threads of the run and the neighbours computed once. `AttractiveRepulsiveSwarmTest`: the
  diversity and the switches at both thresholds. `ParallelSwarmReproducibilityTest`: a default swarm
  and a repelling attractive and repulsive swarm with random start velocities (`half-diff`) give the
  same particles with 1, 2 and 8 threads.
- `ParticleSwarmAlgorithmTest`: the algorithm gives the swarm the mover, the topology and the size
  that it created. `SwarmStepsTest`: the steps of an iteration and the update of the personal
  bests. `SwarmPopulationTest`: the lineage and the influences of the members.
  `ParticleTest`, `MoveInfluencesTest`: the state of a particle and the influences of a move.
- The checks of the DL file are tested with the fixtures in
  `src/test/resources/de/evoal/optimisation/pso/test/bounds` by `errors-on-purpose.ts` of the
  Langium packages.
- Regressions in `src/test/regressions`: the inertia weight mover with the three boundary handlings
  (`inertia-weight-mover-bounce`, `-stick`, `-wrap`), the ring, wheel and von Neumann topologies,
  maximisation, a constant target, the targets of a file, a target value as the stopping criterion
  and an evaluation budget with both exhaustion policies, the start velocities `uniform` and
  `half-diff` (`inertia-weight-mover-uniform-velocity`, `-half-diff-velocity`), the constriction
  factor mover with the global topology, the FIPS mover on a ring with and without the particle
  itself (`fips-mover`, `fips-mover-without-self`) and the attractive and repulsive PSO (`arpso`),
  which repels from iteration 2 and attracts again from iteration 6. All others start at rest
  (`zero`). `arpso`, `fips-mover`, `fips-mover-without-self`, `inertia-weight-mover-wheel` and
  `inertia-weight-mover-evaluation-budget-cut-off` write the memory model.

## References

- J. Kennedy, R. Eberhart: Particle swarm optimization. Proc. ICNN'95, International Conference on
  Neural Networks, vol. 4, 1995, pp. 1942-1948, https://doi.org/10.1109/ICNN.1995.488968.
- Y. Shi, R. Eberhart: A modified particle swarm optimizer. 1998 IEEE International Conference on
  Evolutionary Computation, 1998, pp. 69-73, https://doi.org/10.1109/ICEC.1998.699146.
- R. C. Eberhart, Y. Shi: Comparing inertia weights and constriction factors in particle swarm
  optimization. Proc. 2000 Congress on Evolutionary Computation, 2000, pp. 84-88,
  https://doi.org/10.1109/CEC.2000.870279.
- M. Clerc, J. Kennedy: The particle swarm - explosion, stability, and convergence in a
  multidimensional complex space. IEEE Transactions on Evolutionary Computation 6(1), 2002,
  pp. 58-73, https://doi.org/10.1109/4235.985692.
- J. Kennedy, R. Mendes: Population structure and particle swarm performance. Proc. 2002 Congress
  on Evolutionary Computation, vol. 2, 2002, pp. 1671-1676,
  https://doi.org/10.1109/CEC.2002.1004493.
- J. Riget, J. S. Vesterstroem: A diversity-guided particle swarm optimizer - the ARPSO. EVALife
  Technical Report 2002-02, Department of Computer Science, University of Aarhus, 2002, no DOI,
  https://web.archive.org/web/20030504185335/http://www.evalife.dk/publications/JR_EVALife_TechRep_2002-02.pdf.
- R. K. Ursem: Diversity-guided evolutionary algorithms. Parallel Problem Solving from Nature -
  PPSN VII, LNCS 2439, Springer, 2002, pp. 462-471, https://doi.org/10.1007/3-540-45712-7_45.
- I. C. Trelea: The particle swarm optimization algorithm: convergence analysis and parameter
  selection. Information Processing Letters 85(6), 2003, pp. 317-325,
  https://doi.org/10.1016/S0020-0190(02)00447-7.
- W.-J. Zhang, X.-F. Xie: DEPSO: hybrid particle swarm with differential evolution operator. Proc.
  2003 IEEE International Conference on Systems, Man and Cybernetics, vol. 4, 2003, pp. 3816-3821,
  https://doi.org/10.1109/ICSMC.2003.1244483 (Periodic mode, section 3, eq. 5a-5b).
- R. Mendes, J. Kennedy, J. Neves: The fully informed particle swarm: simpler, maybe better. IEEE
  Transactions on Evolutionary Computation 8(3), 2004, pp. 204-210,
  https://doi.org/10.1109/TEVC.2004.826074.
- W.-J. Zhang, X.-F. Xie, D.-C. Bi: Handling boundary constraints for numerical optimization by
  particle swarm flying in periodic search space. Proc. 2004 Congress on Evolutionary Computation,
  2004, pp. 2307-2311, https://doi.org/10.1109/CEC.2004.1331185.
- A. P. Engelbrecht: Computational Intelligence: An Introduction. 2nd edition, Wiley, 2007,
  ISBN 978-0-470-03561-0, https://doi.org/10.1002/9780470512517 (start velocity, p. 297, velocity
  clamping, eq. 16.18, the linear inertia weight, eq. 16.26).
- R. Poli, J. Kennedy, T. Blackwell: Particle swarm optimization: an overview. Swarm Intelligence
  1(1), 2007, pp. 33-57, https://doi.org/10.1007/s11721-007-0002-0.
- R. Poli: Mean and variance of the sampling distribution of particle swarm optimizers during
  stagnation. IEEE Transactions on Evolutionary Computation 13(4), 2009, pp. 712-721,
  https://doi.org/10.1109/TEVC.2008.2011744.
- S. Helwig: Particle Swarms for Constrained Optimization. Dissertation, Friedrich-Alexander-
  Universitaet Erlangen-Nuernberg, 2010, urn:nbn:de:bvb:29-opus-19334,
  https://nbn-resolving.org/urn:nbn:de:bvb:29-opus-19334 (start velocity, p. 16, lbest(k), p. 17,
  boundary handling, pp. 29-31, 87).
- N. Padhye, K. Deb, P. Mittal: Boundary handling approaches in particle swarm optimization. Proc.
  Seventh International Conference on Bio-Inspired Computing: Theories and Applications (BIC-TA
  2012), Advances in Intelligent Systems and Computing, Springer, 2012, pp. 287-298,
  https://doi.org/10.1007/978-81-322-1038-2_25 (section 2.1.2).
