# Genetic programming

## What it shows

Symbolic regression searches a mathematical expression that fits a table of values, the
fitness cases. Genetic programming (GP) represents an expression as a tree: the inner nodes are
functions (`plus`, `multiply`, `'protected-division'`, ...), the leaves are terminals (the
variables of the inputs and constants). An evolutionary algorithm changes the trees by
exchanging and replacing subtrees.

The table holds `y = 5 x^3 + 42` for `x = -1000, -998, ..., 1000` (1001 rows). The EA does not
know the formula. It only compares the values of its expressions with the table.

In EvoAl, an expression is a model: a tree of DL objects that is the search data of the problem
(`data 'regression-function' of instance 'expression'`). The functions and the variable come
from the module `de.evoal.optimisation.gp.genetic-programming`. The example declares its inputs
and its constant itself, and the problem gives the inputs, the table and the target with
`given 'symbolic-regression'`.

## Files

- `gp-example.dl`: the type `'regression-inputs'` with the only input `x0` in [-1000, 1000], and
  the ephemeral random constant `'c'` with its `'value'` in [-50, 50].
- `gp-example.ddl`: the expression `'regression-function'`, the objective `'error'`, the inputs
  `'inputs'` (`of instance 'regression-inputs'`) and the target `'y0'`.
- `gp-example-function-data.csv`: the fitness cases, with the header `x0,y0`.
- `expression.ftl`: a FreeMarker template that prints an expression as a formula (see "What to
  look at").
- `gp-example.ol`: the problem and the configuration of the EA:
  - `given 'symbolic-regression'` gives the inputs `'inputs'`, the file of the fitness cases and
    the target `'y0'`. At the start of the run, every row is checked against the boundaries of
    `x0`. A variable of a tree names its input by its `'input'`, here always `"x0"`.
  - `'size-of-population' := 20`, `'number-of-offspring' := 20`, 20 generations.
  - The constant `'random-trees'` is the method that builds random trees:
    `'ramped-half-and-half'` with the depth limits 2 to 5 and at most 63 nodes, half of the trees
    full, half grown. 63 nodes keep the full binary trees of depth 5 complete. The root of the
    expression of a grown tree is a function, as in Koza (1990), so no initial tree is a single
    terminal. The initial population and both checks below use it.
  - `'model-chromosome'` with `'subtree-crossover'` (probability 0.9, the crossover points are
    inner nodes with probability 0.9, Koza's 90/10 rule, the roots included), `'subtree-mutation'`
    (probability 0.2, new subtrees grown to depth 4 and 16 nodes, counted from the new subtree
    at every node of the tree) and `'gaussian-mutation'` of the constants (probability 0.3,
    standard deviation 0.02 of their range, i.e. 2).
  - `'plus-replacement'` keeps the best 20 of parents and children.
  - `'symbolic-regression-fitness'` evaluates the expression on the fitness cases and writes the
    sum of absolute errors into `'error'`, which the problem minimises.
  - `'candidate-checks'`: `'maximum-size'` draws a new candidate instead of a tree with more
    than 64 nodes, `'uses-variable'` instead of an expression without `x0` (a constant).
  - `'memory-model'` with the model-to-text transformation `'text-template'`, which runs
    `expression.ftl` on the expression of every candidate.

## Run

```sh
./01-run-search.sh
```

The output is written to `output/gp-example/`. The run is random, so every run is different.
Repeat a run with its seed, for example:

```sh
EVOAL_SEED=42 ./01-run-search.sh
```

## What to look at

- `output/gp-example/memory-model/iteration-<n>.json`: the population of generation `n`, every
  candidate with its tree (`"input"`), the tree as a formula (`"texts"`) and its error
  (`"output"`). A variable of the tree is the type `variable` with its `"input"` value `"x0"`.
  With the seed 42, the smallest error falls from about 1.25e12 to about 6.3e11 within the 20
  generations, but the formula is not found in so few generations. The best candidate of the
  last generation is
  `(31.865985898865976 * ((25.538625064605046 * (47.70913341830898 * (32.44493290334067 * x0))) + (((32.44493290334067 * (47.70913341830898 * (28.566403018342722 * x0))) + (-6.845145923243209 + (32.44493290334067 * (x0 + 16.286898343175867)))) + (32.44493290334067 * x0))))`,
  that is the straight line 2670851.59 x0 + 16620.73.
- The formulas write `plus`, `minus` and `multiply` as `+`, `-` and `*`. The protected
  operators have no common infix notation: the protected division is written `%`, as GP often
  writes it (Poli, Langdon and McPhee 2008, sec. 3.2.1), although `%` is the remainder in most
  programming languages. The protected square root and power, which have no symbol, are the
  functions `psqrt` and `ppow`. A constant is written by its value, a variable by the input it
  names, `x0`. Change `expression.ftl` to print the trees in another notation, e.g. prefix
  S-expressions as in Lisp.
- Some initial trees divide by expressions such as `x0 - x0`: the protected division returns 1
  there. Trees whose values overflow have the error `Infinity` and are ranked worst.

## Try next

- Search longer (`'maximum-iterations' := 200;`) with a larger population and compare the best
  trees.
- Use the mean squared error: `measure := 'regression-error.mean-squared-error';`.
- Limit the depth instead of the size: `'maximum-depth' { depth := 8; reaction :=
  'check-reaction.resample'; 'replacement-source' := ...; }` with the replacement source of
  `'maximum-size'`.

- Add a second input: an attribute `x1` of `'regression-inputs'` and a column `x1` in the
  table. The builder then draws the `'input'` of a variable from `x0` and `x1`.

The README of the plugin `de.evoal.optimisation.gp` describes the functions, the problem data,
the fitness and the check, with references to the literature.
