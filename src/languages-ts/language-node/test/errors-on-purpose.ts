/** The test configurations of `de.evoal.core.main`. */
const CORE_TEST = 'src/evoal/core/de.evoal.core.main/src/test/resources/de/evoal/core/test';

/** The test configurations of `de.evoal.surrogate.api`. */
const SURROGATE_TEST = 'src/evoal/plugins/de.evoal.surrogate.api/src/test/resources/de/evoal/surrogate/main/internal';

/** The test configurations of `de.evoal.surrogate.simple` for the inputs and outputs of its regressions. */
const SIMPLE_REGRESSION_FEATURES_TEST = 'src/evoal/plugins/de.evoal.surrogate.simple/src/test/resources'
                                        + '/de/evoal/surrogate/simple/features';

/** The test configurations of `de.evoal.surrogate.smile` for the scales of the inputs and outputs of its models. */
const SMILE_SCALES_TEST = 'src/evoal/plugins/de.evoal.surrogate.smile/src/test/resources'
                          + '/de/evoal/surrogate/smile/scales';

/** The test configurations of `de.evoal.optimisation.local_search`. */
const LINEAR_DECREASE_TEST = 'src/evoal/plugins/de.evoal.optimisation.local_search/src/test/resources'
                                    + '/de/evoal/optimisation/local_search/test/linear';

/** The test configurations of `de.evoal.optimisation.pso`. */
const SWARM_BOUNDS_TEST = 'src/evoal/plugins/de.evoal.optimisation.pso/src/test/resources'
                                 + '/de/evoal/optimisation/pso/test/bounds';

/** The test configurations of the variation operators of `de.evoal.optimisation.ea` that wrap others. */
const WRAPPERS_TEST = 'src/evoal/plugins/de.evoal.optimisation.ea/src/test/resources'
                             + '/de/evoal/optimisation/ea/test/wrappers';

/** The test configurations of `de.evoal.optimisation.gp` for the data of `'symbolic-regression-fitness'`. */
const REGRESSION_FITNESS_TEST = 'src/evoal/plugins/de.evoal.optimisation.gp/src/test/resources'
                                + '/de/evoal/optimisation/gp/test/fitness';

/** The violation of `'linear-decrease'`, which stops decreasing after the run ends. */
const LINEAR_DECREASE = "18 'linear-decrease' violates 'count(path "
                        + '"/algorithm/stopping-criteria([any-of]/criteria)*[iteration-count]") = 0 '
                        + "OR self.'iterations' <= min(path "
                        + '"/algorithm/stopping-criteria([any-of]/criteria)*[iteration-count]/maximum-iterations")\'.';

/** The violation of a correlation-aware operator in a chromosome without data. */
const NO_CHROMOSOME_OF_DATA = 'requires path "(..)+[double-chromosome] | (..)+[integer-chromosome] '
                              + '| (..)+[categorical-chromosome] | (..)+[bit-chromosome] | (..)+[gray-chromosome]" '
                              + 'to select something, but it selects nothing.';

/** The violations of a regression with two inputs or two outputs. */
const ONE_INPUT = 'violates a constraint: it predicts from exactly one input.';
const ONE_OUTPUT = 'violates a constraint: it predicts exactly one output.';

/** The violation of the scale of the inputs of a smile model by the ordinal input 'o:0'. */
const ORDINAL_INPUT = "needs data of at least cardinal scale, but 'o:0' is ordinal.";

/** The start of the violation of the scale of the outputs of a model by a nominal output. */
const NOMINAL_OUTPUT = 'needs data of at least cardinal scale, but ';

/**
 * The errors of the test files that break a rule on purpose, by the file: the line and the message. The checks have to
 *   report exactly these errors. A file is read by a Java test, or only here, to show a rule of a DL file of EvoAl on a
 *   whole configuration. The comment of a file that is read only here names the files of the same folder that keep
 *   the rule and have no error, which only the check of all files reads.
 */
export const ERRORS_ON_PURPOSE: ReadonlyMap<string, readonly string[]> = new Map([
    // the annotations of the parameters of 'weigh' and 'group' at their calls, read only here
    [`${CORE_TEST}/parameters/calls.ddl`, [
        "23 The parameter 'feature' of 'weigh' needs data of at least ordinal scale, but 'colour' is nominal.",
        "24 The parameter 'weight' of 'weigh' is 1.5, but must be <= 1.0.",
        "25 The parameter 'features' of 'group' has 1 element, but needs at least 2."
    ]],
    // the '@Requires' of the correlation-aware operators on every kind of chromosome, read only here
    [`${WRAPPERS_TEST}/wrappers.ol`, [
        `64 'linkage-crossover' ${NO_CHROMOSOME_OF_DATA}`,
        `67 'correlation-aware-mutation' ${NO_CHROMOSOME_OF_DATA}`,
        `69 'correlation-aware-mutation' ${NO_CHROMOSOME_OF_DATA}`
    ]],
    // the '@RequiresRepresentation' of the error of 'symbolic-regression-fitness' (de.evoal.optimisation.gp), read only
    // here. real-error.ol writes the error to real data and has no error
    [`${REGRESSION_FITNESS_TEST}/integer-error.ol`, [
        "13 'symbolic-regression-fitness' needs real data, but 'count' is integer data."
    ]],
    // the constraint of 'linear-decrease' (de.evoal.optimisation.local_search), read only here: an iteration count
    // inside 'any-of', which the path of the constraint follows. all-of.ol has it inside 'all-of', which the path does
    // not follow, and no error
    [`${LINEAR_DECREASE_TEST}/nested-any-of.ol`, [LINEAR_DECREASE]],
    // an iteration count below the iterations of 'linear-decrease'. equal.ol has the same count as the iterations,
    // none.ol no iteration count, and neither has an error
    [`${LINEAR_DECREASE_TEST}/top-level.ol`, [LINEAR_DECREASE]],
    // the bounds of the swarms, movers and topologies of 'particle-swarm-optimisation', read only here. valid.ol is the
    // configuration of the 'inertia-weight-mover' within its bounds, arpso-valid.ol the one of the
    // 'attractive-repulsive-mover', and ring-valid.ol the one of the 'ring-topology' with the largest number of
    // neighbours of a swarm of 9. None of them has an error. Neither has arpso-default-thresholds.ol, which sets no
    // thresholds, so their defaults load. Each file below without a note of its own differs from one of them only where
    // its error is
    [`${SWARM_BOUNDS_TEST}/arpso-diversity-order.ol`, [
        "17 'attractive-repulsive-swarm' violates 'self.'diversity-low' < self.'diversity-high''."
    ]],
    [`${SWARM_BOUNDS_TEST}/arpso-diversity-range.ol`, ["17 'diversity-high' is 0.5, but must be < 0.5."]],
    [`${SWARM_BOUNDS_TEST}/arpso-zero-coefficients.ol`, [
        "18 'attractive-repulsive-mover' violates 'self.'c1' + self.'c2' > 0.0'."
    ]],
    // the mover in a 'default-swarm', which never switches its direction
    [`${SWARM_BOUNDS_TEST}/attractive-repulsive-mover-without-swarm.ol`, [
        "18 'attractive-repulsive-mover' requires path "
        + '"../swarm[attractive-repulsive-swarm]" to select something, but it selects nothing.'
    ]],
    // the swarm with the 'inertia-weight-mover', whose direction it cannot switch
    [`${SWARM_BOUNDS_TEST}/attractive-repulsive-swarm-without-mover.ol`, [
        "17 'attractive-repulsive-swarm' requires path "
        + '"../mover[attractive-repulsive-mover]" to select something, but it selects nothing.'
    ]],
    [`${SWARM_BOUNDS_TEST}/boundary-handling-missing.ol`, [
        "18 The attribute 'boundary-handling' of 'inertia-weight-mover' needs a value."
    ]],
    // constriction-4-1.ol has c1 + c2 = 4.1 and no error
    [`${SWARM_BOUNDS_TEST}/constriction-4.ol`, [
        "18 'constriction-factor-mover' violates 'self.'c1' + self.'c2' > 4.0'."
    ]],
    [`${SWARM_BOUNDS_TEST}/empty-swarm.ol`, ["16 'size-of-population' is 0, but must be >= 1."]],
    // fips-phi-4-1.ol has phi = 4.1 and no error
    [`${SWARM_BOUNDS_TEST}/fips-phi-4.ol`, ["18 'phi' is 4.0, but must be > 4.0."]],
    // inertia-start-above-one.ol has an 'inertia-start' of 1.2 and no error, since only -1 bounds the weight
    [`${SWARM_BOUNDS_TEST}/inertia-end-minus-one.ol`, ["20 'inertia-end' is -1.0, but must be > -1.0."]],
    [`${SWARM_BOUNDS_TEST}/negative-c1.ol`, ["22 'c1' is -0.5, but must be >= 0.0."]],
    [`${SWARM_BOUNDS_TEST}/one-sided-variable.ol`, [
        "15 'particle-swarm-optimisation' needs a lower and an upper boundary for its data, but 'z' has no upper "
        + 'boundary.'
    ]],
    [`${SWARM_BOUNDS_TEST}/ring-odd-neighbours.ol`, [
        "17 'ring-topology' violates a constraint: 'number-of-neighbours' is odd, but the ring has the same number of "
        + 'neighbours on each side.'
    ]],
    [`${SWARM_BOUNDS_TEST}/ring-too-many-neighbours.ol`, [
        "17 'ring-topology' violates a constraint: the ring has at least as many neighbours as the swarm has particles."
    ]],
    [`${SWARM_BOUNDS_TEST}/ring-zero-neighbours.ol`, ["17 'number-of-neighbours' is 0, but must be >= 2."]],
    // neither the topology nor the start velocity has a default
    [`${SWARM_BOUNDS_TEST}/topology-missing.ol`, [
        "15 The attribute 'topology' of 'particle-swarm-optimisation' needs a value."
    ]],
    // without the particle itself. topology-one-particle.ol has one particle and the default of 'self-included',
    // topology-without-self-two-particles.ol two particles without themselves, and neither has an error
    [`${SWARM_BOUNDS_TEST}/topology-without-self-one-particle.ol`, [
        "28 'global-topology' violates a constraint: a swarm of one particle has no neighbours without the particle "
        + "itself ('self-included')."
    ]],
    // velocity-fraction-half.ol has a 'maximum-velocity-fraction' of 0.5 and no error
    [`${SWARM_BOUNDS_TEST}/velocity-fraction-above-one.ol`, [
        "25 'maximum-velocity-fraction' is 1.5, but must be <= 1.0."
    ]],
    [`${SWARM_BOUNDS_TEST}/velocity-fraction-missing.ol`, [
        "18 The attribute 'maximum-velocity-fraction' of 'inertia-weight-mover' needs a value."
    ]],
    [`${SWARM_BOUNDS_TEST}/velocity-fraction-zero.ol`, ["25 'maximum-velocity-fraction' is 0.0, but must be > 0.0."]],
    [`${SWARM_BOUNDS_TEST}/velocity-initialisation-missing.ol`, [
        "18 The attribute 'velocity-initialisation' of 'inertia-weight-mover' needs a value."
    ]],
    [`${SWARM_BOUNDS_TEST}/zero-coefficients.ol`, [
        "18 'inertia-weight-mover' violates 'self.'c1' + self.'c2' > 0.0'."
    ]],
    // '@InvertibleOnOutputs' of 'preparation-step' (de.evoal.surrogate.pipeline), read only here
    [`${SURROGATE_TEST}/not-invertible.mll`, [
        "23 'test-preparation' transforms the output feature 'y:0' but cannot be undone after the prediction; use an "
        + 'invertible preparation step.'
    ]],
    // the constraints of 'simple-regression' and the bound of the degree (de.evoal.surrogate.simple.ml), read only
    // here. Without an error are one-of-each.mll, part-of-each.mll (a 'multi-model' whose parts have one input and one
    // output each) and step-with-one-input.mll (a 'model-learner' that uses one of the two inputs of the learning task)
    [`${SIMPLE_REGRESSION_FEATURES_TEST}/degree-zero.mll`, ["17 'degree' is 0, but must be >= 1."]],
    // 'input-features' of a 'training-data-loader' does not choose the inputs of the model
    [`${SIMPLE_REGRESSION_FEATURES_TEST}/loader-with-two-inputs.mll`, [`17 'linear-regression' ${ONE_INPUT}`]],
    // the second part has no 'inputs' and so both inputs of the learning task
    [`${SIMPLE_REGRESSION_FEATURES_TEST}/parts-with-two.mll`, [
        `22 'linear-regression' ${ONE_INPUT}`,
        `27 'polynomial-regression' ${ONE_INPUT}`,
        `32 'polynomial-regression' ${ONE_OUTPUT}`
    ]],
    // the 'model-learner' names both inputs of the learning task
    [`${SIMPLE_REGRESSION_FEATURES_TEST}/step-with-two-inputs.mll`, [`17 'polynomial-regression' ${ONE_INPUT}`]],
    [`${SIMPLE_REGRESSION_FEATURES_TEST}/two-inputs.mll`, [`17 'linear-regression' ${ONE_INPUT}`]],
    // imports no pipeline module: the constraints find the type 'model-learner' through the imports of the DL module
    [`${SIMPLE_REGRESSION_FEATURES_TEST}/two-inputs-without-pipeline.mll`, [`15 'polynomial-regression' ${ONE_INPUT}`]],
    [`${SIMPLE_REGRESSION_FEATURES_TEST}/two-outputs.mll`, [`17 'linear-regression' ${ONE_OUTPUT}`]],
    // the scales of the inputs and outputs and the single output of the smile models (de.evoal.surrogate.smile.ml),
    // read only here. Without an error are part-with-own-inputs.mll (a Gaussian process part with its own cardinal
    // input) and learner-with-one-input.mll (a 'model-learner' that uses the cardinal input only)
    [`${SMILE_SCALES_TEST}/nominal-output.mll`, [
        `23 'gaussian-process' ${NOMINAL_OUTPUT}'n:0' is nominal.`,
        `32 'knn' ${NOMINAL_OUTPUT}'n:1' is nominal.`
    ]],
    [`${SMILE_SCALES_TEST}/ordinal-input.mll`, [`18 'gaussian-process' ${ORDINAL_INPUT}`]],
    [`${SMILE_SCALES_TEST}/part-with-ordinal-input.mll`, [`23 'gaussian-process' ${ORDINAL_INPUT}`]],
    // two 'model-learner' steps with a model, inputs and an output of their own: only the model of the step with the
    // ordinal input breaks the rule, and each model predicts one output
    [`${SMILE_SCALES_TEST}/two-learners.mll`, [`47 'gaussian-process' ${ORDINAL_INPUT}`]],
    [`${SMILE_SCALES_TEST}/two-outputs.mll`, [
        `22 'epsilon-svr' ${ONE_OUTPUT}`,
        `31 'gaussian-process' ${ONE_OUTPUT}`,
        `40 'gradient-boosting' ${ONE_OUTPUT}`
    ]],
    // imports no pipeline module: the constraint finds the type 'model-learner' through the imports of the DL module.
    // knn/scales/two-outputs-without-pipeline.mll has no error, since a 'knn' predicts several outputs
    [`${SMILE_SCALES_TEST}/two-outputs-without-pipeline.mll`, [`17 'gaussian-process' ${ONE_OUTPUT}`]]
]);
