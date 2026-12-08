# Sample counts: data sets of several sizes

## What it shows

The number of samples of a `write` statement is an expression. A loop over n writes a training
file with n points of the Forrester function and a test file with n / 4 points, for n = 20, 40
and 80. Every `write` draws its own points, also in a loop, so the six files share no points.

Data sets of several sizes show how many samples a surrogate model needs.

## Files

- `points.ddl`: the input `x` and the output `y`.
- `points.generator`: the pipeline with `'distribution-based-data'` and `'forrester'`, and the
  loop over the sample count.

## Run

```sh
./01-run-generator.sh
```

Repeat a run with its seed, for example `EVOAL_SEED=42 ./01-run-generator.sh`.

## What to look at

- `output/training-20.csv`, `output/training-40.csv` and `output/training-80.csv`: 20, 40 and 80
  points.
- `output/test-20.csv`, `output/test-40.csv` and `output/test-80.csv`: 5, 10 and 20 points.
- Change the count of the test files to `n / 3`. The run stops before it creates a test file,
  because 20 / 3 is no whole number.
