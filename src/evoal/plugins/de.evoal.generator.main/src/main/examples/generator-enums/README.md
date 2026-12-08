# Generating, filtering and reading enums

## What it shows

`bicycles.ddl` describes the sold bicycles of a shop. Two of their properties are
enums: the `material` of the frame is nominal (its literals are only equal or
not), the `frame-size` is ordinal (its literals are listed from the smallest to
the largest one).

- **Distribution:** a `'categorical-distribution'` draws the literals of an enum
  with the given probabilities. `'distribution-based-data'` writes them to data of
  this enum.
- **Copula:** the height of the buyer and the size of the frame are the marginals
  of a Gaussian copula. The quantile of a `'categorical-distribution'` follows the
  order of its `'values'`, so tall buyers get large frames.
- **Condition:** a `'condition-filter'` compares enums with their literals.
  `data 'frame' != 'material.carbon'` works for every enum, `data 'size' >
  'frame-size.small'` only for an ordinal one.
- **Files:** a file contains the names of the literals. The second pipeline reads
  them again.

## Files

- `bicycles.ddl`: the enums and the data.
- `bicycles.generator`: the pipeline `'sales'`, which generates the bicycles, and
  the pipeline `'large-bicycles'`, which reads them and keeps the large ones.

## Run

```sh
./01-run-generator.sh
```

Repeat a run with its seed, for example `EVOAL_SEED=42 ./01-run-generator.sh`.

## What to look at

- `output/bicycles.csv`: 200 bicycles, none of them of carbon and small.
- `output/large.json`: the 87 bicycles of the sizes `large` and `extra large`
  (with the seed 42).

## Try next

- Replace the condition by `data 'frame' > 'material.steel'`. The run stops,
  since the literals of a nominal enum have no order.
- Write the bicycles to `output/bicycles.arff`, where an enum is a nominal
  attribute, and read them from there.
