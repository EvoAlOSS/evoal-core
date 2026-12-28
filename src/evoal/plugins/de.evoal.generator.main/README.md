# Pipelines (generator)

This plugin runs the pipelines of a generator file (`.generator`, application
`de.evoal.pipeline.pipeline-runner`, `evoal run <file.generator>`, or the older script
`bin/evoal-pipeline.sh`) and provides their
components. A pipeline is a sequence of steps, and every step is a component with a configuration and
the data it `reads` and `writes`. The page
[Generator Language](https://evoal.de/docs/user/dsl/generator-language/) of the documentation
describes the language.

## Running pipelines

The `begin`/`end` block of a generator file runs pipelines with `write` and `execute`:

| Statement | What happens |
|---|---|
| `write "file" with n samples from executing ['p', …];` | an endless source of empty rows, the pipelines, a limit of n rows and a writer of all data to the file (format by its extension). The limit counts the rows that passed the filters (built-in `generate`). n is an expression. If a finite component (e.g. `'reader'`) has no more rows before, the run stops with a message that names it and both counts |
| `write "file" with all samples from executing ['p', …];` | the same without the limit (built-in `'generate-all'`): it writes until a finite component has no more rows. A pipeline without one is rejected before the file is created, so the write cannot run forever |
| `write n samples from executing ['p', …] split with <scheme> into "a.csv" with 0.8, "b.csv" with 0.2;` | the same, but the rows are divided among the files by the split scheme (built-in `'generate-split'`, see "Splitting the rows") |
| `write all samples from executing ['p', …] split with <scheme> into "a.csv" with 0.8, "b.csv" with 0.2;` | the same without the limit (built-in `'generate-all-split'`) |
| `execute('p');` | the pipeline `p` once, without a limit and a writer: its first step is the source (e.g. `'reader'`), and the pipeline ends when the source has no more data |
| `execute([step { … }, pipeline 'p', …]);` | the same with an array of steps instead of a pipeline |

A **finite component** delivers a finite number of rows. Its DL type has the annotation `@Finite`
of `de.evoal.pipeline.base` (e.g. `reader`), and its class implements `FiniteComponent`
(`hasMoreRows()`, `describe()` for messages). It may be anywhere in a pipeline: `StreamExecutor`
ends the stream before it with `takeWhile` when it has no more rows, and the shortest of several
wins. `'generate-all'` checks the DL annotation (`FiniteSteps`) before it runs, `generate` compares
the rows written (the result of `PipelineExecutor.execute`) with n afterwards. A later design that
needs its number of points (`'size'`) gets `@Finite` too.

The number of samples is an expression, e.g. a loop variable, a constant or a calculation such as
`n / 4`. `GeneratorDSLConverter` passes it to `generate` as a parameter, which the interpreter
evaluates whenever the statement runs, and `GenerateFunction` writes the value into the
configuration of the limit. The value has to be a whole number from 0 to 2147483647. Any other value
stops the run before the file is created, with the file name and the value in the message. An
expression without a value, e.g. a call or `5 % 0`, stops it with the message of the interpreter. Every
`write` creates its components anew and draws its own rows, also in a loop.

`write` writes all data that the steps of the module read or write. A data file cannot hold models, so
`write`, `writer` and `reader` reject structured data before they open a file (`StructuredData`), and so
do `'training-data-loader'`, `'test-data-loader'` and `'resample'` of `de.evoal.surrogate.pipeline`. A
module with structured data writes its results with `execute` and a step `writer` that reads only the
other data.

### Splitting the rows

`write ... split with <scheme> into "file" with share, …;` divides the rows among two or more files, e.g.
into training and test data. The shares are fractions that add up to 1 (within 1e-9, so thirds can be
written as `1/3`). The shares and the file names may use loop variables. The schemes are in
`de.evoal.pipeline.split`, which the generator file imports:

| Scheme | Divides |
|---|---|
| `'random-split'` | at random (hold-out, Arlot and Celisse 2010), from the random stream `de.evoal.pipeline.split.random-split@<path>`, so `--seed` (`EVOAL_SEED` of the scripts) repeats a split |
| `'ordered-split'` | in the order of the stream: the first rows to the first file, e.g. the last cases of a process as test data (temporal split, Teinemaa et al. 2019) |
| `'kennard-stone-split'` | by the position of the rows in the space of their `features`: the first file gets the rows that cover the space evenly (Kennard and Stone 1969), e.g. the training data of a model |

`'random-split'` and `'ordered-split'` have `groups := data 'g';`: the rows with the same value of `g` (e.g. the events of a case)
stay in one file, and the shares count groups instead of rows. `'random-split'` also has
`strata := data 's';`: every file gets its share of every value of `s`. All rows of a group need the same
stratum. The numbers of a file and of each stratum in it are the exact shares rounded down or up, and
the numbers of the files are those of Hamilton's method (largest remainder) where a controlled rounding
of the strata allows it (Cox and Ernst 1982, a small max-flow in `SplitRounding`). A stratum with fewer
groups or rows than files and a file without rows (only its header) get a warning.

`'kennard-stone-split' { features := [data 'x', data 'y']; distance := 'standardised-euclidean-distance' {}; }`
chooses rows with the algorithm of Kennard and Stone (1969): the two rows farthest apart, then again and
again the row farthest from its nearest chosen row, ties to the smallest index. This order is cut into the
files in their order, so the first file gets the rows chosen first and the last file the rest, with the
numbers of rows of `'ordered-split'`. The `features` are cardinal real or integer data, usually the
inputs of the later model. The `distance` is a `'row-distance'`: `'euclidean-distance'` of the raw
values, `'standardised-euclidean-distance'` (divided by the standard deviations, the scaling of the
paper), `'range-scaled-euclidean-distance'` (divided by the ranges) or `'mahalanobis-distance'`. The rows
of the later files lie inside the space that the first file covers, so an error measured on them is
optimistic. An independent test set comes from a `'random-split'` before. A row at the same point as a
chosen row goes to the last file, with a warning that counts these rows. The scheme uses no random
numbers. It computes about n² distances for n rows on `core:evaluation-threads` threads (`--threads`,
`EVOAL_THREADS` of the scripts), with the same result for every number of threads (`KennardStone`). A row without a
value of a feature or with one that is not finite, features that are all constant, a covariance matrix
without an inverse (also with no more rows than features) and a statistic or a distance that is not finite,
e.g. since the values are too large, stop the run.

`GeneratorDSLConverter` passes the files, the shares and the pipelines to the function, whose last
pipeline `'split-to-files'` has one step `'split-writer'` of `de.evoal.pipeline.io` with the targets and
the scheme. The function writes the shares into its targets. The step checks them when it is created,
holds all rows until the stream ends, assigns them and creates the files. So every error of the split
stops the run before a file exists: shares that do not add up, two names of one file (also names that
differ only in case), a group with two strata, a row without a value of `groups` or `strata`.
`'split-writer'` is also a step of `execute`, with
`targets := ['split-target' { filename := "…"; share := 0.8; }, …]; scheme := …;` and the data it writes
in its `reads`. A scheme with `groups` needs `write all samples`, since a limit can end in the middle of a
group. The Langium checks report what is known before the run, including `write` in an MLL file, which
the training does not run.

`execute` refers to its pipeline, `execute('p');`, or names it with a string, `execute("p");`.
`ExecutionDSLConverter` turns the string into a reference to the converted pipeline, so an unknown
name is rejected before the program runs. It converts the steps of an array like those of a
pipeline. `execute` does nothing for an empty pipeline, and an array that starts with empty pipelines starts
with the first component behind them.

Every run records its provenance in `provenance/<generator file>/` of the execution folder
(`RunRecord` of core, written by core's main class after the run): `environment.json`,
`files.json` (configuration files, the files of `reader`, `writer`, `'split-writer'`, `template` and `'csv-writer'`
and every file that `'memory-model-reader'` opens, with their SHA-256) and copies of the configuration files. `PipelineRunner` writes the literature
of the pipelines' components and of the functions that the program calls into the same folder
(`citations.bib`, `ConfigurationLiterature` of core over the pipeline, execution and expression
packages of the runtime model). A `'trained-model'` step also cites the types its model file records
(`SurrogateLiterature` of surrogate.api).

### Variables in file names

A file name can contain the variables of the loops around its statement (`FileNameVariables`):

```
for i in [0 to 29 increment by 1] begin
    execute([
        step { component 'reader' { filename := "input/data-${i:2}.csv"; } writes [data 'x']; },
        step { component 'writer' { filename := "output/data-${i}.csv"; } reads [data 'x']; }
    ]);
end
```

- `${i}` is the value of `i`: a number, a string, a boolean or the name of an enum literal. Any other
  value, e.g. a pipeline, is an error.
- `${i:2}` is a whole number that is not negative, with at least two digits: `07`, `29`, `100`. The
  number of digits is from 1 to 99. A real number without a fraction, e.g. `7.0`, counts as a whole
  number. A variable whose name is the whole text between the braces comes first, since names can
  contain a colon.
- All variables are replaced in one pass, so a value that contains `${` is not replaced again.
- An unknown variable and wrong digits stop the run before the file is opened.

This works in the file name of `write`, in `filename` of `reader`, `writer`, `'csv-writer'` and
`template`, and in `folder` of `'memory-model-reader'`. The attribute `template` of `template` and the
file names of the MLL steps have no variables. `PipelineInstantiator` hands the variables over before
`init` (`PipelineComponentImpl.setVariables`), since the components open their files there, and a
component calls `resolveFileName`. The loops in the use cases of an MLL file work in the same way, and
the statements of `specify gof` have the variables of the loops around the call of `'gof-calculator'`.
The steps and the measures of `'resample'` and the steps of a prediction pipeline have no variables, also
inside a loop, since they run with a state of their own, so a variable in a file name stops the run
there. The `writer` of `write` gets the file name with its variables and replaces them once,
`GenerateFunction` replaces them for its messages and creates the folder of the file.

## Sources, processors, filters and sinks

`StreamExecutor` passes every row through the steps in order. A **source** (`PipelineSource`, DL
type `Source`, e.g. `reader`) starts the stream of `execute`. A **processor** (DL type `Processor`,
e.g. `'distribution-based-data'`, `'sequence-generator'` or a benchmark) fills or computes data of
the row. A **filter** (`PipelineFilter`, DL type `Filter`) passes on the rows that satisfy its
condition and drops the others. The executor applies it with `stream.filter`. A **sink**
(`PipelineSink`, DL type `Sink`) passes the rows on unchanged and acts when the stream has ended:
the executor calls `streamEnded()` on every filter and sink in pipeline order after the last row
and before `close()`. A **stream processor** (`PipelineStreamProcessor`) processes the whole
stream instead of one row at a time: the executor calls `process(stream)`, e.g. for a step that
has to see all rows before it changes the first one (the preparation steps of the MLL, which fit
their parameters on the training data) or the limit of `write ... with n samples` (`Limit`).
`StreamExecutor.execute(pipeline, rows)` runs a pipeline without source on given rows, e.g. the
prediction pipeline stored with a surrogate model.

`PipelineInstantiator` (exported package `de.evoal.pipeline.api.executor`) creates the components one
after the other. If the `init` of a component fails, it closes the components created before it, so
that a file that an earlier `writer` opened is closed. `write` and `execute` close their components
when the run ends, also when it fails: an exception of `close()` is then added to the failure as
suppressed. A composite closes every child, also after one threw. A `writer` is a sink: it writes
each row and closes its file in `streamEnded()`. If the run fails, `close()` closes the file, which
keeps the rows written before, and logs a warning with the file and their number.

### Filters

Every filter has `'maximum-consecutive-rejections'` (no default): if it drops that many rows one
after the other, the run stops with an error that names the filter and the last violation, so a
filter that the data never passes cannot run forever on the endless source of `write`. At the end
of the stream, every filter logs how many rows it kept (`PipelineFilterImpl`).

- `'condition-filter'` keeps the rows for which its `'condition'` is true, e.g.
  `data 'x' < 0.7 OR data 'x' > 0.8`. The condition may only use data the step reads. Data of an
  enum is compared with the literals of this enum (`data 'c' != 'colour.red'`), and only an ordinal
  enum has an order. A missing enum value is unequal to every value and has no order, but a missing
  number still counts as 0.0.
- `'constraint-validation'` checks the rows against the data description of their read data: the
  annotations of the data and of their data types that have a checker (e.g. `@LowerBoundary`,
  `@UpperBoundary`), and the declarations `constraint(comparison, "group")` of the DDL modules
  that declare the read data (compiled by `ConstraintCompiler` of `de.evoal.optimisation.api`, a
  row satisfies one if g >= 0, g > 0 for `<` and `>`). For structured data
  (`data 'p' of instance T`), the annotations of T and its super types (e.g.
  `@MultiVariateConstraint`) are checked on the object of the row, and the annotations of the
  attributes of T on the attribute values of the object. This goes down the declared types: the
  objects of an attribute of type `instance U` or `array instance U` are checked by U in the same
  way, and a violation names its path, e.g. `'r'.'shape'.'width' (@LowerBoundary)`, with the index
  of a list element in the message (`'r'.'shapes'[1].'width'`). An object is checked by its
  declared type only, not by a subtype it may have. `@OneOf` and `@WithinBoundariesOf` are not checked, since
  a pipeline has no problem that gives the data. A row or an attribute without an object passes
  the checks of its type. An attribute of a DL type that the object does not set has its default
  (the DL default, otherwise 0, `false` or the first literal of its enum), since the attributes
  of DL types are not unsettable, and the default is checked. An `array array real` attribute is
  checked as nested lists, so a boundary applies to every element. A stop names the values of
  the row, an object with its type and attribute values, e.g.
  `'r' = 'rectangle' {'width' = -1.0, 'height' = 2.0}`. The step collects the checks of all
  declared types at start-up, once per type, so a type may contain itself. The annotations are
  checked by the runtime checkers of core (`ConstraintCheckers.forRuntime`). A violated
  annotation leads to the reaction to its `severity`, a violated declaration to the reaction to
  errors: `'error-reaction'` (default `drop`) and `'warning-reaction'` (default `keep`), each one
  of `drop`, `keep` (pass the row and log the number of such rows per constraint at the end) and
  `stop`. Stop takes precedence over drop, drop over keep. The run stops at start-up if an
  annotation can only be checked in the configuration (e.g. `@Requires`, or a
  `@MultiVariateConstraint` with a path expression), at any depth of the declared types, if a
  constraint compares data the step does not read or if a constraint is an equality. Generated
  data almost never satisfies g = 0 exactly, so compute the dependent data in a step instead.
  A read number without a value (a source such as `reader` leaves a missing value unset) passes its
  annotations and every constraint that uses it, as a row without an object passes the checks of
  its type. At the end of the stream, the step logs one warning with the number of rows that had
  such a number.
- `'rejection-sampling'` keeps a row with the probability p that its `'acceptance-probability'`
  computes from the read data (acceptance-rejection method, von Neumann 1951, Devroye 1986). It
  draws a uniform u in [0, 1) for every row from its own random stream (`RandomStreams`) and keeps
  the row if u < p, so the same seed keeps the same rows. The DL bounds the attribute to [0, 1]:
  a constant outside is rejected when the configuration is loaded, an expression of data is
  checked for every row and stops the run with an error.

A step that delivers rows from files extends `RowSource` (`reader`, `'memory-model-reader'`): as the
first step of `execute` it is the source, later in a pipeline it fills its written data in every row,
and it is a finite component. It leaves data without a value unset, also if an earlier step set it.

`'condition-filter'` and `'rejection-sampling'` evaluate their expression with
`ReadDataExpression`, which also rejects expressions on data the step does not read.

The generator never checks the DDL on its own. Only a `'constraint-validation'` step does.

Sinks share results as **pipeline values** (`PipelineValues`): one map per program, bound to the
variable `pipeline-values` of the outermost interpreter state, so values outlive loop bodies. A
value is plain data (lists, maps with camelCase keys, strings, numbers, booleans). A name may be
set once per execution (`write` or `execute`), and a later execution replaces it.

## Components

| DL module | Components |
|---|---|
| `de.evoal.pipeline.distributions` | `'distribution-based-data'` (processor), `'noise-data'` (processor), distributions `'normal-distribution'`, `'uniform-distribution'`, `'log-normal-distribution'`, `'truncated-normal-distribution'`, `'triangular-distribution'`, `'beta-distribution'`, `'exponential-distribution'`, `'gamma-distribution'`, `'weibull-distribution'`, `'bernoulli-distribution'`, `'binomial-distribution'`, `'poisson-distribution'`, `'categorical-distribution'`, `'gaussian-mixture-distribution'`, `'multivariate-normal-distribution'`, `'copula-distribution'`, point sets `'random-points'`, `'sobol-sequence'`, randomisations `'no-randomisation'`, `'random-shift'`, copulas `'independence-copula'`, `'gaussian-copula'` |
| `de.evoal.pipeline.benchmarks` | `ackley`, `forrester`, `rastrigin`, `rosenbrock`, `'weighted-sphere'`, `zdt1`, `zdt2` |
| `de.evoal.pipeline.sequences` | `'sequence-generator'` (processor) with `'expression-based-sequence'` |
| `de.evoal.pipeline.io` | `reader` (source), sinks `writer`, `'split-writer'`, `template` and `'csv-writer'`. `empty` is the internal source with which every `write` starts (`@Internal`) and evoal-lang rejects it in a file |
| `de.evoal.pipeline.split` | split schemes `'random-split'`, `'ordered-split'` and `'kennard-stone-split'` of `'split-writer'` and of `write ... split with`, and the distances between rows `'euclidean-distance'`, `'standardised-euclidean-distance'`, `'range-scaled-euclidean-distance'` and `'mahalanobis-distance'` (`RowDistance`) |
| `de.evoal.pipeline.statistics` | sink `'correlation-estimation'` |
| `de.evoal.pipeline.misc` | `constants` (processor), filters `'condition-filter'`, `'constraint-validation'` and `'rejection-sampling'`. `'limit'` is the internal step of `write ... with n samples` (`@Internal`) and evoal-lang rejects it in a file |
| `de.evoal.pipeline.optimisation` | `'benchmark-function'`: the benchmarks as optimisation function of a search. `'memory-model-reader'` (source) and `'tree-measures'` (processor) for the candidates of finished runs |

### Univariate distributions

A `'univariate-distribution'` (`UnivariateDistribution`) gives one value per sample and has a
quantile function F⁻¹ (`quantile`), which copulas use for their marginals.

- `'normal-distribution'`, `'uniform-distribution'` and `'log-normal-distribution'` sample
  directly from their random stream (`nextGaussian`, `nextDouble`).
- The others extend `InversionDistribution`: a sample is F⁻¹(u) of the next uniform number u of
  their stream (Devroye 1986), so a copula or a Sobol' sequence that maps its points through the
  quantile gives the same distribution. `init` reads the parameters (`configure`) and takes the
  stream of the CDI name (`name`).
  - `'truncated-normal-distribution'` (`TruncatedNormalDistribution`): μ + σ·Φ⁻¹(Φ(α) +
    p·(Φ(β) − Φ(α))) with the standardised bounds α and β. If both lie above μ, it computes on the
    mirrored side, where Φ is small and keeps its precision. An interval whose probability is 0 in
    double precision (bounds beyond about 37σ on one side) is rejected at start-up.
  - `'triangular-distribution'` (Kotz and van Dorp 2004), `'exponential-distribution'` and
    `'weibull-distribution'` have closed-form quantiles (`EvoalMath.log1p` for −ln(1 − p)).
  - `'gamma-distribution'` and `'beta-distribution'` use the numerical quantiles of Commons Math
    (absolute accuracy 1e-9), and the beta distribution is scaled from [0, 1] to [`lower`, `upper`].
- `'gaussian-mixture-distribution'` (`GaussianMixtureDistribution`, McLachlan and Peel 2000):
  F(x) = Σ wᵢ·Φ((x − μᵢ)/σᵢ). Brent's method (Commons Math, absolute accuracy 1e-12 of the
  largest σᵢ) solves F(x) = p below the median and S(x) = 1 − p with S(x) = Σ wᵢ·Φ((μᵢ − x)/σᵢ)
  above it, in [min(μᵢ − 40σᵢ), max(μᵢ + 40σᵢ)], and both tails keep their precision. The DL checks
  the non-negative weights and the positive σᵢ, and the class checks at start-up the equal lengths
  and the sum 1 of the weights (± 1e-9), and the weights and σᵢ once more.
- `DiscreteDistribution` (`'discrete-distribution'`, Johnson, Kemp and Kotz 2005) marks its
  value as discrete (`isDiscrete`), and its quantile is the smallest k with F(k) ≥ p.
  - `'bernoulli-distribution'` compares p with 1 − `p`, and `'binomial-distribution'` and
    `'poisson-distribution'` use the quantiles of Commons Math (Poisson: +∞ at p = 1).
  - `'categorical-distribution'` (`isCategorical`) searches the cumulative probabilities in the order
    of the list. The DL checks that no probability is negative, and the class checks at start-up
    values that are whole numbers or literals of one enum, one probability per value and the sum 1
    (± 1e-9), and the probabilities once more. It divides by the sum. A sample contains the position
    of a literal in its enum.
- The DL checks the parameters before the run (`@LowerBoundary`, `@UpperBoundary`,
  `@MultiVariateConstraint`), e.g. σ > 0 of the normal and log-normal distributions and
  `lower` < `upper` of the uniform distribution. The classes check σ and the bounds once more at
  start-up, for the Java API and for a value that a call computes, which evoal-lang does not
  check.
- `StandardNormal` gives Φ (Commons Math, from erfc) and Φ⁻¹ (Wichura's AS 241,
  doi:10.2307/2347330, relative error about 1e-16). Commons Math's own Φ⁻¹ computes
  erf⁻¹(2p − 1), which loses the digits of a small p.

### `'distribution-based-data'`

Every `Distribution` states the number of values per sample (`dimension`), which of them are
whole numbers (`isDiscrete`), which name categories (`isCategorical`) and which stand for the
literals of an enum (`enumOf`). A copula takes these from its marginals. `DistributionBasedData`
checks at start-up (`init`, after `setFeatures`) that the distributions give one value per written
data, that a discrete value goes to integer data and every other value to real data
(`EClassifierHelper`), and that a categorical value goes to nominal or ordinal data (the scale of the
data description, `EAnnotationHelper`). Data without a scale is nominal, the default of the DDL, and
typed data has the scale of its type. The literals
of an enum go to data of the same enum. It writes a discrete value as an `int`, a literal as a
literal, any other as a `double`.

`'noise-data'` (`NoiseData`) adds the i-th value of its distributions to the i-th read data and
writes the sum into the i-th written data. It reads all values before it writes the first, so
`reads [a, b] writes [b, a]` swaps them. Reading and writing the same data adds the noise in place,
writing other data keeps a noisy copy. The step reads as many data as it writes, all of them real,
its distributions give one value per written data and none draws the literals of an enum.
evoal-lang checks this before the run (values per sample as `Distribution.dimension()`: one for a
univariate distribution, the length of `means`, the number of `marginals`, the length of `lower`),
`init` once more for the Java API. A distribution type of a plugin directly under `distribution`
has unknown values per sample, evoal-lang then leaves the count to `init`.

### Steps that calculate

`constants`, `'sequence-generator'`, `'noise-data'` and the benchmarks extend `CalculatingComponent`,
whose `init` rejects data of enums and structured data in `reads` and `writes` at start-up.

### `'sequence-generator'`

`'sequence-generator'` (`SequenceGenerator`) writes the next value of each of its `sequences` into the
`variable` of the sequence, one value per row. The sequences advance in the order of the configuration,
so a sequence sees the new values of the sequences before it and the old values of those after it. The
first row gets the initial values.

- Every written data has exactly one sequence, and the `variable` of every sequence is written by the
  step. evoal-lang reports a violation before the run, `init` once more for the Java API. `variable` is
  an attribute of `'sequence-provider'`, so the check knows the data of every sequence type.
- The `'expression'` of an `'expression-based-sequence'` can only name the data of the sequences of the
  same step, since only their values are known to it. evoal-lang reports other data.

### `'memory-model-reader'` and `'tree-measures'`

`'memory-model-reader'` (`MemoryModelSource`) reads the candidates of a finished run from the folder of
its writer `'memory-model'`, one row per candidate, e.g. to evaluate the models of a search on other
data. `MemoryModelReader` of `de.evoal.optimisation.api` reads and checks the files, see "Reading a
memory model" in its README.

- The step writes search data and objectives of the run by their names, and the numbers of a candidate
  into the integer data of `iteration`, `individual`, `repetition` and `target`.
- `candidates` is a literal of `'model-candidates'` of `de.evoal.optimisation.core`, e.g.
  `'model-candidates.best-so-far'`. Imports are not transitive, so the generator file imports this
  module, and also the one with the types of the models.
- `folder` is the folder of one run or of all runs of an evaluation. With several repetitions (targets),
  `repetition` (`target`) is required, since the rows would look alike. A run that is no part of an
  evaluation has neither. The number of digits in a folder name follows the number of repetitions:
  `repetition-0` with 10 repetitions, `repetition-07` with 30.
- The step checks the folder, its data and the configuration in `init`, before the first row. Steps
  are created when `execute` runs, so earlier statements have already written their files.
- Models that refer to data of the problem (`@OneOf`) have the names of the data in the memory model. The
  step looks them up among the DDL modules that the generator or MLL file imports
  (`PipelineBlackboardEntries.IMPORTED_DATA_MODULES`), so the file imports the DDL module of the run, also if
  no step uses its data. A name that no imported module or more than one declares is an error. The entry
  differs from the one of a search, whose modules also add their constraints to `'constraint-validation'`.
- The files are read one after the other while the pipeline runs. To know whether there is another row,
  the step reads ahead.

`'tree-measures'` (`TreeMeasures`) calculates the size and the depth of a model as the fitness function
`'model-measures'` does. Both are missing in a row without a model.

In an MLL file, the space holds only the data of the learning task, so the steps are meant for
generator files.

### Uniform point sets and low-discrepancy sequences

A `'uniform-point-set'` (`UniformPointSet`) is a distribution whose samples are points of the box
[`lower`, `upper`) with uniformly distributed coordinates. `UniformPointSetBase` checks the bounds
(one pair per dimension), takes the next point of [0, 1)^d from the subclass and scales it to the
box. `'random-points'` (`RandomPoints`) draws independent uniform coordinates from its own random
stream.

A `'low-discrepancy-sequence'` is a uniform point set whose points cover the box more evenly than
independent uniform samples, and the i-th row gets the i-th point. `LowDiscrepancySequence` takes the
next point of the sequence from the subclass and randomises it.

- `'sobol-sequence'` (`SobolSequence`): Sobol' (1967) with the direction numbers of Joe and Kuo
  (2008) from Commons Math (`SobolSequenceGenerator`), up to 1000 dimensions. The first point,
  the corner `lower`, is kept (Owen 2022, doi:10.1007/978-3-030-98319-2_4). The points are evenly
  balanced for sample counts that are powers of two. A filter after the sequence breaks this.
- `'randomisation'` (no default) maps the points of [0, 1)^d before scaling (`Randomisation`):
  `'no-randomisation'` keeps them, so the seed is ignored, and `'random-shift'` (Cranley and
  Patterson 1976) adds one uniform vector Δ per sequence modulo 1. A sequence rejects
  randomisations it does not support (`supports`). A randomisation that needs the structure of a
  sequence, such as Owen's scrambling of digital sequences, would only be supported there.
- Every sequence takes its own random stream (`RandomStreams`), also without randomisation.
- One sequence has to fill all data that should cover the box together: separate sequences
  return the same points (up to their shifts), so their data would be strongly correlated.

### Copulas

A `'copula-distribution'` (`CopulaDistribution`) couples univariate marginals by a copula
(Sklar 1959, Nelsen 2006, Joe 2014): a sample takes the next point of `points`, applies the
`copula` and maps the j-th value uⱼ to the quantile Fⱼ⁻¹(uⱼ) of the j-th marginal. None of the
three attributes has a default.

- Marginals are `'univariate-distribution'`s (see above).
- `points` is a uniform point set on the unit cube (every lower bound 0, every upper bound 1)
  with as many dimensions as the copula needs (`Copula.pointDimension`), otherwise the
  configuration is rejected. With `'random-points'` the data is random, with a low-discrepancy
  sequence it covers the distribution evenly.
- `'independence-copula'` keeps the point. With a Sobol' sequence, this gives evenly covering
  data with any marginals.
- `'gaussian-copula'` (`GaussianCopula`) takes the correlation matrix R of the normal scores and
  maps u to Φ(A·Φ⁻¹(u)) with the symmetric square root A of R (`CorrelatedGaussianSampler`,
  which also accepts a singular R). R has to be symmetric, with ones on the diagonal and positive
  semi-definite, and it is rejected otherwise, not repaired. With normal marginals, the data has the
  Pearson correlation R. For any continuous marginals, Spearman ρ_S = (6/π)·arcsin(ρ/2) and
  Kendall τ = (2/π)·arcsin ρ (Kruskal 1958). A discrete marginal maps a range of normal scores
  to one value, and these ties lower the measured correlations, which the copula does not correct.
- A point with a coordinate 0 or 1 stops the run in two cases, e.g. the first point of a Sobol'
  sequence with `'no-randomisation'`, which is the origin. A `'gaussian-copula'` stops with its own
  error, since the normal score of such a coordinate is infinite. evoal-lang reports a
  `'gaussian-copula'` over a `'sobol-sequence'` with `'no-randomisation'` before the run. With the
  `'independence-copula'`, a coordinate 0 maps to the lower bound of a marginal, and to −∞ for a
  marginal without lower bound, whose non-finite value stops the run with an error. Use
  `'random-shift'` in both cases.
- Every marginal takes a stream of its type, so a later distribution of the same type in the
  configuration gets the next stream.
- `'multivariate-normal-distribution'` gives the same data as a Gaussian copula with normal
  marginals. It takes the covariance matrix instead of the correlation matrix and the marginals.

### `'correlation-estimation'`

Estimates the correlation of every pair of the data in `reads` and publishes the estimates as the
pipeline value `result`, a list with one map per estimate. It uses `CorrelationEstimator` of
`de.evoal.optimisation.api`, like the statistics writer `'correlation-statistics'`, so both give
the same values for the same data.

- Kind by the DDL scales (`CorrelationKind.of`): Pearson for cardinal and quotient data, Spearman
  (average ranks for ties) if one feature is ordinal. Pairs with nominal data are skipped. The
  value of an ordinal enum is the position of its literal. Other non-numeric data is rejected.
- A row without a finite value of one feature is left out for that pair only.
- Confidence interval by Fisher's z-transformation (R. A. Fisher, Metron 1, 1921, pp. 3-32):
  variance 1/(n−3) for Pearson. For Spearman `'confidence-interval'` selects
  `'bonett-wright'` (1 + r²/2)/(n−3) (D. G. Bonett, T. A. Wright, Psychometrika 65(1), 2000,
  pp. 23-28, the default) or `'fieller-hartley-pearson'` 1.06/(n−3) (E. C. Fieller,
  H. O. Hartley, E. S. Pearson, Biometrika 44(3/4), 1957, pp. 470-481).
- One estimate on all rows per pair and, with `ranges` for both features, one per combination of
  their ranges. The range of an ordinal enum consists of positions, starting at 0. The estimate
  cannot become a `'ranged-correlation'` of the DDL, which accepts no enums.
  `'minimum-correlation'` leaves out weaker estimates. Estimates without a coefficient are left out
  with a warning.
- Keys: `first`, `second`, `firstLower`, `firstUpper`, `secondLower`, `secondUpper`, `ranged`,
  `kind`, `n`, `coefficient`, `absoluteCoefficient`, `confidenceLower`, `confidenceUpper`,
  `confidenceLevel`, `intervalMethod`.

### `template`

Renders an Apache FreeMarker template (`template`) with the pipeline values in `values` into
`filename`. Locale `ROOT`, no localized lookup (the template and its includes are found by their
exact names, also after `<#setting locale=…>`), numbers with a point, at most 16 decimals and no
exponent (valid literals of the languages). A missing value is an error. Only plain data is
exposed (`SimpleObjectWrapper`), and `?new` and `?api` are disabled. FreeMarker is shipped with
core in `modules/` (`META-INF/evoal/credits.json` of `de.evoal.core.main`), so this plugin does not
ship it again.

### `'csv-writer'`

Writes the pipeline value `name`, a list of maps, to `filename`: one row per map, one column per
key in the key order of the first map, the keys as column names. Rows with different keys and
nested values are rejected, and an empty list writes an empty file.

## Examples

| Example | Shows |
|---|---|
| `generator` | sampling the Ackley function |
| `generator-multivariate-with-noise` | a multivariate normal distribution and noise |
| `generator-pipeline` | reading and recalculating all rows of a file (`with all samples`) |
| `generator-timeseries` | sequences |
| `generator-constraints` | keeping the samples that satisfy the DDL constraints (`'constraint-validation'`) |
| `generator-sample-counts` | training and test data of several sizes with a loop over the sample count |
| `generator-split` | the events of cases split into training and test data at random, with the cases as groups and their outcome as strata, and in their order |
| `generator-kennard-stone` | measurements split by Kennard-Stone into training data that covers the space of the inputs evenly and test data inside it |
| `generator-rejection-sampling` | data with the density 2x by rejection sampling (`'rejection-sampling'`) |
| `generator-sobol-sequence` | evenly covering data from a randomly shifted Sobol' sequence, compared with uniform data |
| `generator-gaussian-copula` | a normal and a log-normal variable coupled by a Gaussian copula on Sobol' points, Pearson vs. Spearman |
| `generator-distributions` | parts with properties from truncated normal, triangular, beta, Weibull, Poisson, categorical and Gaussian mixture distributions, integer and nominal data, a copula with a discrete marginal |
| `generator-enums` | drawing the literals of enums, also in a copula, filtering by them and reading them from a file |
| `correlation-estimation` | estimating correlations from data, rendering them into a DDL module and using them in a search |
| `memory-model-reader` | a search for models, then a pipeline that reads the best models of every iteration from the memory model and calculates their size and depth |
| `search-with-benchmark`, `search-with-benchmark-and-target`, `search-with-benchmark-and-training` | the benchmarks as optimisation function |
