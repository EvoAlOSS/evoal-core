# Simple surrogate models

This plugin provides the simple surrogate models of the DL module `de.evoal.surrogate.simple.ml`. The
README of `de.evoal.surrogate.api` describes the training, the preparation steps, the model files
and the use of a model in a search.

| DL type | Prediction | Inputs and outputs |
|---|---|---|
| `identity` | the i-th output is the i-th input | as many outputs as inputs, with the same types |
| `'linear-regression'` | ŷ = β₀ + β₁·x | one input, one output |
| `'polynomial-regression'` | ŷ = β₀ + β₁·x + … + β_d·x^d with the `degree` d | one input, one output |

`identity` learns nothing. It is a baseline and a test double for prediction pipelines.

## The regressions

`'linear-regression'` and `'polynomial-regression'` extend the abstract type `'simple-regression'`.
"Simple" counts the inputs, not the shape of the curve. Both use ordinary least squares: the
coefficients minimise the sum of the squared errors on the training rows.

```
specify model 'polynomial-regression' { degree := 2; }
```

- **One input and one output.** `evoal-lang` and the editor report a learning task, a part of a
  `'multi-model'` or a written-out `'model-learner'` step that names its own features with more.
  They count the features of all `'model-learner'` steps together, so two such steps with one input
  each are reported as well. For several outputs, use a `'multi-model'` with a part per output.
- **Different values of the input.** The line needs at least two, the polynomial at least d + 1.
  With fewer, infinitely many polynomials fit equally well, and the training stops with an error.
  This also holds for every part of a resampling scheme.
- **Missing values.** An input or an output without a value, or with one that is not a finite
  number, is an error in the training, and so is such an input in a prediction. The rows of a data
  file are not affected: `'training-data-loader'` leaves out an incomplete row with a warning.
- **The degree** has no upper limit. A large degree follows the noise of the data and can oscillate
  between the points: for a sine on [-5, 5], the error between the points was 2e-11 with 100 random
  points and the degree 20, but 0.03 with 31 random points and the degree 30.

## Inputs far from 0

The models use the input as the preparation steps give it, without a standardisation of their own.
The powers of an input that is far from 0 compared with its range are almost linearly dependent, so
a polynomial loses digits **without a message**. The preparation step `'z-score-normalisation'`
avoids it:

```
specify preparation steps [
    step { component 'z-score-normalisation' { 'features' := [data 'x:0']; } }
]
```

The model stays the same polynomial, only the rounding changes. The largest error of the prediction
for 100 points without noise on a polynomial with values of about 1:

| Inputs | Degree | Without the step | With the step |
|---|---|---|---|
| [-5, 5] | 8 | 3e-15 | 4e-15 |
| [100, 110] | 3 | 3e-11 | 7e-16 |
| [100, 110] | 8 | 4e-4 | 5e-15 |
| [1000, 1010] | 5 | 5e-3 | 2e-15 |

If the calculation finds the powers linearly dependent, the training stops with an error that
recommends the step. If a coefficient is not a finite number, because the values of the input or of
the output are too large or those of the input too close together, the error names both features.

## Model files

The models are stored as PSON. The entries of `state`:

| DL type | Entries |
|---|---|
| `identity` | none |
| `'linear-regression'` | `slope` (β₁) and `intercept` (β₀) |
| `'polynomial-regression'` | `degree` (d) and `coefficients` (β₀, …, β_d) |

The coefficients belong to the input as the model gets it. With `'z-score-normalisation'` this is the
normalised input, and the prediction pipeline of the file stores the mean and the standard deviation.

## Examples

- `training.simple` trains a line and a polynomial of degree 2 on the same curved data and compares
  their R².
- `surrogate.simple` searches for the maximum of this polynomial.
