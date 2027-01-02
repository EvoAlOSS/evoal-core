# Optimisation API: steps, run kernel, fitness pipeline and run events

This module holds what all optimisation algorithms share. This README describes the
eight parts an algorithm, step, function or listener author works with:

- the **step model** (`de.evoal.optimisation.api.steps`): an algorithm is a template of
  steps, the steps of its initialisation and of one iteration, and every step has one
  kind, e.g. selection or fitness calculation,
- the **run kernel** (`de.evoal.optimisation.api.run`): executes a template and records
  the memory model,
- the **problem data** (`de.evoal.optimisation.api.model`): the data that a problem gives
  with `given`, the provider that prepares it for each run, the names of its attributes
  that marked string attributes of models take, and the data that models refer to,
- the **fitness pipeline** (`de.evoal.optimisation.api.fitness`): turns the objectives of
  a candidate into the fitness the comparator compares,
- the **constraints** (`de.evoal.optimisation.api.constraints`): how the constraints of
  the DDL are measured and handled,
- **noisy evaluation** (`de.evoal.optimisation.api.evaluation`): how often a candidate of
  a non-deterministic function is evaluated and how its samples are aggregated,
- **parallel evaluation** (`de.evoal.optimisation.api.evaluation`): how the candidates of
  a batch are evaluated on several threads without changing the result,
- the **run events** (`de.evoal.optimisation.api.events`): what a run publishes to its
  listeners.

```
TemplateAlgorithm            (CDI bean of the DL type, e.g. 'random-search')
  └─ Template                (steps of the initialisation and of one iteration)
       └─ Step ... Step      (work on the SearchState)
OptimisationRun              (the kernel: loop, termination, budget, memory model)
  └─ RunEventDispatcher      (passes the run events to the listeners)
```

The random search plugin (`de.evoal.optimisation.random_search`) is the smallest
complete algorithm and the reference for the sections below. Local search and particle
swarm optimisation are written the same way.

## What the kernel does

`OptimisationRun.execute(criterion, procedure)` runs one optimisation:

1. starts the run events (`RunStarted`),
2. iteration 0: `IterationStarted(0)`, `procedure.initialise(events)`, then records the
   population (`IterationFinished(0)`),
3. while the procedure did not stop, the budget is not exhausted and the termination
   criterion agrees: `IterationStarted(n)`, `procedure.iterate(n)`, record the population
   (`IterationFinished(n)`),
4. `RunFinished`.

The kernel runs once per run scope. The times of the run start with `RunStarted`, so a second
`execute` in the same run scope fails with an `IllegalStateException` that says so. Every run opens
a new run scope (`SearchRunner`).

Recording an iteration means: every member of the population becomes an
`IndividualRecord` with the next id, its objectives (`output`) and its fitness (`fitness`,
one value per component, canonical minimisation), its lineage becomes a relationship to the
individuals of the previous iteration, plus one `Influence` per influence of the lineage
(targets of any earlier iteration), the ranks are added, and the best individual so far
(`Iteration.bestSoFar`) is updated. On an equal optimisation value, the earlier
individual stays the best.

The run keeps only what the next iteration needs. A relationship to the previous iteration
refers to an `IndividualStub` (id, values and the number of the iteration that holds the
record, but no relationships or properties), not to the record, so a record never keeps
an earlier iteration alive. `bestSoFar` is the record and keeps at most the one iteration
that contains it. Once an iteration is published, its members forget their predecessors
(`Candidate.forgetPredecessors()`, lineage `Lineage.RECORDED`). A recorded member keeps the
stub of its individual, so an influence can still refer to it as long as an algorithm holds
the candidate, e.g. as a personal best, and the stub goes away with it. The components of the
fitness are recorded once per run in `Execution.fitnessComponents`. The applications define
them from the fitness pipeline before the run (`ExecutionRecorder.defineFitness`). The
`'memory-model'` writer writes both. CSV writers and reports show the objectives only. The
best individual so far can be no member of any iteration, e.g., a candidate that was
re-evaluated and then left the population, or a candidate that an iteration evaluated before
an exhausted budget interrupted it (see
[An exhausted evaluation budget](#6-an-exhausted-evaluation-budget)). Its record
(`IterationRecording.outsideRanks`) is the one of the steps in the steps version and a record
related to the individuals of the previous iteration like a member in the final version, with
the same id. The final version of the memory model holds it after the members of the first
iteration that names it.

An algorithm therefore does not number iterations, check the criterion, assign ids,
build the memory model or call the statistics writers.

Before a run, `SearchRunner` writes the literature of the configuration (`RunLiterature`,
`citations.bib` in the output folder of the run) and names `<output folder>/provenance` as the
folder of the run's provenance (`RunRecord` of core, written by core's main class when the
application finished). `RunLiterature` walks the configuration with `ConfigurationLiterature`
of core. A `LiteratureContributor` (e.g. `SurrogateLiterature` for the model file of a
surrogate) adds what a configuration loads.

## Evaluations and runs

The applications that search (`heuristic-search`, `heuristic-search-evaluation`, the COCO
experiment of the benchmark suites) drive their runs with the `SearchRunner`:

```java
final OptimisationModule configuration = runner.setUp(olFile, Overrides.of(board));
runner.evaluate(outputFolder, () -> {
    for(int i = 0; i < repetitions; ++i) {
        runner.run(configuration, new RunParameters(i, outputFolder, position, target));
    }
});
```

- `setUp(olFile, overrides)` loads the OL file after the overrides of `core:override` changed its
  values (see the README of `de.evoal.core.main`) and sets the runtime model up. `Overrides.of(board)`
  of core gives them, an empty list if there are none. `setUp(olFile)` loads the file as it is, e.g.
  for the configurations of the COCO experiment, which get no overrides. An application that applies
  no overrides calls `Overrides.rejectIfGiven(board, name)` at its start, so that it stops if the
  command line gives some.
- `evaluate(outputFolder, body)` opens an **evaluation** (`@EvaluationScoped`, core): the
  state that the runs of an application share, e.g. the CSV files that every run appends to
  (`CsvStrategy`) and the columns of the `WriterContext`. The folder is the
  `CurrentEvaluation`. When the body ends, the evaluation-scoped beans are destroyed, so
  the CSV files are closed. `heuristic-search` is an evaluation with one run.
- `run(configuration, parameters)` opens a **run** (`@RunScoped`, core) of the evaluation.
  Without an open evaluation it fails. The `RunParameters` state the number of the run (it
  determines the random numbers), its output folder, its position in the evaluation setup
  and its target point. The components of the run read them from `CurrentRun`.
- Every run has its own run-scoped beans, so their state starts anew without a reset:
  `ExecutionRecorder`, `EvaluationService`, `EvaluationExecutor`, `IndividualIDGenerator`,
  `RunEventDispatcher`, `ConstraintEvaluation`, `ProblemCorrelations`, the metric
  contributors, the named random streams (`RandomService.random`) and the provider of the
  problem data (see [Problem data](#problem-data)). A component with state per run is
  `@RunScoped` as well.
- The scopes belong to the run, not to a thread. The `EvaluationExecutor` takes the scopes
  of the run to its threads (`ScopeControl.capture()`), so an evaluation or a particle move
  on another thread sees the beans of its run. A run-scoped bean that these threads use has
  to be thread-safe.

`evoal run <file.ol> --output <folder>` starts `heuristic-search`, and with `--runs <n>`
`heuristic-search-evaluation`, optionally with `--target-points <file>` (see the README of
`de.evoal.core.main`). The older scripts `bin/evoal-search.sh <execution-folder> <file.ol> <output-folder>`
and `bin/evoal-evaluate-search.sh <execution-folder> <file.ol> <output-folder> <n>` are wrappers of
`evoal run`.

`heuristic-search` and `heuristic-search-evaluation` write into
`<optimisation:evaluation-output-folder>/<name of the OL file>`, the name without a trailing
`.ol` in any case (`search.v2.ol` writes into `search.v2/`). A name without `.ol` is kept whole.
`heuristic-search-evaluation` runs the search `optimisation:evaluation-iterations` times per
target point (at least once, otherwise it fails with an `IllegalArgumentException`) and logs the
average duration of a run at level INFO.

The `ExecutionRecorder` of a run starts in the definition phase: when it is created, every
`MetricContributor` defines its metrics (`contributeDefinitions`), ordered by the name of
its class.

Every run records its times as integer metrics in milliseconds since 1970-01-01T00:00:00Z (Unix
time, UTC). The run-scoped contributor `RunTimes` (`api.run`) defines them and holds their names:

| Metric | Kind | Scope | Recorded |
|---|---|---|---|
| `run.start` | `measure` | execution | before the listeners get `RunStarted` |
| `iteration.end` | `counter` | iteration | with the other iteration metrics, before the listeners get `IterationFinished`, also for an interrupted iteration |
| `run.end` | `measure` | execution | before the listeners get `RunFinished` |

The times come from the `RunClock` of the run (a `@Dependent` bean of `RunClockProducer`, so every
run has its own). It reads the system clock once, at the start, and adds the elapsed time of
`System.nanoTime` to it, rounded down to whole milliseconds. So the times of a run never decrease,
even if the system clock is corrected during the run, and their differences are durations. A test
passes `new RunTimes(new RunClock(fixedClock, nanoseconds))`. The definitions follow the rule above:
after `constraint-evaluations`, `evaluations.real` and `evaluations.surrogate`, and before every
metric defined while the algorithm is created.

## Problem data

A problem can give data of its own with the optional clause `given`, e.g. the graph of a
routing problem or the fitness cases of a symbolic regression. The data is one object of a DL type
that extends `'problem-data'` ([core.dl](src/main/resources/de/evoal/optimisation/core.dl)).
A plugin or the DL module of the user defines the type. The type `'tsp-graph'` below is an
example and not part of EvoAl:

```
import "definitions" from 'de.evoal.optimisation.core';

module routing {
    type 'tsp-graph' extends 'problem-data' {
        file : string;
    }
}
```

In the OL file, `given` follows the goals and comes before `document`:

```
specify problem 'tour' {
    search for data 'tour'
    map with 'tour-length' {}
    and minimise data 'length'
    given 'tsp-graph' { file := "cities.txt"; }
}
```

The runtime model holds the object as `Problem.problemData`, a `Configuration` of its type.
All runs of a configuration share it, so components only read it. A component injects it:

```java
@Inject
@ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION, access = "problem.problemData")
private Configuration data;
```

Without `given` the value is null and the log has a warning. `execution-information.json` of
the memory model holds the data as `problemData` of `problem` if the problem gives any.

### Writing a problem data provider

A type of problem data may have a provider that prepares the data once per run, e.g. loads
the graph from its file. The provider is a bean that

- is named after the fully-qualified name of the type, `@Named("<module>.<type>")`,
- is `@RunScoped`, so that every run prepares the data anew,
- extends [AbstractProblemDataProvider](src/main/java/de/evoal/optimisation/api/model/AbstractProblemDataProvider.java)
  and prepares the data in `prepare`,
- calls `requireInitialised()` in every method that gives prepared data.

```java
@RunScoped
@Named("routing.tsp-graph")
public class TspGraphProvider extends AbstractProblemDataProvider {
    @Inject
    private AttributeHelper helper;

    private Graph graph;

    @Override
    protected void prepare(final EObject configuration) throws InitializationException {
        final String file = helper.lookup(configuration, "file");
        graph = Graph.read(file);
    }

    public Graph graph() {
        requireInitialised();

        return graph;
    }
}
```

Components inject the concrete class, e.g. `@Inject TspGraphProvider graph;`, and get the
instance of their run. The threads that evaluate the candidates of a run share it, so the
prepared data must not change after `prepare`. A provider of EvoAl is `SymbolicRegressionData`
of the genetic programming plugin, which reads and checks the fitness cases of
`'symbolic-regression'`.

At the start of each run, `SearchRunner` looks up the provider
([ProblemDataProviders](src/main/java/de/evoal/optimisation/api/run/ProblemDataProviders.java))
and initialises it with the data. It does so before the fitness pipeline and the algorithm
are created, so their components can use the data in `init`. The lookup goes from the type of
the data up its DL supertypes to `'problem-data'`, so `'my-tsp' extends 'tsp-graph'` gets the
provider of `'tsp-graph'`.

- At most one type of the chain from the type of the data up to `'problem-data'` may have a
  provider. Components inject the concrete provider class, which a provider of a subtype would
  make ambiguous. Two providers in one chain stop the run with a message that names both types
  and both provider classes.
- A type without a provider is allowed. The run logs it, and components read the
  configuration themselves.
- A provider that is not `@RunScoped`, that cannot be created or that fails in `prepare` stops
  the run with a message that names the problem and the type.
- A component that asks a provider for data that the problem does not give gets an
  `IllegalStateException`.

### Attribute names from the problem data

A string attribute of a model type can take the names of the attributes of a type that the
problem gives, e.g. the inputs of a regression in a tree of genetic programming. The attribute
is marked with `@AttributeName` ([core.dl](src/main/resources/de/evoal/optimisation/core.dl)),
whose `'problem-data'` names the attribute of the problem data that holds structured data. The
names are the attributes of the type of that data, in their order:

```
type 'regression-inputs' { x0 : real; x1 : real; }
type 'my-regression' extends 'problem-data' { inputs : data; }
type variable extends term { @AttributeName { 'problem-data' := "inputs"; } 'input' : string; }
```

```
data 'inputs' of instance 'regression-inputs';
...
given 'my-regression' { inputs := data 'inputs'; }
```

A class of an Ecore metamodel carries the same marking as the annotation
`https://evoal.de/v202704/models/optimisation/attribute-name` with the detail `problem-data` on
the attribute (core knows the source, so it logs no warning about it). The names are strings,
since they name the attributes of a type. A model refers to data itself with `@OneOf`
([References to data of the problem](#references-to-data-of-the-problem)).

- `AttributeNameMarks` (`api.models`, application-scoped) reads the marking of an attribute on
  both routes: for a DL type from the parsed attribute that the attribute mapping of the
  generated attribute refers to, for an Ecore class from the annotation (a source of an earlier
  version is accepted).
- `AttributeNames` (`api.models`, one instance per component and so per run) reads the problem
  of the run from the runtime model only when it meets a marked attribute, so a run without
  marked attributes reads nothing and logs nothing (the `@ConfigurationValue` of
  `problem.problemData` would warn without `given`). `problemOf` says why a marked attribute gets
  no names: it is no string, the problem gives no data, the data has no such attribute, the
  attribute holds no structured data, or its type has no attributes. An optional attribute
  (`optional` in a DL type, lower bound 0 and `unsettable` in an Ecore class) may stay without
  value. `valuesIn(model)` lists the distinct values of the marked attributes in the order of the
  objects.
- `ValueDrawer` draws a name uniformly and a single name without a random number, so with one
  input the builder (initialisation, subtree mutation, repairs) draws the same random numbers as
  for a type without attributes. `drawOther` draws another name, a single name stays.
  It gets the names through the interface `AttributeNameSource` of `api.builder` (whether an
  attribute is marked, its names, why it has none), which `AttributeNames` implements, so the
  builder does not depend on `api.models`. `ModelCandidates.values()` passes the names of the
  run in. The test constructors of
  `ModelCandidates` and `new ValueDrawer(FeatureBoundaries)` have no names, so a marked string
  stays undrawable there.
- The problems of a marked attribute are problems of the `ModelTypes`, so `'random-population'`,
  the model limit checks and the operators of a `'model-chromosome'` stop the run at its start
  with the attribute, its type and the problem in the message.
- `'random-reset-mutation'` redraws the marked attributes like the other drawable attributes.
  It draws a random number per gene, and a marked attribute is a gene also with one input, so
  its random numbers change with the marking.
  The other value mutations leave strings alone, and the structural operators move subtrees, so
  the values stay names.

### References to data of the problem

An attribute of the type `data` can refer to one of the data that the problem gives, e.g. to the
signal that a formula compares. `@OneOf` names the list of the data, and `@WithinBoundariesOf` gives a
number the boundaries of such data
([core.dl](src/main/resources/de/evoal/optimisation/core.dl)):

```
type 'stl-problem' extends 'problem-data' { signals : array data; time : data; }
type comparison extends formula {
    @OneOf { values := 'stl-problem'.signals; }
    signal : data;
    @WithinBoundariesOf { feature := self.signal; }
    threshold : real;
}
type eventually extends formula {
    @WithinBoundariesOf { feature := 'stl-problem'.time; }
    start : real;
    ...
}
```

```
given 'stl-problem' { signals := [data 'speed', data 'load']; time := data 'time'; }
```

The annotations name an attribute and are never evaluated (DL type `expression`). `evoal-lang` checks
them and the data of `given` when the configuration is loaded, so Java does not check them again. A class
of an Ecore metamodel has texts instead, which `evoal-lang` does not see:

| Annotation of the `.ecore` file | Where | Detail |
|---|---|---|
| `https://evoal.de/v202704/models/optimisation/one-of` | a single-valued reference of the type `ecore::EStructuralFeature` without containment | `values`: `<full name of the DL type>.<attribute>`, e.g. `stl.stl-problem.signals` |
| `https://evoal.de/v202704/models/optimisation/within-boundaries-of` | an `int` or `double` attribute | `feature`: the same, or `self.<feature>` for a reference of the same class |

`DataReferences.problemOf` applies the rules of `evoal-lang` to them, and the run stops at its start with
the class, the feature and the reason.

- **The value** is the feature of the data (`EStructuralFeature`). In the class of a DL type, the
  reference is an `EAttribute`, in an Ecore class an `EReference` without containment.
  `ModelFeatures.isData` recognises both, and `ModelFeatures.valuesOf` lists them with the attributes.
  Code that goes over the values of a model uses `valuesOf` or `AttributeSlots` and not only
  `getEAllAttributes`.
- `DataReferenceMarks` (`api.models`, application-scoped) reads what the annotations name on both routes.
  `DataReferences` (`api.models`, one instance per component and so per run) reads the problem of the run
  when it meets the first reference, like `AttributeNames`. The builder gets it through the interface
  `DataReferenceSource` of `api.builder`.
- **Boundaries:** `ValueDrawer.boundariesOf(object, attribute)` gives the boundaries of a number in its
  object. Those of the data and the attribute's own `@LowerBoundary` and `@UpperBoundary` are combined: the
  tighter one applies on each side, at equal values the exclusive one. The result is inclusive, for an `int`
  rounded inwards and cut to the range of `int`. Everything that reads the boundaries of a model attribute
  has to use this method, since `FeatureBoundaries` only knows the attribute's own ones. The scale does not
  follow the data, so it needs a `@Scale` of its own.
- **Drawing:** the builder gives an object its references first and then the other attributes in their order.
  The data is drawn uniformly, a single one without a random number. Types without references draw the same
  random numbers as before.
- An array of data cannot be drawn, and neither can an attribute of the type `data` without `@OneOf`.
- The memory model has the name of the data, and so does the template of `'text-template'`.
  `'model-xmi'` rejects a metamodel with references to data, since the data is in no file that another
  tool could read. How a reader finds the data again is described in
  [Reading a memory model](#reading-a-memory-model).
- The scenario `ea-data-references` of `de.evoal.optimisation.ea` covers references in a run.

## Writing an algorithm

### 1. The DL type

Declare the configuration of the algorithm as a DL type that extends `'algorithm'`. The
file lives in `src/main/resources/<module path>.dl`, e.g.
`de/evoal/optimisation/random_search/optimisation.dl` for the module
`de.evoal.optimisation.random_search.optimisation`:

```
module de.evoal.optimisation.random_search.optimisation {
	type 'random-search' extends 'algorithm' {
		@LowerBoundary { boundary := 1; }
		'samples-per-iteration' : integer;
	}
}
```

`'algorithm'` already brings `'initialisation'`, `'comparator'`,
`'optimisation-function'`, `'stopping-criteria'`, `'fitness-pipeline'` and
`'candidate-checks'`.

### 2. The algorithm class

Extend `TemplateAlgorithm` and name the bean `<DL module>.<type name>`:

```java
@Dependent
@Named("de.evoal.optimisation.random_search.optimisation.random-search")
public class RandomSearchAlgorithm extends TemplateAlgorithm {
    @Inject
    private Evaluator evaluator;

    @Inject
    private AttributeHelper helper;

    @Inject @Named("initial")
    private InitialCandidatesProvider provider;

    private int samplesPerIteration;

    @Override
    protected void configure(final EObject configuration) {
        samplesPerIteration = helper.<Integer>lookup(configuration, "samples-per-iteration");
    }

    @Override
    protected Template template() {
        final List<Step> steps = List.of(new SampleCandidates(provider, samplesPerIteration),
                                         new EvaluateCandidates(evaluator),
                                         new ReplacePopulation());

        return new Template(steps, steps);
    }
}
```

The listing is the minimal algorithm. The plugin also offers checks of new candidates, see
[Candidate checks](#candidate-checks).

`TemplateAlgorithm` creates the termination criterion from `'stopping-criteria'` (see
[Stopping criteria](#stopping-criteria)) and the candidate checks from `'candidate-checks'`
(see [Candidate checks](#candidate-checks)), then calls `configure`. Throw an
`InitializationException` there if the configuration cannot be used, e.g. because the search
space has variables the algorithm cannot handle. `template()` is called once per run and must
return a new template.

The provider of the initial candidates is injected with `@Named("initial")`:
`InitialCandidatesFactory` creates it from the `initialisation` of the algorithm's
configuration. It is the only producer of `InitialCandidatesProvider`.
Configuration values are injected with `@ConfigurationValue(entry, access)`
(`ConfigurationValueProducer`). Numbers are converted to the type of the field without
losing information (`NumericConversions`), e.g. a `long` value for an `Integer` field, and a
value that does not fit fails with an `IllegalArgumentException` that names the path. An
optional attribute without a value and without a default gives null and a warning in the log.
A required attribute without a value fails. A primitive field (`int`, `double`, `boolean`)
cannot hold null, so an optional attribute without a value fails there with an
`IllegalStateException` that names the attribute and the component.

### 3. Steps

A step has one of the kinds of the step model. The kind is the interface it implements.
Together with `description()` it describes the step in the memory model (e.g.
`Initialization: sample 20 candidates`).

| Kind | Purpose | Examples |
|---|---|---|
| `Initialization` | creates candidates | `SampleCandidates` |
| `Selection` | chooses candidates to work on | the parent selection of the EA (`GenerationSteps.selectParents`), `SelectParents` (CMA-ES) |
| `Adaption` | creates changed candidates | `OfferNeighbours` (local search), moving the particles (PSO) |
| `FitnessCalculation` | evaluates candidates | `EvaluateCandidates` |
| `Acceptance` | decides which candidates form the population | `ReplacePopulation`, `AcceptNeighbour` (local search) |
| `ParameterAdjustment` | changes the parameters of the strategy | `AdjustAcceptingStrategy` (local search), ARPSO direction |
| `Check` | tests candidates and reacts to failures | `CheckPopulation`, `CheckNewCandidates` |

The loop over the iterations and the increment of the iteration number are not steps but
the kernel's main loop.

Reusable steps in this module:

- `SampleCandidates(provider, count)`: the next `count` candidates of the provider become
  the current candidates. All executions share one stream of the provider.
- `EvaluateCandidates(evaluator)`: evaluates the current candidates that are not evaluated
  yet, in their order.
- `EvaluateCandidates.untilAccepted(evaluator, acceptable)`: evaluates the offered candidates
  one after the other until `acceptable` accepts one. Candidates after it are neither created
  nor evaluated.
- `EvaluateCandidates.inBlocks(evaluator, blockSize, acceptable)`: creates the offered
  candidates in blocks of up to `blockSize` and evaluates every block together, in parallel if
  the function allows it (`Evaluator.evaluatesInParallel()`). `acceptable` tests the
  candidates of a block in offered order until it accepts one. The candidates of the block
  after it are evaluated but never tested: they are discarded and get the individual property
  `discarded` (`EvaluateCandidates.DISCARDED`), which the creator of the step defines with
  `EvaluateCandidates.defineDiscarded(recorder)` while the algorithm is created. No later
  block is created. With a `cut-off` budget a block is cut to the candidates that the budget
  covers, and a move to one of them ends the step without the exhaustion.
- `ReplacePopulation`: the current candidates become the population.

Always evaluate through an `Evaluator` (package `api.fitness`). It calls the
`EvaluationService`, which counts the evaluations, enforces the evaluation budget and
publishes `IndividualEvaluated`. Then the fitness pipeline computes the fitness and the
comparator the optimisation value. The result is an `Evaluation` (output, fitness,
optimisation value).

### 4. The search state

The steps of a template work on one `SearchState`:

- `getPopulation()`: the evaluated candidates the algorithm holds,
- `getCandidates()`: what the current iteration works on, e.g. sampled candidates, then
  their evaluation,
- `getOffered()` / `getAccepted()`: candidates that are created only when a step consumes
  them (e.g. the neighbours of a local search) and the one that was accepted,
- `strategy(key)` / `setStrategy(key, value)`: further values of the algorithm, e.g. a
  temperature, under a typed `StateKey`,
- `stop()`: the search cannot continue (e.g. no acceptable neighbour), and the kernel
  records the iteration and ends the run.

If the state of an algorithm lives in its own objects, as the particles of a swarm do, the
steps work on these objects and the template overrides `members()` to describe them as
candidates (see `ParticleSwarmAlgorithm`).

### 5. Candidates and lineage

A `Candidate` is a point of the search space with its evaluation. It is identified by
its object, not by its values: the `Lineage` of other candidates refers to it, and the
kernel maps it to its individual.

- `new Candidate(input, lineage)` creates an unevaluated candidate,
  `Candidate.evaluated(input, evaluation, lineage)` an evaluated one. The evaluation is
  set once, and `output()`, `fitness()` and `value()` read its parts.
- `Lineage.NONE` for initial or sampled candidates, `Lineage.identity(c)` for an
  unchanged candidate, `Lineage.mutation(c)` for a changed one,
  `Lineage.recombination(parents)` for a combination, and `Lineage.replacement(c)` for a
  candidate that took the place of `c` (e.g. after a failed check).
- `lineage.withInfluence(role, targets)` adds candidates of earlier iterations that
  influenced the candidate without being its predecessors, e.g. the personal best that
  attracts a particle. The kernel records each as an `Influence` relationship besides the
  relationship of the lineage, with the role as the property `role`: the final version those of
  `lineage()`, the steps version those of the step lineage, which is the same unless the
  candidate has a step lineage of its own. An algorithm that records influences defines that
  property with `Lineage.defineInfluenceRole(recorder)` while it is created (a second call does
  nothing). Every target must be a member of an earlier iteration or an unchanged copy of one.
- Every member of a population must be evaluated.
- After every iteration the template replaces each member by a `survivor()`: a copy with
  an identity lineage whose age is one higher. A member that no step replaces is therefore
  recorded as the same candidate in the next iteration. Steps create new candidates with a
  lineage to the members they come from. A new candidate has age 0. A member of a
  recorded iteration has forgotten its predecessors: it can be the predecessor of a new
  candidate, but it cannot be a member again (the kernel rejects it). Carry it over with
  `survivor()`.
- Further details go into properties: `candidate.setProperty(name, value)` for the
  individual, `lineage.withProperty(name, value)` for the relationship. A value is a
  `Long`, `Double`, `String` or `Boolean`, or a `List` of one of these. Every name is
  defined once per run with `ExecutionRecorder.defineProperty` (name, scope, value type,
  list, description), while the algorithm is created. The kernel rejects undefined names and
  values of another type.

The population of an iteration is ranked by optimisation value (`Ranking.byValue`).

### 6. An exhausted evaluation budget

With an `'evaluation-budget'` criterion and `'exhaustion' := 'budget-exhaustion.cut-off'`,
the `EvaluationService` throws an `EvaluationBudgetExhaustedException` when the budget runs
out. Let it pass through the steps. The kernel catches it, records the iteration with the
population as it is at that point, and ends the run. A step that changes the population or
the strategy state before the evaluation has to leave both consistent, e.g. particles that
were not evaluated undo their move.

The candidates that the steps of the interrupted iteration evaluated within the budget are
not lost (`BestSoFarTracker.updateInterrupted`):

- The ranks hold the population as it is, e.g. the population of the previous iteration
  when the budget ran out while the offspring were evaluated.
- The evaluated outputs of the steps that are new candidates compete for the best individual
  so far, after the members and in execution order. On an equal value the earlier one stays
  the best. An output that continues a member of the previous iteration by its identity
  lineage, e.g. a re-evaluated copy, is no new candidate. Under a rule that follows the
  estimates it is an estimate of that member. A discarded candidate of
  `EvaluateCandidates.inBlocks` never competes, since the acceptance never tested it.
- The steps version of the memory model holds all evaluated candidates in the steps. The
  final version holds a cut-off candidate only if it becomes the best individual so far.
- The iteration has the metric `interrupted` with the value 1
  (`EvaluationService.INTERRUPTED_METRIC`), defined with the first `cut-off` budget of the
  run.

### 7. Candidate checks

See [Candidate checks](#candidate-checks): state the check points the algorithm offers in
`checkPoints()` and place the steps of `populationChecks(evaluator)` and
`newCandidateChecks()` at them.

### 8. The plugin

- `module-info.java`: `requires de.evoal.core.main`, `de.evoal.models`,
  `de.evoal.optimisation.api`, `jakarta.inject`, `jakarta.cdi`, `org.eclipse.emf.ecore`,
  and it `opens` the module's root package and opens the bean packages `to weld.core.impl`.
- `src/main/resources/META-INF/beans.xml` with `bean-discovery-mode="annotated"`.
- `pom.xml`: dependency on `optimisation.api` with scope `provided`.
- Register the module in `plugins/pom.xml`, in `core/de.evoal.releng.regressions/pom.xml`
  and `core/de.evoal.releng.jacoco/pom.xml`, and in `RELEASE_PLUGINS` in
  `ci/create-release.sh`.
- Regressions go to `src/test/regressions/<name>/` (`search.ol`, `search.ddl`,
  `expected/`), see the README of `de.evoal.releng.regressions`. Examples go to
  `src/main/examples/<name>/`.

## Stopping criteria

A stopping criterion is a DL type that extends `'stopping-criterion'` and a class that
implements the generated `TerminationCriterion` (`shouldTerminate(iteration)`), usually by
extending `TerminationCriterionImpl`. The kernel asks the termination criterion of the run
after every recorded iteration.

- `TerminationCriterionProducer` creates the termination criterion of an algorithm, an
  `AnyOfCriterion` of its `'stopping-criteria'`. The `init` of a criterion only reads its
  configuration.
- A criterion that limits the evaluations implements `BudgetDeclaring`
  (`api.evaluation`): `'evaluation-budget'` (`EvaluationBudgetCriterion`) and the
  combinations `'any-of'` and `'all-of'` (`CriteriaCombination`), which pass the call on to
  their criteria. Only the producer calls `declareBudget(EvaluationService)`, once for the
  termination criterion of the run. The criteria that a statistics writer creates therefore
  only observe the run.
- `EvaluationService.limit` allows one limit per `EvaluationCount`. Two budgets that count
  the same evaluations, e.g. one at the top level and one inside `'any-of'`, fail when the
  algorithm is created. Budgets of different counts apply together. The first `cut-off`
  budget also defines the iteration metric `interrupted`.
- A criterion with an iteration maximum implements `IterationBudgetReporting` (`api.run`,
  `OptionalLong maximumIteration()`): `'iteration-count'` reports its `'maximum-iterations'` n.
  The contract: a criterion that reports n is satisfied in every iteration from n on, so it stops
  the run at the latest after iteration n whatever the other criteria do, and `'all-of'` can report
  the largest maximum. `'any-of'` reports the smallest maximum among its criteria that have one,
  `'all-of'` the largest, but only if every one of its criteria has one. Every other criterion,
  and every criterion without the interface, has no maximum. A plugin criterion with an iteration
  maximum implements the interface. The interface is not related to `BudgetDeclaring`. The check
  of `'linear-decrease'` in the DL file of local search follows another rule: it takes the
  `'iteration-count'`s at the top level and inside `'any-of'`s and ignores `'all-of'`.
- The producer states the plan of the run. Before it declares the budgets, it defines the four
  execution metrics `iterations.budget` (`IterationBudgetReporting.METRIC_NAME`, definition
  `IterationBudgetReporting.budgetDefinition()`), `evaluations.real.budget`,
  `evaluations.surrogate.budget` and `evaluations.all.budget`
  (`EvaluationCount.toBudgetDefinition()`), in this order and in every run. `limit` records the
  value of a budget (and defines its metric only if no producer did, e.g. in a test), and the
  producer records `iterations.budget` if the termination criterion has an iteration maximum. A
  second call in the same run fails, since a metric cannot be defined twice. The values are in
  `metrics` of `execution-information.json` and of `execution-finished.json`.
- A criterion that can judge a single individual implements `IndividualStoppingCriterion`
  (`api.model`, `isSatisfied(iteration, individual)`), and its DL type extends
  `'individual-stopping-criterion'`. `'target-value'` (`TargetValueCriterion`) is the first
  one: an individual reaches the target if it is feasible and strictly below the target in
  the canonical direction. The run stops when the best individual so far reaches it.

## Candidate checks

A candidate check (`api.checks.CandidateCheck`, DL type `'candidate-check'`) tests
candidates and reacts to the ones that fail (`'check-reaction'`): `warn` reports the
failure, `replace` puts a new candidate in place of the failed one, `resample` redoes the
variation of a failed new candidate or takes a new sample (algorithms with a `Resampler`),
and `repair` changes the candidate with the repair strategy of the check
(`CandidateCheck.repair()`). The checks are configured in `'candidate-checks'` of every
algorithm and run in their configured order (see [Several checks](#several-checks)).

Every check type defines its check point:

| Check point | Step | When | Replacement |
|---|---|---|---|
| `NEW_CANDIDATES` | `CheckNewCandidates` | after the variation or the sampling, before the evaluation, so a failed candidate costs no evaluation. Algorithms with an initial population also check the initial candidates | not evaluated. No predecessor, the property `reason` on the individual |
| `POPULATION` | `CheckPopulation(evaluator)` | as the last step of an iteration | evaluated by the step. `Lineage.replacement(member)` with the property `reason`, or, for a member that is new in the iteration, no predecessor and `reason` on the individual |

A replaced candidate that is not recorded in the memory model has no individual, so the
replacement cannot refer to it.

`TemplateAlgorithm` creates the checks with the `CandidateCheckProducer`. It rejects the
configuration with an `InitializationException` if a check does not support its reaction,
if the algorithm does not offer its check point (`checkPoints()`, none by default), or if
the algorithm does not support a reaction of the check, also as the fallback of a repair
(`reactions()`, all by default). An algorithm places the steps of
`populationChecks(evaluator)` and `newCandidateChecks()` at its check points. Both are empty
if no check is configured, so the recorded steps do not change. Local search offers
`POPULATION`, particle swarm optimisation offers none. Random search offers `NEW_CANDIDATES`
with all reactions. Its `SampleCandidates` step is the `Resampler`: `resample` takes the next
candidate of the `'initialisation'`. The evolutionary algorithm offers both check points and
checks its initial candidates with `sharingSources(childChecks, sample)`: the same checks with
the same replacement sources, and the `SampleCandidates` step of the initialisation as
`Resampler` (`resample` of an initial candidate takes the next candidate of the
`'initialisation'`). CMA-ES (`de.evoal.optimisation.cma_es`) offers `NEW_CANDIDATES` with the
reactions `warn` and `resample` only (a new sample of its distribution): a replaced or repaired
candidate is not a sample of the distribution and would bias its update.

`resample` and `repair` try at most `'maximum-attempts'` times. A resampled candidate has
the property `attempts` and keeps all its other data (`Candidate.withProperty`: lineages, age,
evaluation, measured violations, properties). A repaired candidate keeps the
lineage of the failed one with the properties `repair` (strategy) and `attempts`, or has them
itself without a predecessor. If the repair fails, the fallback of the repair
(`Repair.fallback()`: `warn`, `replace` or `resample`) reacts to the original candidate.

`attempts` belongs to the last check that created the candidate again or repaired it, and
overwrites the number of an earlier check. After `resample`, it is the number of variations or
samples of that check, counting the failed candidate as the first one, also if an earlier attempt
was kept. After `repair`, it is the number of repair attempts. A candidate with `repair` can also
have been created again, or kept after such attempts. Then `attempts` counts the creations.

Replacements come from the `'replacement-source'` of the check. Every check states its source,
also one whose reaction never replaces (#311: no default and no fallback to the
`'initialisation'` of the algorithm), but only `replace` and a `replace` fallback of a repair use
it. Each check takes the replacements from one stream of its source per run, so
`'random-population'` continues to draw new candidates. The sources of given candidates
(`'specify-candidates'`, `'candidates-from-file'`) repeat their candidates, which is logged as a
warning. They cannot give models yet: `GivenInitialCandidates.init` stops the run if the search space
has structured data. A search space with structured data needs a `method` in every `'random-population'`,
also in a replacement source, see [Model candidates](#model-candidates).

### Several checks

`CheckStep` runs the checks in their order, each one over the whole list. A check tests the
candidates as the checks before it left them.

- `resample` (also as the fallback of a repair) accepts a new attempt if it passes the check that
  failed and all checks before it, so a later check does not undo an earlier one. A check before it
  with the reaction `warn` is left out. One with the reaction `repair` repairs the attempt first.
  If the repair fails, the attempt is rejected, whatever the `'repair-fallback'` of that check is.
  If it succeeds, it can change an attempt that an earlier check has already passed, as in the
  normal pass, and that check does not test the attempt again. After the last attempt, the step
  keeps the last one that passed the checks before, or the failed candidate itself if there is
  none, and logs a warning with the reason of the kept one.
- A repaired candidate is tested again by its own check only, a replacement only by the checks after
  it. Several repairs can therefore undo each other, and a replacement can be a duplicate.

So a check that compares candidates, such as `'duplicate-check'`, belongs at the end of the list. The
repairs of `'maximum-depth'` and `'maximum-size'` do not know the nesting limits and can insert a
counted object, so `'maximum-nesting'` comes after them: `'maximum-depth'`, `'maximum-size'`,
`'maximum-nesting'`, `'duplicate-check'`. Its own repair can insert a subtree that is deeper or larger
than the other two checks allow, if the smallest subtrees without counted objects are large.

### Checks of this module

- `'maximum-age' { iterations; reaction; 'replacement-source'; }` (`POPULATION`: `warn`,
  `replace`): fails a member whose age (`Candidate.age()`, the number of iterations it was
  carried over unchanged) exceeds `iterations`. In simulated annealing, `replace` is a random
  restart after `iterations + 1` iterations without an accepted neighbour. Hill climbing and
  threshold accepting end at the first one.
- `'constraint-check' { group; reaction; 'replacement-source'; repair; 'repair-fallback'; }`
  (`NEW_CANDIDATES`: all reactions): fails a candidate that violates a constraint of the group,
  see [Constraints](#constraints).
- `'maximum-size' { size; reaction; 'replacement-source'; 'repair-fallback'; }` and
  `'maximum-depth' { depth; ... }` (`NEW_CANDIDATES`: all reactions): fail a candidate with a model
  of too many objects or of a too large depth, see [Model candidates](#model-candidates).
- `'maximum-nesting' { 'nesting-limits'; reaction; 'replacement-source'; 'repair-fallback'; }`
  (`NEW_CANDIDATES`: all reactions): fails a candidate with a model that nests the objects of a type
  more often than its `'nesting-limit' { subtype; limit; }` allows (#420), see
  [Nesting limits](#nesting-limits).
- `'duplicate-check' { reaction; 'replacement-source'; }` (`NEW_CANDIDATES`: `warn`, `replace`,
  `resample`): fails a candidate whose search data equal those of a member of the population or of
  an earlier new candidate. It compares the decoded values with `EcoreUtil.equals`, models as
  trees, and only the inputs with the same hash (`ModelTrees.hash`). An unchanged copy of a parent
  is a duplicate too.

### Writing a check

A new check type extends `AbstractCandidateCheck` (reads `reaction` and
`'replacement-source'`), is a `@Dependent` bean named after its DL type, and declares its
check point, its supported reactions and `test(candidate)`, which returns why the
candidate failed.

A check that compares candidates implements `test(candidate, others)` instead, as `DuplicateCheck`
does. The step calls only this method, whose default calls `test(candidate)`. `others` is an
unmodifiable view of the candidates that the check has already handled: the current population (at
the check point `NEW_CANDIDATES`, empty for the initial candidates) and the candidates of the list
before the tested one. When a later check creates a candidate again, the checks before it get the
population and all other candidates of the list.

## Model candidates

Structured data in the search space (`data 'policy' of instance policy`) is a model: a tree of
objects of the DL type, its subtypes and the types of its attributes. `EClassProvider` maps it to
a containment reference of the space class. `DynamicEClassProvider` maps `instance T` and
`array instance T` to containment references, the element counts (`@MinimumNumberOfElements`,
`@MaximumNumberOfElements`) to the multiplicities, the boundaries to `FeatureBoundaries` and the
scale (`@Scale`, the scale of an enum, else nominal) to `FeatureScales`.

The package `de.evoal.optimisation.api.builder` builds random models. It uses only the
reflective EMF API, `ModelTypeSource` (concrete subtypes, optional features),
`AttributeNameSource` (the names of the attributes marked with `@AttributeName`) and
`DataReferenceSource` (the data of the attributes marked with `@OneOf` and the boundaries of those
with `@WithinBoundariesOf`), so other sources of classes than the DL can use it:

- `ModelTypes` computes per concrete class the minimal depth and size of a tree (fixpoints over
  the required containments) and the maximal depth (unbounded for recursive classes), and
  collects the problems that keep a model from being built.
- `ModelBuilder` builds a tree with a `TreeMethod` (`Grow`, `Full`, `RampedHalfAndHalf`, after
  Koza 1992 and Poli, Langdon and McPhee 2008, section 2.2) within the depth limit of its plan
  and the size limit of the `BuildSettings`. `build(type, depth, plan, sizeLimit)` builds a
  subtree at a depth of an existing model.
  - The root of a model that grow builds (`build(rootType, index)`, the random population and the
    replacement sources) is, with a depth limit of at least 1, drawn among the fitting classes whose
    minimal tree has a depth of at least 1, the functions of genetic programming, as in Koza 1990,
    sec. 3.3, p. 10. If none of them fits the size limit, all fitting classes are candidates. The
    Field Guide's Algorithm 2.1 (p. 14) lets grow choose a terminal root, EvoAl follows Koza 1990.
    The rule holds only for the root of a model: a new subtree of a mutation and a minimal subtree
    of a repair may be a single terminal, also at the root.
  - If no class of a place fits both the depth and the size limit, the depth limit wins: the class
    is drawn among those of the smallest minimal size that fit the depth limit, or, if none fits it,
    among those of the smallest minimal depth, by the weights as any other draw. A single smallest
    class takes no random number. This fallback serves the depth repair of `'maximum-depth'`
    (`buildMinimal`), a random model whose size limit no fitting class meets, and a new subtree of
    `'subtree-mutation'` or a new element of `'array-size-mutation'` whose place has no class within
    the limits of their `method`, which count from the new subtree.
  - The size budget is spent depth first from left to right, so a full tree that the size limit
    cuts has a deep first branch and short later ones. A size limit of at least 2^(d+1) - 1 keeps
    the full binary trees of depth d complete (63 for depth 5).
- `SubtypeWeights` are the `'subtype-weights'` of a `'tree-method'` (#369): the builder draws the
  concrete class of a place with probabilities proportional to the weights (one `nextDouble`),
  uniformly without weights (one `nextInt` as before, so runs without weights are unchanged). The
  weight of a class is the one of the nearest named type among the class and its supertypes
  (names as in the memory model, `EcoreModels.typeNameOf`), its default weight if none is named
  (`ModelTypes.defaultWeightOf`, #412): the number of names if its only attribute is a
  single-valued string marked with `@AttributeName`, the number of data if it is a reference to data of
  the problem (`@OneOf`), else 1. So a variable of genetic programming
  with n inputs is drawn like n terminals (Koza 1990, sec. 3.3, and Poli, Langdon and McPhee
  2008, Algorithm 2.1), a class with a further attribute, such as a comparison with a threshold,
  like one. The builder draws uniformly as long as no weight is configured and the default
  weights of the candidates are 1, so with one input the builder (initialisation, subtree
  mutation, repairs) makes the draws of a type without attributes. A class of weight
  0 is excluded: `ModelTypes.withWeights` gives the tables without it (cached per weights), so the
  minimal depths and sizes, full's preference and the fallback only see allowed classes.
  `ModelCandidates.problemsOfSettings` reports unknown and repeated names, different weights of
  supertypes at the same distance and the problems of the reduced tables. `excludedClassesOfRepairs`
  names the excluded classes that the repairs (no weights) can still insert (a warning when the
  configuration is loaded): those that end a branch and, with `'nesting-limits'`, those that are the
  smallest within the limits at some place.
- `NestingLimits` are the `'nesting-limits'` of a `'tree-method'` and of `'maximum-nesting'`, see
  [Nesting limits](#nesting-limits).
- `ValueDrawer` draws the values of attributes, and the names of the run for a string attribute
  marked with `@AttributeName` from an `AttributeNameSource`
  ([Attribute names from the problem data](#attribute-names-from-the-problem-data)), and the data of
  the problem for an attribute marked with `@OneOf` from a `DataReferenceSource`
  ([References to data of the problem](#references-to-data-of-the-problem)).
  The tabular search spaces get exactly the draws of the population before models, so their
  references did not change.
- `ModelTrees` measures a tree (size, depth of an object, height) and replaces a subtree in its
  place. `AttributeSlots` lists the attribute values of a model in a fixed order (objects in
  pre-order, per object the references to data of the problem and then the other attributes in their
  order, one slot per array element, no slot for an unset optional attribute), the genes of the value
  mutations of the EA.
- `ModelBuilder.minimal` and `buildMinimal(type, depth, depthLimit)` build the smallest tree of a
  place. `LimitRepairs` repairs a model that exceeds a depth, size or nesting limit with them
  (minimal-subtree repair, EvoAl's own). The literature returns a parent or retries the
  operation (Poli, Langdon and McPhee 2008, sec. 11.3.2).

`ModelCandidates` (package `api.models`) is the front-end that the components share: the model
features of the search space, their `ModelTypes`, the `ValueDrawer` and the `BuildSettings` of a
configured `'tree-method'`. It asks `DlModelTypes` for the classes of DL types and
`EcoreModelTypes` for the classes of Ecore metamodels (below). `ClassModelTypes` is the front-end
of both, and other components can use it without a search space, e.g. the reader of memory models. `'random-population'` reports all
problems of a model when its stream is created. The memory model writes a model as
`{"type": "<type>", "values": {...}}` (the DL type, or `<nsURI>#//<class>` for a class of a
metamodel, `ModelTrees`), the feature as type `model` with its `modelType`. A model-to-text
transformation also writes it as a readable text ("Readable texts of models" below).

`ModelFeatures` gives the features of a class that the builder, the operators, the checks and the
memory model fill and change: every feature except the reference to the container (the opposite
of a containment), derived, volatile and transient features and features that cannot be changed.
DL classes have none of these, so their models see every feature.

### Nesting limits

`'nesting-limits' := [ 'nesting-limit' { subtype := "stl.temporal"; limit := 2; } ]` allows at most two
objects of `stl.temporal` inside each other (#420). The nesting of an object is the number of objects
of the named type on the path from the root of its model to the object, both included. Other objects
may stand between them. Logic has the same measure for its operators, e.g. the temporal height of a
formula (Demri and Schnoebelen 2002), and BUSTLE (Pigozzi, Nenzi and Medvet 2025) limits the nesting
of temporal operators to 2. The name `'nesting-limit'` is EvoAl's own.

- `'maximum-depth'` counts the steps below the root, so a counted object at the root has the depth 0,
  but the nesting 1.
- A limit counts the named class and all its subtypes. Several limits are independent, and an object
  can count for more than one. In `'subtype-weights'`, only the nearest named type counts.
- A limit of 0 excludes a type. Each model of the search space is counted on its own.

**Methods.** Every `'tree-method'` states its own limits: `'random-population'`, `'subtree-mutation'`
and `'array-size-mutation'`. The builder never exceeds them. They come before the depth limit and the
size limit, and after the weights, so a class of weight 0 stays excluded.

- `ModelTypes.withNestingLimits` gives the tables for the place of the root, `inside(eClass)` those for
  the contents of an object of the class, and `below(container, root)` those for a place of an existing
  model. They leave out a class that exceeds a limit at the place or that cannot be completed with what
  is left. `BuildSettings.tablesOf` applies the weights and the limits of a method.
- `NestingTables` holds one table per combination of what is left of the limits. What is left is capped
  at the number of concrete classes that count for the limit plus the largest depth limit of the method.
  The cap changes no result.
- The number of combinations is the product over the limits of the capped limit + 1. A table is only
  built when a place needs it. If the types inside the counted objects have a smallest tree and a
  recursive class without counted objects, as terminals and functions without limit in genetic
  programming, only the combinations that occur in models are built. Otherwise, e.g. if all recursive
  classes count for limits, the table of the root needs the tables of all combinations. With depth 17
  and six limits of 9, 1,000 models needed 2,702 tables in the first case. In the second one, 10^6
  tables took 17 seconds and 1.6 GB before the first model. Six limits of 5 with depth 6 were 46,656
  tables, 1 second and 73 MB in the second case. Nothing limits or reports the number. Fewer or smaller
  limits, or one limit for a common supertype, reduce it.
- Without limits, all places have the same table and the builder draws the same random numbers as
  before.

**Check.** `'maximum-nesting'` tests every model of a new candidate, also of an initial one. The message
names the first exceeded limit, e.g. "the model 'formula' nests 3 objects of 'stl.temporal', the limit
is 2". `'subtree-crossover'` has no method and can exceed a limit, so the check belongs to a
configuration with limits. Usually the methods and the check have the same limits, but nothing compares
them: a check that allows more than a method can be intended. A candidate of `replace` is not tested
again, so the `method` of its `'replacement-source'` needs the limits too.

**Repair.** `LimitRepairs.repairNesting` goes through the model in pre-order. An object stays if a tree
of its class can keep the limits at its place, and its contents are repaired. Otherwise a minimal
subtree that keeps all limits of the check takes its place. An optional object or an array element
whose place allows no tree is removed. A subtree that keeps the limits stays unchanged. The repair fails
only if the class of the root cannot keep the limits. It is EvoAl's own, no source repairs a nesting
limit.

**Start of a run.** The methods (`ModelCandidates.problemsOfSettings`) and the check
(`problemsOfNestingLimits`) report a name that is no class of the models and no supertype of one, a name
that is given twice, and a model that cannot keep the limits. The methods also report a model that
cannot keep them together with the weights, the depth limit or the size limit.

### Models of Ecore metamodels

Structured data can take its class from `.ecore` files instead of a DL type (#370):

```
import "definitions" from 'de.evoal.core.ecore';

module policy {
    data:
        @EcoreType { files := [ "policy.ecore", "conditions.ecore" ]; root := "policy.ecore#//Policy"; }
        data 'policy' of instance 'ecore-model';
}
```

- `EcoreModels` (core, `api.ecore.models`) loads all files of an application into one resource
  set (dynamic EMF, packages registered by `nsURI` in the resource set only). A relative file is
  looked up beside the DDL file, then in the working directory. Every reference between the files
  must resolve, and the files must not refer to files that are not listed.
- A plugin brings generated code for a metamodel as a CDI bean `EcorePackages`. A listed file
  with the `nsURI` of a generated package is then only compared with it (classes, features,
  types and multiplicities by name), and the models consist of the generated classes.
- Multiplicities and enums are the ones of the metamodel. The concrete subtypes of a class come
  from all loaded files, ordered by their type names. A single-valued containment with lower
  bound 0 is optional, an attribute and a reference to data of the problem only with lower bound 0 and
  `unsettable` (Ecore's default lower bound is 0, so the bound alone would make almost every attribute
  optional).
- A multi-valued attribute is unique by Ecore's default (`unique="true"`), and EvoAl keeps its values
  distinct. The start of a search reports a unique array whose minimum size exceeds the number of
  different values of its type (two booleans, the literals of an enum, the whole numbers within the
  boundaries). For an array marked with `@WithinBoundariesOf`, it counts within the boundaries of every
  data that the array can take them from and names the data whose boundaries are too narrow. The random
  population and `'array-size-mutation'` add only values that the array does not hold yet
  (`ValueDrawer.drawAbsent`), and an array that holds every value of its type only loses elements. A
  real array whose boundaries allow only a few doubles stops the run after 1000 draws that the array
  holds already, with the attribute, its boundaries and the number of its values named. A value mutation onto a value that another element holds leaves the element unchanged
  (`AttributeSlots.Slot.set`), and the boundary handling of the model chromosome moves such a value to
  the nearest free value inside the boundaries. The arrays of DL types are never unique.
- Number boundaries come from the `ExtendedMetaData` facets `minInclusive`, `maxInclusive`,
  `minExclusive` and `maxExclusive` of the attribute's data type, along its base types for a side
  without facet. Data types count by their instance class (`EClassifierHelper`), so a restricted
  `int` type is drawn and mutated like `EInt`. Strings, `ELong`, `EFloat` and the like stay
  undrawable and are reported. A string attribute with the annotation
  `https://evoal.de/v202704/models/optimisation/attribute-name` (detail `problem-data`) takes the
  names of the problem data instead
  ([Attribute names from the problem data](#attribute-names-from-the-problem-data)). The
  comparison with a generated package does not compare annotations
  (`EcoreModels.PackageComparison`), and the models then consist of the generated classes: a
  generated package built before the annotation was added to the `.ecore` file loses the
  marking, and the attribute is an undrawable string again. Regenerate the package after adding
  the annotation.
- The scale is the annotation `https://evoal.de/v202704/models/core/scale` (detail `scale`, e.g.
  `ordinal`) on the attribute, else nominal. A source with an earlier version, such as `v202610`,
  is accepted. A warning is logged if the source of a feature's annotation starts with
  `https://evoal.de/`, but is unknown.
- The statistics writer `'model-xmi' { feature := data 'policy'; candidates := … }` writes the
  models as XMI of their metamodel, one file per candidate:
  `models/<data>/<iteration>-<individual id>.xmi` in the output folder of the run (in the
  evaluation setup in the run's subfolder). `candidates` is `'model-candidates.all'` (every
  survivor of every iteration), `best-per-iteration` (the best rank), `best-so-far` (written
  only when it changes, so the last file is the result) or `best-of-last-iteration` (the best rank
  of the last iteration, the result of a run with several objectives, written when the run ends).
  The first run of an evaluation deletes the models of the same data of an earlier evaluation. A file holds only the model (a copy of
  it, so the candidate keeps its model): no fitness, iteration or id, which the memory model and
  the file name give. The files are UTF-8 with `\n` line ends and without `schemaLocation`, so
  they are the same on every machine. A reader registers the metamodel's packages by `nsURI`.
  Models of DL types have no metamodel file and are rejected when the configuration is loaded, and so
  are metamodels whose models refer to data of the problem.
  The regression `optimisation.ea ea-ecore-model` runs the EA on the 2048 policy types as
  `policy.ecore` and `conditions.ecore`.

The candidate checks `'maximum-size' { size; reaction; 'replacement-source' }`,
`'maximum-depth' { depth; reaction; 'replacement-source' }` and
`'maximum-nesting' { 'nesting-limits'; reaction; 'replacement-source' }` test every model of a new
candidate (also the initial ones) and support all four reactions. A `repair` applies
`LimitRepairs` (repair strategy `minimal-subtree-repair` in the memory model) with
`'repair-fallback'` after `'maximum-attempts'`. The deterministic fitness
`'model-measures' { model; size; depth }` writes the size and the depth of a model into numeric
objectives, e.g. for regressions or as a size objective. Genetic programming for symbolic
regression builds on these model candidates (plugin `de.evoal.optimisation.gp`).

## Enums

Data of an enum (`data 'c' of enum 'colour';`) is an attribute of an `EEnum`, whose values are the
`EEnumLiteral`s. The number of a literal is its position in the enum. `EClassifierHelper` (core)
converts a value from a data file (`toNamedLiteral`), from a configuration (`toLiteral`) and to a
number (`toNumber`). It compares enums by their qualified names, since a file can be loaded twice.

- `'random-population'` draws the literals uniformly (`ValueDrawer`).
- A given candidate without a value for an enum stops the run (`GivenInitialCandidates`). EMF returns
  the first literal for an enum that is not set, so only `eIsSet` finds a missing value.
- `'search-space-distance'` takes the difference of the positions of an ordinal enum, and 0 or 1 for a
  nominal one. A boolean has the distance 0 for the target value and 1 for the other.
- The values in the `target` of `'search-space-distance'` and in the `'values'` of a `'candidate'` have to
  fit their data (`@FitsRepresentation`), also those of data that the candidate ignores.
- `correlation(…)` and `'correlation-statistics'` use the positions of an ordinal enum.
- The memory model gives a feature of an enum the type `enum` and lists its `literals` in their order.
  A missing value is `null`.

An algorithm or operator states with `@RequiresRepresentation` and `@RequiresScale` which data it
supports. Objectives and the features of `'ranged-correlation'(…)` are real or integer.

## Constraints

### Declaration

The constraints are declared in the `constraints` section of the DDL with
`constraint(comparison, "group")` (`de.evoal.optimisation.constraint`). A comparison
compares two arithmetic expressions over the search features, the objectives, numbers and
constants that are numbers with `<`, `<=`, `>`, `>=` or `=`, e.g.
`constraint(data 'x' <= limit, "region")` with `const real limit := 5.12;`. The
`ConstraintCompiler` brings it into the normal form g >= 0 (inequality) or g = 0 (equality)
(`api.constraints.Constraint`) and keeps the linear form if g is affine in the search
features (`LinearForm`, needed by the repairs).
A constraint on an enum stops EvoAl at start-up.
`'standard-deviation'(data 'x', sigma)` declares the measurement uncertainty of a feature.
The constraints are numbered from 1 in the order of the DDL.

### Measurement

The `ConstraintEvaluation` measures every constraint of an evaluated candidate with the
`'constraint-measure'` of the algorithm and stores the degrees in the
`ViolationRecord` of its `Evaluation`:

- The degree of an inequality is max(0, -g), of an equality max(0, |g| - tolerance)
  (`'equality-tolerance'`, default 1e-4). A degree of 0 means satisfied. Strict and
  non-strict inequalities are measured alike.
- `'exact-measure'` measures at the values of the candidate. `'tolerance-measure' { factor }`
  takes the smallest degree when every feature with a standard deviation sigma is moved by
  -factor * sigma, 0 or +factor * sigma.
- The violation of a group is the sum of the degrees of its constraints. A candidate is
  feasible in the group if the violation is 0.

The optimisation function is never called for a constraint, so the evaluation budget does
not change. The metric `constraint-evaluations` counts every measurement. A
`'constraint-check'` measures its group before the evaluation and keeps the degrees on the
candidate (`Candidate.measuredViolations()`). The evaluation does not measure them again
(`Evaluator.evaluateAll(inputs, known)`). If a check after it creates a candidate again
(`resample`), the group is measured for every attempt. The memory model records the degree of every
constraint as the individual property `violation-<n>`. `'constraint-statistics'` writes per
iteration and group the number of infeasible members and the sum of their violations.

### Handling

Every group is handled by the algorithm configuration. A configuration that names a group
the DDL does not declare is rejected, and a group that nothing handles is reported as a
warning (`ConstraintGroupCheck`).

| Handling | When | What happens |
|---|---|---|
| `'constraint-check' { group; reaction; 'replacement-source'; ... }` | before the evaluation | `warn`, `replace`, `resample` or `repair` a candidate that violates the group, only for groups without constraints on objectives |
| `'constraint-penalty' { group; weight }` | fitness pipeline | adds weight times the violation to every fitness component (static penalty) |
| `'feasibility-comparator' { group }` | comparison | feasible before infeasible, then fitness, two infeasible by violation (Deb 2000) |
| `'epsilon-comparator' { group; epsilon }` | comparison | like the feasibility rules, but a violation up to epsilon counts as feasible (Takahama and Sakai 2006) |
| `'nsga2-selection' { group }` | non-dominated sorting | constrained domination (Deb et al. 2002, section VI-A) |

The repairs of `'constraint-check'` (`api.constraints.ConstraintRepair`) are deterministic.
Every attempt starts from the previous result, rounds integer features and moves the values
into the bounds of the DDL:

- `'saturation-repair'` (`main.constraints.SaturationRepair`): constraints linear in one
  search feature are bounds. A violated bound sets the feature to it, for integer features
  the nearest integer on the feasible side, one step inside a strict bound. The name
  follows Kononova et al. (2024).
- `'projection-repair'` (`main.constraints.ProjectionRepair`): every violated linear
  constraint once per attempt, in DDL order, x + t * a with t = -g(x) / |a|^2, the
  systematic projection of Agmon (1954).

Examples: `ea-constraints` (EA plugin: repair and penalty), `search-with-benchmark`,
`search-with-benchmark-and-training` and `search-with-benchmark-and-target` (generator
plugin: saturation, replacement from training data, feasibility rules with targets).

References:

- S. Agmon: The relaxation method for linear inequalities. Canadian Journal of
  Mathematics 6, 1954, pp. 382-392.
- K. Deb: An efficient constraint handling method for genetic algorithms. Computer Methods
  in Applied Mechanics and Engineering 186(2-4), 2000, pp. 311-338.
- K. Deb, A. Pratap, S. Agarwal, T. Meyarivan: A fast and elitist multiobjective genetic
  algorithm: NSGA-II. IEEE Transactions on Evolutionary Computation 6(2), 2002, section VI-A.
- A. V. Kononova, D. Vermetten, F. Caraffini, M.-A. Mitran, D. Zaharie: The importance of
  being constrained: dealing with infeasible solutions in Differential Evolution and
  beyond. Evolutionary Computation, 2024, doi 10.1162/evco_a_00333.
- J. J. Liang et al.: Problem definitions and evaluation criteria for the CEC 2006 special
  session on constrained real-parameter optimization. Technical report, 2006 (equality
  tolerance 1e-4).
- T. Takahama, S. Sakai: Constrained optimization by the epsilon constrained differential
  evolution with gradient-based mutation and feasible elites. IEEE Congress on
  Evolutionary Computation 2006, pp. 1-8.

## The fitness pipeline

The algorithms do not compare objectives. Every evaluation goes through the same chain:

```
input ──optimisation function──▶ objectives ──FitnessPipeline──▶ fitness ──comparator──▶ optimisation value
```

- The **objectives** are the output of the optimisation function, with their declared
  types. The statistics writers show them.
- The **fitness** (`Fitness`) is a vector of `double`s in the **canonical direction:
  smaller is better**. Its `FitnessLayout` names the components. A component that belongs
  to an objective refers to its `Goal`.
- The **optimisation value** is what the steps of an algorithm compare (`FitnessValue`).

A configuration may name data that is neither searched nor optimised, e.g. the inputs and the
target of the fitness cases of a symbolic regression (`data 'inputs'` and `data 'y0'` in
`given 'symbolic-regression'` of the genetic programming plugin).
`OptimisationConfigurationSetup` gives such data of the problem, its problem data and the
algorithm configuration a class of its own (`EClassProvider.eClassForConfigurationData`) before
the configuration is converted, so the configuration refers to a feature with the name and type
of the data.

### Order of the steps

`FitnessPipeline.apply(input, objectives, violations)` runs:

1. one component per goal of the problem, the objective value as `double` (integers up to
   2^53 are exact),
2. the `DirectionStep`, derived from the goals: `minimise` keeps `v`, `maximise` gives
   `-v`, and `optimise ... towards t with d` gives the distance `d(v, t)` (DL type
   `'target-distance'`: `distance`, `'squared-distance'`, `'relative-distance'`). `t` is an
   expression, e.g. `-1.0`, `1 / 3` or a constant, which `OptimisationModelTransformer` evaluates
   when it loads the file. It rejects a value that is no finite number. With `towards target`,
   `t` is the current target point of an evaluation,
3. the steps of `'fitness-pipeline'` of the algorithm, in their order, each on the result
   of the previous one.

`FitnessPipelineProducer` creates the `Goals` and the pipeline for every run. The
pipeline folds the layouts of the steps when it is built, so the components of the final
fitness are known before the first evaluation (the memory model records them). It also
rejects, when it is built:

- a `Scalarisation` that is not the last step (so there is at most one),
- a step marked `RequiresObjectiveUnits` after one marked `ChangesUnits`.

`evoal-lang` reports both before the run for the steps of the table below, decided by their DL
types, with the messages of the run but the DL types in place of the configured steps
(`checks/fitness-component-checks.ts` of `src/languages-ts`). The checks of `FitnessPipeline`
guard the steps of plugins, whose class tells what they do.

### Available steps

| DL type | Class | Kind | Effect |
|---|---|---|---|
| `scaling` | `ScalingStep` | `ChangesUnits` | divides listed components by a reference value |
| `'objective-selection'` | `ObjectiveSelectionStep` | | keeps one component |
| `'weighted-sum'` | `WeightedSumStep` | `Scalarisation` | one component `weighted-sum`. `weights` lists every component once |
| `tchebycheff` | `TchebycheffStep` | `Scalarisation` | one component `tchebycheff`, `max_i w_i (f_i - z_i)`. `weights` and `'reference-point'` list every component once |
| `'augmented-tchebycheff'` | `AugmentedTchebycheffStep` | `Scalarisation` | one component `augmented-tchebycheff`, adds `augmentation` times the unweighted sum of the differences |
| `'constraint-penalty'` | `ConstraintPenaltyStep` | `ChangesUnits` | adds weight times the violation of a constraint group to every component |
| `'prediction-interval'` | `PredictionIntervalStep` (surrogate.adaption) | `RequiresObjectiveUnits` | adapts predicted objectives by the width of their prediction interval |
| `'gaussian-density'`, `'kernel-density'` | `GaussianDensityStep`, `KernelDensityStep` (surrogate.adaption) | `RequiresObjectiveUnits` | adapts predicted objectives by the density of the training data around the candidate |

The reference point of the Tchebycheff steps is fixed and in the units of the fitness the step
gets (canonical direction, after the steps before it). A reference point that changes during
the run (the ideal point of MOEA/D) does not fit a step: the fitness of a candidate is computed
once and compared with later candidates. An algorithm that needs it computes the value itself
from the stored fitness with `TchebycheffStep.value(fitness, weights, referencePoint,
augmentation)`. `ComponentValues` holds the checks the scalarisations share (every component
exactly once, valid weights).

The surrogate adaptions adapt the component of a target goal as it is, the distance from the
target. The component of a `minimise` or `maximise` goal they convert back into the value of
the objective with `DirectionStep.toObjective`, adapt it and convert the result with
`DirectionStep.toCanonical`.

A component that needs a number of fitness components states it in the DL with
`@RequiresFitnessComponents { minimum; maximum; }` (e.g. the roulette wheel selection and the
comparators exactly one, `'nsga2-selection'` at least two). `evoal-lang` checks it when the
configuration is loaded (`fitness-component-checks.ts` of `@evoal/language`): the fitness has
one component per goal, and a scalarisation or an `'objective-selection'` reduces it to one. A
new step that changes the number of components in another way needs a change there.
`SearchRunner.run` checks it again before it creates the algorithm, e.g. for a pipeline that only
the run computes: `FitnessComponentRequirements` compares the annotations of every DL type of the
algorithm's configuration (`RunLiterature.definitionsOf`, the walk of the literature) with the
layout of the pipeline. The components themselves do not check it again.

### Writing a fitness step

1. Declare a DL type that extends `'fitness-step'` (or `scalarisation`) in the module's
   DL file.
2. Implement `FitnessStep` (or one of the marker interfaces `Scalarisation`,
   `ChangesUnits`, `RequiresObjectiveUnits`), `@Dependent` and named
   `<DL module>.<type name>`. Read the configuration in `init`.
3. `apply(context, current)` returns the new fitness. `context` holds the input, the
   objectives and the goals of the candidate. Do not change `current`, create a new
   `Fitness`.
4. If the step adds, removes or renames components, override `layout(input)`. The
   fitness that `apply` returns must have exactly this layout, otherwise the pipeline
   throws. New components are created with `FitnessComponent.named(name)`.

`ObjectiveSelectionStep` is a short example of a step that changes the layout. A step that
finds components by name resolves them in `layout(input)`, which the pipeline calls once
when it is built, and keeps the result in one field that holds an immutable resolution, so
no thread sees a resolution half written.

### Scalarisation or comparator?

A **scalarising function** maps the fitness of one candidate to a single value (weighted
sum, Tchebycheff, achievement scalarising functions). It is a step, a `Scalarisation`. A
**relation** between two candidates (lexicographic order, Pareto dominance,
ε-dominance) cannot be computed per candidate. It is a comparator
(`OptimisationValueComparator`, DL type `comparator`):

| DL type | Class | Compares |
|---|---|---|
| `'numeric-comparator'` | `NumericOptimisationComparator` | the only component (one goal, or after a scalarisation or `'objective-selection'`) |
| `'hierarchical-comparator'` | `HierarchicalComparator` | the components of the objectives in `order`, the next one only if the previous ones are equal. Data in `order` that is not optimisation data is rejected when the run starts, an objective without a fitness component when the algorithm is created |

A comparator creates a `FitnessValue` from the objectives and the fitness. Its
`compareTo` is reversed, because `OptimisationValue` treats a greater value as better.
`distanceFrom` (used by simulated annealing and threshold accepting) is the sum of the
absolute differences of the compared components. With `'feasibility-comparator'` and
`'epsilon-comparator'`, it is the difference of the constraint violations, unless the two
candidates are compared by their fitness. Every algorithm of EvoAl, the evolutionary
algorithm included, evaluates through the `Evaluator` and so through the pipeline.

The `Evaluator` binds its comparator to the layout of its pipeline when it is created
(`OptimisationValueComparator.bind(layout)`, a no-op by default). A comparator that finds
components by name, like `HierarchicalComparator`, resolves them there, so a pipeline that
removes or combines a compared objective fails when the algorithm is created. The comparator
does not create a pipeline of its own.

## Noisy evaluation

A non-deterministic optimisation function (a game, a simulation, `'random-fitness'`,
`'noisy-function'`) returns another value for every evaluation of the same candidate. The
`'evaluation-strategy'` of the algorithm decides how often a candidate is evaluated:

| DL type | Behaviour | Algorithms |
|---|---|---|
| `'single-evaluation'` (default) | every candidate once | all |
| `'resampling' { samples; aggregation; }` | every new candidate `samples` times (at least 2) | all |
| `'re-evaluation' { samples; aggregation; }` | every new candidate `samples` times (default 1), and every member of the population once more at the start of every iteration | those that carry members over: EA, local search |

- **One implementation.** The `Evaluator` makes the calls. An algorithm does not implement
  a strategy itself. For re-evaluation, an algorithm states `supportsReEvaluation()` and
  places the step of `TemplateAlgorithm.reEvaluation(evaluator)`
  (`ReEvaluatePopulation`) at the start of its iteration, as the EA and the local search do.
  `TemplateAlgorithm.init` rejects a strategy the algorithm does not support.
- **Samples and their aggregate.** The `Evaluation` holds the results of all evaluations of
  the candidate (`ObjectiveSamples`). Its `output` is the aggregate, per objective the
  `mean` or the `median` (`'sample-aggregation'`) of the samples. A re-evaluated member
  aggregates all its samples so far. The constraints, the fitness pipeline, the comparator
  and the stopping criteria see the aggregate. Aggregating needs real-valued objectives.
  `TemplateAlgorithm.init` rejects other objectives.
- **Budget and random numbers.** Every sample is one evaluation of the budget and has its
  own evaluation index, so its task stream (`RandomService.taskRandom`) is independent and
  the result does not depend on the threads. A cut-off budget covers only whole candidates:
  the samples of a candidate are never split.
- **Memory model.** With a strategy other than `'single-evaluation'`
  (`ConfiguredEvaluationStrategy`), every individual has the property `samples` and, from two
  samples on, `objective-standard-deviations` (the sample standard deviation of every
  objective, in their order). A re-evaluated member is a new individual in every iteration,
  related to its previous individual by an identity relationship with the property
  `re-evaluated`. Every sample is published as an `IndividualEvaluated`.
- **Best individual so far.** The kernel chooses it by the aggregate of the iteration. A
  member whose aggregate gets worse later stays the best of the iteration in which it was the
  best.

`'noisy-function' { function; noise; 'standard-deviation'; }` wraps an optimisation function
and adds Gaussian noise from the task stream to every objective, `additive` (v + e) or
`multiplicative` (v (1 + e)), e.g. to test the strategies on a benchmark. Regressions:
`random-search-resampling`, `ea-re-evaluation`, `simulated-annealing-re-evaluation`. Example:
`ea-noisy-evaluation` (EA plugin).

Reference: Y. Jin, J. Branke: Evolutionary Optimization in Uncertain Environments — A Survey.
IEEE Transactions on Evolutionary Computation 9(3), 2005, pp. 303–317,
doi:10.1109/TEVC.2005.846356.

## Mixed optimisation functions and evaluation sources

`'mixed-function' { parts; }` (`MixedFunction`) computes the outputs of a candidate with several
functions, e.g. one objective with a `surrogate` and one with a benchmark. Every
`'function-part' { function; writes; 'counted-as'; }` delivers the outputs it writes. The parts
run in their order in the task of the evaluation, for every sample, and the function copies
their writes into one output object. `init` checks that the writes do not overlap, cover every
output of the optimisation space and that no part is a mixed function itself. Otherwise the run
stops before the first evaluation. A part that is a mixed function itself is already an error when
the configuration is loaded (`@Excludes` on the DL type).

The `EvaluationService` counts every call once for every source the function reports
(`EvaluationSourceProvider.getEvaluationSources()`, `EvaluationSource.of`): `{surrogate}` for a
`surrogate`, the sources of the wrapped function for `'noisy-function'` and `'problem-function'`,
the union of the parts for a mixed function (`'counted-as'` overrides a part's source,
`'evaluation-source.none'` adds none), and `{real}` for every other function. An empty set is not
counted. A `cut-off` budget reserves as many evaluations per call as it counts sources of the call
(2 of a budget on `all` for a real and a surrogate part), and `remainingEvaluations()` returns
calls. `IndividualEvaluated` carries the sources of the call. Regressions:
`random-search-mixed-function`, `random-search-mixed-function-counted-as` (random search plugin).

`'problem-function'`, `'noisy-function'` and `'mixed-function'` implement `WrappingFunction`:
`delegates()` returns the functions they evaluate a candidate with, in the order in which they call
them (the function of the problem, the function with noise, the functions of the parts). A
component that needs a certain function behind the optimisation function follows the delegates,
e.g. the surrogate adaptions find their `surrogate` through a `'problem-function'`
(surrogate.adaption).

## Parallel evaluation

The `EvaluationService` evaluates a batch of candidates (`evaluateAll`) on the threads of
the run (`EvaluationExecutor`). The result of a run does not depend on the number of
threads: the memory model, the statistics and the references of the regressions are the
same for 1 or 64 threads, except the times of the run (`run.start`, `iteration.end` and
`run.end`), which differ in every run and which the regressions mask ("References" in the
README of `de.evoal.releng.regressions`).

### Number of threads

| Option | Meaning |
|---|---|
| `--threads <n>` of `evoal` | number of threads that evaluate (default: number of processors) |
| `-Bcore:evaluation-threads=<n>` | the same in the `-B` form |
| `EVOAL_THREADS=<n>` | the same for the older start scripts (`evoal-search.sh`, `evoal-evaluate-search.sh`) |

The number of threads includes the thread of the run: with n threads, the thread of the run
and n - 1 pool threads (`evoal-evaluation-<i>`) evaluate a batch, and the thread of the run
evaluates its share of every batch. A batch hands over to the pool once: the thread of the
run wakes one pool thread, and every pool thread that starts wakes the next while
candidates are left. The number of threads is logged, but not recorded in the memory model.

### What runs in parallel

- Only the optimisation function runs on the threads. The fitness pipeline, the
  comparator, the counters and the `IndividualEvaluated` events run afterwards on the
  thread of the run, in the order of the candidates.
- Batches: random search, the evolutionary algorithm (initial population and the offspring
  of every generation) and CMA-ES (the sampled candidates of the initialisation and of every
  iteration) with `EvaluateCandidates` in batch mode, particle swarm optimisation (initial
  swarm and every iteration), the replacements of `CheckPopulation` (`evaluator.evaluateAll`)
  and the re-evaluated population of `'re-evaluation'` (`ReEvaluatePopulation`). Genetic
  programming runs as an evolutionary algorithm and evaluates the same way. The particles
  also move in parallel. Local search evaluates one neighbour after the other, unless
  `'block-evaluation'` evaluates blocks of neighbours together (`EvaluateCandidates.inBlocks`).
- Samples: if the evaluation strategy takes several samples of a new candidate (noisy
  evaluation), the `Evaluator` evaluates them in parallel, the samples of a single candidate
  (`evaluateAll(nCopies(samples, …))`) as well as those of all candidates of a batch.
- A budget with `cut-off` covers the first candidates of a batch, as in a sequential
  run (`Evaluator.evaluateAll`, `BatchEvaluation`).

### Why the result does not depend on the threads

- The `EvaluationService` gives every evaluation an index on the thread of the run, before
  the batch is submitted (`EvaluationTask`). Results, counters and events are processed in
  the order of these indices, not in the order the evaluations end.
- Random numbers drawn during an evaluation come from `RandomService.taskRandom(name)`:
  a new generator per evaluation, derived from the seed, the run, the name and the index.
  They do not depend on which thread evaluates or when.
- Parallel work of an algorithm uses one random stream per entity, e.g., one per particle
  (`de.evoal.optimisation.pso@<path of the swarm>/particle-<id>`), never a shared one.

### Thread-safe optimisation functions

`OptimisationFunction.isThreadSafe()` (default `false`) declares whether `evaluate` can be
called on several threads at the same time. A function that is not thread-safe is
evaluated on the thread of the run, one candidate after the other (logged once per run),
and the result is the same. Thread-safe are `'search-space-distance'`, `'random-fitness'`,
`'model-measures'` (`ModelMeasures`) and the fitness of symbolic regression
(`SymbolicRegressionFitness` of the genetic programming plugin). A `'benchmark-function'` is
thread-safe only if every one of its benchmarks is (`PipelineComponent.isThreadSafe()`, `true`
for the benchmarks of EvoAl), so one with a benchmark of a plugin without an override is
evaluated sequentially. The functions that wrap others (`WrappingFunction`) are thread-safe if
all their delegates are: `'problem-function'` and `'noisy-function'` (`NoisyFunction.isThreadSafe`)
if the function they delegate to is, and a `'mixed-function'` if all its parts are. A
`'surrogate'` is thread-safe if its prediction pipeline is: the model
(`ModelFunction.isThreadSafe()`, `true` for every model of EvoAl: identity, linear and
polynomial regression, k-nearest neighbours, ε-SVR, Gaussian process, ONNX) and every step
of the pipeline (`PipelineComponent.isThreadSafe()`, `true` for the preparation steps with
fitted parameters and `'model-prediction'`). A predicting use case with another step is
evaluated one candidate after the other.

A function that returns `true` has to follow these rules:

- **No shared mutable state in `evaluate`.** Read only what `init` set up, and create new
  objects (e.g. the output) per call.
- **No new EClasses during a run.** Create merged spaces and other classes in `init`. The
  service prepares the classes of the candidates (`ConcurrentEClassAccess`) and evaluates
  the first candidate of the first parallel batch on the thread of the run, so that the
  lazily built caches of EMF exist before several threads use them.
- **Random numbers only from `taskRandom`.** `RandomService.random(name)` returns one
  shared stream per name, whose values would depend on the order of the evaluations.

`ParallelEvaluationReproducibilityTest` (random search, memory model files) and
`ParallelSwarmReproducibilityTest` (PSO) check this with a function that needs a random
time per evaluation, for 1, 2 and 8 threads.

## Run events

A run publishes its events in this order:

```
RunStarted
  IterationStarted(0) (StepExecuted | IndividualEvaluated)* IterationFinished(0)
  IterationStarted(1) (StepExecuted | IndividualEvaluated)* IterationFinished(1)
  ...
RunFinished
```

| Event | Published by | Content |
|---|---|---|
| `RunStarted` | kernel | the `Execution`. All metric definitions are complete, and `run.start` is recorded |
| `IterationStarted` | kernel | the number of the iteration |
| `StepExecuted` | `Template`, after every step | the iteration number and the step (`kind: description`) |
| `IndividualEvaluated` | `EvaluationService`, after every evaluation | the candidate, the output and the set of evaluation sources of the call (`IndividualEvaluated(candidate, output, sources)`) |
| `IterationFinished` | kernel | the recorded `Iteration`, with its metrics, among them `iteration.end` |
| `RunFinished` | kernel | the `Execution` with the final execution metrics, among them `run.end` |

An interrupted iteration (exhausted budget) also ends with `IterationFinished`. The
`RunEventDispatcher` records the times and the iteration metrics before the listeners get the
event, so every listener sees the same values.

### Listeners

A `RunListener` has one method, `on(RunEvent)`. `RunEvent` is a sealed interface, so a
listener selects the events it needs with a `switch` over the event types.

- The `RunEventDispatcher` calls the listeners of the current run synchronously on the
  thread of the run, in the order they were registered. The run waits for every listener.
- Listeners observe the run. They must not change the data of an event, so that they
  cannot change the search result.
- Before the listeners receive an `IterationFinished`, the dispatcher records the
  iteration metrics. This is not a listener because the termination criteria read the
  metrics.
- Events that are published while the kernel does not dispatch them are ignored.

The kernel registers the listeners of a run when it starts. Today that is the
`StatisticsWriterListener`, which adapts the configured statistics writers
(`document := [...]` of the problem and of the algorithm in OL): `start()` on `RunStarted`,
`add(iteration)` on `IterationFinished`, `write()` on `RunFinished`. To add output to EvoAl, write a
`StatisticsWriter`. A new kind of listener has to be registered in
`OptimisationRun.execute`.

The kernel builds the steps of an iteration (`Iteration.getSteps()`, the steps version of the
memory model) only if a listener reads them: `RunListener.readsSteps()` and
`StatisticsWriter.readsSteps()` return `false` by default, the `'memory-model'` writer returns
its `'steps'`. Without such a listener, the iterations have no steps, but the outputs of the steps
still get their ids, so the members have the same ids either way.

### Statistics writers

A statistics writer (`StatisticsWriter`, a DL type that extends `'statistics-writer'`)
writes its rows into an output of the `WriterStrategy`, a CSV file of the `CsvStrategy`.
Writers with the same name share an output, also across the runs of an evaluation.

Every writer type of `core.dl`, `ea` and `cma_es` except `none` has `@OncePerRun`, `'model-xmi'`
`@OncePerRun { per := path "feature"; }`: a run lists at most one writer of the type, or one per
feature, in the `document := [...]` lists of its problem and its algorithm together, since two
writers of one type would write the same CSV file or folder. The validator of the language packages
checks it when the configuration is loaded (`statistics-writer-checks.ts`), the run does not check it
again. A plugin that adds a writer type puts `@OncePerRun` on it if a second writer of the type would
write the same output.

- `WriterHelper.addRecords` and `addRecord` write the rows of an iteration and flush the
  output, `WriterHelper.flush` flushes it at the end of the run. A failure, e.g. a full
  disk, does not end the run. The helper logs one error with the exception and the name of
  the output and stops the output (`Writer.stop()`). The `CsvWriter` keeps the stop, and
  the `CsvStrategy` shares it between the runs of an evaluation, so the later runs of
  `heuristic-search-evaluation` do not write to the file either and it has no gap. The
  `'memory-model'` writer stops the same way.
- An iteration without ranks, e.g. an iteration 0 that a `cut-off` budget interrupted, has
  no best individuals (`Iteration.bestIndividuals()` is empty), so the writers of
  individuals write no row for it.
- `'stopping-criteria-per-iteration'` and `'stopping-criteria-per-individual'` write which
  of their own `criteria` are satisfied, per iteration or per member of an iteration. They
  create their criteria with `BeanFactory.createComponent` and never declare budgets, so they
  do not affect the run. The per-individual writer takes only criteria of the type
  `'individual-stopping-criterion'`. The DL rejects other criteria when the file is loaded,
  and the writer checks them again when it is created.

### Reading a memory model

The package `de.evoal.optimisation.api.statistics.memory` reads the files that the writer
`'memory-model'` wrote, e.g. for the pipeline step `'memory-model-reader'`. It knows nothing about
pipelines:

```java
final MemoryModelReader reader = MemoryModelReader.open(folder);
final ModelTypeSource types = ClassModelTypes.of(dynamicClasses, ecoreModels);
final Iterator<MemoryModelCandidate> candidates =
        reader.candidates(CandidateSelection.BEST_SO_FAR, features, types);
```

- `open` takes the folder of one run or the folder with all runs of an evaluation
  (`repetition-<n>` or `target-<m>/repetition-<n>`). It checks every run before the first candidate:
  the run is finished (`execution-finished.json`), the files have the version
  `MemoryModelFormat.VERSION`, and no iteration file is missing. The runs of an evaluation have to be
  complete: `setup` of `execution-information.json` holds the number of the run (`repetition`,
  `target`) and the planned numbers (`numberOfRepetitions`, `numberOfTargets`), so a missing run is an
  error, also if the evaluation stopped between two runs. An evaluation that an earlier version of
  EvoAl wrote has no planned numbers and has to be repeated. A folder `target-<m>` is neither of both.
  `setup` also lists the overrides of `core:override` that the run applied (`overrides`), with the
  paths of their string literals as in the record of the run, missing without applied overrides.
- `candidates` delivers a `MemoryModelCandidate` with the numbers of the target, the repetition, the
  iteration and the individual and the values of the requested search data and objectives, ordered by
  these runs, then by iteration, rank and position in the rank. `CandidateSelection` has the literals
  of the DL enum `'model-candidates'`. The versions with and without steps give the same candidates.
  Search data wins over an objective of the same name.
- The requested features have to fit the run (`requireData`): the same representation, the same type
  of the models, and an enum with all literals of the run.
- The files are read one after the other while the iterator advances. `best-so-far` reads an earlier
  file again if the best candidate is only in that file. A file or a model that cannot be read stops
  the iterator with an `IllegalStateException` that names the file, the individual and the path in the
  model, e.g. `f.operands[1].threshold`.
- `ModelTreeReader` is the counterpart of `ModelTrees` (`main.statistics.memory`): it creates the
  object of a tree `{type, values}`. A type has to be a concrete subtype of the type of its attribute
  (`ModelTypeSource.concreteSubtypesOf`), so only types of loaded modules are known. An attribute that
  only the class or only the tree has is an error, since the type changed after the run.
- **References to data** (`@OneOf`) are names in the memory model. `ReferencedData` finds the data among
  the DDL modules that it gets, e.g. those that a generator or MLL file imports. It is an error if none or
  several of them declare data with the name. Data without a feature gets one that all readers of the
  execution share. `candidates` without `ReferencedData` cannot read such models.
- Every opened file is an input in the provenance (`RunRecord.input`).
- The reader does not read the metrics. `metrics` of `execution-information.json` holds the
  values of every execution metric recorded before iteration 0, always written and `{}` without
  such a value. Above all, they are the plan of the run, but other metrics can be there too, e.g.
  `run.start` and `evaluations.reference`. `iterations.budget` is the number of the last iteration the run can
  reach. Iteration 0 is the initial population, so 0 is valid and the progress is
  `(number + 1) / (iterations.budget + 1)`, the share of the n + 1 iterations that are done.
  `evaluations.<count>.budget` are the evaluation budgets. A plan metric that is defined without
  a value has no maximum, a missing definition means that the run did not state its plan. The
  values are maxima, not forecasts: an algorithm can stop earlier, with `'finish-iteration'` the
  last iteration can use more evaluations than the budget, and inside an `'all-of'` such a budget
  is no maximum. `evaluations.all.budget` also bounds the real and the surrogate evaluations. The
  final values of all execution metrics are in `execution-finished.json`.
- The reader does not read the times either. `run.start` (in both execution files),
  `iteration.end` (in every iteration) and `run.end` (in `execution-finished.json`) are milliseconds
  since 1970-01-01T00:00:00Z (UTC). The elapsed time is `iteration.end - run.start`, the duration of
  iteration n is `iteration.end` of n minus that of n - 1, and the run took `run.end - run.start`.
  With `iterations.budget`, the remaining time of a run is about
  `(iteration.end - run.start) * (iterations.budget - number) / (number + 1)`.

The memory model writes `null` for every value that is not set, and the reader leaves the feature
unset. An optional enum attribute of a DL type is the exception: EMF cannot tell a missing value
from the first literal there, so the first literal is written.

The writer deletes the results of an earlier execution: a single run and the first run of an
evaluation delete the whole folder `memory-model`.

Readers in TypeScript, e.g. the views of a run in an editor, take the types of the files from the
subpath `@evoal/models/memory-model` of the npm package `@evoal/models`: `ExecutionInformation`,
`Iteration`, `ExecutionFinished` and a type per object of the schemas, the four schemas themselves,
`FORMAT_VERSION` and the names of the folders, files and core metrics of the format. The build of the
package generates the types from the schemas in `de/evoal/optimisation/schemas/memory-model`, so a
change of a schema changes them in the same release. The `title` of an object schema names its type,
and every object schema has one. A test of the package compares the names of folders, files and
metrics with the constants of `MemoryModelFormat`, `MemoryModelFolder`, `EvaluationPosition`,
`RunFolders`, `IterationBudgetReporting`, `EvaluationCount`, `EvaluationSource` and `RunTimes`.

### Readable texts of models

The memory model writes every model of structured search data as its JSON tree. A model-to-text
transformation (OMG MOF Model to Text Transformation Language 1.0, 2008, sec. 7, Czarnecki and
Helsen 2006, doi:10.1147/sj.453.0621) also writes it as a text that people can read, e.g. a GP
expression as a formula:

```
document := [
    'memory-model' {
        texts := [ 'text-template' { model := data 'regression-function'; template := "expression.ftl"; } ];
    }
];
```

- `ModelToText` (`api.statistics.writer`, DL type `'model-to-text'`, `@ConfiguredBy`) has one
  method, `String transform(EObject model)`, which gets the root object of the model and throws
  the checked `ModelToTextException`. A plugin adds its own transformation with a DL type that
  extends `'model-to-text'` and a `@Named("<module>.<type>")` bean, e.g. with Ecore helpers on the
  full model.
- `MemoryModelWriter.init` creates the transformations of `texts` with `ComponentProducer` and
  checks that each `model` is structured search data (a containment of the search space) and
  that no data has two transformations. Both errors stop the run at its start. No transformation
  by default.
- `MemoryModelJson` writes the texts of the input as `texts` of the individual
  (`{"<data>": "<text>"}`, in the order of the search space) wherever it writes an individual:
  members, outputs of steps and the best individual so far. An unset optional model has no text.
  The texts are kept by the id of the individual until the next iteration, so an individual that
  several iterations write is transformed once (the kernel keeps the input object of a member
  under its id, `OptimisationRun.stubOf`). A `ModelToTextException`, any runtime exception or a
  `StackOverflowError` (e.g. a recursive template on a deep tree) of `transform` gives no text for
  the model, one error per data and run in the log, and the run goes on.
- `TextTemplate` (`'text-template'`) runs an Apache FreeMarker template on the tree of
  `ModelTrees`, turned into maps (in feature order), lists, strings, numbers and booleans:
  `model.type`, `model.values`, `node.type?replace("^.*[./#]", "", "r")` for the short type name.
  It parses the template in `init`, so a missing file or a syntax error stops the run. The path is
  relative to the working directory, included templates relative to the template, and FreeMarker
  refuses names outside of its folder (`../common.ftl`). The template and its includes are found
  by their exact names (no localized lookup), so neither `<#setting locale=…>` nor the locale
  `ROOT` selects a variant such as `common_de.ftl` or `common_.ftl`. Included and imported
  templates are loaded at their first use, not in `init`: a missing or broken one does not stop
  the start, but fails on every model. A loaded file is never loaded again (`StrongCacheStorage`,
  no update delay), so an edit during the run does not change the later texts. Every loaded
  template file is recorded with `RunRecord.configuration`, so the provenance holds copies (taken
  at the end of the execution). The configuration has the safety settings of the generator's
  `TemplateSink`, but the number format `computer`, locale `ROOT`, no localized lookup, time zone
  UTC and `\n` line ends, so the text is the same on every machine.
- FreeMarker (`requires freemarker`) is shipped with core in `modules/`, so plugins can use it
  without shipping it again (managed scope `provided`).
- Example: `de.evoal.optimisation.gp`, `genetic-programming` (`expression.ftl`).
