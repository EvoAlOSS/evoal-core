# Local search

This plugin provides the local search `'local-search'` of the DL module
`de.evoal.optimisation.local_search.optimisation`, with hill climbing, threshold accepting and
simulated annealing. It runs on the step model of `de.evoal.optimisation.api` (see the README
there). The search holds a single candidate and moves from it to one of its neighbours.

## An iteration

| Step | Kind | What happens |
|---|---|---|
| re-evaluation | `FitnessCalculation` | only with the evaluation strategy `'re-evaluation'`: evaluates the current candidate once more |
| offer the neighbours | `Adaption` | the neighbours in the order of the neighbourhood, or a single random one for simulated annealing |
| evaluation | `FitnessCalculation` | evaluates the neighbours until the accepting strategy accepts one, one after the other or in blocks (`'neighbour-evaluation'`, see "Evaluating the neighbours") |
| move to the accepted neighbour | `Acceptance` | the accepted neighbour replaces the candidate. Without one, the search ends or keeps the candidate (see "The end of the search") |
| adjust the accepting strategy | `ParameterAdjustment` | lowers the temperature or the threshold |
| population checks | `Check` | only if `'candidate-checks'` has such checks, e.g. `'maximum-age'` |

The initialisation takes the first candidate of `'initialisation'` and evaluates it.

## Accepting strategies

| DL type | Accepts a neighbour | Offered neighbours |
|---|---|---|
| `'hill-climber'` | if it is better | all, in order |
| `'threshold-accepting'` | if it is better, or worse by less than the threshold | all, in order |
| `'simulated-annealing'` | with the probability of its `'acceptance-probability'` | one, chosen at random |

- Hill climbing is iterative improvement with the first-improvement rule (Hoos and Stützle 2005). In
  random order, the default, it is also called random improvement.
- Threshold accepting accepts an equal neighbour until the threshold is 0. At 0, only better
  neighbours are accepted, so the search also ends on a plateau. The original version (Dueck and
  Scheuer 1990) and Nissen and Paul (1995) test one random neighbour at a time and keep the threshold
  for several trials.
- Simulated annealing lowers the temperature after every tested neighbour, a variant that Franzin and
  Stützle (2019, p. 196) name. Kirkpatrick et al. (1983) and Černý (1985) test many neighbours at each
  temperature.
- `'metropolis-criterion'` is the acceptance probability of simulated annealing: 1 for a neighbour
  that is not worse, otherwise exp(-d / T) for a neighbour that is worse by d. At a temperature of
  0, no worse neighbour is accepted. Metropolis et al. (1953) cover better and worse neighbours,
  Kirkpatrick et al. (1983, p. 672) also accept an equal one.
- Threshold accepting and the Metropolis criterion need the difference of two fitness values, so
  they require a fitness with one component (`@RequiresFitnessComponents`).
- With `'feasibility-comparator'` or `'epsilon-comparator'`, the difference of two candidates is the
  difference of their constraint violations, unless both are feasible. Only `'epsilon-comparator'`
  also takes the fitness if both violations are the same. The temperature or the threshold therefore
  has to suit the size of the violations as well.

## Decreasing functions

They lower the temperature T of simulated annealing or the threshold after every iteration k.

| DL type | Value |
|---|---|
| `'linear-decrease'` | T(k) = T_0 - k * T_0 / iterations, not below 0 |
| `'arithmetic-decrease'` | T(k) = T(k-1) - rate, not below 0 |
| `'geometric-decrease'` | T(k) = T(k-1) * 'decrease-rate' |
| `'logarithmic-decrease'` | T(k) = T_0 / ln(k + e) |

`'linear-decrease'` and `'arithmetic-decrease'` describe the same line, the first by its end, the
second by its slope. `'linear-decrease'` must reach 0 within the run if an `'iteration-count'`
bounds it.

- Nourani and Andresen (1998, eq. 3) give the linear form with a slope. `'linear-decrease'` is its
  special case with the slope T_0 / iterations. According to Franzin and Stützle (2019, p. 196), Dueck
  proposed the arithmetic decrease in 1993. Franzin and Stützle add the limit at 0.
- In simulated annealing, the temperature falls after every tested neighbour, in the literature usually
  after many. For `'geometric-decrease'`, a factor a per L neighbours is a^(1/L) per iteration: 0.95 per
  24 neighbours is about 0.998 per iteration.
- The general form of `'logarithmic-decrease'` is c / ln(k + d) (Nourani and Andresen 1998, eq. 4),
  usually with d = 1. EvoAl sets d = e, so that T(0) = T_0. The convergence of simulated annealing to an
  optimum needs a T_0 of at least the depth of the deepest local minimum that is not global (Hajek 1988,
  p. 314). The temperature then usually falls too slowly for practical use (Nourani and Andresen 1998,
  p. 8375).

## Neighbourhoods

| DL type | A neighbour changes | Use it for |
|---|---|---|
| `'moore-neighbourhood'` | any number of variables | few numbers that have to change together, e.g. in a narrow diagonal valley |
| `'one-exchange-neighbourhood'` | exactly one variable | enums, booleans and many variables |

`'neighbour-order'` of both is `random` (a new order in every iteration, the default) or `fixed`. The
neighbours are created lazily, only as many as the search evaluates.

### `'moore-neighbourhood'`

`'moore-neighbourhood'` decreases every numeric variable by its step size, keeps it or increases
it. An ordinal enum moves by its step size in the order of its literals. All combinations except
the unchanged candidate are neighbours, so m variables that can change give 3^m - 1 neighbours.

- Other variables, e.g. boolean ones, and variables with a step size of 0 keep their value.
- The step size of an integer is a whole number, that of a real a number, and that of an enum a number
  of literals. EvoAl stops at start-up if the step size of an enum is no whole number, or if it is not 0
  and the enum is nominal.
- Neighbours outside the boundaries of a variable or beyond the ends of an enum are skipped.
- `'step-size'` needs exactly one entry for every variable and none for other data. It has at most 19,
  as 3^20 does not fit into an `int`.
- `evoal-lang` checks the entries and the step sizes of numbers before the run (`@RequiresOneEntryPerData`,
  `@FitsRepresentation`).
- For real variables, the patterns of coordinate search and of the method of Hooke and Jeeves contain the
  same steps (Lewis and Torczon 1999), but these methods try only some of them (Kolda, Lewis and Torczon
  2003, p. 431) and reduce the step length when none is better. The step sizes here stay as they are.

### `'one-exchange-neighbourhood'`

Every neighbour differs from the candidate in exactly one variable, so the number of neighbours is the sum
over the variables. There is no limit on the number of variables.

| Variable | Neighbours |
|---|---|
| nominal enum | every other literal |
| ordinal enum | the next and the previous literal |
| boolean | the other value |
| integer or real with `'fixed-steps'` | one step up and one step down |
| integer or real with `'gaussian-samples'` | `count` random values around the current one |

- `'number-neighbours'` is one choice for all numbers. A search space without numbers does not need it.
- `'fixed-steps'` needs exactly one `'step'` above 0 for every number and none for other data. The step of
  an integer is a whole number. A step above 1 leaves some values of an integer unreachable.
- `'gaussian-samples'` draws normally distributed values as Hutter et al. (2011) do. `'standard-deviation'`
  is a share of the range of the variable, so the numbers need both boundaries and a cardinal scale. A value
  outside the boundaries is drawn again. The same value can be drawn twice. Hutter et al. use these
  neighbours in a best-improvement search on a model, while the local search of EvoAl moves to the first
  acceptable one.
- With `'gaussian-samples'`, an integer that rounds to its current value moves by 1 instead. A number with
  only one value within its boundaries has no neighbours, nor has one that starts outside its boundaries.
  These three rules are EvoAl's own.
- With `'gaussian-samples'`, hill climbing ends when none of the drawn neighbours is better. The candidate is
  then not necessarily a local optimum.
- With `'fixed-steps'`, neighbours outside the boundaries are skipped. A step that is too small to change a
  real gives no neighbour.
- With `fixed`, the neighbours of the first variable come first. A number goes up before it goes down.
- Simulated annealing draws uniformly from all neighbours, so a nominal enum with many literals changes more
  often than a boolean.
- `evoal-lang` checks the rules of the configuration before the run, with annotations of the DL types.

## Evaluating the neighbours

`'neighbour-evaluation'` says how the offered neighbours are evaluated:

| DL type | Evaluates |
|---|---|
| `'sequential-evaluation'` (default) | one neighbour at a time until the accepting strategy accepts one. No neighbour after it is created. |
| `'block-evaluation'` | blocks of `'block-size'` neighbours together, in parallel if the optimisation function is thread-safe and the run has more than one thread |

With `'block-evaluation'` the neighbours of a block are created first, in offered order, and then
evaluated together. The accepting strategy judges them in offered order, and the search moves to the
first acceptable one, as with `'sequential-evaluation'`. The neighbours after it in the block are
evaluated but never judged: they are discarded and carry the individual property `discarded` in the
steps version of the memory model. They never compete for the best candidate so far. Without an
acceptable neighbour the next block follows.

- Every evaluation of a block counts against the evaluation budget, also the discarded ones. With
  `'budget-exhaustion.cut-off'` a block is cut to the neighbours that the budget covers, and the moves
  are a prefix of those of the same configuration without a budget. With
  `'budget-exhaustion.finish-iteration'` the last block is evaluated completely, so the run can
  evaluate up to `'block-size'` - 1 neighbours more than one neighbour at a time would, each with all
  its samples.
- The moves are reproducible for a given `'block-size'` whatever the number of threads. They equal
  those of `'sequential-evaluation'` only with `'neighbour-order'` `fixed` or a `'block-size'` of 1, on
  a deterministic optimisation function without run state. With `random` order the extra neighbours of
  a block draw from the stream of the order (see "Random streams"), so the path differs from the second
  iteration on. The discarded neighbours take ids, so later ids differ from those of
  `'sequential-evaluation'` unless the `'block-size'` is 1.
- A `'block-size'` of 1 and `'block-evaluation'` with `'simulated-annealing'`, which tests one
  neighbour per iteration, give a warning before the run. A block that is not evaluated in parallel
  gives a warning in the log of the run, since it then only costs evaluations.
- Blocks pay for expensive evaluations (about 1 ms and more) on idle cores, when the wall-clock time
  matters more than the evaluation budget. On cheap functions they make the search slower. The block
  follows the by-block evaluation of NOMAD 4, as its user guide describes it (Tribes and Rochon
  Montplaisir 2026). Audet et al. (2022, section 4.2) call it grouping evaluations. Crainic and Toulouse
  (2003, p. 485) call it low-level or Type 1 parallelism, which includes evaluating several neighbours
  instead of one even when the search path then differs. According to the user guide, NOMAD analyses the
  results of a block after all its points are evaluated, applies its opportunistic strategy after a
  block, limits the size of a block (`BB_MAX_BLOCK_SIZE`) and can exceed the evaluation budget with
  blocks. EvoAl moves to the first acceptable neighbour in offered order.

## The end of the search

Besides the `'stopping-criteria'`, a search ends

- if the candidate has no neighbours, e.g. because all of them are outside the boundaries,
- with hill climbing and threshold accepting, if all neighbours are rejected
  (`AcceptingStrategy.rejectionIsFinal`).

With noise, a later evaluation could accept a rejected neighbour. Hill climbing and threshold
accepting end nevertheless, also with the evaluation strategies `'resampling'` and
`'re-evaluation'`. The check `'maximum-age'` with `'replace'`, a random restart, therefore takes
effect only with simulated annealing.

## Random streams

| Stream | Used for |
|---|---|
| `de.evoal.optimisation.local_search.optimisation.manual-strategy@<path>` | the order of the neighbours, the random neighbour of `'moore-neighbourhood'` |
| `de.evoal.optimisation.local_search.optimisation.one-exchange-neighbourhood@<path>` | the order of the neighbours, the random neighbour of `'one-exchange-neighbourhood'` |
| `de.evoal.optimisation.local_search.optimisation.gaussian-samples@<path>` | the values of `'gaussian-samples'` |
| `de.evoal.optimisation.local_search.optimisation.simulated-annealing@<path>` | the decision of simulated annealing |

With `'block-evaluation'` and `random` order, a block draws the order of up to `'block-size'` - 1
more neighbours per iteration from the stream of its neighbourhood than `'sequential-evaluation'`.

`<path>` is the path of the component in the configuration. The first stream has the name that
`'moore-neighbourhood'` had before EvoAl 2027.4.0. Existing runs therefore keep their results if all
their variables are numeric and have a step size other than 0.

## Extending

A new accepting strategy, decreasing function, acceptance probability, neighbourhood or neighbour
evaluation is a DL type that extends the base type and a CDI bean with its name that implements the
interface:

| DL base type | Interface |
|---|---|
| `'accepting-strategy'` | `api.accepting.AcceptingStrategy` |
| `'choosing-strategy'` | `api.neighbour.NeighbourChoosingStrategy` |
| `'decreasing-strategy'` | `api.cooling.DecreasingFunction` |
| `'neighbour-evaluation'` | `api.evaluation.NeighbourEvaluation` |
| `'probability-acceptance-function'` | `api.probability.AcceptanceProbabilityFunction` |

The types of `'number-neighbours'` are fixed, their interface is internal to the plugin.

## Examples

`local-search-hill-climbing`, `local-search-simulated-annealing` and
`local-search-threshold-accepting` solve the same problem with each accepting strategy.
`local-search-enums` searches over two enums and a number with `'one-exchange-neighbourhood'`.
