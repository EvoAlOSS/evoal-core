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
| evaluation | `FitnessCalculation` | evaluates the neighbours one after the other until the accepting strategy accepts one |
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

- Threshold accepting accepts an equal neighbour until the threshold is 0. At 0, only better
  neighbours are accepted, so the search also ends on a plateau.
- `'metropolis-criterion'` is the acceptance probability of simulated annealing: 1 for a neighbour
  that is not worse, otherwise exp(-d / T) for a neighbour that is worse by d. At a temperature of
  0, no worse neighbour is accepted.
- Threshold accepting and the Metropolis criterion need the difference of two fitness values, so
  they require a fitness with one component (`@RequiresFitnessComponents`).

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

## Neighbourhood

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
- `'neighbour-order'` is `random` (a new order in every iteration, the default) or `fixed`. The
  neighbours are created lazily, only as many as the search evaluates.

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
| `de.evoal.optimisation.local_search.optimisation.manual-strategy@<path>` | the order of the neighbours, the random neighbour |
| `de.evoal.optimisation.local_search.optimisation.simulated-annealing@<path>` | the decision of simulated annealing |

`<path>` is the path of the component in the configuration. The first stream has the name that
`'moore-neighbourhood'` had before EvoAl 2027.4.0. Existing runs therefore keep their results if all
their variables are numeric and have a step size other than 0.

## Extending

A new accepting strategy, decreasing function, acceptance probability or neighbourhood is a DL
type that extends the base type and a CDI bean with its name that implements the interface:

| DL base type | Interface |
|---|---|
| `'accepting-strategy'` | `api.accepting.AcceptingStrategy` |
| `'choosing-strategy'` | `api.neighbour.NeighbourChoosingStrategy` |
| `'decreasing-strategy'` | `api.cooling.DecreasingFunction` |
| `'probability-acceptance-function'` | `api.probability.AcceptanceProbabilityFunction` |

## Examples

`local-search-hill-climbing`, `local-search-simulated-annealing` and
`local-search-threshold-accepting` solve the same problem with each accepting strategy.
