# Assessing a surrogate by resampling

## What it shows

A nearest neighbour (`'knn'` with `'k' := 1` and Stone's tie-breaking `'stone' {}`) learns

    y = x (12 − x)

from 41 points x = 1, 1.25, ..., 11. It reproduces every training point, so its goodness of
fit on the training data is perfect (RMSE 0, R² 1) and says nothing about its predictions
between or beyond the training points. A point halfway between two training points has both
as nearest neighbours, and Stone's tie-breaking predicts the mean of both (Stone 1977,
https://doi.org/10.1214/aos/1176343886), independent of the order of the rows.

The learning task states four resampling schemes (`assessing with [...]`). Each scheme learns
on parts of the training data and assesses the rows it held out; EvoAl derives the
`resampling` use case for them, and the final model is the same as without them:

- `'k-fold-cross-validation' { 'k' := 5; }`: five folds of shuffled rows, each held out once
  (Geisser 1975, https://doi.org/10.1080/01621459.1975.10479865, and Arlot and Celisse 2010,
  https://doi.org/10.1214/09-SS054).
- `'leave-one-out-cross-validation' {}`: each row held out once (Stone 1974,
  https://doi.org/10.1111/j.2517-6161.1974.tb00994.x).
- `'bootstrap' { 'repetitions' := 50; }`: 50 times 41 rows drawn with replacement, assessed on
  the rows not drawn (Efron 1979, https://doi.org/10.1214/aos/1176344552, and Efron 1983,
  https://doi.org/10.1080/01621459.1983.10477973).
- `'block-cross-validation' { blocks := 'grid-blocks' { intervals := 4; }; }`: the range of
  x is cut into four intervals, each held out once, so the surrogate predicts a quarter of the
  range it never saw (Roberts et al. 2017, https://doi.org/10.1111/ecog.02881).

The splits use random streams of the seed (`EVOAL_SEED`), so a run with the same seed gives
the same values.

## Files

- `surrogate.ddl`: the input `x:0`, the output `y:0` and the grid index `k`.
- `training-data.generator`: writes the training data `output/training.csv`.
- `training.mll`: the learning task with the resampling schemes and the model `'knn'`.

## Run

```sh
./01-run-generator.sh
./02-run-training.sh
```

## What to look at

`output/gof.json` holds, per measure, the value on the training data and one entry per scheme
with the mean, the standard deviation and the values of its parts, and the pooled value: the
measure on the held-out rows of all parts together, each predicted by its part's model. With
seed 42:

| Data set                         | RMSE mean | RMSE standard deviation | RMSE pooled | R² mean | R² pooled |
|----------------------------------|----------:|------------------------:|------------:|--------:|----------:|
| training                         |      0    |                         |             |    1    |           |
| k-fold cross-validation          |      0.84 |                    0.48 |        0.95 |    0.98 |      0.99 |
| leave-one-out cross-validation   |      0.18 |                    0.52 |        0.54 |         |     0.995 |
| bootstrap                        |      1.43 |                    0.61 |        1.55 |    0.96 |      0.96 |
| block cross-validation           |      6.80 |                    4.94 |        8.13 |   −1.78 |     −0.08 |

`rrse` compares the error of the surrogate with the error of predicting a mean, with the mean of the
assessed values (`'reference-mean.assessment'`) or with the mean of the rows that the model of a part
learned from (`'reference-mean.training'`, as in Witten, Frank and Hall 2011,
https://doi.org/10.1016/B978-0-12-374856-0.00005-5, and in Weka). `output/gof.json` holds them as
`de.evoal.surrogate.ml.rrse(assessment)` and `de.evoal.surrogate.ml.rrse(training)`:

| Data set                         | assessment mean | assessment pooled | training mean | training pooled |
|----------------------------------|----------------:|------------------:|--------------:|----------------:|
| training                         |               0 |                   |             0 |                 |
| k-fold cross-validation          |            0.11 |              0.12 |          0.10 |            0.12 |
| leave-one-out cross-validation   |                 |             0.069 |         0.031 |           0.068 |
| bootstrap                        |            0.19 |              0.20 |          0.17 |            0.19 |
| block cross-validation           |            1.65 |              1.04 |          0.68 |            0.84 |

- The resampled errors estimate the error between the training points; the bootstrap error is
  larger because a bootstrap sample contains only about 63 % of the points.
- Leave-one-out holds out one point, whose two neighbours are tied. Their mean misses
  y = x (12 − x) by 0.25² = 0.0625 at every inner point. The two end points have one neighbour
  only and miss by 2.4375. With `'by-indices' {}`, the left neighbour, which comes first in
  the training data, would always win.
- The block error is the extrapolation error: the outer blocks are predicted by the nearest
  point of the neighbouring block.
- The mean over parts and the pooled value differ when the parts are small. The R² of a block
  compares with the mean of that block, whose values vary little, so the mean R² of the blocks
  is far below 0; the pooled R² compares all predictions with the mean of all rows and is
  close to 0: the extrapolated blocks are predicted about as well as by the overall mean. The
  pooled RMSE is the root of the mean squared error of all predictions, which weights the
  large errors of the outer blocks more than the mean of the four block RMSEs does.
- Leave-one-out has no R² per part: on a single held-out row R² is undefined, and the log warns
  once. Its pooled R² (also called Q²) uses all 41 cross-validated predictions, and its pooled
  RMSE is √(PRESS / n) with the prediction sum of squares PRESS (Allen 1974,
  https://doi.org/10.1080/00401706.1974.10489157) of the n = 41 rows.
- `rrse` with `'reference-mean.assessment'` is √(1 − R²) on every data set. With
  `'reference-mean.training'` it is at most that on every part, because the held-out rows are
  further from the mean of the training rows than from their own mean. A single held-out row of
  leave-one-out has a value then, and the pooled value is 40/41 of the one with the mean of the
  assessed values. The values of a block lie far from the mean of the other blocks, so a block
  has a much smaller value with that mean than with its own (0.68 against 1.65 on average).
- `output/model.pson` stores the same values with each output feature.
