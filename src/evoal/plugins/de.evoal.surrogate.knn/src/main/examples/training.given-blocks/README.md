# Holding out the blocks that the training data names

## What it shows

A nearest neighbour (`'knn'` with `'k' := 1` and Stone's tie-breaking `'stone' {}`) learns

    y = x (12 − x)

from the 16 rows of `training.csv`, x = 1, 1.5, ..., 8.5. The rows were measured in four
batches, and the column `batch` names the batch of each row. Block cross-validation with
`'given-blocks' { feature := data 'batch'; }` holds out each batch once and learns from the
other three (Roberts et al. 2017, https://doi.org/10.1111/ecog.02881). It estimates the error
on the rows of a batch that the model has not seen.

`batch` is neither an input nor an output of the learning task. EvoAl reads it from the
training files only for the blocks.

The example trains the model twice:

- `derived.mll` states the scheme in `assessing with [...]`, and EvoAl derives the resampling
  use case.
- `written-out.mll` has no `assessing with`. Its `specify resampling` calls `'resample'` with
  the same scheme itself, as the derived use case does. The module has no validation and no
  preparation steps, so the parts only learn.

Both give the same goodness of fit and the same model. The script fails if the two
goodness-of-fit files differ.

## Files

- `surrogate.ddl`: the batch `batch`, the input `x:0` and the output `y:0`.
- `training.csv`: the training data.
- `derived.mll` and `written-out.mll`: the learning task with the derived and with the
  written-out resampling use case.

## Run

```sh
./01-run-training.sh
```

## What to look at

`output/derived/gof.json` and `output/written-out/gof.json` hold, per measure, the value on the
training data and the entry of `block-cross-validation` with the values of the four batches,
their mean and standard deviation, and the pooled value of all held-out rows:

| Batch                 | x                  | RMSE | R²     |
|-----------------------|--------------------|-----:|-------:|
| 1                     | 1, 3, 5, 7         | 2.38 | 0.941  |
| 2                     | 1.5, 3.5, 5.5, 7.5 | 0.25 | 0.999  |
| 3                     | 2, 4, 6, 8         | 0.25 | 0.998  |
| 4                     | 2.5, 4.5, 6.5, 8.5 | 1.15 | 0.938  |
| mean                  |                    | 1.01 | 0.969  |
| pooled                |                    | 1.33 | 0.968  |

- An inner row has two neighbours at the same distance in the other batches, and their mean
  misses y by 0.25.
- The end points x = 1 and x = 8.5 have one neighbour only, x = 1.5 and x = 8, and miss y by
  4.75 and 2.25. They make the error of batches 1 and 4 larger.
- On the training data, the nearest neighbour reproduces every row (RMSE 0, R² 1).
