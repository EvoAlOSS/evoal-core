# Training a k-nearest-neighbour model

## What it shows

A kNN model (`'knn'` with `'k' := 5`) learns the six-dimensional Ackley function from 1000
training rows and predicts it at 1000 new points. The model predicts the mean of the outputs of
the five training rows nearest to a point.

- The six inputs of the training data are normally distributed with μ = 0 and σ = 5.12. They all
  have the same distribution, so the Euclidean distance weighs them equally and the example needs
  no preparation step. Inputs of different ranges would need one, such as
  `'z-score-normalisation'` (README of the module).
- The prediction draws six inputs uniformly from [−10.24, 10.24], two standard deviations on each
  side. These are other points than the training points, and the corners of this range lie where
  the training data are sparse.
- The rule for ties is `'by-indices'`. It changes nothing here: the inputs are continuous, so two
  rows lie at the same distance with probability 0 (Devroye et al. 1994, p. 1374).

## Files

- `surrogate.ddl`: the inputs `x:0` to `x:5` and the output `y:0`.
- `training-data.generator`: writes the training data `output/training.csv`, 1000 rows of the
  Ackley function at normally distributed points.
- `training.mll`: the learning task with the model `'knn'`. It writes the model
  `output/knn.pson` with the goodness of fit on the training data.
- `prediction.generator`: predicts `y:0` with `output/knn.pson` at 1000 uniformly distributed
  points and writes them to `output/generated.json`.

## Run

```sh
./01-run-generator.sh
./02-run-training.sh
./03-run-prediction.sh
```

Repeat a run with its seed, for example `EVOAL_SEED=42 ./01-run-generator.sh`. The data and the
points of the prediction are random, the training is not.

## What to look at

With the seed 42:

- `output/knn.pson`, `outputParameters`: on the training data, the RMSE is 1.03 and R² is 0.79.
  These values are too good: the goodness of fit on the training data assesses the rows that the
  model learned from (README of `de.evoal.surrogate.api`), and every training row is its own nearest
  neighbour and counts in its own prediction. The example `training.resampling` shows how resampling
  estimates the error on rows that the model has not seen.
- `output/knn.pson`, `state`: `training-inputs` with 1000 rows of six columns and
  `training-outputs` with 1000 rows of one column, the training data as the model keeps them.
- `output/generated.json`: the predictions lie between 8.9 and 16.6, while the Ackley function
  takes values between 5.9 and 18.5 at these points. A mean of five rows smooths the function. Its
  RMSE against the function is 1.5 at these points (computed from `generated.json` with the formula
  of the Ackley function), 1.2 for the half of the points nearer to the origin and 1.7 for the half
  further out, where the training rows are sparse.

## Try next

- Change `'k'` and compare the RMSE on the training data. With `'k' := 1` it is 0, which shows
  only that every row finds itself.
- Assess the model on rows that it has not seen, with
  `assessing with ['k-fold-cross-validation' { 'k' := 5; }]` in the learning task (see the example
  `training.resampling`).
