# Genetic programming

This plugin provides tree-based genetic programming (GP) for symbolic regression as a model
search space, in the DL module `de.evoal.optimisation.gp.genetic-programming`. An expression is
a tree of DL objects, the structured search data of a problem
(`data 'f' of instance 'expression'`). The plugin adds the primitives, the problem data
`'symbolic-regression'` with its provider, an evaluator, a fitness function and a check. The
search machinery is the one of all model search spaces:

- `'random-population'` builds the trees with grow, full or ramped half-and-half
  (`de.evoal.optimisation.api`, "Model candidates"),
- the operators of a `'model-chromosome'` change them (`de.evoal.optimisation.ea`, "Models"):
  `'subtree-crossover'`, `'subtree-mutation'` and the value mutations of the constants,
- `'maximum-size'`, `'maximum-depth'` and `'maximum-nesting'` limit them. The last one limits how often
  a function may be nested, e.g. no `'protected-power'` below another one (limit 1).

The library does not depend on the EA. Random search can search the same models, with the same
checks.

## Function set and terminal set

The primitives form the function set and the terminal set (Poli, Langdon and McPhee 2008,
sec. 3.1). The module declares the functions, the terminal `variable` and the abstract terminal
type `constant`:

| DL type | Value |
|---|---|
| `plus`, `minus`, `multiply` | `left + right`, `left - right`, `left * right` |
| `'protected-division'` | `left / right`, 1 if `right` is 0 (Poli et al. 2008, sec. 3.2.1, p. 22) |
| `'protected-square-root'` | the square root of `|operand|` (Koza 1990, sec. 4.8, p. 56, the function SRT, and sec. 5.2, p. 90) |
| `'protected-power'` | `|left|^right`, 1 if the result is not finite (EvoAl's own) |
| `variable` | the value of the input that its `'input'` names |
| subtypes of `constant` | their attribute `'value'` |

The inputs and the constants belong to the problem, so the problem's own DL module declares
them. The inputs are the attributes of a DL type, which the problem gives as the `inputs` of its
problem data `'symbolic-regression'` (see [Problem data](#problem-data-symbolic-regression)). A
constant is a subtype of `constant`:

```
type 'regression-inputs' {
    @LowerBoundary { boundary := -1000.0; }
    @UpperBoundary { boundary := 1000.0; }
    x0 : real;
}
type 'c' extends constant {
    @Scale { scale := 'measurement-scale.cardinal'; }
    @LowerBoundary { boundary := -50.0; }
    @UpperBoundary { boundary := 50.0; }
    'value' : real;
}
```

A variable names its input by its string attribute `'input'`, which carries
`@AttributeName { 'problem-data' := "inputs"; }` (`de.evoal.optimisation.api`, "Attribute
names from the problem data"). The builder draws the name among the attributes of the type of
the `inputs`, and `'subtree-mutation'` changes it with the subtree. In its default weights the
builder counts `variable` once per input, so a terminal is a variable with the probability
n/(n+k) for n inputs and k constant types, as in Koza (1990, sec. 3.3) and Poli, Langdon and
McPhee (2008, Algorithm 2.1). The name is a string, since it names an attribute of a type. A model
refers to data itself with `@OneOf`. `variable` is a `final type`, so the language reports a
subtype (`type x extends variable {}`, the declaration of an input before #412) in the DL file
that declares it, with the hint to declare the inputs as attributes. The functions are final as
well, since the evaluator knows them by their names.

The `'subtype-weights'` of a `'tree-method'` replace the default weights. They restrict the
function set without changing the DL module and set the share of the terminals: a weight of 0 for
`"de.evoal.optimisation.gp.genetic-programming.protected-square-root"` keeps the square root out of
the trees of that method, a weight of 2 for `"de.evoal.optimisation.gp.genetic-programming.constant"`
makes every constant type twice as likely as a type of weight 1. A weight holds for the named type
and its subtypes. Without a weight of its own, `variable` counts once per input. Name the weights in
the `method` of `'random-population'` and in the one of `'subtree-mutation'`, since each method
has its own (regression `gp-subtype-weights`). `full` prefers the classes that reach the depth
limit, among them by the weights.

A constant type has exactly one real attribute `'value'` with its scale and both boundaries,
`@LowerBoundary` and `@UpperBoundary`. The language (`evoal-lang`, the editor and every run)
reports in the DL file that declares it a constant type without exactly one real `'value'`,
declared or inherited, and a `'value'` that lacks a boundary, since the builder would draw its
values from the whole range of real. The boundaries belong to the problem, since a DL subtype
cannot change the annotations of its super type. Its value is drawn when the tree or a new
subtree is built, an ephemeral random constant (Poli, Langdon and McPhee 2008, sec. 3.1, p. 20).
The Field Guide keeps it fixed for the rest of the run. EvoAl's value mutations
(`'gaussian-mutation'`, `'random-reset-mutation'`) can change it, as the Gaussian mutation of
constants of Schoenauer et al. (1996) does (Poli, Langdon and McPhee 2008, sec. 5.2.2, p. 43). A
fixed constant (e.g. pi) has equal boundaries. A tree may contain every concrete subtype of
`'expression'` of the loaded modules. The builder takes them in the order of their qualified
names (`DynamicEClassProvider.concreteSubclassesOf`) and draws by their place in that list, so
the place of `variable` among the terminals follows the qualified names, e.g.
`de.evoal.optimisation.gp.genetic-programming.variable` before `gp-example.c`. The trees of a
seed depend on this order: renaming a constant type or its module can change them.

`'expression'` is quoted because `expression` is a DL keyword.

## Evaluation

`ExpressionEvaluator` (`api`) evaluates a tree with the reflective EMF API: a variable node takes
the value of the input that its `'input'` names, by the position of the input in a row, a
constant node its `'value'`, a function node applies the `ExpressionFunction` of its DL type to
the values of its containments, in the order of its attributes. The functions are found by the
qualified names of their DL types (`ExpressionFunctions.standard()`), so another plugin can add
functions by passing a larger map. A tree is compiled once (`compile`) and then evaluated for
every row. `problemsOf` lists why trees of a set of types could not be evaluated: a subtype of
`variable`, a constant type without exactly one real `'value'`, a type that is no known
function, or a function with another number of single containments than operands.

Non-finite results other than those of the protected functions (an overflow) are kept.

## Problem data `'symbolic-regression'`

```
given 'symbolic-regression' {
    inputs := data 'inputs';
    'fitness-cases' := "gp-example-function-data.csv";
    'target' := data 'y0';
}
```

The problem gives the inputs, the fitness cases and the target (Poli, Langdon and McPhee 2008,
sec. 3.3, call the rows of the table fitness cases). `inputs` is structured data
(`data 'inputs' of instance 'regression-inputs'`), whose type declares the inputs as its
attributes. `'fitness-cases'` is the table, with a column per input and a column of the target,
named by the attributes and by the `'target'` data, e.g. a CSV file with the header `x0,y0`. The
reader is chosen by the file extension. `'target'` is quoted because `target` is an OL keyword.
The inputs and the target are neither searched nor optimised. `OptimisationConfigurationSetup`
gives such data of the problem a class of its own, so the problem data can refer to it.

`SymbolicRegressionData` (`main`, `@RunScoped`, named after the DL type) is the provider of the
problem data. At the start of every run it reads the fitness cases once and checks:

- `inputs` is structured data whose attributes are single numeric values, at least one,
- the `'target'` is numeric data, and no input has its name (two columns of one name),
- every row has a value of every column, and the table has a row,
- every row satisfies the annotations of the type of the inputs, as `'constraint-validation'`
  checks structured data: the annotations of each attribute on its value (e.g. the
  boundaries) and the annotations of the type and its supertypes on the inputs of the row (e.g.
  a `@MultiVariateConstraint`). The checkers are the runtime checkers of core
  (`ConstraintCheckers.forRuntime`), so an annotation that cannot be checked at run time stops
  the run before the first row. The severity decides: a violation of severity `error` stops
  the run and names the file, the row and the annotation, a violation of severity `warning`
  keeps the row. After the check, one warning per violated annotation gives the number of kept
  rows, up to five of them and the first violation. Two annotations of the same name, e.g. on
  the type and on a supertype, give two warnings. A violation of severity `error` logs the
  warnings of the rows before it first. The fitness cases are part of the problem, so no row is
  dropped, unlike in `'constraint-validation'`, which filters generated data.

## Fitness `'symbolic-regression-fitness'`

```
'optimisation-function' := 'symbolic-regression-fitness' {
    function := data 'regression-function';
    error    := data 'error';
    measure  := 'regression-error.sum-of-absolute-errors';
};
```

`function` names the expression, `error` the objective that gets the value, `measure` the error
measure (`'sum-of-absolute-errors'`, the fitness of the Field Guide's example in sec. 4.1, or
`'mean-squared-error'`). The fitness cases come from the problem data. The function can also be
the function of the problem (`map with 'symbolic-regression-fitness' { ... }`) with
`'problem-function'` in the algorithm.

Before the run, the language checks that the `function` is structured data whose type extends
`'expression'` and that the `error` is real data (`@RequiresRepresentation`), since an integer
error stopped the run at the first error that is not a whole number. It also checks the types of
the trees: every constant type has exactly one real `'value'`, and no type extends `variable` or
a function, which are final.
When the function is loaded, it checks that the problem gives `'symbolic-regression'`, that the
`function` is structured search data of type `'expression'`, that every concrete subtype of
`'expression'` is a function, `variable` or a constant with exactly one real `'value'` and that
the `error` is optimisation data. A candidate without an expression stops the run with an error that
names the `function`. It takes the arrays of the
fitness cases and a copy of the positions of the inputs out of the run-scoped provider, so the
threads that evaluate the candidates share plain arrays, which no one changes after the
provider prepared them. A non-finite prediction gives a non-finite error, which the
comparators rank worst when the error is minimised. The function is deterministic and
thread-safe.

## Check `'uses-variable'`

`'uses-variable' { model := data 'f'; count := 1; reaction := ...; 'replacement-source' := ...; }`
fails a new candidate (including the initial candidates) whose expression uses fewer than
`count` different inputs, e.g. a constant expression. It counts the distinct values of the
`'input'` of the variables (`AttributeNames.valuesIn`). A `count` above the number of inputs of
the problem stops the run at its start, since no expression could pass. Reactions: `warn`,
`replace`, `resample`. A `'random-population'` as `'replacement-source'` needs a `method`, e.g.
the one of the `'initialisation'`. The language checks before the run that `model` is
structured data whose type extends `'expression'`.

## Example

`src/main/examples/genetic-programming` searches an expression for the table of
`y = 5 x^3 + 42` on `x = -1000, -998, ..., 1000` with the EA (see its README). Its memory model
also writes every expression as a formula: the model-to-text transformation `'text-template'` runs
`expression.ftl` on the tree, and the reference iterations hold the formulas as `texts` of the
individuals, e.g. `(32.44493290334067 * (49.17922195877084 * x0))`.

## Tests

- `ExpressionEvaluatorTest`: every function on hand-built trees, a nested tree, protected
  division by 0, roots of negative numbers, non-finite powers, a kept overflow, a function that
  implements only the operation on the array of its operands, a variable that takes the value of
  the input it names, an unknown input, a variable without input, the compile errors of a
  function without an operand, a function type without function, a function with another number
  of containments than operands and a constant without a real `'value'`, and the problems of a
  subtype of `variable`, unknown functions and constants without a real `'value'`. The subtype of
  `variable` and the constant type with an integer `'value'` are declared in Java
  (`Expressions.declare`), since the language rejects them in a DL file.
- `RegressionErrorTest`: the measure of each literal of `'regression-error'` and an unknown
  literal.
- `SymbolicRegressionFitnessTest`: the problem data (the columns by the names of the
  attributes, inputs that are no structured data or no numbers, a target that is no number or
  has the name of an input, a missing value, no rows, a row below a boundary of severity
  `error`, rows above a boundary of severity `warning` with one warning per annotation, the
  wording for one and for more than five kept rows, two multivariate constraints of severity
  `warning` with two warnings, the warnings logged before an error, a multivariate constraint,
  an annotation that only the configuration checks, each run reads the file anew) and the
  fitness (both measures, the objective, a candidate without an expression, a non-finite error,
  no problem data, a subtype of `variable`, unstructured `function`, `error` outside the
  optimisation space, the fitness cases of each run, the same errors on 1 and 4 threads).
- `UsesVariableCheckTest`: constant expressions, inputs counted once, the inputs of the problem,
  a `count` above them, a problem without inputs, check point and reactions.
- The example runs in CI with its reference (memory model). The regressions
  `gp-subtype-weights` (explicit `'subtype-weights'`), `gp-problem-function` (the fitness as
  the function of the problem) and `gp-two-inputs` (the inputs x0 and x1 with the default
  weights, so the variable counts once per input, and a `@MultiVariateConstraint` on the input
  type that every fitness case is checked against) run with their references, created with one
  evaluation thread and checked with four in the pipeline.

## References

- J. R. Koza: Genetic Programming: A Paradigm for Genetically Breeding Populations of Computer
  Programs to Solve Problems. Technical report STAN-CS-90-1314, Stanford University, Computer
  Science Department, June 1990.
- J. R. Koza: Genetic Programming: On the Programming of Computers by Means of Natural
  Selection. MIT Press, 1992. ISBN 0-262-11170-5.
- R. Poli, W. B. Langdon, N. F. McPhee: A Field Guide to Genetic Programming. lulu.com, 2008.
  ISBN 978-1-4092-0073-4. Freely available at http://www.gp-field-guide.org.uk.
- M. Schoenauer, M. Sebag, F. Jouve, B. Lamy, H. Maitournam: Evolutionary Identification of
  Macro-Mechanical Models. In P. J. Angeline, K. E. Kinnear (eds.): Advances in Genetic
  Programming II, chapter 23, pp. 467-488. MIT Press, 1996. DOI 10.7551/mitpress/1109.003.0030.
