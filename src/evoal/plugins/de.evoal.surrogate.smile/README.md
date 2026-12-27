# Smile surrogate models

This plugin provides the surrogate models of the DL module `de.evoal.surrogate.smile.ml`, which
build on the machine learning library Smile. The README of `de.evoal.surrogate.api` describes the
training, the preparation steps, the model files and the use of a model in a search.

| DL type | Model | Inputs and outputs |
|---|---|---|
| `'epsilon-svr'` | ε support vector regression with a kernel (Smola and Schölkopf 2004) | cardinal inputs, one cardinal output |
| `'gaussian-process'` | Gaussian process regression (kriging) with a kernel and a predictive standard deviation (Rasmussen and Williams 2006) | cardinal inputs, one cardinal output |
| `'gradient-boosting'` | gradient boosting with regression trees and a prediction interval from quantile regression (Friedman 2001) | ordinal inputs, one cardinal output |

For several outputs, use a `'multi-model'` with a part per output.

## Prepare the data

The models learn on the data as the preparation steps leave them. None of them standardises the
inputs or the output itself, so every setting is in the unit of the prepared data:

- the ε of the SVR in the unit of the prepared output, its soft margin C against the errors in
  that unit,
- the length scale σ of a kernel in the unit of the prepared inputs,
- the noise of the Gaussian process as a share of the variance of the prepared output.

`'z-score-normalisation'` of the inputs and the output gives these settings the same meaning for
every data set and is the usual choice:

```
specify preparation steps [
    step { component 'z-score-normalisation' { 'features' := [data 'x:0', data 'y:0']; } }
]
```

The model file undoes the step of the output after the prediction, so the model predicts in the
unit of the output. Hsu, Chang and Lin (A Practical Guide to Support Vector Classification) give the
same advice for support vector machines: scale the data linearly before the training, as a step of
its own, and with the same parameters for training and prediction.

What the step changes, measured on the data of the example `training.preparation`, whose output is
about 20000:

| Output | C | Test RMSE |
|---|---|---|
| raw | 10 | 397 |
| raw | 1e5 | 1.03 |
| z-scored | 10 | 21.2 |

Without the step, C must suit the unit of the output, and the solver of the SVR (SMO) becomes much
slower with a large output and a large C.

The step divides by n. The old standardisation of the SVR (EvoAl's own) and the attribute
`'normalize'` of the Gaussian process (Smile's) divided by n − 1. For few rows the settings
therefore differ slightly from those of an old model: the same SVR needs ε, C and σ larger by
√(n / (n − 1)), 4.9 % for 11 rows and 0.5 % for 100.

### What the Gaussian process needs of the output

The prior of a Gaussian process has the mean 0 and, with a stationary kernel (Gaussian, Laplacian,
Matérn, Pearson), the variance 1 (Rasmussen and Williams 2006, eqs. 2.31 and 5.1). The output
should therefore be centred at 0 with a spread of about 1, e.g. by a `'z-score-normalisation'`.
Otherwise its predictions are pulled towards 0 away from the training data. A constant output is
no problem: the step only shifts it, and the process predicts the constant.

## Kernels

The SVR and the Gaussian process take a kernel k(u, v), which compares two prepared inputs.
`ml.dl` gives the formula and the source of each.

| Kernel | Formula | Parameters |
|---|---|---|
| `linear` | uᵀv | none |
| `polynomial` | (γ uᵀv + λ)^d | `'degree'` d, `'scale'` γ > 0, `'offset'` λ ≥ 0 |
| `'gaussian'` | exp(−‖u − v‖² / (2σ²)) | `'σ'` |
| `'matérn'` | Rasmussen and Williams 2006, eq. 4.17 | `'σ'`, `'ν'` 0.5, 1.5 or 2.5 |
| `laplacian` | exp(−‖u − v‖ / σ), the Matérn kernel with ν = 1/2 | `'σ'` |
| `'hyperbolic-tangent'` | tanh(γ uᵀv + λ), the sigmoid kernel | `'scale'` γ, `'offset'` λ |
| `pearson` | Üstün, Melssen and Buydens 2006 | `'σ'`, `'ω'` |
| `hellinger` | Σᵢ √(uᵢ vᵢ) | none, non-negative inputs |
| `sum` | k₁ + k₂ | `'kernel-1'`, `'kernel-2'` |
| `product` | k₁ · k₂ | `'kernel-1'`, `'kernel-2'` |

- **The hyperbolic tangent kernel** is not positive semi-definite for every γ and λ (Burges 1998).
  For an SVM, Lin and Lin (2003) find γ > 0 and λ < 0 the most suitable parameters. A Gaussian
  process needs a positive definite kernel, and the kernel is positive definite only if γ ≥ 0 and
  λ ≥ 0 (Burges 1999, cited by Lin and Lin 2003), so `evoal-lang` warns about a negative offset
  inside a Gaussian process.
- **The Hellinger kernel** needs non-negative prepared inputs. The training stops if a prepared
  training input is negative, and a prediction at a negative prepared input ends the run with an
  error that names the input. A search must keep the prepared inputs non-negative, through the bounds
  of its search space and the preparation steps. `'z-score-normalisation'` makes inputs negative,
  `'min-max-normalisation'` to [0, 1] keeps them non-negative.
- **A kernel matrix that is not positive definite** stops the training of a Gaussian process with an
  error that names the kernel and the noise. Raise `'noise'` or choose a positive definite kernel.

## What the Gaussian process fits

With `'iterations'` > 0 the Gaussian process fits the hyperparameters of its kernel and the noise by
maximising the log marginal likelihood of the training data (Rasmussen and Williams 2006, section
5.4.1). Smile runs L-BFGS-B with 5 corrections (Byrd et al. 1995). `'tolerance'` is its gradient
tolerance, and `'iterations'` 0 switches the fit off.

| Kernel | Fitted, with its bounds |
|---|---|
| `'gaussian'`, `laplacian`, `'matérn'`, `pearson` | σ in [1e-5, 1e5] |
| `polynomial`, `'hyperbolic-tangent'` | `'scale'` in [0.01, 100], `'offset'` in [1e-5, 1e5] |
| `linear`, `hellinger` | nothing |
| `sum`, `product` | the parameters of both kernels |
| every kernel | the noise in [1e-10, 1e5] |

ν, ω and the degree stay as configured. The configured values are the starting point. A starting
value outside the bounds gives a warning of `evoal-lang`, and the fit moves it into them. The result
depends on the start: the fit can stop early at a point of lower likelihood. The example
`training.gaussianprocess` starts with the noise 0.1 for this reason. If the fit fails, the learner
warns and the model keeps the configured kernel and noise. The model file stores the kernel and the
noise that the model uses, and the configured `'iterations'`.

Smile 5.0.1 computes the derivatives of the Matérn, Pearson and polynomial kernels wrongly, and for
the product kernel already its value (the sum instead of the product). EvoAl computes these kernels
itself.

## The interval of the adaption

The adaption step `'prediction-interval'` with `'predictive-error'` (plugin
`de.evoal.surrogate.adaption`) evaluates the kernel of an SVR on the prepared inputs and adds 1/C to
the diagonal of its kernel matrix. As Plump et al. (2021), it uses the soft margin C of the
`'epsilon-svr'` as the regularisation γ of the least-squares SVR of De Brabanter et al. (2011). C is
chosen for the scale of the prepared output, so the transfer fits best for an SVR trained on a
standardised output, e.g. after a `'z-score-normalisation'`. A Gaussian process gives its predictive
standard deviation itself.

## Numbers and threads

The Gaussian process solves its kernel matrix with native BLAS and LAPACK. Their last digits differ
between platforms and CPU types, and the reproducibility protocol of a run says so. JVM options for
the native libraries go into a file `JVM_OPTS` of a plugin folder, which the start scripts read.

All three models predict from several threads. The predictive standard deviation of the Gaussian
process is computed by one thread at a time, since the native libraries gave wrong values when
several threads called them at once.

## Model files

| DL type | File | Entries of `state` → `model` |
|---|---|---|
| `'epsilon-svr'` | PSON, format revision 2 | `parameters` (ε, C, tolerance, kernel), `instances` (the support vectors), `weights`, `intercept` |
| `'gaussian-process'` | PSON | `parameters` (kernel, noise, tolerance, iterations), `regression` (`regressors`, `weights`, `hyperparameters`, `noise`, `mean`, `sd`, `log-marginal-likelihood`) |
| `'gradient-boosting'` | ONNX (`.onnx`) | the outputs y, y.lower and y.upper for the output y |

An SVR model file of format revision 1 (EvoAl before 2027.4.0) standardised its inputs and its output
itself. It is not read any more: train the model again with a `'z-score-normalisation'` of the
inputs and the output.

## Examples

- `training.svr` trains an SVR on noisy data of a parabola, `surrogate.svr` searches for its
  maximum, and `generator.with-surrogate` generates data with the model.
- `training.preparation` trains an SVR after several preparation steps.
- `training.gaussianprocess` trains a Gaussian process on the Forrester function with a gap, and
  `surrogate.gaussianprocess` searches on it.
- `training.gradient-boosting` trains gradient boosting with a prediction interval.
- `training.multi-model` combines a Gaussian process and gradient boosting in a `'multi-model'`.

## Further reading

- Rasmussen and Williams: Gaussian Processes for Machine Learning, MIT Press 2006, chapters 2, 4
  and 5.
- Stein: Interpolation of Spatial Data, Springer 1999, https://doi.org/10.1007/978-1-4612-1494-6,
  for the Matérn kernels.
- Matérn: Spatial Variation, Springer 1986, https://doi.org/10.1007/978-1-4615-7892-5.
- Hsu, Chang and Lin: A Practical Guide to Support Vector Classification,
  https://www.csie.ntu.edu.tw/~cjlin/papers/guide/guide.pdf.
