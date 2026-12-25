# Evaluating the candidates of a finished search

## What it shows

The memory model of a run holds every candidate with its model and its objectives. This example
searches models, and a pipeline reads them after the run and calculates further values from them. The
search is not repeated, and it does not have to know what is calculated later:

1. `search.ol` searches an arithmetic expression with as many objects as possible, at most 15, with a
   small evolutionary algorithm. Its writer `'memory-model'` writes the candidates of every iteration to
   `output/search/memory-model`.
2. `measure.generator` reads them with the step `'memory-model-reader'`, one row per candidate:
   - `candidates := 'model-candidates.best-per-iteration'` selects the candidates in the first rank of every
     iteration. Other values are `'model-candidates.all'`, `'model-candidates.best-so-far'` and
     `'model-candidates.best-of-last-iteration'`.
   - The step writes `formula` and `size`, the search data and the objective of the run, found by their
     names, and the numbers of the iteration and the individual.
   - `'tree-measures'` calculates the size and the depth of the expression.
   - `writer` writes the numbers to `output/measures.csv`. A data file cannot hold models, so the pipeline
     does not use `write`, which writes all data.

The reader also reads all repetitions of an evaluation (`heuristic-search-evaluation`). Its `folder` is the
folder `memory-model` then, and the attribute `repetition` names the data that gets the number of the
repetition.

## Files

- `expressions.dl`: the types of the models.
- `search.ddl`: the data of the search and of the pipeline.
- `search.ol`: the problem and the evolutionary algorithm.
- `measure.generator`: the pipeline that reads the candidates.

## Run

```bash
./01-run-search.sh
./02-measure-candidates.sh
```

The search is random. Set `EVOAL_SEED` (the references use `EVOAL_SEED=42`) to get the same candidates in
every run.

## Result

With `EVOAL_SEED=42`, `output/measures.csv` is:

```
iteration,individual,size,calculated-size,calculated-depth
0,1,5,5,2
0,2,5,5,2
0,4,5,5,2
1,17,9,9,4
2,37,9,9,4
3,54,11,11,4
3,55,11,11,4
4,62,13,13,4
5,82,15,15,4
5,84,15,15,5
```

The search maximises `size` with `'model-measures'`, so `calculated-size` is the same as the objective of the
run. The depth is new: the search did not calculate it. Several candidates of one iteration can be in the first
rank. An evolutionary algorithm gives a candidate that survives a new number in every iteration, e.g. individual
17 is individual 37 in iteration 2.
