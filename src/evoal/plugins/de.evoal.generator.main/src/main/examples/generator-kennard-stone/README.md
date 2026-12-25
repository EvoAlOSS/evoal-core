# Kennard-Stone: training data that covers the inputs evenly

## What it shows

A `write` statement divides its rows by their position in the space of some inputs.
`measurements.csv` has 40 measurements of the yield of a reaction at a temperature (20 to 80 °C) and
a pressure (1 to 5 bar). `'kennard-stone-split'` (Kennard and Stone 1969) writes 70 % of them to
`output/training.csv` and 30 % to `output/test.csv`:

- It starts with the two measurements farthest apart and then takes, again and again, the one
  farthest from its nearest chosen measurement. So the training data covers the space of
  `temperature` and `pressure` evenly, its boundary included.
- `'standardised-euclidean-distance'` divides the differences by the standard deviations of the
  inputs, so that degrees and bars count alike.
- The test data gets the measurements chosen last, which lie between the training rows. An error of a
  model measured on them describes interpolation and is optimistic. An independent test set comes
  from a `'random-split'` before the Kennard-Stone split.
- The yield is no feature: the split chooses by the inputs only.

## Files

- `measurements.ddl`: the inputs `temperature` and `pressure` and the output `yield`.
- `measurements.csv`: the measurements. The 21st repeats the temperature and the pressure of the 5th.
- `measurements.generator`: the pipeline with `reader` and the `write` statement.

## Run

```sh
./01-run-generator.sh
```

The split uses no random numbers, so every seed and every number of threads (`EVOAL_THREADS`) gives
the same files.

## What to look at

- `output/training.csv` and `output/test.csv`: 28 and 12 measurements. The training data spans the
  whole range of the temperature (20.2 to 79.3 °C) and almost that of the pressure (1.12 to 4.98
  bar).
- Every test row is closer to its nearest training row (at most 0.2816 in the standardised distance)
  than any two training rows are to each other (at least 0.2827).
- The repeated measurement (72.1 °C, 1.25 bar) is in the test data, since it has the distance 0 to
  the training row at the same point. The run warns about it.
- Replace `'standardised-euclidean-distance'` by `'euclidean-distance'`. The differences of the
  temperature, about 15 times those of the pressure, then dominate the distance, and the test data
  gets measurements near the lowest and the highest pressure as well (1.25 and 4.5 bar).
- Write into three files, e.g. `"output/training.csv" with 0.6, "output/validation.csv" with 0.2,
  "output/test.csv" with 0.2`. The first file gets the rows chosen first, the second the next ones.
