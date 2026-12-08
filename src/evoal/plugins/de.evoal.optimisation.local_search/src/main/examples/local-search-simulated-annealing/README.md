# Simulated annealing

## What it shows

Simulated annealing also accepts worse neighbours, with the probability
`exp(-(y_neighbour - y_current) / T)`. At a high temperature `T`, it accepts
most worse neighbours and wanders over the hills between local minima. While
the temperature falls, it accepts fewer and fewer worse neighbours and finally
behaves like hill climbing.

Every iteration tests a single neighbour, chosen at random. If it is rejected,
the search keeps its candidate and tries again in the next iteration, at a
lower temperature. Only the stopping criteria end the run, as every candidate here has neighbours.

Because the search also moves to worse candidates, its last candidate is not
necessarily the best one it has visited. The writer `'best-candidate-so-far'`
records the best candidate found up to every iteration.

The problem is the Rastrigin function of two variables `x:0` and `x:1` in
[-5.12, 5.12]. It has a local minimum at every integer point and its global
minimum 0 at (0, 0). The search starts at (4.5, -4.5). A neighbour changes each
variable by -0.5, 0 or +0.5, so a neighbour of an integer point lies on a hill
between two local minima.

The three local search examples solve the same problem from the same start and
differ only in the accepting strategy:

| Example | Accepts a worse neighbour |
|---|---|
| `local-search-hill-climbing` | never |
| `local-search-simulated-annealing` | with a probability that falls with the temperature |
| `local-search-threshold-accepting` | if it is worse by less than a falling threshold |

## Files

- `search.ddl`: the variables `x:0`, `x:1` with their bounds and the function value `y:0`.
- `search.ol`: the problem (`specify problem`) and the configuration of the
  local search (`configure 'local-search'`).
  - `'initial-temperature' := 40.0`: the start temperature. A neighbour that is
    worse by 20 (about the height of a hill) is first accepted with probability
    `exp(-20 / 40)` ≈ 0.6.
  - `'geometric-decrease'` with `'decrease-rate' := 0.998`: the temperature is
    multiplied by 0.998 in every iteration, so it is about 0.1 after the 3000
    iterations. Since every iteration tests only one neighbour, the search
    needs many iterations.
  - `'stopping-criteria'`: the run stops after 3000 iterations (`'iteration-count'`)
    or as soon as the best candidate so far is below 0.01 (`'target-value'`), i.e.,
    close to the global minimum 0. The three local search examples use the same
    target, so they show how many iterations and evaluations each strategy needs.

## Run

```sh
./01-run-search.sh
```

The output is written to `output/search/`. The neighbours are chosen at
random, so every run is different. The log shows the seed of the run
(`Using random seed …`). Repeat a run with its seed, for example:

```sh
EVOAL_SEED=42 ./01-run-search.sh
```

## What to look at

`output/search/candidates-per-iteration.csv` has one row per iteration with
the current candidate (`x:0`, `x:1`) and its value (`y:0`).
`output/search/best-candidate-so-far.csv` has the same columns for the best
candidate found up to every iteration:

- In the first iterations, `y:0` often increases: the search accepts worse
  neighbours and climbs over the hills between local minima.
- Later, increases become rare and `y:0` settles in a local minimum. Many rows
  repeat the candidate, because the tested neighbour was rejected.
- With `EVOAL_SEED=42`, the search does not visit the global minimum (0, 0).
  The best candidate so far is (0, -1) with `y:0` = 1 from iteration 52 on, so
  `'target-value'` does not end the run, and it takes all 3000 iterations with
  3001 evaluations. Hill climbing from the same start ends at `y:0` = 41.
- Other seeds reach the global minimum in most runs, after a different number of
  iterations: the result of a single run is random.

The three local search examples with `EVOAL_SEED=42`:

| Example | Best `y:0` | Iterations | Evaluations |
|---|---|---|---|
| `local-search-hill-climbing` | 41, stuck in a local minimum | 3 | 10 |
| `local-search-simulated-annealing` | 1, target not reached | 3000 | 3001 |
| `local-search-threshold-accepting` | 0, target reached | 63 | 89 |

With `EVOAL_LOGGING=debug`, the log shows the acceptance probability of every worse neighbour
(`A neighbour that is worse by … is accepted with the probability …`).

## Try next

- Compare `candidates-per-iteration.csv` with `best-candidate-so-far.csv`. With
  `EVOAL_SEED=42`, the search accepts 194 worse neighbours, most of them in the
  first 500 iterations. It climbs out of (0, -1) again while the
  temperature is still high and ends at (-2, 0) with `y:0` = 4, while
  `best-candidate-so-far.csv` keeps (0, -1) from iteration 52 on: the last
  candidate of simulated annealing is not necessarily its best one.
- Add `'metrics-per-iteration' {}` to `document := [...]`: its column
  `evaluations.real` counts the evaluations up to every iteration.
- Lower the start temperature (e.g., 5.0). The search hardly accepts worse
  neighbours and behaves like hill climbing.
- Cool faster (`'decrease-rate' := 0.98`). The search freezes in a local minimum
  after a few hundred iterations.
- Use another cooling schedule, e.g., `'linear-decrease' { 'iterations' := 3000; }`,
  `'arithmetic-decrease' { 'rate' := 0.01; }` or `'logarithmic-decrease' {}`.
- Run it with other seeds (`EVOAL_SEED`). A run that reaches (0, 0) ends early
  through `'target-value'`.
- Compare many runs with the evaluation example `search-evaluation`.
