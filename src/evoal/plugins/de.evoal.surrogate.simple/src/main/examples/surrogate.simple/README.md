# Search on a polynomial regression model

## What it shows

A search does not need the real function: `'optimisation-function' :=
'surrogate' { ... }` evaluates the candidates with a trained model (a
surrogate) instead. Here the model is a polynomial of degree 2 of one variable,
y = 8.98 + 2.00 * x - 1.00 * x², stored in `simple.pson`. The example
`training.simple` trains it (`output/polynomial.pson` with the seed 42) on noisy
data of y = 10 - (x - 1)².

The search is an evolutionary algorithm that maximises the prediction `y:0` for
`x:0` in [-5, 5]. The maximum of the model is its vertex at x = 1.005 with
y = 9.99, inside the bounds. The function without the noise has its maximum at
x = 1 with y = 10.

## Files

- `surrogate.ddl`: the variable `x:0` with its bounds and the prediction `y:0`.
- `simple.pson`: the trained model.
- `search.ol`: the problem with `map with 'unknown-function' {}` (the real
  function is unknown) and the configuration of the EA:
  - 50 parents create 30 children per generation, parents are chosen by
    tournaments of 2.
  - `genotype`: one double chromosome with `'arithmetic-crossover'` (a child is
    the mean of its parents, with probability 0.5) and `'polynomial-mutation'`.
  - `'survivor-replacement'`: the best 5 parents and 15 more chosen by
    tournaments survive, the 30 children replace the others.
  - `'candidate-checks' := ['maximum-age' { ... }]`: a candidate that has
    survived 10 generations is replaced by a random one from the
    `'replacement-source' := 'random-population' {}` of the check.
  - `'optimisation-function' := 'surrogate' { ... }`: the model file and which
    variables are its inputs and outputs.

## Run

```sh
./01-run-search.sh
```

The output is written to `output/search/`. Repeat a run with its seed, for
example `EVOAL_SEED=42 ./01-run-search.sh`.

## What to look at

- `output/search/best-candidate-per-iteration.csv`: `x:0` approaches 1.005 and
  `y:0` approaches 9.99 within the 10 generations. With the seed 42, the best
  candidate is x = 0.9959 with y = 9.9912.

## Try next

- Use the line of the example `training.simple` (`output/linear.pson`) as
  `'model-file'`. It rises over the whole range, so the search ends at the upper
  bound x = 5, although the function has its maximum at x = 1.
- Use another model of the same variables, e.g. the SVR model of the example
  `surrogate.svr`.
- Search with another algorithm on the same model, e.g. hill climbing (see the
  example `surrogate.adaption-search`).
