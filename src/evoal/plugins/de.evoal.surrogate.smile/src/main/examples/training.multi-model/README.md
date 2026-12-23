# Training a multi-model

## What it shows

Most models of EvoAl learn one output feature. A `'multi-model'` learns several outputs with a
part per output, and every part is a model of its own: here a Gaussian process for one
objective and gradient boosting for the other. One model file holds all parts, so a search can
use both objectives of the model at once.

The data is ZDT1 with two variables (Zitzler, Deb and Thiele 2000,
https://doi.org/10.1162/106365600568202), a benchmark with two minimised objectives:

    f:1 = x:0,  g = 1 + 9 · x:1,  f:2 = g · (1 − √(f:1 / g)),  x:0, x:1 ∈ [0, 1].

Its Pareto front is f:2 = 1 − √f:1 at x:1 = 0. The objective `f:1` depends on `x:0` only, so
its part has `'inputs' := [data 'x:0']`. The part of `f:2` uses both inputs (no `'inputs'`).

NSGA-II then searches for the Pareto front on the model and compares the candidates with ZDT1.

## Files

- `surrogate.ddl`: the variables `x:0` and `x:1` in [0, 1] and the objectives `f:1` and `f:2`.
- `training-data.generator`: writes 256 training points of a randomly shifted Sobol' sequence
  (`output/training.csv`) and 100 uniform test points (`output/test.csv`), with ZDT1 on them.
- `training.mll`: the learning task, a `'z-score-normalisation'` of `f:1` and the
  `'multi-model'` with two `'model-part'`s, a `'gaussian-process'` for `f:1` and a
  `'gradient-boosting'` model for `f:2`. The prior of the Gaussian process has the mean 0 and
  the variance 1, so its output is standardised, and the model file undoes the step after the
  prediction.
- `search.ol`: NSGA-II on the model file. Its `'evaluation-budget'` counts the predictions
  of the model. The statistics writer `'reference-values-per-individual'` evaluates ZDT1 at the
  candidates, it does not change the search.

## Run

```sh
./01-run-generator.sh
./02-run-training.sh
./03-run-search.sh
```

The model is written to `model/multi-model.pson`, the goodness of fit to `output/gof.json` and
the search to `output/search/`.

## What to look at

- `output/gof.json`: R² and RMSE per output, on the training and on the test data. The Gaussian
  process learns the linear `f:1` almost exactly. Gradient boosting learns `f:2` with
  R² ≈ 0.998 on the test data.
- `model/multi-model.pson`, `state` → `parts`: one entry per part with its model, inputs,
  outputs and format. The Gaussian process is stored as PSON (`state`), gradient boosting as
  its ONNX model in Base64 (`content`), since gradient boosting can only be stored as ONNX.
- `output/search/best-candidate-per-iteration.csv`: the first front of every generation, as the
  model predicts it. Join it with `reference-values-per-individual.csv` by `individual-id` and
  `generation` to get ZDT1 at the same candidates. The final front lies close to the true front
  1 − √f:1 (median distance in `f:2` about 0.03). The model predicts `f:2` too high at most
  points of the front (median error about 0.06), while on the test data it errs in both
  directions: the front lies at the border `x:1 = 0` of the training data.

## Try next

- Learn `f:1` with gradient boosting as well, or `f:2` with a Gaussian process (add `f:2` to
  the `'z-score-normalisation'`), and compare the goodness of fit.
- Remove `'inputs'` from the first part, so that it uses both variables.
- Reduce the training data to 64 points and compare the front with the true one.
