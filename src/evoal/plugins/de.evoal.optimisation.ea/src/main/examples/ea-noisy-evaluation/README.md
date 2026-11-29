# Evolutionary algorithm on a noisy function

## What it shows

Many optimisation functions do not return the same value twice: games, simulations and
measurements are noisy. An algorithm that evaluates every candidate once believes a lucky
value. With elitism, a candidate whose single evaluation was too good survives forever and
stays the best of the run, although its true value is worse.

This example runs the same evolutionary algorithm three times on the Rastrigin function of five
variables (see the example `ea-basic`), with Gaussian noise of standard deviation 2 on every
evaluation (`'noisy-function'`):

1. `single-evaluation.ol`: every candidate is evaluated once (`'single-evaluation'`, the
   default).
2. `re-evaluation.ol`: every member of the population is evaluated once more in every
   generation, and its objective is the mean of all its samples (`'re-evaluation'`). A
   survivor is judged by more and more samples, so a lucky value does not keep it in the
   population. The best candidate so far is the member with the best mean ever recorded
   (`'best-so-far' := 'best-record' {}`, the default).
3. `confidence-bound.ol`: the same re-evaluation, but the best candidate so far is the
   candidate with the best pessimistic bound of its latest mean, the mean plus two standard
   errors, among the candidates with at least three samples (`'best-confidence-bound'`).
   Ranking by such a bound is a usual way to select the best under noise (S.-H. Kim,
   B. L. Nelson: Selecting the Best System. In: S. G. Henderson, B. L. Nelson (eds.):
   Simulation, Handbooks in Operations Research and Management Science 13, Elsevier, 2006,
   pp. 501–534). The search is the same as in `re-evaluation.ol`, only the best candidate so
   far differs.

All runs have the same budget of 4000 evaluations. Re-evaluation spends 40 of the 80
evaluations of a generation on the members, so it runs fewer generations. Re-evaluation and
averaging over several samples are the usual remedies for noisy objectives (Y. Jin, J. Branke:
Evolutionary Optimization in Uncertain Environments — A Survey. IEEE Transactions on
Evolutionary Computation 9(3), 2005, pp. 303–317).

## Files

- `search.ddl`: the variables `x:0`, ..., `x:4` in [-5.12, 5.12] and the function value
  `y:0`.
- `single-evaluation.ol`, `re-evaluation.ol`, `confidence-bound.ol`: the same problem and EA.
  They differ only in `'evaluation-strategy'`. The problem writes
  - `candidates-per-iteration` with the objective the algorithm sees (the noisy value, or
    the mean of the samples),
  - `reference-values-per-individual` with the value of the function without noise
    (`reference := 'problem-function' {}`) for the same rows, and
  - with re-evaluation, `best-candidate-so-far` with the best candidate so far of every
    generation.

## Run

```sh
./01-run-search.sh
```

The output is written to `output/single-evaluation/`, `output/re-evaluation/` and
`output/confidence-bound/`. The noise
depends on the seed. Repeat a run with its seed, for example:

```sh
EVOAL_SEED=42 ./01-run-search.sh
```

## What to look at

Join `candidates-per-iteration.csv` and `reference-values-per-individual.csv` of a run by
`individual-id` and `generation`, and compare the best `y:0` the algorithm sees with the value
without noise of the same individual. With the seed 42:

| Run | Generations | Best value seen | Its value without noise |
|---|---|---|---|
| single evaluation | 134 | -2.03 (from generation 67 on) | 5.33 |
| re-evaluation | 57 | 0.59 | 3.23 |

With a single evaluation, one lucky evaluation of -2.03 stays the best value from generation
67 to the end. With re-evaluation, the values
seen are still too optimistic, since the selection prefers lucky samples, but the best
candidate is better without noise, although the run had fewer generations.

The best candidate so far (`best-candidate-so-far.csv`) of the two runs with re-evaluation,
after the last generation, with the seed 42:

| Run | Best candidate so far | Its value seen | Its value without noise |
|---|---|---|---|
| re-evaluation (`'best-record'`) | individual 4326 | -3.33 | 3.23 |
| confidence bound (`'best-confidence-bound'`) | individual 4144 | 0.41 | 3.07 |

With `'best-record'`, the best candidate so far keeps the lucky mean of -3.33 that it had once,
although later samples corrected it. With the confidence bound, the best candidate so far
shows its latest mean, which is much closer to its value without noise, and it is a slightly
better candidate. The first two generations have no best candidate so far, since a new
candidate gets its third sample in its third generation. Individual 4144 was re-evaluated and
left the population in the same generation, so it has a row in `best-candidate-so-far.csv`
but none in `candidates-per-iteration.csv`. Find its value without noise by its values of
`x:0` to `x:4`.

## Try next

- Evaluate every new candidate several times: `'evaluation-strategy' := 're-evaluation' {
  samples := 3; };` or, for every algorithm, `'resampling' { samples := 3; }`.
- Use the median instead of the mean: `aggregation := 'sample-aggregation.median';`.
- Change the noise: `'standard-deviation' := 0.5;` or `noise := 'noise-model.multiplicative';`.
- Add `'memory-model' {}` to `document [...]`: every individual has the number of its samples
  (`samples`) and their standard deviation (`objective-standard-deviations`), and a
  re-evaluated member is related to its previous individual with the property
  `re-evaluated`. With `confidence-bound.ol`, every individual with at least two samples also
  has its bound (`fitness-bound`).
- Choose the best candidate so far by its latest mean without a bound:
  `'best-so-far' := 'best-current-estimate' {};`, or change the weight of the bound:
  `weight := 1.0;`.
