# Evolutionary algorithm over enums

## What it shows

Not every variable is a number. The variants of a bicycle differ in the material
of the frame, in its size and in the number of gears. The data description
declares the first two as enums:

```
nominal enum 'material' ( steel, aluminium, carbon, titanium, bamboo, magnesium );
ordinal enum 'frame-size' ( 'extra small', small, medium, large, 'extra large' );

data 'frame' of enum 'material';
data 'size' of enum 'frame-size';
```

The literals of a nominal enum are only equal or not, those of an ordinal enum
also have an order, the one in which they are listed. The EA represents both by
a `'categorical-chromosome'`, with mutations that fit the scale:

| Variable | Chromosome | Mutation |
|---|---|---|
| `frame` (nominal enum) | `'categorical-chromosome'` | `'random-reset-mutation'`: one of the other materials |
| `size` (ordinal enum) | `'categorical-chromosome'` | `'creep-mutation'`: the next larger or smaller size |
| `gears` (integer) | `'integer-chromosome'` | `'creep-mutation'`: up to 3 gears more or less |

The search looks for a given bicycle: aluminium, extra small, with 11 gears.
`'search-space-distance'` rates every variable by its distance to this target.
The distance of a nominal enum is 0 for the target and 1 for any other literal,
that of an ordinal enum the difference of the positions of the literals.

## Files

- `search.ddl`: the two enums, the three variables and their distances.
- `search.ol`: the problem and the configuration of the EA:
  - `'target' := [...]`: the bicycle to find. The value of an enum is one of its
    literals, e.g. `'material.aluminium'`.
  - `genotype := genotype { chromosomes := [...] }`: the chromosomes. The nominal
    and the ordinal enum have a chromosome each, since `'creep-mutation'` needs an
    order.
  - `'allow-same-value' := false`: the mutation always changes the material.
    By default, it may draw the same one again.
  - `'fitness-pipeline' := ['weighted-sum' {...}]`: the weighted sum of the
    distances is minimised.

## Run

```sh
./01-run-search.sh
```

The output is written to `output/search/`. Repeat a run with its seed, for
example `EVOAL_SEED=42 ./01-run-search.sh`.

## What to look at

- `output/search/best-candidate-per-iteration.csv`: the best candidates of every
  generation, with the names of the literals. With the seed 42, the search finds
  the size in generation 1, the material in generation 7 and the whole
  bicycle in generation 13.
- `output/search/memory-model/execution-information.json`: the `searchSpace`
  lists the enums with their `literals`.

## Try next

- Put `frame` into the chromosome of `size`. The configuration is rejected, since
  `'creep-mutation'` does not apply to a nominal enum.
- Use one chromosome with `features := [data 'frame', data 'size']` and
  `'random-reset-mutation'`, which ignores the order of the sizes.
- Set the target to a literal of the wrong enum, e.g. `'frame-size.small'` for
  `frame`, and read the message.
