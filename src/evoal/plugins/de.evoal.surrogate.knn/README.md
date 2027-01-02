# k-nearest-neighbour surrogate models

This plugin provides the surrogate model `knn` of the DL module `de.evoal.surrogate.knn.ml`, the
k-nearest-neighbour regression (Cover 1968, Hastie, Tibshirani and Friedman 2009, eq. (2.8)). The
README of `de.evoal.surrogate.api` describes the training, the preparation steps, the model files
and the use of a model in a search.

```
specify model 'knn' {
    'k' := 5;
    'tie-breaking' := 'stone' {};
}
```

For an input, the model finds the `k` training rows nearest to it and predicts each output as the
unweighted mean of their outputs. kNN has no training: the model keeps the training rows and
searches them at every prediction.

## Ties

Rows are tied when their distances to the input are equal. The rows nearer than the k-th nearest
row always count. The `'tie-breaking'` decides how the rows at the distance of the k-th nearest row
count. Without ties, all rules give the mean of the k nearest rows.

| Rule | Rows that count | Depends on the order of the rows |
|---|---|---|
| `'stone'` | the rows at the k-th distance share the remaining weight equally, so more than k rows may count (Stone 1977, formula (3) of Devroye et al. 1994) | no |
| `'all-tied'` | every row at the k-th distance counts fully, so more than k rows may count (as `class::knn` of R with `use.all = TRUE`, not from the regression literature) | no |
| `'by-indices'` | the tied rows that come first in the training data, exactly k rows (Devroye 1981, Devroye et al. 1994, for one neighbour also Cover 1968, p. 50) | yes |
| `'randomisation'` | the tied rows with the smaller \|Z_i − z\| of uniform numbers drawn at the training, exactly k rows (after Devroye et al. 1994) | not in distribution, but with the same seed another order of the rows gives them other Z_i |

- Two rows are tied when their squared distances a and b differ by at most 1e-12 times the larger
  one, so that the rounding of the distances on a decimal grid does not break a tie.
- Devroye et al. (1994, p. 1373) say that `'by-indices'` has undesirable properties. Their example
  is an input that always has the same value: the first row then has too much influence, which makes
  the estimate very unstable.
- Apart from that, the prediction with `'by-indices'` depends on the order of the training rows,
  which is random after a shuffled resampling.
- Continuous data have ties with probability 0 (Devroye et al. 1994, p. 1374), so the choice of the
  rule matters for data on a grid or with repeated values.
- `'randomisation'` draws the numbers once at the training from the seeded random stream of the run
  and stores them in the model file. Unlike Devroye et al., who draw a new z for every query, the
  model uses one z for all queries, so the rule equals a fixed random order of the tied rows.

## Distance and scaling

The distance is the Euclidean distance on the inputs as the preparation steps give them. The model
has no scaling of its own, so an input with a large range dominates the distance. A squared distance
of a difference of about 1.4e154 or more exceeds the range of a double. The model then computes all
distances of the query from the values scaled by the same power of two, which keeps their order and
their ties, so every tie rule counts exactly its rows for every finite input.

Inputs of different ranges need a preparation step such as `'z-score-normalisation'`. Stone (1977,
pp. 598-599) calls the Euclidean distance most likely inappropriate for inputs in different units
and names the sample standard deviation as a suitable scale. Stone's sample also contains the input
of the prediction. `'z-score-normalisation'` uses the training rows only, with the divisor n. If the
step scales all inputs, the divisor n - 1 would change their scales by the same factor, so the
neighbours would be the same.

```
specify preparation steps [
    step { component 'z-score-normalisation' { 'features' := [data 'x:0', data 'x:1']; } }
]
```

The inputs need the measurement scale `'cardinal'` (`@RequiresScale`), since a distance between
categories has no meaning. The outputs need it as well, since the model averages their values: a
`knn` is a `regression` of `de.evoal.surrogate.ml`.

## Training rows

- **Missing values.** A training row without a value of an input or an output is left out for all
  outputs. If no complete row is left, the training stops with an error.
- **Values that are not finite.** A value of a training row or an input of a prediction that is
  NaN or infinite after the preparation steps is an error that names the model and the feature.
- **Several outputs** are predicted from the same neighbours.
- **k and the number of rows.** If `k` is at least the number of complete training rows, every
  prediction is the mean of all rows and the model is constant. The training warns about it.
- **Goodness of fit on the training data.** Each training row is its own nearest neighbour, so the
  error on the training data is too small. Resampling (`assessing with [...]`, the example
  `training.resampling`) estimates the error on new rows.

## Model files

The model is stored as PSON in the format revision 2. The entries of `state`:

| Entry | Content |
|---|---|
| `k` | the number of neighbours |
| `tie-breaking` | the DL type of the rule |
| `tie-breaking-query`, `tie-breaking-rows` | for `'randomisation'` only: the number z and one number Z_i per training row |
| `training-inputs` | the inputs of the training rows, one row per training row and one column per input |
| `training-outputs` | the outputs of the training rows, one column per output |

- The values are those after the preparation steps. The prediction pipeline of the file applies the
  same steps to an input.
- The columns follow the order of `inputFeatures` and `outputFeatures` of the file. A run keeps
  this order, but a hand-edited order of these lists would silently swap the columns.
- A file needs about (inputs + outputs) × 18 bytes per training row.
- A model file of an older format revision (revision 1, the rows as `object-pair`s) stops with an
  error that asks to train the model again, before its rows are read. A file of revision 2 without
  an entry that it needs, `tie-breaking` included, stops with an error that names the entry.

A model is thread-safe: the training rows do not change after the training, and every prediction
keeps its distances to itself.

## Examples

- `training.knn` trains a kNN model on 1000 rows of the six-dimensional Ackley function and predicts
  at new points.
- `training.resampling` assesses a kNN model by k-fold cross-validation, leave-one-out, the
  bootstrap and block cross-validation.
- `training.given-blocks` assesses a kNN model by holding out each batch that the data names once
  (`'given-blocks'`).

## Literature

The run cites the literature of the DL types it uses (`@Literature`, `credits.bib`):

- Cover, T. M. (1968). Estimation by the Nearest Neighbor Rule. IEEE Transactions on Information
  Theory 14(1), 50–55. https://doi.org/10.1109/TIT.1968.1054098
- Hastie, T., Tibshirani, R., Friedman, J. (2009). The Elements of Statistical Learning, 2nd ed.,
  Springer, section 2.3.2. https://doi.org/10.1007/978-0-387-84858-7
- Stone 1977, Devroye 1981, Devroye et al. 1994 and R's `class` package for the rules of ties.

Further reading:

- Altman, N. S. (1992). An Introduction to Kernel and Nearest-Neighbor Nonparametric Regression. The
  American Statistician 46(3), 175–185. Unlike `knn`, its nearest-neighbour estimator has one input
  and usually takes the same number of neighbours on either side of the point. Section 4 also
  weights the neighbours with a kernel on their ranks. https://doi.org/10.1080/00031305.1992.10475879
- Györfi, L., Kohler, M., Krzyżak, A., Walk, H. (2002). A Distribution-Free Theory of Nonparametric
  Regression, Springer, chapter 6 "k-NN Estimates". https://doi.org/10.1007/0-387-22442-4_6
- Fix, E., Hodges, J. L. (1951), the origin of the nearest-neighbour rule, for discrimination
  between two populations. Reprinted in International Statistical Review 57(3), 1989.
  https://doi.org/10.2307/1403797
