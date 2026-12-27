# CMA-ES: covariance matrix adaptation evolution strategy

This plugin provides the optimiser `'cma-es'` (DL module
`de.evoal.optimisation.cma_es.optimisation`). It is a (mu/mu_w, lambda)-CMA-ES with:
- cumulative step-size adaptation,
- rank-one and rank-mu update with positive recombination weights,
- a full or a diagonal covariance matrix (sep-CMA-ES),
- IPOP or BIPOP restarts.

The equations and default parameters are those of figure 6 and table 1 of the tutorial
(N. Hansen: The CMA evolution strategy: a tutorial, arXiv:1604.00772v2, 2023). They are
validated against pycma, the reference implementation (see [Validation](#validation)).

CMA-ES learns the dependencies between the variables while it runs. The memory model records
the correlations its covariance matrix implies, next to the correlations and building blocks
that the DDL declares. This makes CMA-ES the baseline for comparing learned with declared
linkage.

## Configuration

```
configure 'cma-es' for 'problem' {
    'initial-step-size' := 2.0;
    'covariance-model' := 'full-covariance' {};          // or 'diagonal-covariance' {}
    'restart-strategy' := 'bipop-restart' {};            // or 'no-restart' {}, 'ipop-restart' {}
    termination := 'cma-es-termination' {};
    'initialisation' := 'random-population' {};          // the means of the CMA-ES runs
    'comparator' := 'numeric-comparator' {};
    'optimisation-function' := 'problem-function' {};
    'stopping-criteria' := [ 'evaluation-budget' { 'maximum-evaluations' := 10000; } ];
}
```

These attributes are optional:
- `'population-size'`: default 4 + floor(3 ln n).
- `'parent-number'`: default floor(lambda / 2).
- `'strategy-parameters'`: the (external) strategy parameters of the tutorial, default table 1.
  `'c-sigma'` in (0, 1) and `'c-c'` in (0, 1] are the decay rates of the conjugate evolution path
  p_sigma for the step-size control and of the evolution path p_c for the rank-one update of the
  covariance matrix, and 1 / c is the backward time horizon of a path. `'d-sigma'` > 0 is the
  damping parameter, `'c-1'` and `'c-mu'` in [0, 1] and `'c-m'` in (0, 1] are the learning rates.
  The DL checks these ranges and c_1 + c_mu <= 1 if both are set.
  The population size, the parent number and the weights are strategy parameters too, but are
  configured by `'population-size'` and `'parent-number'`. Configured values are used unchanged.
  The defaults are derived from the configured values for every population size, d_sigma from
  the configured c_sigma and c_mu from the configured c_1, so a restart keeps c_1 + c_mu at
  most 1. For the diagonal model, the default c_1 and the default rank-mu term of c_mu are
  multiplied by (n + 2) / 3. This is the factor of Ros and Hansen 2008, applied to the rates of
  table 1 of the 2016 tutorial. Hansen's `cmaes.m` and the archived BBOB entry
  IPOP-SEP-CMA-ES 2009 (Ros 2009) use (n + 1.5) / 3.
- `'record-all-correlations'` (an EvoAl name).

The DL file documents every attribute with its default.

Only real search features of at least cardinal scale are supported, each with more than one
value: `'cma-es'` carries `@RequiresProperInterval`, so `evoal-lang` rejects a search variable
whose lower boundary equals its upper one when the configuration is loaded. CMA-ES is a
single-objective method: `@RequiresFitnessComponents { minimum := 1; maximum := 1; }` rejects a
fitness with several components when the configuration is loaded, so a problem with several
goals needs a scalarisation in the `'fitness-pipeline'`, e.g. `'weighted-sum'`.

## Steps

| Iteration | Kind | Step |
|---|---|---|
| 0 | ParameterAdjustment | set up the distribution: the first candidate of `'initialisation'` as the mean m, sigma = `'initial-step-size'`, C = I |
| all | Selection | the mu best members of the population (from iteration 1) |
| all | ParameterAdjustment | update m, p_sigma, sigma, p_c and C (from iteration 1) |
| all | ParameterAdjustment | termination criteria of CMA-ES: restart or end the search (from iteration 1) |
| all | Adaption | sample lambda candidates from N(m, sigma^2 C), mapped into the bounds |
| all | Check | the checks of new candidates (`warn`, `resample`) |
| all | FitnessCalculation | evaluate the candidates (in parallel if the function allows it) |
| all | Acceptance | the candidates become the population (comma selection) |

If the search ends without restarting, the iteration samples nothing and the population stays.
The kernel's `'stopping-criteria'` end the whole search. The CMA-ES termination criteria end
a CMA-ES run (`'cma-es-termination'`, appendix B.3 of the tutorial). The function value these
criteria use is the only fitness component. With L = 10 + ceil(30 n / lambda) iterations and
the generation g, in the order in which they are checked:

- `no-effect-axis`: adding 0.1 standard deviations along the principal axis (g mod n) + 1 of C
  does not change m. One axis per iteration, as footnote 31 of the tutorial defines it. The full
  model orders its axes by ascending eigenvalue, the axes of the diagonal model are the
  coordinate axes. So the test costs O(n) for both models.
- `no-effect-coord`: adding 0.2 standard deviations in one coordinate does not change m.
- `condition-cov`: the condition number of C exceeds the limit (default 1e14). The condition
  number of both covariance models is at most 1e20: the full model raises the eigenvalues of its
  decomposition below the largest / 1e20 and leaves C unchanged, the diagonal model raises the
  variances of C below the largest / 1e20. So the DL requires a limit below 1e20, and
  `'condition-cov-check' := false` turns the criterion off. This floor is EvoAl's own, `cmaes.m`
  adds max(diag D) / 1e14 instead.
- `equal-fun-values`: the best values of the last L iterations are equal.
- `stagnation`: in the histories of the best and of the median values over the last 20 % of all
  iterations of the CMA-ES run (at least 120 + 30 n / lambda, at most 20 000), the median of the
  most recent 30 % is not better than the median of the first 30 %. The history of a run keeps
  the values of its last 20 000 iterations in ring buffers and counts all of them.
- `tol-x-up`: sigma max(diag(D)) grew by more than the factor (default 1e4).
- `tol-fun`: the best values of the last L iterations and all values of the last one lie
  within the tolerance (default 1e-12).
- `tol-x`: sigma sqrt(C_ii) and sigma |p_c,i| are below the tolerance (default 1e-12) times
  sigma_0 in every coordinate.

### Iteration limit

`'maximum-iterations'` of `'cma-es-termination'` (optional, no limit by default) ends a CMA-ES
run after L(n, lambda) iterations, checked before the other criteria:

| Type | L | Values of the archived BBOB entries |
|---|---|---|
| `'fixed-iteration-limit' { iterations }` | iterations | – |
| `'quadratic-iteration-limit' { 'a'; 'b' }` | a + b (n + 3)^2 / sqrt(lambda) | BIPOP-CMA-ES 2009, IPOP-CMA-ES 2010: a = 100, b = 50 (pycma's default: b = 150, with the second term floored) |
| `'sep-iteration-limit' { 'a'; 'b' }` | a + b n sqrt(n / lambda) | IPOP-SEP-CMA-ES 2009: a = 100, b = 300 (diagonal only for the first 1 + 100 n / sqrt(lambda) iterations of its first run) |

The sources give only the formulas and call the limit MaxIter (`cmaes.m`) or `maxiter` (pycma),
the names of the three types are EvoAl's.

L is computed for every CMA-ES run with the population size of that run, as `cmaes.m` does
with `MaxIter` (version 3.61.beta: `stopMaxIter` is evaluated in every restart). pycma 4.6.0
evaluates `maxiter` once, with the real-valued default 4 + 3 ln n, and keeps it for all
restarts. A run ends when its number of updates reaches L, so the limit is ceil(L). A small
BIPOP restart ends after the smaller of L and its own limit (half the evaluations of the large
regime / lambda), as `min(maxiter0, ...)` in pycma.

### Restarts

Every CMA-ES run takes its mean from the next candidate of `'initialisation'` and starts with
C = I.

- `'ipop-restart'`: the population size is multiplied by `'population-factor'` per restart
  (Auger and Hansen 2005). The name is EvoAl's: Auger and Hansen call it the increasing factor,
  `cmaes.m` `IncPopSize` and pycma `incpopsize`.
- `'bipop-restart'`: alternates between large restarts (as IPOP) and small restarts with a
  random population size and step size (Hansen 2009).

Both strategies follow the schedule of `cma.fmin` of pycma 4.6.0 (with `bipop=True` for BIPOP),
but with the integer default population size lambda_def = 4 + floor(3 ln n) of Hansen's MATLAB
code. pycma takes the real number 4 + 3 ln n, so for n = 10 its restarts have 21, 43 and 87
candidates, EvoAl's 20, 40 and 80 as the archived BBOB entries. lambda_def is the configured
`'population-size'`, f the `'population-factor'`. IPOP restart r has floor(lambda_def f^r)
candidates.

BIPOP: both regimes count the candidates their runs sampled, lambda per iteration, and the first
run counts for the small regime. With the evaluation strategy `'resampling'`, a candidate is
evaluated several times but counts once, so the candidates are the evaluations divided by the
samples per candidate. A restart is small while the small regime has sampled fewer candidates
than the large one, otherwise it is large, so the first restart is always large. With k the
number of large restarts so far:
- a large restart has floor(lambda_def f^(k + 1)) candidates and the step size sigma_0,
- a small restart draws v and u uniformly from [0, 1), in this order, and has the step size
  sigma_0 0.01^v and max(2, floor(lambda_def (f^k)^(u^2))) candidates. It ends after at most
  ceil(c / (2 lambda)) iterations, with c the candidates of the large regime so far.

`'maximum-restarts'` counts only the large restarts, and the search ends after the last of
them. Hansen's MATLAB code `bipopcmaes.m` counts the first run twice for the small regime and
keeps doing small restarts after the last large one. pycma and EvoAl do neither.

### Bounds

The distribution lives in an unbounded genotype space. A sample is mapped into the bounds of
the DDL by pycma's default boundary handling `BoundTransform`. The mapping is:
- the identity, except in a margin of max(1, |bound|) / 20 at each bound,
- quadratic within the margins,
- periodic with mirrors outside.

So no evaluation is wasted, and on BBOB ([-5, 5]) the mapping is the identity around the
optimum. The bounds of the mapping are the smallest and the largest valid value of a feature
(`FeatureBoundaries.Boundaries.lowest()` and `highest()`), so its image is the closed interval
of the valid values and an excluded bound is never evaluated: the quadratic parts add a
non-negative amount to the lower bound or subtract one from the upper bound. A side without
boundary in the DDL stays unbounded, the mapping is the identity there. If no feature has a
boundary, the mapping is the identity and the candidates have no property `genotype`.

The mean of every CMA-ES run is the next candidate of `'initialisation'`. A coordinate outside
its bounds, e.g. of `'specify-candidates'` or `'candidates-from-file'`, is mapped into them by
the same transformation before it is inverted, and the run logs one warning that names the
features. This is EvoAl's own rule: pycma fails on such an initial point.

The update uses the genotypes. The genotype mean can lie in a mirrored copy of the search space.
Therefore the memory model records the mean mapped into the bounds, and it turns the sign of the
correlations of coordinates that are mirrored at the mean (`BoundTransform.orientation`).

### Candidate checks

Checks of new candidates may `warn` or `resample`. Resampling draws a new sample from the
same distribution. `replace` and `repair` are rejected (`TemplateAlgorithm.reactions()`):
a candidate that is not a sample of the distribution would bias the update.

## Memory model

The sampled candidates have no predecessors, they come from the distribution of their
iteration. With a restart strategy, every candidate has the property `restart`, the number
of its CMA-ES run. A candidate that the bounds changed has its point of the distribution as
the property `genotype`.

`DistributionMetrics` records the distribution that sampled the population of every iteration
as iteration metrics:

| Metric | Meaning |
|---|---|
| `sigma` | step size |
| `axis-ratio` | sqrt of the condition number of C |
| `population-size` | lambda |
| `restart` | number of the CMA-ES run |
| `mean-<feature>` | mean, mapped into the bounds |
| `learned-correlation-<n>` | rho = C_ij / sqrt(C_ii C_jj) of the features of DDL correlation n |
| `learned-within-building-block-<n>` | mean abs(rho) of the pairs within building block n |
| `learned-between-building-block-<n>` | mean abs(rho) of the pairs of a feature of block n and one outside it |
| `correlation-<f>-<g>` | rho of every pair, with `'record-all-correlations'` |

The diagonal model records no correlations. The statistics writer `'learned-linkage'`
(`learned-linkage.csv`, an EvoAl name) compares the learned values with the declared
coefficients.

## Numerics and repeatability

- **Normal samples:** `de.evoal.core.api.random.Gaussian` (Box-Muller with `EvoalMath`),
  drawn from the stream `de.evoal.optimisation.cma_es.optimisation.cma-es@<path>/sampling` on
  the run thread, where `<path>` is the path of the algorithm's configuration. Only the
  evaluations run in parallel, so the results do not depend on the number of threads.
- **Eigendecomposition:** `SymmetricEigensystem`, own code. It uses Householder
  tridiagonalisation and implicit symmetric QR steps (Golub, Van Loan). Only + - * / and
  `Math.sqrt` are used, so the result is the same on every platform. C is decomposed every
  max(1, floor(1 / (10 n (c_1 + c_mu)))) updates (appendix B.2 of the tutorial).
- **E||N(0, I)||:** the exact value sqrt(2) Gamma((n + 1) / 2) / Gamma(n / 2), as in pycma,
  computed by a recurrence. The tutorial gives an approximation.

## Validation

1. **pycma (deterministic):** `src/test/python/pycma-reference.py` runs pycma 4.6.0 on the
   sphere, the rotated ellipsoid (full model) and the ellipsoid (diagonal model) for
   n = 2, 5, 10, 40 iterations each. It writes the samples and the state after every
   update into `pycma-updates.txt`. `DistributionReferenceTest` feeds these samples into
   `Distribution.update`. m, sigma, p_sigma, p_c, h_sigma and C agree to about 1e-12
   (tolerance 1e-10). The script makes pycma the algorithm of the tutorial: no active
   update, no mirrors, a decomposition after every update. It also records two differences
   of pycma, so that the test can deal with them:
   - pycma starts with C = diag(exp(1e-4 i / n)) instead of I. The file holds that matrix.
   - pycma's squared h_sigma test and its limit on the step-size change may decide
     differently from the tutorial. A case is recorded with the first seed for which they
     never do.

   The diagonal model is compared with pycma's `GaussDiagonalSampler`, which uses the
   additive update of sep-CMA-ES. pycma's option `CMA_diagonal` uses a multiplicative update
   instead. `BoundTransformReferenceTest` compares the bound transformation with pycma.

   To regenerate the data:

   ```sh
   python3 -m venv venv && venv/bin/pip install cma==4.6.0
   venv/bin/python -I src/test/python/pycma-reference.py src/test/resources/de/evoal/optimisation/cma_es/main/distribution
   ```

2. **Unit tests:** eigendecomposition, default parameters (pycma's example values for n = 20),
   termination criteria, iteration limits, restart schedules, the bounds, the metrics and the
   linkage writer, the selection of the parents and the lazy decomposition.
3. **Regressions** (`src/test/regressions`):
   - `cma-es-rosenbrock-linkage`: memory model and `'learned-linkage'`,
   - `cma-es-bipop-restarts`: both regimes, budget cut-off,
   - `cma-es-diagonal-ipop-resample`: diagonal model, IPOP, resampling constraint check,
   - `cma-es-maximum-iterations`: IPOP with `'quadratic-iteration-limit'`, the four CMA-ES runs
     end after 21, 18, 16 and 14 iterations,
   - `cma-es-sep-iteration-limit`: diagonal model, IPOP with `'sep-iteration-limit'`, the four
     CMA-ES runs end after 16, 14, 13 and 12 iterations.
4. **COCO (statistical):** the comparison of the runtime distributions on BBOB with the archived
   CMA-ES entries is part of the COCO plugin of `evoal-benchmark-suites`.

## Example

`src/main/examples/cma-es-rosenbrock`: CMA-ES with IPOP restarts on the Rosenbrock function
of five variables. It shows the learned correlations next to the declared ones.

## References

- N. Hansen, A. Ostermeier: Completely derandomized self-adaptation in evolution strategies.
  Evolutionary Computation 9(2), 2001, pp. 159-195, doi 10.1162/106365601750190398.
- N. Hansen, S. D. Müller, P. Koumoutsakos: Reducing the time complexity of the derandomized
  evolution strategy with covariance matrix adaptation (CMA-ES). Evolutionary Computation
  11(1), 2003, pp. 1-18, doi 10.1162/106365603321828970.
- N. Hansen: The CMA evolution strategy: a tutorial. arXiv:1604.00772v2, 2023,
  doi 10.48550/arXiv.1604.00772.
- A. Auger, N. Hansen: A restart CMA evolution strategy with increasing population size.
  IEEE Congress on Evolutionary Computation 2005, pp. 1769-1776, doi 10.1109/CEC.2005.1554902.
- N. Hansen: Benchmarking a BI-population CMA-ES on the BBOB-2009 function testbed. GECCO 2009
  companion, pp. 2389-2396, doi 10.1145/1570256.1570333.
- R. Ros, N. Hansen: A simple modification in CMA-ES achieving linear time and space
  complexity. PPSN X, LNCS 5199, 2008, pp. 296-305, doi 10.1007/978-3-540-87700-4_30.
- R. Ros: Benchmarking sep-CMA-ES on the BBOB-2009 function testbed. GECCO 2009 companion,
  pp. 2435-2440, doi 10.1145/1570256.1570340.
- R. Ros: Black-box optimization benchmarking the IPOP-CMA-ES on the noiseless testbed:
  comparison to the BIPOP-CMA-ES. GECCO 2010 companion, pp. 1503-1510,
  doi 10.1145/1830761.1830766.
- N. Hansen, Y. Akimoto, P. Baudis: CMA-ES/pycma on Github. Zenodo, 2019,
  doi 10.5281/zenodo.2559635. Used in version 4.6.0 (tag r4.6.0): the restart schedule of
  `cma.fmin` and the bound transformation `cma.boundary_handler.BoundTransform`.
- G. H. Golub, C. F. Van Loan: Matrix Computations, 4th edition. Johns Hopkins University
  Press, 2013 (algorithms 5.1.1, 5.1.3, 8.3.1-8.3.3).
