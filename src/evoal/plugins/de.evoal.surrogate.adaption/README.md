# Surrogate adaptions

A search on a surrogate model only sees predictions, and where the model has seen no training data a
prediction is unreliable. This plugin provides fitness steps that adapt the fitness of a prediction
by how reliable it is, and the information calculators that store what the steps need with the
model at the training. The README of `de.evoal.surrogate.api` describes the training, the model
files and the use of a model in a search.

- `'surrogate-adaption'` (`de.evoal.surrogate.adaption.optimisation`) is the abstract base type of
  both adaptions. Its DL comment describes how a step finds the surrogate and which goals it adapts.
- `'prediction-interval'` (`de.evoal.surrogate.adaption.interval.optimisation`) adapts by the width
  of the prediction interval of the surrogate.
- `'predictive-error'` (`de.evoal.surrogate.adaption.interval.ml`) stores the data of the interval of
  an `'epsilon-svr'` at the training.
- `'kernel-density'` and `'gaussian-density'` (`de.evoal.surrogate.adaption.density.optimisation`)
  adapt by the probability of the candidate under the density of the training data.
- `'kernel-density-estimation'` and `'gaussian-density-estimation'`
  (`de.evoal.surrogate.adaption.density.ml`) store the density of every input and output at the
  training.

The training stores the information in `specify gof`:

```
specify gof begin
    'kernel-density-estimation'(0.05);
    'predictive-error'();
end
```

The search names the steps in its `'fitness-pipeline'`. They run in this order, each on the
result of the previous one:

```
'fitness-pipeline' := [
    'prediction-interval' { 'confidence-level' := 0.9; },
    'kernel-density' {
        kind := 'density-kind.target-based';
        exponent := 2.0;
        'root-exponent' := 1.0;
    }
];
```

## The surrogate and the goals

- **The surrogate.** A step finds the surrogate as the optimisation function of the run or as the
  function of a `'problem-function'`. A `'noisy-function'` or a `'mixed-function'` on the way to
  the surrogate is not supported yet: the value of a noisy function is no prediction of the model,
  and a part of a mixed function may predict outputs that another part delivers. Such a function
  and an optimisation function that reaches no surrogate are rejected before the run.
- **The goals.** A step adapts the goals of the fitness that are outputs of the surrogate. An
  output that is no goal does not matter, and the other components of the fitness stay unchanged.
  A model without the information that one of these goals needs stops the run at its start, with
  a message that names the goal. Without an adapted goal a step reads none of the information
  stored with the model. `'prediction-interval'` still checks that the surrogate predicts an
  interval, provides a predictive standard deviation or is an SVR.
- **Target goals.** For a target goal the step adapts the distance of the prediction from the
  target, the value that both papers adapt (Plump et al. 2021 and 2022). `'prediction-interval'`
  accepts only the distance `'distance'`, which has the unit of the output like the width of the
  interval. `'squared-distance'` and `'relative-distance'` are rejected before the run. The density
  adaptions accept every distance.
- **Minimise and maximise goals.** The step converts the fitness into the value of the objective,
  adapts it and converts the result back. This is EvoAl's extension beyond the papers and has its
  limits: for `maximise` the effect of an adaption is inverted, `'prediction-interval'` loses the
  sign of a negative value, and the value +∞ of a density adaption becomes the best fitness.
  `evoal-lang` warns at a density adaption that adapts a maximise goal, until #288 revises the
  formula.
- **Chains.** Each step adapts the result of the previous one. A density adaption keeps an
  infinite value of the previous step as it is, so a chain gives no NaN where p = 0. The steps
  must run before `'scaling'`, `'constraint-penalty'` and a scalarisation, which change the units
  of the objectives.
- **Checks before the run.** `evoal-lang` checks the surrogate, the distances of the target goals
  and the order of the steps in the editor and before every run, with the messages of the run
  (`checks/types/surrogate-adaption.ts` and `checks/fitness-component-checks.ts` of
  `src/languages-ts`), also for a step in a constant, at the reference to the constant. After an
  `'objective-selection'` it judges only the goal of its objective. It reports nothing where only
  the run can decide, e.g. for a function whose type links to nothing, for a function of a plugin,
  whose class may wrap the surrogate, or for the goals of a step after a step of a plugin, which
  can change them. The run checks these cases at its start. Whether the model file has the
  information that a goal needs is known only to the run.

## `'prediction-interval'`

The step adapts a value v by the width of the prediction interval of the surrogate at the
candidate: `2 · v² / width`. For a target goal with `'distance'`, v is the distance |ŷ − t| of the
prediction from the target and the step is eq. (24) of Plump et al. (2021, p. 131),
|ŷ − t| / (width / 2) · |ŷ − t|. A value 0 gives 0 whatever the width, the limit of the formula,
and the width 0 gives +∞ for another value.

The interval comes from the surrogate, in this order:

1. A model that predicts its own interval (`'gradient-boosting'`) gives it for every output, with
   the coverage of the model.
2. Otherwise, a model with a predictive standard deviation σ (`'gaussian-process'`) gives
   ŷ ± z · σ for every output.
3. Otherwise, an `'epsilon-svr'` gives the approximate prediction interval of De Brabanter et al.
   (2011, eq. 16) from the data that `'predictive-error'` stored at the training (next section).

The quantile is z = Φ⁻¹((1 + `'confidence-level'`) / 2) of the standard normal distribution.
`'confidence-level'` lies strictly between 0 and 1 and is 0.95 by default, the α = 0.05 of
De Brabanter et al. (2011, Algorithm 2, p. 114). A model with its own interval ignores it. Before
EvoAl 2027.4.0 `'prediction-interval' {}` gave a two-sided 90 % interval with z = Φ⁻¹(0.95) ≈
1.645. The default 0.95 gives wider intervals, and `'confidence-level' := 0.9` keeps the former
width.

The model predicts at the candidate as its preparation steps leave it, so the step maps the
interval back into the unit of the output: the bounds of a model's own interval through the steps
after the prediction (exact for every monotone step), σ with the slope of these steps at the
prediction (exact for affine steps).

## The interval of an SVR

`'predictive-error'` stores the data of the approximate prediction interval of De Brabanter et al.
(2011) for least-squares SVR (LS-SVR), which Plump et al. (2021) use for an SVR surrogate. Its width
at a candidate x is `2 · z · √(σ̂²(x) + Σ_i L_i(x)² σ̂²(x_i))`:

- The smoother vector is L(x) = Ω(x) · W + o (De Brabanter et al. eq. 7, p. 112), with the kernel
  values Ω(x) between the candidate and the training inputs, both as the preparation steps leave
  them. W = Z⁻¹ − Z⁻¹JZ⁻¹/c and o = 1ᵀZ⁻¹/c come from the regularised kernel matrix Z = Ω + I/C
  with c = 1ᵀZ⁻¹1.
- The noise variance is σ̂²(x) = Σ_l L_l(x) ε̂_l² / (1 + Σ_l L_l(x) δ_l) (eq. 10, p. 112, with L as
  its smoother S), with the residuals ε̂ of the SVR and δ = diag(LLᵀ − L − Lᵀ) of the smoother matrix
  on the training inputs (Appendix III, pp. 118-119).
- The variance of the estimator is Σ_i L_i(x)² σ̂²(x_i) (eq. 11, p. 112) with the noise variances at
  the training inputs.

As Plump et al. (2021, eq. 4 and 8, p. 128), the training uses the soft margin C of the
`'epsilon-svr'` as the regularisation γ of the LS-SVR. C is chosen for the scale of the prepared
output, so the transfer fits best for an SVR trained on a standardised output, e.g. after a
`'z-score-normalisation'`. The residuals are those of the `'epsilon-svr'`, in the unit of the
output. The kernel matrix has to be positive definite, which every positive semi-definite kernel
gives: a singular Z stops the training with a message that names the kernel.

`'predictive-error'` needs an `'epsilon-svr'` as the model that the last `'model-learner'` before it
learned: the `'model'` of the step, or the model of `specify model` if the step leaves it out. Another
model and a `'multi-model'` with an SVR part are an error in the editor and in the run. The
calculation runs only while the training rows are assessed, at the learning, not at the testing or in
`'resample'`, and the editor judges only these calculations. Where only the run knows the model, for
example in a loop, the editor reports nothing.

Where EvoAl differs from the papers:

- **The variance of the estimator** follows De Brabanter et al. eq. (11). Plump et al. (2021, eq. 15,
  p. 129, and Alg. 2, p. 131) square the noise variance σ̂²(x_i) once more, which EvoAl reads as a
  slip in the notation and does not follow.
- **The smoother of the noise variance.** Eq. (10) of De Brabanter et al. (Theorem 3, p. 112) smooths
  the squared residuals with a smoother S of its own, which only has to preserve constant vectors.
  EvoAl takes the smoother L of the SVR as S, whose weights sum to 1 (Lemma 1, p. 112).
- **The noise variance.** The numerator of eq. (10) is clipped at 0, as LS-SVMlab does. A
  denominator that is not positive stops the training or the search.
- **No bias.** Both papers centre the interval on the prediction corrected by a bias estimated from
  fitted values (De Brabanter et al. eq. 9, Plump et al. eq. 13). The step uses only the width, so
  EvoAl computes no bias.
- **The precomputation** of W and o at the training follows Alg. 1 and 2 of Plump et al. (2021,
  p. 131), where they are called IM and IV. W has n × n numbers for n training rows, so the model
  file grows with n². The width is computed in plain Java.

**The coverage for an ε-SVR is unknown.** De Brabanter et al. derive the interval for LS-SVR, a
linear smoother, and an ε-SVR is none. Plump et al. (2021) apply it to an ε-SVR with γ = C without
a derivation. Methods made for an ε-SVR are the residuals of a cross-validation with a Laplace model
(Lin and Weng 2004, used by LIBSVM), error bars from a Bayesian view of SVR (Gao et al. 2002, Chu,
Keerthi and Ong 2004) and conformal prediction, which #360 brings.

## The density adaptions

A density adaption adapts a value v by the probability p of the candidate under the density of the
training data: `v · p^r + (1 − p) / p^e` with `r = 'root-exponent'` and `e = exponent`. Both
exponents have no default.

The probability of a feature at a value x is p = min(pdf(x) · (max − min), 1), with the density pdf
of the feature and the range of its training values, as in Plump et al. (2022, p. 6). It is the
ratio of the density to the uniform density over the range, so it does not depend on the unit of
the feature. `kind` decides which features the probability of a candidate uses:

- `'source-based'`: the geometric mean of the probabilities of all inputs at the candidate, in the
  order of the model's inputs.
- `'target-based'`: the probability of the output of the adapted goal at the prediction of the
  surrogate, also when the step follows another adaption.
- `both`: the product of both.

The step reads the densities of the features its kind uses: all inputs, the outputs that are
adapted goals, or both. A target-based step needs no density of an output that is no goal, and a
step without an adapted goal reads no density, not even those of the inputs. The probability has
two limits:

- Far from the training data p is 0. The normal density of `'gaussian-density'` underflows to 0.
  The kernel density of `'kernel-density'` is exactly 0 from five bandwidths away from every
  training value, since Smile sums only the training values within x ± 5h. With positive
  exponents the adapted value is then +∞, the limit of the formula. For `'kernel-density'` this
  is a hard wall: at five bandwidths the value jumps from a large finite value to +∞. With
  `exponent` 0 the penalty (1 − p) / p^e is 1 where p = 0, and with a negative `exponent` it is
  0. With a negative `'root-exponent'` a value 0 gives NaN, and so does a negative value with a
  positive `exponent`. An infinite value of the previous step of a chain stays as it is.
- A feature whose training values are all the same has the range 0 and p = 0 everywhere. If the
  kind uses it, the run stops at its start with a message that names the feature, the model and
  the kind.

The two steps differ in the density:

- `'kernel-density'` uses the kernel density estimate of `'kernel-density-estimation'(h)` with a
  Gaussian kernel of standard deviation h, in the unit of each feature:
  f(x) = 1/n · Σ φ_h(x − x_i). Smile sums only the training values within x ± 5h.
- `'gaussian-density'` uses the normal distribution of `'gaussian-density-estimation'()` with the
  sample mean μ and the sample standard deviation σ (denominator n − 1) of the training values.

Both estimations need at least two complete training rows and leave out a row with a missing
value for all features. They describe the rows after `validation` (example
`surrogate.adaption-validation`).

Where EvoAl differs from Plump et al. (2022):

- **The formula** is eq. (5) of Plump et al. (2022, p. 4), f̂ · √(p^r) + (1 − p) / p^s with s > r > 1,
  except that the value is weighted with p^r instead of √(p^r). Eq. (4) on the same page is the case
  f̂ · √p + (1 − p) / p². EvoAl does not check s > r > 1. Which form is meant is #288's.
- **The probability.** Plump et al. write p = min(P(window) · (max Y − min Y) / (2ε), 1) with the
  probability of a window of width 2ε around the prediction, which is about pdf · range for a small
  window. They give no bandwidth.
- **p = 0** is not floored: the formula gives its limit, +∞ for positive exponents.
- **EvoAl's extensions:** `'source-based'`, `both`, `'gaussian-density'`, minimise and maximise goals
  and chains. Plump et al. adapt the distance of the prediction from a target with the density of
  the training outputs at the prediction, which is `'target-based'` on a target goal.

## Information in the model file

The calculators store their information as parameters of a feature (`inputParameters` and
`outputParameters` of a PSON file).

`'predictive-error'` stores, under the output of the SVR, the keys of the namespace
`de.evoal.surrogate.adaption.interval`. The keys keep their names from before the names of the
papers were used, so a key may differ from the symbol:

| Key | Symbol | Content |
|---|---|---|
| `prediction-error-training` | x_i | the prepared training inputs, one row per training row |
| `prediction-error-epsilon` | ε̂_i = y_i − ŷ_i | the residuals of the SVR, in the unit of the output |
| `prediction-error-delta` | δ = diag(LLᵀ − L − Lᵀ) | one value per training row |
| `prediction-error-sigma` | σ̂²(x_i) | the noise variances at the training rows (eq. 10) |
| `prediction-error-isv` | o = 1ᵀZ⁻¹/c | the smoother offset, 1 × n (IV of Plump et al. 2021) |
| `prediction-error-ism` | W = Z⁻¹ − Z⁻¹JZ⁻¹/c | the smoother weights, n × n (IM of Plump et al. 2021) |

The epsilon of `prediction-error-epsilon` is the residual of De Brabanter et al., not the ε of the
SVR. `prediction-error-sigma` says sigma, but its values are variances.

`prediction-error-calculated` is no longer written, and an EvoAl version that still needs it fails
on a model file written now. The names smoother weights and smoother offset are not from the papers.

The density estimations store, under every input and output:

- `'kernel-density-estimation'`: `density-bandwidth` (h) and `density-training` (the training values,
  whose range the step uses).
- `'gaussian-density-estimation'`: `density-mu` (μ), `density-sigma` (σ), and `density-minimum` and
  `density-maximum` (the range of the training values).

A model file of `'gaussian-density-estimation'` without `density-minimum` and `density-maximum` was
written before EvoAl 2027.4.0. `'gaussian-density'` stops on it and asks to train the model again.

## Native code

- `'predictive-error'` inverts the regularised kernel matrix and multiplies matrices with native
  BLAS and LAPACK at the training. The reproducibility protocol of the run says so.
- `'prediction-interval'` computes the width of an SVR in plain Java. The σ of a Gaussian process
  uses LAPACK, and the step then reports the native libraries in the description of the run.
- The density adaptions are plain Java.

The plugin has no JVM options of its own. The native access of Smile comes with the `JVM_OPTS` of
surrogate.smile.

## Names

`'surrogate-adaption'`, `'prediction-interval'`, `'predictive-error'`, `'kernel-density'`,
`'gaussian-density'`, `'density-kind'` and its literals, `exponent` and `'root-exponent'` (the s and r
of Plump et al. 2022) are EvoAl's names, not names of the papers. The papers have no name for the
common base of the two adaptions. `'confidence-level'` is the 1 − α of De Brabanter et al., named as
in `'correlation-estimation'`.

## Examples

- `surrogate.adaption-training` trains an SVR on the Forrester function with a gap around its
  minimum and stores both densities and the data of the interval. Its `output/model.pson` is the
  `model.pson` of `surrogate.adaption-search`.
- `surrogate.adaption-search` runs a hill climber on this SVR without adaption and with
  `'prediction-interval'`. Its README explains the results: without adaption the search walks into
  the gap, with the adaption it stays at its start, since the formula prefers predictions close to
  0 and wide intervals.
- `surrogate.adaption-validation` trains a linear regression on the rows that a `validation`
  pipeline keeps and shows that the Gaussian density describes exactly these rows.

## Regressions

The regressions in `src/test/regressions` run a hill climber on a surrogate with one input and
compare the run with `expected/`. The first four take the surrogate as the optimisation function
and adapt a minimised or maximised prediction.

- `hill-climbing-prediction-interval`: the interval of an SVR, on the nearly constant SVR of the
  former example, with `'confidence-level' := 0.9` on a minimised prediction. The prediction is
  constant, so the search walks away from the training data, from 1.0 to 3.0, where the interval
  widens.
- `hill-climbing-prediction-interval-gaussian-process`: the interval from σ of the Gaussian process
  of `training.gaussianprocess`, with `'confidence-level' := 0.9`, the slope of the steps after the
  prediction and the report of the native libraries. The search starts in the gap of the training
  data at 0.75 and stops at 0.85, where the prediction is closer to 0.
- `hill-climbing-prediction-interval-gradient-boosting`: the interval that the gradient boosting of
  `training.gradient-boosting` predicts with the coverage 0.9, mapped back through a
  `'z-score-normalisation'` of the output. `'confidence-level'` has no effect. The search moves
  from 0.5 to 0.45.
- `hill-climbing-density`: `'kernel-density'` with the kind `both`, r = 1 and e = 2 on the maximised
  prediction of the nearly constant SVR, with the probability of Plump et al. (2022) on the input and
  the prediction. The search moves from 1.0 to 0.8 and stays there. `evoal-lang` warns at the step,
  since the goal is maximised, and the run goes on.
- `hill-climbing-target-based-density`: the use case of Plump et al. (2022), a target goal
  `towards -6.0 with distance {}` adapted by `'kernel-density'` with the kind `'target-based'`, r = 1
  and e = 2. The surrogate is the SVR of `surrogate.adaption-search` in the problem
  (`map with 'surrogate' { ... }`), which the step finds through `'problem-function' {}`. The search
  starts at 0.6 and stops at 0.70, next to the gap of the training data. At 0.72 the prediction
  −4.45 lies below the training outputs, p drops below 1 and the adapted distance is 2.65 instead
  of 1.55, and from 0.74 on p is 0 and the distance +∞. Without adaption the search walks on to
  0.78.

The tolerances in `regression.properties` cover the last digits of `java.lang.Math.exp` in the
Gaussian kernel and of the native libraries of the Gaussian process.

## Open issues

- #288 revises the formulas of both steps: their direction and shape, `'root-exponent'`, the
  bandwidth, the bounds of the exponents, the limits of minimise and maximise, and the models of
  `hill-climbing-prediction-interval` and `hill-climbing-density`.
- #360 replaces the interval of an SVR by conformal prediction intervals.
- #361 measures the coverage of several outputs. The densities are marginal per feature and ignore
  correlations.

## Literature

The run cites the literature of the DL types it uses (`@Literature`, `credits.bib`):

- Plump, C., Berger, B. J., Drechsler, R. (2021). Improving Evolutionary Algorithms by Enhancing an
  Approximative Fitness Function through Prediction Intervals. 2021 IEEE Congress on Evolutionary
  Computation (CEC), 127–135. https://doi.org/10.1109/CEC45853.2021.9504722 (`'prediction-interval'`,
  `'predictive-error'`)
- Plump, C., Berger, B. J., Drechsler, R. (2022). Using density of training data to improve
  evolutionary algorithms with approximative fitness functions. 2022 IEEE Congress on Evolutionary
  Computation (CEC), 1–10. https://doi.org/10.1109/CEC55065.2022.9870352 (the density adaptions)
- De Brabanter, K., De Brabanter, J., Suykens, J. A. K., De Moor, B. (2011). Approximate Confidence
  and Prediction Intervals for Least Squares Support Vector Regression. IEEE Transactions on Neural
  Networks 22(1), 110–120. https://doi.org/10.1109/TNN.2010.2087769 (`'predictive-error'`,
  `'prediction-interval'`)
- Rosenblatt, M. (1956). Remarks on Some Nonparametric Estimates of a Density Function. The Annals
  of Mathematical Statistics 27(3), 832–837. https://doi.org/10.1214/aoms/1177728190 and Parzen, E.
  (1962). On Estimation of a Probability Density Function and Mode. The Annals of Mathematical
  Statistics 33(3), 1065–1076. https://doi.org/10.1214/aoms/1177704472 (`'kernel-density-estimation'`)

Methods for the interval of an ε-SVR, not used by EvoAl:

- Lin, C.-J., Weng, R. C. (2004). Simple Probabilistic Predictions for Support Vector Regression.
  Technical report, National Taiwan University.
  https://www.csie.ntu.edu.tw/~cjlin/papers/svrprob.pdf
- Gao, J. B., Gunn, S. R., Harris, C. J., Brown, M. (2002). A Probabilistic Framework for SVM
  Regression and Error Bar Estimation. Machine Learning 46(1–3), 71–89.
  https://doi.org/10.1023/A:1012494009640
- Chu, W., Keerthi, S. S., Ong, C. J. (2004). Bayesian Support Vector Regression Using a Unified
  Loss Function. IEEE Transactions on Neural Networks 15(1), 29–44.
  https://doi.org/10.1109/TNN.2003.820830
