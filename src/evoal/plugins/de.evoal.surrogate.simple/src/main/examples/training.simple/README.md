# Training a line and a polynomial

## What it shows

Two simple models learn the same curved data

    y = 10 − (x − 1)² + noise,  x ∈ [−5, 5],

with normal noise of the standard deviation 1. The model has to fit the shape of the data:

- `'linear-regression'` is the line ŷ = β₀ + β₁ x. It follows the rise on the left, but it has no
  maximum inside the range.
- `'polynomial-regression' { degree := 2; }` is the parabola ŷ = β₀ + β₁ x + β₂ x². It finds the
  maximum near x = 1.

Both are fitted by ordinary least squares. R² compares them: 1 is a perfect model, 0 is as good as
the mean of the data.

## Files

- `surrogate.ddl`: the input `x:0` in [−5, 5], the output `y:0` and the grid index `k` of the
  generator.
- `training-data.generator`: writes the training data `output/training.csv`, 101 points with
  x = −5, −4.9, ..., 5.
- `linear.mll`: the learning task with the model `'linear-regression'`. It writes out the learning use
  case, which EvoAl otherwise derives from the learning task, to show its steps.
- `polynomial.mll`: the same learning task with the model `'polynomial-regression'`. Its use cases are
  derived.

These are two files, because every output of a learning task has one model.

## Run

```sh
./01-run-generator.sh
./02-run-training.sh
```

Repeat a run with its seed, for example `EVOAL_SEED=42 ./01-run-generator.sh`. Only the noise is
random, the training is not.

## What to look at

With the seed 42:

| Model | R² | Coefficients |
|---|---|---|
| line | 0.37 | β₀ = 0.51, β₁ = 2.00 |
| polynomial | 0.99 | β₀ = 8.98, β₁ = 2.00, β₂ = −1.00 |

- `output/linear-gof.json` and `output/polynomial-gof.json`: R² on the training data.
- `output/linear.pson`, `state`: the `slope` β₁ and the `intercept` β₀.
- `output/polynomial.pson`, `state`: the `degree` and the `coefficients` β₀, β₁, β₂. The function
  without the noise is 9 + 2 x − x². The maximum of the model is at x = −β₁ / (2 β₂) = 1.005.

The example `surrogate.simple` searches for this maximum on the trained polynomial.

## Try next

- Train a polynomial of degree 10 and compare its R² on the training data with the one of degree 2.
  It is higher, because the additional powers follow the noise.
- Assess both models on rows that they have not seen, with
  `assessing with ['k-fold-cross-validation' { 'k' := 5; }]` in the learning task (see the example
  `training.resampling`). `polynomial.mll` then needs the import of `'de.evoal.surrogate.pipeline'`, as
  `linear.mll` has it.
