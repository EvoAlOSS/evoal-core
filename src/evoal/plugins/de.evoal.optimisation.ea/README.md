# Evolutionary algorithm

This plugin provides the evolutionary algorithm (EA) `'evolutionary-algorithm'` of the DL
module `de.evoal.optimisation.ea.optimisation`. It runs on the step model of
`de.evoal.optimisation.api` (see the README there), like random search, local search and
particle swarm optimisation. It replaces the Jenetics-based EA of EvoAl 2026.4.0 and earlier:
model candidates and their operators take the place of the MDO types (see "Models"), and
genetic programming is a model search space with the library of `de.evoal.optimisation.gp`.

## A generation

N is `'size-of-population'`, lambda is `'number-of-offspring'`.

| Step | Kind | What happens |
|---|---|---|
| parent selection | `Selection` | `'parent-selection'` selects 2 * ceil(lambda / 2) parents, and consecutive parents form a pair |
| recombination | `Adaption` | every pair becomes two children, and the first lambda children are kept |
| mutation | `Adaption` | every child is mutated |
| checks of new candidates | `Check` | only if `'candidate-checks'` has such checks. `resample` varies a failed child again (`GenerationSteps.resampler`): its parents are recombined again, the child in the place of the same parent is mutated. The new child has to pass the checks before the failed one as well, so `'duplicate-check'` belongs at the end |
| evaluation | `FitnessCalculation` | in parallel if the optimisation function allows it, and unchanged children keep the evaluation of their parent |
| replacement | `Acceptance` | `replacement` forms the next population of N candidates |
| population checks | `Check` | only if `'candidate-checks'` has such checks, e.g. `'maximum-age'` |

The initialisation samples N candidates from `'initialisation'`, applies the checks of new
candidates to them (with the same replacement sources as in the generations, `resample` takes
the next candidate of `'initialisation'`) and evaluates them.

## Representation

A `Genotype` maps every search variable to exactly one chromosome
(`api.genotype`):

| Chromosome | Genes | Features |
|---|---|---|
| `'double-chromosome'` | `RealGenes`, one per feature | real |
| `'integer-chromosome'` | `IntegerGenes`, one per feature | integer |
| `'categorical-chromosome'` | `IntegerGenes`, one per feature: the position of the literal, from 0 to the number of literals - 1 | enum, nominal or ordinal (`data 'c' of enum 'colour'`) |
| `'bit-chromosome'` | `BitGenes`: 1 bit per boolean, `precision` bits per real or integer, standard binary code | boolean, integer, real |
| `'gray-chromosome'` | like `'bit-chromosome'`, real and integer features in Gray code | boolean, integer, real |
| `'model-chromosome'` | `ModelGenes`, one model (the root of its tree) per feature | structured data (`data 'x' of instance T`) |

`genotype` is required: the configuration states every chromosome, its features and its
operators (#311). evoal-lang reports a search variable in no chromosome or in two, and a feature of
a chromosome that is no search variable, when the configuration is loaded (`@RequiresOneEntryPerData`
of `'evolutionary-algorithm'`). A feature twice in one chromosome counts once there, `Genotype`
stops the algorithm at its start for it. Every search variable that is not boolean, an enum or
structured needs a lower and an upper boundary. After every operator, `'boundary-handling'`
(`stick`, `bounce`, `wrap`) brings values outside the boundaries back. It is also applied to the
genes of both parents before the first operator, so that every operator gets genes within the
boundaries, also from a given candidate outside them (`Variation.encoded`). No operator is noted
for this step. The boundaries of an enum are its first and its last literal, which `wrap` joins. A
real gene that is not a number (NaN) stops the run with its feature named.

## Models

A `'model-chromosome'` holds a copy of the tree of every structured feature. Decoding and
encoding copy the trees, so genes and candidates share no objects. `ModelGenes` compares models
with `EcoreUtil.equals` and exchanges whole models, so the genotype, the variation, the lineage
(`changed-features` names the model feature) and the memory model treat a model like one gene.
All genes of a chromosome share a `ModelGenes.Context`: the type tables (`ModelTypes`), the
value drawer, the boundaries, the boundary handling and the root types. `GenotypeFactory`
rejects a model chromosome whose features are not structured, whose models cannot be built (the
problems of `'random-population'`) or whose types have an integer or real attribute without both
boundaries, its own or those of data (`@WithinBoundariesOf`). The boundaries of a number can depend on its
object, so the operators and `handleBoundaries` read them per slot (`ModelGenes.Context.integerBounds(Slot)`
and `realBounds(Slot)`).

The value mutations change the attribute values of the models (`AttributeSlots` of
`de.evoal.optimisation.api.builder`): objects in pre-order, per object its references to data of the
problem and then its other attributes in their order, one slot per element of a multi-valued attribute.
An unset optional attribute is no slot. A mutation names the attributes it applies to
(`AbstractMutation.modelAttributes`, a predicate on `EStructuralFeature`, since a reference to data is an
`EReference` in a class of an Ecore metamodel), the
default gene probability 1 / n counts these slots of the child (`MutationOperator.geneCount`),
and `check` rejects a mutation that applies to no attribute of the model types:

| Mutation | Attributes of a model |
|---|---|
| `'random-reset-mutation'` | boolean, integer, real, enum, string marked with `@AttributeName`, reference to data of the problem marked with `@OneOf` (drawn as by `'random-population'`) |
| `'gaussian-mutation'`, `'polynomial-mutation'` | real, scale at least cardinal |
| `'creep-mutation'` | integer and enum, scale at least ordinal, an enum moves along its literals, the boundary handling keeps it among them |
| `'bit-flip-mutation'` | boolean |

An attribute without `@Scale` is nominal. The structural operators (`main.operators.model`,
`@Requires` a model chromosome) change the trees. A node is chosen uniformly or, with
`'internal-node-probability'` p, an inner node with p and a leaf with 1 - p (`NodeSelection`,
Koza's 90/10 rule, Poli, Langdon and McPhee 2008, sec. 2.4):

| Operator | What it does |
|---|---|
| `'subtree-crossover'` | exchanges a subtree of every model between the two children. Each node fits the place of the other (Montana's strong typing, extended to subtypes, the place of a root is the root type of the model). Every node may be exchanged, the roots included (Koza 1990, sec. 3.5.2, p. 13), and the exchange of the two roots gives copies of the parents. Element counts stay. The operator has no `method` and keeps no limit |
| `'subtree-mutation' { method }` | replaces a node (the root included) by a new tree of its place's type. The depth limit of `method` counts from the root of the new tree and its `'maximum-size'` limits the new tree alone (Koza 1990, sec. 7.1, p. 99), so the checks `'maximum-depth'` and `'maximum-size'` limit the whole model. Its `'nesting-limits'` also count the objects above the node. The node is chosen among those whose place can take a tree within the nesting limits |
| `'array-size-mutation' { method }` | one resizable array per model gets one element more or less within its multiplicity. `method` builds new objects, its limits counting from the new tree as for `'subtree-mutation'`. An array that can take no further object within the `'nesting-limits'` of the `method` only loses one, as an array at its maximum, and is not chosen at its minimum |
| `'array-reorder-mutation'` | swaps two elements of one array per model |

The structural mutations change every model once and have no `'gene-probability'`
(`AbstractModelMutation`, also the base class for domain operators of plugins, e.g. the
`PolicyRotation` test component). evoal-lang rejects one for the three structural mutations of
core (`@Excludes` in the DL), and `AbstractModelMutation` stops the start of a run for the types of
plugins. The operators keep no size or depth limit: the candidate
checks `'maximum-size'` and `'maximum-depth'` of `de.evoal.optimisation.api` test the new
candidates and can repair them. The trees that `'subtree-mutation'` and `'array-size-mutation'` build
keep the `'nesting-limits'` of their `method` (`SubtreeFactory`, #420): the objects above the place
are counted first, and the tree gets what they leave. If a crossover has already exceeded a limit
above the place, the tree gets no object that counts for it. `'subtree-crossover'` can exceed a
nesting limit, because it can move a subtree below another counted object, so a configuration with
limits also needs the check `'maximum-nesting'`, usually with the same limits. A mutation without a
place that can take a tree leaves the model unchanged. Without nesting limits, the mutations draw the
same random numbers as before. The gene-exchange recombinations exchange whole models of a
chromosome with several features. The blending recombinations and the correlation-aware
operators do not apply to models (their `@Requires` rejects a `'model-chromosome'`). Genetic
programming for symbolic regression is a model search space with the expression types, the
fitness and the check of the plugin `de.evoal.optimisation.gp` (example `genetic-programming`
there).

## Operators and probabilities

Every chromosome lists its `recombination` and `mutation` operators. Both lists are required,
and an empty list means that the chromosome is not recombined or not mutated. The algorithm
has no operators of its own, and there are no default operators (#311). Which chromosomes an
operator may change is stated once, in the DL, with the requirement annotations of core (#270,
#267) on the operator type:

- the type of its chromosome, which is the representation of the genes:
  `@Requires { selection := path "(..)+[double-chromosome]"; }`, alternatives as a union
  (`"(..)+[bit-chromosome] | (..)+[gray-chromosome]"`), where `(..)+` reaches the chromosome also
  from an operator inside another one,
- the weakest scale of the chromosome's features:
  `@RequiresScale { minimum := 'measurement-scale.cardinal'; features := path "(..)+[chromosome]/features"; }`.

An operator without them applies to every chromosome. A configuration with an operator that
does not apply to its chromosome is rejected when it is loaded, with file, line and path. A
chromosome with neither recombinations nor mutations never changes, which is logged as a
warning.

Every probability has one unit (`Variation`):

- `probability` of a recombination: one draw per pair, and the recombination then changes its
  chromosome. A pair that is not recombined passes on two copies.
- `probability` of a mutation: one draw per child. `'gene-probability'`: one draw per gene,
  default 1 / n with n the number of genes of the chromosome, the usual rate of one changed
  gene per mutation (Muehlenbein 1992, Baeck 1993).
- Draws are `nextDouble() < p`. The gene draw of polynomial mutation and the draw of 0.5 per gene of
  simulated binary crossover are `<= p`, as in the reference code of Deb. Operators are applied in
  list order.
- `'single-choice-mutation'`: if it fires, exactly one of its `children` is chosen by
  `weights`, one per child (`MutationOperator.choose`), and applied with its own gene
  probability. The property `operators` names the chosen one. It applies to a chromosome
  that all its children apply to: every child is checked against the chromosome.

- `'correlation-aware-mutation' { mutation; 'minimum-correlation'; 'propagation-depth'; }`
  and `'linkage-crossover' { crossover; 'minimum-correlation'; }` wrap an operator and use
  its probabilities. The wrapped operator is checked against the chromosome (its DL
  requirements and its `check`), and the default gene probability of the mutation is that of
  the wrapped one. See [Correlation-aware operators](#correlation-aware-operators).

Every configured operator and selection draws from its own named stream of the
`RandomService`, named after the path of its configuration (operators:
`de.evoal.optimisation.ea@/algorithm/genotype/chromosomes[<c>]/<slot>[<index>]`, see
`RandomService.streamName`), so a run gives the same result with any number of evaluation threads.

| Operator | Representations | Minimum scale |
|---|---|---|
| `'single-point-crossover'`, `'multi-point-crossover'`, `'uniform-crossover'` | all | nominal |
| `'sbx-crossover'`, `'line-crossover'`, `'arithmetic-crossover'`, `'blx-alpha-crossover'` | double | cardinal |
| `'random-reset-mutation'` | double, integer, categorical, model | nominal |
| `'gaussian-mutation'`, `'polynomial-mutation'` | double, model | cardinal |
| `'bit-flip-mutation'` | bit, Gray, model | nominal |
| `'creep-mutation'` | integer, categorical, model | ordinal |
| `'subtree-crossover'`, `'subtree-mutation'`, `'array-size-mutation'`, `'array-reorder-mutation'` | model | nominal |
| `'single-choice-mutation'` | all its children have in common | the strongest of its children |
| `'correlation-aware-mutation'`, `'linkage-crossover'` | those of the wrapped operator | the one of the wrapped operator |

The scale is checked for all features of a chromosome, so a nominal enum needs another
`'categorical-chromosome'` than the ordinal enums with a `'creep-mutation'`.

`'random-reset-mutation'` draws from all values by default, so a mutated gene may keep its value.
`'allow-same-value' := false` draws from the other values only (Doerr, Doerr and Koetzing 2016).
It applies to integers and enums, in models also to booleans, and has no effect on reals. In a
model, a string marked with `@AttributeName` is a gene also when the run has one name, so the
mutation draws a random number for it as for every gene. The same holds for a reference with one data.

When `'random-reset-mutation'` gives a reference (`@OneOf`) other data, `'dependent-values'` decides about
the numbers of the same object whose boundaries follow it (`@WithinBoundariesOf` with `self`,
`DependentValues`):

- `redraw` (default): a number outside the new boundaries is drawn again, one that fits stays.
- `rescale`: every number keeps its relative position between the boundaries, also one that fits the new
  boundaries. If the old boundaries allow a single value, the number gets the middle of the new ones.
- `'boundary-handling'`: the mutation leaves the numbers, and the boundary handling of the algorithm brings
  them back.

The mutation may draw these numbers as genes of their own as well. The structural operators move or build
whole objects, so a number and its reference stay together.

## Correlation-aware operators

The DDL declares correlations between search features (`correlation(data f, data g, rho)`,
`'ranged-correlation'(data f, range(l, u), data g, range(l, u), rho)`, read by the
`CorrelationCompiler` of `de.evoal.optimisation.api` into `ProblemCorrelations`). Two wrapping
operators use every correlation whose absolute coefficient is at least their
`'minimum-correlation'`, at the level of features and independent of chromosomes and
representations (`main.correlation.CorrelationTransfer`). Both apply to every chromosome but a
`'model-chromosome'`, which is rejected when the configuration is loaded:

- `'correlation-aware-mutation'`: the wrapped mutation makes the primary change. Afterwards,
  `Variation` decodes the genome, and the change of every feature f is transferred to the
  features g correlated with it: change(g) = rho * change(f) / range(f) * range(g). The range
  is given by the DDL bounds (an unbounded integer feature uses the range of its type, a pair
  with an unbounded real feature is skipped, both with a warning). An ordinal enum uses the
  positions of its literals. For a pair with an
  ordinal feature, the shift is applied to the normalised position as rank. Pairs with a
  nominal feature are skipped. The new value is rounded for integer features and enums, clamped to the
  bounds and encoded again (`Genotype.write`, also for bit and Gray chromosomes). Step 1
  transfers the primary changes, step n the changes of step n - 1, up to
  `'propagation-depth'`. Correlations are visited in DDL order, the first one wins, every
  feature changes at most once, and primary features are not changed again. A ranged
  correlation applies if the source (before its change) and the target lie in its ranges.
  The propagation is deterministic.
- `'linkage-crossover'`: the wrapped crossover must exchange genes (`GeneExchange`:
  single-point, multi-point, uniform), others are rejected. Afterwards, it keeps the features
  of every building block and of every correlated pair together (`main.correlation.Linkage`),
  see below.

The DDL also declares building blocks, groups of search features that interact
(`'building-block'([data f, data g, ...])`, at least two features, none twice, read into
`ProblemCorrelations` as well). A building block has no coefficient: the
`'correlation-aware-mutation'` ignores it, and `'minimum-correlation'` does not apply to it. A
feature may belong to several building blocks (overlapping building blocks, as in the CEC 2013
LSGO functions f13 and f14). Building blocks may contain features of every type, since the
crossover only copies values. The model of a structured feature is compared as a whole
(`EcoreUtil.equals`), and a child gets a copy of it.

The `'linkage-crossover'` takes the building blocks and the correlations together in DDL
order. The anchor of a group is the first feature that an earlier group already set, or else
the first feature that child A inherited from one parent. A feature whose value comes from
neither parent (bits from both) is no anchor. Child A gets the other features of the group
from the parent of the anchor, child B from the other parent. Features that are already set
keep their values, so every feature is set at most once: the shared feature of overlapping
building blocks anchors the later one, and a group with two features already set from
different parents is not preserved completely. A ranged correlation applies if both parents
lie in its ranges. Harik and Goldberg define the linkage of a group of genes (a building
block) as the probability that the crossover conserves it (section 2). The operator conserves
every group whose anchor comes from one parent.

The relationships record `primary-features`, `propagated-features` (e.g. `x:2 from x:1
(0.9)`) and `linked-features` (e.g. `x:2 with x:0`, `x:7, x:12 with x:0`). The definitions of
the first two exist when the DDL declares correlations, the one of `linked-features` when it
declares correlations or building blocks. A `'correlation-aware-mutation'` that uses no
correlation (none declared, or none it can use as described above) only applies the
wrapped mutation, logs a warning at the start and records neither `primary-features` nor
`propagated-features`. `'correlation-statistics'` (optimisation.api)
compares the declared correlations with the population.

Linkage statistics (`main.statistics.LinkageStatistics`): when the DDL declares building
blocks or correlations, the EA counts per iteration how often the recombinations preserve
each of them, i.e. all its features have the values of one parent (the linkage of Harik and
Goldberg is this probability). Every kept child of a recombination that fired is counted for every
group that applies to its parents (a ranged correlation only if both parents lie in its
ranges), for every recombination, not only `'linkage-crossover'`. A group is checked at the
end of the recombinations, before the mutation, and right before the first linkage step of
the pair (with a single `'linkage-crossover'`: the wrapped crossover alone, and later
recombinations only show in the first value). The iteration metrics are
`linkage-children-<g>`, `linkage-preserved-<g>` and `linkage-preserved-before-<g>` for
`g = building-block-<n>` or `correlation-<n>`. The statistics writer `'linkage-statistics'`
writes them with the rates into `linkage-statistics.csv`. The statistics draw no random
numbers. With an odd lambda, the dropped second child of the last pair is not counted. If a check
creates a child again (`resample`), every attempt is counted, also one that is not kept, but not its
unused sibling.

## Selections and replacements

All selections except `'nsga2-selection'` and `'stochastic-ranking-selection'` choose with
replacement. Ranking and comparison use the `'comparator'` of the algorithm.
`'roulette-wheel-selection'`, `'stochastic-universal-sampling'` and
`'boltzmann-selection'` use the fitness itself and need a fitness with one component (the
configuration is rejected otherwise). The fitness is canonical (smaller is better), so the
fitness-proportional selections use the windowed weights f_max - f.

| Replacement | Next population |
|---|---|
| `'survivor-replacement'` | N - lambda parents chosen by `selection`, then all lambda children (lambda <= N) |
| `'plus-replacement'` | N of parents and children, (mu + lambda) |
| `'comma-replacement'` | N of the children, (mu, lambda) (lambda >= N) |

The selections compare candidates through a `CandidateOrder` that the algorithm passes to
them: by default by the optimisation values of the `'comparator'`, with
`'crowded-comparator'` by front and crowding distance (`CrowdedOrder`).

## Stochastic ranking

`'stochastic-ranking-selection' { group; 'fitness-probability'; sweeps; penalty; }` handles a
constraint group by stochastic ranking (Runarsson and Yao 2000, Fig. 1,
`api.selection.StochasticRanking`): the candidates start in a random order (Fisher-Yates
shuffle from the stream of the selection), and every sweep visits the neighbouring pairs from
the front to the back with one draw u per pair. A pair is compared by the canonical fitness if
both are feasible or u < P_f (`'fitness-probability'`, default 0.45 as in the paper's
experiments), otherwise by the penalty, and the worse one moves back. The ranking stops after a
sweep without swap or after `sweeps` sweeps (default: the number of ranked candidates, the
paper's N = lambda). The penalty is `'squared-sum'`, the paper's quadratic loss (default), or
`'sum'`, the violation of the group as the other handlings measure it
(`ViolationRecord.squaredViolation`, `violation`).

The selection takes the first candidates of the ranking, without replacement, and does not use
the `'comparator'`. It needs a fitness with one component. The paper's (mu, lambda) evolution
strategy is `'comma-replacement' { selection := 'stochastic-ranking-selection' { group; }; }`.
Every ranked candidate gets the individual property `stochastic-rank` (0 for the first, a later
ranking in the same iteration overwrites it), and `StochasticRankingStatistics` records the
iteration metrics `stochastic-ranking-sweeps`, `stochastic-ranking-fitness-comparisons` and
`stochastic-ranking-penalty-comparisons` (pairs with at least one infeasible candidate decided
by the fitness or the penalty, summed over the rankings of the iteration). Their ratio shows the
balance between objective and penalty that P_f controls.

## NSGA-II

NSGA-II (Deb et al. 2002) is configured from three parts:

```text
'parent-selection' := 'tournament-selection' { size := 2; };
'comparator' := 'crowded-comparator' {};
replacement := 'plus-replacement' { selection := 'nsga2-selection' {}; };
```

- `'nsga2-selection'` sorts the candidates into non-dominated fronts on the canonical
  fitness (fast non-dominated sorting) and computes the crowding distance in every front
  (`ParetoFronts`). It selects the fronts in their order and cuts the last one by
  descending crowding distance. It selects without replacement and sets the individual
  properties `front` (0 for the first front) and `crowding-distance` (`Infinity` at the ends
  of a front). A component whose range in the front is not a finite positive number adds
  nothing to the inner members: a range of 0, an infinite range (a member with an infinite
  component) and a component that is infinite for every member. The members at the ends keep
  `Infinity`, as in Deb et al. 2002, section III-B.
- The fitness has to be numbers: a NaN component stops the run with the candidate named
  (`CrowdedOrder.fitnessOf`). An infinite component is allowed. A violation of the constraint
  group cannot be NaN, since a record of violations rejects a NaN degree.
- `'crowded-comparator'`: the selections compare by the crowded comparison (lower front,
  then larger crowding distance). A member of the next population is an identity copy of
  the selected candidate and uses its front and distance. On equal front and distance, the
  tournament keeps the first drawn candidate, the reference implementation chooses at
  random. The value of a candidate (`ParetoValue`) compares by Pareto dominance, e.g. for
  the best candidate so far of the memory model.
- The ranks of the population are its non-dominated fronts (`Template.ranks`), so
  `best-candidate-per-iteration` writes the first front of every generation.
- An `Acceptance` step sorts the population into fronts after the initialisation and,
  with population checks, after a check replaced a member. With `'re-evaluation'`, a step right
  after the re-evaluation sorts the population again if the re-evaluation changed the fitness
  or the violation of the constraint group of at least one member. Otherwise the members keep
  the fronts and distances of the union of the last generation, as in canonical NSGA-II.
- Configuration checks: `'crowded-comparator'` and `'nsga2-selection'` only together and only
  in the evolutionary algorithm. `'nsga2-selection'` directly in `'plus-replacement'` or
  `'comma-replacement'`, not as parent selection and not nested. The `@Requires` of both types
  in the DL check this when the configuration is loaded. A fitness with at least two
  components (no scalarisation step), checked when the configuration is loaded.

## Memory model

In the final version (`'memory-model'`, default), a child relates to the population of the
previous generation: a child that was recombined refers to both parents (`Recombination`) and,
if the sibling is recorded too, to its sibling (`partner`). A child that was only mutated refers
to its parent (`Mutation`), and an unchanged child is an `Identity` of its parent. The relationships
have the properties `operators` (the operators that changed the child) and `changed-features`
(the features whose genes differ from the parent whose place the child takes).

In the steps version (`'memory-model' { 'steps' := true; }`), every step holds its outputs: the
selection the selected members, the recombination the recombined children, the mutation the
mutated children, the checks the checked children, the evaluation the evaluated ones and the
replacement the next population. A recombined child refers to the selected parents
(`Recombination`, with the crossover operators and the features changed by them) and to its
sibling. A mutated child refers to its recombined child (`Mutation`, with the mutation operators
and the features changed by them). A child that the mutation left unchanged is the recombined
child itself.

## Examples

In `src/main/examples`, each with a README:

- `ea-basic`: a real-valued benchmark with one double chromosome (simulated binary crossover
  and polynomial mutation), tournament selection and a (mu + lambda) replacement.
- `ea-mixed-genotype`: a Gray chromosome and an integer chromosome, each with operators for
  its representation, roulette wheel selection and the memory model.
- `ea-enums`: a nominal enum, an ordinal enum and an integer, rated with
  `'search-space-distance'`, with CSV files and the memory model.
- `ea-nsga2`: NSGA-II on ZDT1 with 30 variables (benchmark `zdt1` of the generator).
- `ea-correlations`: three ranged correlations across a double and a Gray chromosome,
  `'correlation-aware-mutation'`, `'linkage-crossover'` and `'correlation-statistics'`.
- `ea-constraints`: two constraint groups, one repaired by `'projection-repair'` before the
  evaluation, one penalised by `'constraint-penalty'`, and `'constraint-statistics'`.
- `ea-noisy-evaluation`: a noisy benchmark (`'noisy-function'`) in three runs, with a single
  evaluation per candidate (`single-evaluation.ol`), with `'re-evaluation'` and the best
  candidate so far by `'best-record'` (`re-evaluation.ol`), and with `'re-evaluation'` and the
  best candidate so far by `'best-confidence-bound'` (`confidence-bound.ol`), compared with the
  values without noise (`'reference-values-per-individual'`).

The surrogate plugins have examples that search on a trained model with the EA
(`surrogate.simple`, `surrogate.svr`, `surrogate.gaussianprocess`, `surrogate.onnx.simple`,
`surrogate.onnx.multi`).

## Tests

- `OperatorStatisticsTest` and `SelectionStatisticsTest`: with a fixed seed and many trials,
  the observed frequencies lie within +-4 standard deviations of the binomial expectation.
- `RealAndIntegerOperatorsTest`: line, arithmetic and BLX-alpha crossover, creep and
  single-choice mutation.
- `ParetoFrontsTest`, `CrowdedOrderTest`, `Nsga2SelectionTest`, `ParetoValueTest`: fronts and
  crowding distances of a hand-calculated example, infinite fitness components without a NaN
  distance, the crowded comparison, the stop on a NaN fitness, the front of a
  re-evaluated member and the dominance of the values. The configuration checks are tested in
  `annotation-checkers.test.ts` of the Langium packages.
- `GenerationStepsTest`: the recombination with an odd lambda counts only the kept children in
  the linkage statistics, and NSGA-II with `'re-evaluation'` sorts the population into new
  fronts only if the re-evaluation changed a fitness or a violation of the constraint group.
- `VariationTest`: the lineage of recombined, mutated and revaried children, an unchanged child
  as a copy of its parent, the reproducibility of the variation, and children within the
  boundaries of every boundary handling from parents outside them.
- `ParentCountTest`: the start check that the parent selection can choose 2 * ceil(lambda / 2)
  parents from the population. `ReplacementTest`: the candidates that the survivor, plus and
  comma replacements choose from and the number of children they need. `OperatorPlanTest`: the
  plan of the operators of the chromosomes. `ExplicitConfigurationTest`: a configuration of the
  algorithm without one of its required attributes is reported by evoal-lang before the run, with
  the name of the attribute.
- `GenotypeTest`: decoding of an encoded genome, the bits and the Gray code of a bit chromosome,
  the writing of changed features into a genome, the three boundary handlings and the stop for a
  feature twice in one chromosome. The other checks of the genotype are tested in
  `annotation-checkers.test.ts` of the Langium packages.
  `DoubleChromosomeTest`: a NaN gene stops with its feature named, an infinite gene goes to the
  nearest boundary.
- `NonFiniteFitnessTest`: the fitness-proportional selections with +Infinity as the worst
  fitness, -Infinity as the best and NaN as an error. `StochasticUniversalSamplingPairsTest`:
  stochastic universal sampling returns its selection in random order, so consecutive parents
  are random pairs.
- `BoundedOperatorsTest`: golden values of simulated binary crossover and polynomial mutation
  for fixed draws, computed with the formulas of the reference code of NSGA-II and compared
  exactly, and the default distribution index 20 of `'sbx-crossover'`.
- `Nsga2FrontTest`: the last first front in the reference output of `ea-nsga2` lies close to
  the Pareto front of ZDT1 (on average at most 0.005 above it, no point more than 0.02) and
  covers f1 in [0, 1].
- `CategoricalChromosomeTest`: encoding and decoding, the operators on enums and
  `'allow-same-value'`.
- `CorrelationTransferTest`, `LinkageTest`, `CorrelationVariationTest`: the propagation of
  a mutation along correlations, the linkage of building blocks and correlated pairs
  (anchors, overlapping building blocks, DDL order), and both operators in the `Variation`.
- `LinkageStatisticsTest`: the counts of preserved groups before and after the linkage step,
  and the rows of `'linkage-statistics'`.
- `StochasticRankingTest`, `StochasticRankingSelectionTest`: the ranking with P_f 0 and 1,
  feasible pairs by fitness, the early stop and the limit of sweeps, the frequency of a decision
  by fitness (binomial), the selection of the first candidates with their `stochastic-rank`,
  and the defaults of the DL.
- `ModelOperatorsTest`: the value mutations on models (only their attributes, the binomial
  number of changed values, boundaries, the ordinal enum), subtree crossover (fitting places,
  no object and no entry of both children together lost, the root of one child exchanged with a
  fitting node, a single-node root counted as a leaf and a root with children as an inner node by
  the node selection, two roots that are contained nowhere as the only pair with a root, which
  gives copies of the parents), subtree mutation (root included, the depth and size limits of the
  method counted from the new subtree, nesting limits below counted objects), array size (a
  terminal as a new element of depth limit 0, a new element that no class fits within the depth
  limit drawn among the smallest classes, also with a used-up nesting limit) and reorder, the
  90/10 node choice and the `PolicyRotation` plugin operator. `ModelVariationTest`: a model and a
  double chromosome in the `Variation`.
- `DataReferenceOperatorsTest`: every operator on models that refer to data of the problem (`@OneOf`) keeps
  the numbers within the boundaries of their object (`@WithinBoundariesOf`), also a crossover between
  comparisons of different signals. `DependentValuesTest`: the three literals of `'dependent-values'`,
  also with very large boundaries. `UniqueArraysTest`: the array size mutation, the value mutations
  and the boundary handling on the unique arrays of an Ecore class keep their values distinct.
- Regressions in `src/test/regressions`: the three replacements, a mixed genotype,
  `'maximum-age'`, the real-valued operators, NSGA-II, the correlation-aware operators
  (`ea-correlation`), building blocks with linkage statistics (`ea-building-blocks`) and
  stochastic ranking in a (10, 40) comma replacement (`ea-stochastic-ranking`), 2048 policies
  with all model operators and the size and depth checks with repair (`ea-model`), small
  logical terms with and without `'duplicate-check'` (`ea-duplicate-check`,
  `ea-without-duplicate-check`), and formulas of temporal logic with at most two nested temporal
  operators (`ea-nesting-limit`) and formulas that refer to signals of the problem
  (`ea-data-references`), each with the memory model. `ea-constant-operators` takes the operators of
  `ea-building-blocks` from constants of a DL file and has the same results.
- Further regressions: a static penalty (`ea-constraint-penalty`) and two repairs
  (`ea-constraint-repair`) of constraint groups, NSGA-II with constrained domination
  (`ea-nsga2-constrained`), policies of an Ecore metamodel in two files (`ea-ecore-model`), the
  hierarchical comparator (`ea-hierarchical-comparator`), the augmented Tchebycheff
  scalarisation (`ea-tchebycheff`), roulette wheel selection and stochastic universal sampling
  after a weighted sum (`ea-weighted-sum-selection`), the citations of a run (`ea-literature`),
  re-evaluation on a noisy function (`ea-re-evaluation`), the best candidate so far by its current
  estimate with the final memory model (`ea-re-evaluation-final-memory-model`) and the stop on
  stagnation (`ea-stagnation`).
- `ea-nsga2-final-memory-model` and `ea-maximum-age-final-memory-model` repeat the regressions
  `ea-nsga2` and `ea-maximum-age` with the final version of the memory model instead of the steps
  version. The tests of the lineage graph of EvoAl Workbench compare the two versions of each
  pair, so both regressions of a pair have to keep the same configuration apart from the writers.
  `ea-maximum-age` covers the replacements of `'maximum-age'`.

## References

- J. R. Koza: Genetic programming: a paradigm for genetically breeding populations of
  computer programs to solve problems. Technical Report STAN-CS-90-1314, Stanford University,
  1990.
- J. R. Koza: Genetic Programming: On the Programming of Computers by Means of Natural
  Selection. MIT Press, 1992, ISBN 0-262-11170-5.
- R. Poli, W. B. Langdon, N. F. McPhee: A Field Guide to Genetic Programming. lulu.com, 2008,
  ISBN 978-1-4092-0073-4 (subtree crossover and mutation, sec. 2.4, size and depth limits,
  sec. 11.3.2).
- D. J. Montana: Strongly typed genetic programming. Evolutionary Computation 3(2), 1995,
  pp. 199-230, https://doi.org/10.1162/evco.1995.3.2.199 (typed crossover and mutation,
  sec. 2.1).
- J. E. Baker: Adaptive selection methods for genetic algorithms. Proc. 1st International
  Conference on Genetic Algorithms, 1985, pp. 101-111.
- J. E. Baker: Reducing bias and inefficiency in the selection algorithm. Proc. 2nd
  International Conference on Genetic Algorithms, 1987, pp. 14-21.
- T. Blickle, L. Thiele: A comparison of selection schemes used in evolutionary algorithms.
  Evolutionary Computation 4(4), 1996, pp. 361-394, https://doi.org/10.1162/evco.1996.4.4.361.
- G. E. P. Box, M. E. Muller: A note on the generation of random normal deviates. Annals of
  Mathematical Statistics 29(2), 1958, pp. 610-611, https://doi.org/10.1214/aoms/1177706645.
- K. Deb, R. B. Agrawal: Simulated binary crossover for continuous search space. Complex
  Systems 9, 1995, pp. 115-148.
- K. Deb, A. Pratap, S. Agarwal, T. Meyarivan: A fast and elitist multiobjective genetic
  algorithm: NSGA-II. IEEE Transactions on Evolutionary Computation 6(2), 2002, pp. 182-197,
  https://doi.org/10.1109/4235.996017, and the reference implementation revision 1.1.6
  (bounded SBX and polynomial mutation, distribution index 20 of section IV-A).
- L. J. Eshelman, J. D. Schaffer: Real-coded genetic algorithms and interval-schemata.
  Foundations of Genetic Algorithms 2, 1993, pp. 187-202,
  https://doi.org/10.1016/B978-0-08-094832-4.50018-0.
- D. E. Goldberg, K. Deb: A comparative analysis of selection schemes used in genetic
  algorithms. Foundations of Genetic Algorithms 1, 1991, pp. 69-93,
  https://doi.org/10.1016/B978-0-08-050684-5.50008-2.
- F. Gray: Pulse code communication. US patent 2,632,058, 1953.
- T. Baeck: Optimal mutation rates in genetic search. Proc. 5th International Conference on
  Genetic Algorithms, 1993, pp. 2-8.
- H. Muehlenbein: How genetic algorithms really work: I. Mutation and hillclimbing. Parallel
  Problem Solving from Nature 2, 1992.
- H. Muehlenbein, D. Schlierkamp-Voosen: Predictive models for the breeder genetic algorithm
  I. Evolutionary Computation 1(1), 1993, pp. 25-49, https://doi.org/10.1162/evco.1993.1.1.25.
- T. P. Runarsson, X. Yao: Stochastic ranking for constrained evolutionary optimization. IEEE
  Transactions on Evolutionary Computation 4(3), 2000, pp. 284-294,
  https://doi.org/10.1109/4235.873238.
- H.-P. Schwefel: Numerische Optimierung von Computer-Modellen mittels der
  Evolutionsstrategie. Birkhaeuser, 1977, https://doi.org/10.1007/978-3-0348-5927-1.
- G. R. Harik, D. E. Goldberg: Learning linkage. Foundations of Genetic Algorithms 4, Morgan
  Kaufmann, 1997, ISBN 978-1-55860-460-5, pp. 247-262 (linkage, section 2 in IlliGAL Report
  96006, the version read).
- G. Syswerda: Uniform crossover in genetic algorithms. Proc. 3rd International Conference
  on Genetic Algorithms, 1989, pp. 2-9.
- E. Zitzler, K. Deb, L. Thiele: Comparison of multiobjective evolutionary algorithms:
  empirical results. Evolutionary Computation 8(2), 2000, pp. 173-195,
  https://doi.org/10.1162/106365600568202 (ZDT1).
