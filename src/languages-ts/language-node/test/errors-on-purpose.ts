/** The test configurations of `de.evoal.core.main`. */
const CORE_TEST = 'src/evoal/core/de.evoal.core.main/src/test/resources/de/evoal/core/test';

/** The test configurations of `de.evoal.generator.main`. */
const GENERATOR_TEST = 'src/evoal/plugins/de.evoal.generator.main/src/test/resources/de/evoal/pipeline/test';

/** The test configurations of the kernels of `de.evoal.surrogate.smile`. */
const KERNELS_TEST = 'src/evoal/plugins/de.evoal.surrogate.smile/src/test/resources/de/evoal/surrogate/smile/kernels';

/** The test configurations of `de.evoal.surrogate.api`. */
const SURROGATE_TEST = 'src/evoal/plugins/de.evoal.surrogate.api/src/test/resources/de/evoal/surrogate/main/internal';

/** The test configurations of `de.evoal.optimisation.local_search`. */
export const LINEAR_DECREASE_TEST = 'src/evoal/plugins/de.evoal.optimisation.local_search/src/test/resources'
                                    + '/de/evoal/optimisation/local_search/test/linear';

/** The test configurations of `de.evoal.optimisation.pso`. */
export const SWARM_BOUNDS_TEST = 'src/evoal/plugins/de.evoal.optimisation.pso/src/test/resources'
                                 + '/de/evoal/optimisation/pso/test/bounds';

/** The test configurations of the variation operators of `de.evoal.optimisation.ea` that wrap others. */
export const WRAPPERS_TEST = 'src/evoal/plugins/de.evoal.optimisation.ea/src/test/resources'
                             + '/de/evoal/optimisation/ea/test/wrappers';

/** The violation of `'linear-decrease'`, which stops decreasing after the run ends. */
const LINEAR_DECREASE = "18 'linear-decrease' violates 'count(path "
                        + '"/algorithm/stopping-criteria([any-of]/criteria)*[iteration-count]") = 0 '
                        + "OR self.'iterations' <= min(path "
                        + '"/algorithm/stopping-criteria([any-of]/criteria)*[iteration-count]/maximum-iterations")\'.';

/** The violation of a correlation-aware operator in a chromosome without data. */
const NO_CHROMOSOME_OF_DATA = 'requires path "(..)+[double-chromosome] | (..)+[integer-chromosome] '
                              + '| (..)+[categorical-chromosome] | (..)+[bit-chromosome] | (..)+[gray-chromosome]" '
                              + 'to select something, but it selects nothing.';

/** The violation of a kernel that only works in a Gaussian process. */
const NO_GAUSSIAN_PROCESS = "21 'hellinger' requires path \"(..)+[gaussian-process]\" to select something, but it "
                            + 'selects nothing.';

/**
 * The errors of the files of Java tests that break a rule on purpose, by the file: the line and the message. The checks
 *   have to report exactly these errors.
 */
export const ERRORS_ON_PURPOSE: ReadonlyMap<string, readonly string[]> = new Map([
    // ParameterAnnotationsTest
    [`${CORE_TEST}/parameters/calls.ddl`, [
        "23 The parameter 'feature' of 'weigh' needs data of at least ordinal scale, but 'colour' is nominal.",
        "24 The parameter 'weight' of 'weigh' is 1.5, but must be <= 1.0.",
        "25 The parameter 'features' of 'group' has 1 element, but needs at least 2."
    ]],
    // PathEvaluatorTest
    [`${CORE_TEST}/paths/configuration.ol`, [
        '20 \'decrease\' violates \'count(path "/algorithm/criteria([any-of]/criteria)*[count-criterion]") = 0 '
        + 'OR self.\'iterations\' <= min(path "/algorithm/criteria([any-of]/criteria)*[count-criterion]/maximum")\'.'
    ]],
    // FiltersTest checks that the run rejects the order of a nominal enum
    [`${GENERATOR_TEST}/enum-conditions.generator`, [
        "54 The operator '<' expects a number or a literal of an ordinal enum, but the value is a literal of the enum "
        + "'colour'."
    ]],
    // CorrelationVariationTest
    [`${WRAPPERS_TEST}/wrappers.ol`, [
        `63 'linkage-crossover' ${NO_CHROMOSOME_OF_DATA}`,
        `66 'correlation-aware-mutation' ${NO_CHROMOSOME_OF_DATA}`,
        `68 'correlation-aware-mutation' ${NO_CHROMOSOME_OF_DATA}`
    ]],
    // LinearDecreaseConstraintTest
    [`${LINEAR_DECREASE_TEST}/nested-any-of.ol`, [LINEAR_DECREASE]],
    [`${LINEAR_DECREASE_TEST}/top-level.ol`, [LINEAR_DECREASE]],
    // ConfigurationBoundsTest
    [`${SWARM_BOUNDS_TEST}/arpso-diversity-order.ol`, [
        "18 'arpso-swarm' violates 'self.'diversity-low' < self.'diversity-high''."
    ]],
    [`${SWARM_BOUNDS_TEST}/arpso-diversity-range.ol`, ["18 'diversity-high' is 0.5, but must be < 0.5."]],
    [`${SWARM_BOUNDS_TEST}/arpso-zero-coefficients.ol`, [
        "19 'arpso-mover' violates 'self.'c1' + self.'c2' > 0.0'."
    ]],
    [`${SWARM_BOUNDS_TEST}/constriction-4.ol`, [
        "19 'constriction-factor-mover' violates 'self.'c1' + self.'c2' > 4.0'."
    ]],
    [`${SWARM_BOUNDS_TEST}/empty-swarm.ol`, [
        "16 'size-of-population' is 0, but must be >= 1.",
        "17 'neighborhood-size' is 0, but must be >= 1."
    ]],
    [`${SWARM_BOUNDS_TEST}/fips-phi-4.ol`, ["19 'phi' is 4.0, but must be > 4.0."]],
    [`${SWARM_BOUNDS_TEST}/inertia-end-minus-one.ol`, ["21 'inertia-end' is -1.0, but must be > -1.0."]],
    [`${SWARM_BOUNDS_TEST}/larger-neighbourhood.ol`, [
        "15 'particle-swarm-optimisation' violates 'self.'neighborhood-size' <= self.'size-of-population''."
    ]],
    [`${SWARM_BOUNDS_TEST}/negative-c1.ol`, ["23 'c1' is -0.5, but must be >= 0.0."]],
    [`${SWARM_BOUNDS_TEST}/one-sided-variable.ol`, [
        "15 'particle-swarm-optimisation' needs a lower and an upper boundary for its data, but 'z' has no upper "
        + 'boundary.'
    ]],
    [`${SWARM_BOUNDS_TEST}/zero-coefficients.ol`, [
        "19 'basic-mover' violates 'self.'c1' + self.'c2' > 0.0'."
    ]],
    // InvertibleOnOutputsCheckerTest
    [`${SURROGATE_TEST}/not-invertible.mll`, [
        "23 'test-preparation' transforms the output feature 'y:0' but cannot be undone after the prediction; use an "
        + 'invertible preparation step.'
    ]],
    // HellingerKernelTest
    [`${KERNELS_TEST}/svr-hellinger.mll`, [NO_GAUSSIAN_PROCESS]],
    [`${KERNELS_TEST}/svr-sum-hellinger.mll`, [NO_GAUSSIAN_PROCESS]]
]);
