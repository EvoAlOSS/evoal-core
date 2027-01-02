# Topologies of a particle swarm

## What it shows

The topology decides which particles inform each other, i.e., which
neighbourhood best attracts a particle. By default, a particle belongs to its own
neighbourhood (`'self-included'`):

| Topology | Neighbourhood of a particle |
|---|---|
| `'global-topology'` | the whole swarm |
| `'ring-topology'` | the particle and its `'number-of-neighbours'` nearest particles on a ring of all particles, half of them on each side |
| `'wheel-topology'` | the first particle (the hub) informs all others and learns from all of them |
| `'von-neumann-topology'` | the particle and its neighbours to the left, to the right, above and below on a grid |

With the global topology, a good position found by one particle attracts the
whole swarm at once: the swarm contracts fast. In a ring, a good position
spreads slowly from neighbour to neighbour: the swarm stays spread out longer
and explores more, but improves more slowly.

The example runs the same swarm twice, once with each topology. Both use a
constant inertia, so the topology alone decides how fast the swarm contracts.

The problem is the Rastrigin function of two variables `x:0` and `x:1` in
[-5.12, 5.12]. It has a local minimum at every integer point and its global
minimum 0 at (0, 0).

## Files

- `search.ddl`: the variables `x:0`, `x:1` with their bounds and the function value `y:0`.
- `search-global.ol`: 20 particles with `'topology' := 'global-topology' {}`.
- `search-ring.ol`: the same with
  `'topology' := 'ring-topology' { 'number-of-neighbours' := 2; }`: every
  particle learns from itself and its two neighbours on the ring, one on each
  side.
- The `'inertia-weight-mover'` of both uses the constant inertia 0.7298 and
  `'c1'` = `'c2'` = 1.49618, the constriction setting of Clerc and Kennedy in the
  form with an inertia weight (Poli, Kennedy and Blackwell 2007, pp. 37-38).

## Run

```sh
./01-run-search.sh
```

The output is written to `output/search-global/` and `output/search-ring/`.
The initial swarm and the moves are random, so every run is different. The log
shows the seed of each search (`Using random seed …`). Repeat a run with a seed,
for example:

```sh
EVOAL_SEED=42 ./01-run-search.sh
```

## What to look at

Compare `candidates-per-iteration.csv` of both folders. It contains all 20
particles of every iteration (`generation`):

- Spread of the swarm: plot `x:0` against `x:1` for the generations 10, 25 and
  50, or compute the mean distance of the particles to their mean position. The
  ring stays more spread out. Over the seeds 1 to 11, the mean distance after 50
  iterations is about 0.2–1.4 (median 0.9) with the global topology and about
  0.7–1.8 (median 1.2) in the ring.
- Progress: `best-candidate-per-iteration.csv` falls faster with the global
  topology. After 50 iterations, the best particle has a value of about 0.002
  (global) and 1.0 (ring), the median over the seeds 1 to 11: in most runs the
  ring is still near a local minimum next to the global one.

On this small, two-dimensional problem, the global topology finds the global
minimum within the 100 iterations with all 11 seeds, the ring with 6 of them.
The slower contraction of the ring pays off on harder problems with many
variables and local minima, where a fast-contracting swarm gets stuck.

## Try next

- Change `'number-of-neighbours'` in `search-ring.ol` (an even number, e.g., 4
  or 10) and see how fast the swarm contracts.
- Try `'wheel-topology' {}` and `'von-neumann-topology' {}`.
- Remove the particle from its own neighbourhood with `'self-included' := false;` in the
  topology. The personal best of the particle still attracts it, but the neighbourhood
  best comes from the others.
- Use a falling inertia as in `pso-basic`. The inertia then dominates the
  contraction and the topologies hardly differ.
