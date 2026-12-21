# Local search over enums

## What it shows

A local search does not need numbers. This example solves the problem of `ea-enums` with hill climbing: the
variants of a bicycle differ in the material of the frame, in its size and in the number of gears. The
data description declares the first two as enums:

```
nominal enum 'material' ( steel, aluminium, carbon, titanium, bamboo, magnesium );
ordinal enum 'frame-size' ( 'extra small', small, medium, large, 'extra large' );

data 'frame' of enum 'material';
data 'size' of enum 'frame-size';
```

`'one-exchange-neighbourhood'` changes exactly one variable per neighbour:

| Variable | Neighbours |
|---|---|
| `frame` (nominal enum) | every other material |
| `size` (ordinal enum) | the next larger and the next smaller size |
| `gears` (integer) | one gear more and one gear less |

`'moore-neighbourhood'`, which the other local search examples use, cannot change a nominal enum.

The search starts with a large bicycle of bamboo with 18 gears and looks for a given one: aluminium, extra
small, with 11 gears. `'search-space-distance'` rates every variable by its distance to this target. The
distance of a nominal enum is 0 for the target and 1 for any other literal, that of an ordinal enum the
difference of the positions of the literals.

## Files

- `search.ddl`: the two enums, the three variables and their distances.
- `search.ol`: the problem and the configuration of the local search:
  - `'number-neighbours' := 'fixed-steps' {...}`: the step of `gears`. The enums have no step.
  - `'accepting-strategy' := 'hill-climber' {}` accepts only better neighbours.
  - `'fitness-pipeline' := ['weighted-sum' {...}]`: the weighted sum of the distances is minimised.

## Run

```sh
./01-run-search.sh
```

The output is written to `output/search/`. The neighbours are offered in a random order, so every run is
different. Repeat a run with its seed, for example `EVOAL_SEED=42 ./01-run-search.sh`.

## What to look at

- `output/search/candidates-per-iteration.csv`: the current candidate of every iteration. Only one variable
  changes from one row to the next. With the seed 42, the search finds the material in iteration 1, the
  size in iteration 6 and the whole bicycle in iteration 11. In iteration 12, none of the 8 neighbours is
  better, so the search ends and the last row repeats the candidate.
- `output/search/metrics-per-iteration.csv`: the column `evaluations.real` counts the evaluations up to
  every iteration, 47 in the end. The problem has 900 different bicycles.

Every seed finds the bicycle, since each variable can be improved on its own. In a problem with other local
optima, hill climbing can end in one of them.

## Try next

- Replace `'fixed-steps'` by `'gaussian-samples' {}`. The gears then change by random amounts, so the search
  needs fewer iterations. It ends when none of the drawn values is better: with the seed 42 after 7
  iterations with 9 gears, although 10 and 11 gears are better.
- Set the step of `gears` to 3. The search cannot reach 11 gears from 18 and ends with 12.
- Add a step for `frame` and read the message.
- Add `'neighbour-order' := 'neighbour-order.fixed';` to the neighbourhood. The search then changes one
  variable after the other.
