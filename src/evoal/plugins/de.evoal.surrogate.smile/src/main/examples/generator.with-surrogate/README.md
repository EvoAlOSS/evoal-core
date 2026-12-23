# Generating data with a surrogate

## What it shows

A generator pipeline computes data with a trained model instead of a real function. The step
`'trained-model'` loads the model file `svr.pson` and predicts `y:0` for every row. The model is the
SVR of the example `training.svr`, which learned y = 10 − (x − 1)² with noise on x ∈ [−5, 5].

The inputs are drawn uniformly from [−5, 5], the range on which the model was trained. Outside it
the Gaussian kernel of the SVR is nearly 0 for every support vector, so the model predicts a
constant there.

## Files

- `surrogate.ddl`: the input `x:0` in [−5, 5] and the output `y:0`.
- `svr.pson`: the trained model.
- `surrogate.generator`: the pipeline with the steps `'distribution-based-data'` (x:0) and
  `'trained-model'` (y:0), and the statement that writes 1000 rows to `output/calculated.json`.

## Run

```sh
./01-run-generator.sh
```

Repeat a run with its seed, for example `EVOAL_SEED=42 ./01-run-generator.sh`. Only the inputs are
random, the predictions are not.

## What to look at

- `output/calculated.json`: 1000 rows of `x:0` and `y:0`. Plot `y:0` against `x:0`: the points lie
  on the parabola of the model, with the maximum 9.85 near x = 1 and −24.9 at x = −5.

## Try next

- Draw `x:0` from [−10, 10] and look at the predictions outside [−5, 5].
- Train your own model with the example `training.svr` and use its `output/svr.pson`.
