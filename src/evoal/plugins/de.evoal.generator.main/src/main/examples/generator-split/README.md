# Split: training and test data by case

## What it shows

A `write` statement divides its rows among several files. `traces.csv` has 77 events of 20 cases of a
process, 6 of them late. The events of a case have to stay in one file, so that a model is not
tested on a case that it has partly seen in training (`groups`).

- `'random-split'` writes 70 % of the cases to `output/training.csv` and 30 % to `output/test.csv`,
  at random, and both files get their share of the late and of the on-time cases (`strata`).
- `'ordered-split'` writes the first 80 % of the cases to `output/earlier.csv` and the last 20 % to
  `output/later.csv`, in the order of the file, as a test of a model on the latest cases (temporal
  split).

## Files

- `traces.ddl`: the case `trace`, the position `event` of an event in its case, its `duration` and
  the `outcome` of the case.
- `traces.csv`: the events, ordered by the start of their case.
- `traces.generator`: the pipeline with `reader` and the two `write` statements.

## Run

```sh
./01-run-generator.sh
```

Repeat a run with its seed, for example `EVOAL_SEED=42 ./01-run-generator.sh`. Another seed gives
another random split, the ordered split stays the same.

## What to look at

- `output/training.csv` and `output/test.csv`: 14 and 6 cases, with 4 or 5 and 1 or 2 of the late
  ones (70 % and 30 % of 6, rounded), and no case in both files.
- `output/earlier.csv` and `output/later.csv`: the cases 1 to 16 and 17 to 20.
- Remove `groups := data 'trace';` of `'random-split'`. The split then divides the events instead of
  the cases, and the events of a case end up in both files.
