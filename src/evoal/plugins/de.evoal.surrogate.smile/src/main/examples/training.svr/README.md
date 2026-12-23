# Training an SVR

## What it shows

A support vector regression (SVR, `'epsilon-svr'`) learns curved data

    y = 10 − (x − 1)² + noise,  x ∈ [−5, 5],

with normal noise of the standard deviation 1, the data of the example `training.simple`. The SVR
with a Gaussian kernel follows the curve without a formula for its shape.

The SVR learns on the data as the preparation steps leave them. `'z-score-normalisation'` gives x and
y the mean 0 and the standard deviation 1 (Han, Kamber and Pei 2012,
https://doi.org/10.1016/B978-0-12-381479-1.00003-4), so the settings of the SVR are in standard
deviations: `'ε' := 0.1` is a tenth of the standard deviation of y (9.6), and the kernel's
`'σ' := 1.0` is one standard deviation of x (2.9). The model file stores the fitted means and standard
deviations and undoes the step of y after the prediction, so the model predicts in the unit of y.

## Files

- `surrogate.ddl`: the input `x:0` in [−5, 5], the output `y:0` and the grid index `k` of the
  generator.
- `training-data.generator`: writes the training data `output/training.csv`, 101 points with
  x = −5, −4.9, ..., 5.
- `training.mll`: the learning task, the preparation step and the model. Its use cases are derived
  from the learning task.

## Run

```sh
./01-run-generator.sh
./02-run-training.sh
```

Repeat a run with its seed, for example `EVOAL_SEED=42 ./01-run-generator.sh`. Only the noise is
random, the training is not.

## What to look at

With the seed 42:

- `output/svr-gof.json`: R² = 0.988 on the training data. Against the function without the noise
  the model has R² = 0.999.
- `output/svr.pson`, `predictionPipeline`: the `'z-score-normalisation'` with the fitted `μ` and `σ`
  of `x:0` (0 and 2.92) and of `y:0` (0.51 and 9.63), once in `preparation` and once at the end with
  `inverse` true.
- `output/svr.pson`, `state`: the 36 support vectors (`instances`, prepared values of `x:0`), their
  `weights` and the `intercept`. Training points inside the ε-tube are no support vectors.
- The maximum of the model is at x = 1.02 with y = 9.85, close to the vertex (1, 10) of the function.

The numbers are those of macOS ARM. On another platform, e.g. Linux, the SVR solver finds slightly
different weights (R² 0.98845 instead of 0.98844), so the regressions run this example as a smoke
test without references.

The example `surrogate.svr` searches for this maximum on the trained model, and
`generator.with-surrogate` computes data with it.

## Try next

- Leave out the preparation step. The SVR then learns on x and y as they are, so ε and σ are in
  their units: `'ε' := 1.0` and `'σ' := 2.9` give a similar model (R² = 0.985).
- Use `'kernel' := linear {};`. The model becomes a line, whose maximum lies at the border of the
  range.
- Raise `'ε'` to 2.0 (two standard deviations of y). Then every training point lies in the ε-tube,
  EvoAl warns that the model is constant, and the model predicts the same value everywhere.
