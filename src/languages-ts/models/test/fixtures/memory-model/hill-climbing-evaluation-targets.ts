/**
 * The evaluation setup with a target file, from the regression `hill-climbing-evaluation-targets` of
 *   `de.evoal.optimisation.local_search`: the execution information of the run in `target-1/repetition-0`,
 *   whose `setup` holds the repetition, the target and their planned numbers.
 */
import type { ExecutionInformation } from '../../../src/memory-model/index.js';

/** The reference file that `executionInformation` copies, from the root of the repository. */
export const executionInformationReference =
    'src/evoal/plugins/de.evoal.optimisation.local_search/src/test/regressions/hill-climbing-evaluation-targets/'
    + 'expected/search/memory-model/target-1/repetition-0/execution-information.json';

/** The content of `executionInformationReference`, which `test/memory-model.test.ts` compares with it. */
export const executionInformation = {
    formatVersion: '2027.4.0',
    problem: {
        name: 'regression',
        goals: [
            {
                feature: 'y:0',
                direction: 'target',
                target: 50.0,
                distance: {
                    type: 'de.evoal.optimisation.core.relative-distance',
                    attributes: {
                        scale: 2.0
                    }
                }
            }
        ],
        function: {
            type: 'de.evoal.pipeline.optimisation.benchmark-function',
            attributes: {
                benchmarks: [
                    {
                        type: 'de.evoal.pipeline.optimisation.benchmark-configuration',
                        attributes: {
                            function: {
                                type: 'de.evoal.pipeline.benchmarks.rosenbrock',
                                attributes: {}
                            },
                            reads: ['x:0', 'x:1'],
                            writes: ['y:0']
                        }
                    }
                ]
            }
        }
    },
    algorithm: {
        type: 'de.evoal.optimisation.local_search.optimisation.local-search',
        attributes: {
            initialisation: {
                type: 'de.evoal.optimisation.core.specify-candidates',
                attributes: {
                    'candidate-list': [
                        {
                            type: 'de.evoal.optimisation.core.candidate',
                            attributes: {
                                values: [
                                    {
                                        type: 'de.evoal.optimisation.core.variable',
                                        attributes: {
                                            var: 'x:0',
                                            val: 2.0
                                        }
                                    },
                                    {
                                        type: 'de.evoal.optimisation.core.variable',
                                        attributes: {
                                            var: 'x:1',
                                            val: 5.0
                                        }
                                    }
                                ]
                            }
                        },
                        {
                            type: 'de.evoal.optimisation.core.candidate',
                            attributes: {
                                values: [
                                    {
                                        type: 'de.evoal.optimisation.core.variable',
                                        attributes: {
                                            var: 'x:0',
                                            val: -3.0
                                        }
                                    },
                                    {
                                        type: 'de.evoal.optimisation.core.variable',
                                        attributes: {
                                            var: 'x:1',
                                            val: 4.0
                                        }
                                    }
                                ]
                            }
                        }
                    ],
                    random: false
                }
            },
            'optimisation-function': {
                type: 'de.evoal.optimisation.core.problem-function',
                attributes: {}
            },
            comparator: {
                type: 'de.evoal.optimisation.core.numeric-comparator',
                attributes: {}
            },
            'stopping-criteria': [
                {
                    type: 'de.evoal.optimisation.core.iteration-count',
                    attributes: {
                        'maximum-iterations': 10
                    }
                }
            ],
            'fitness-pipeline': [],
            'candidate-checks': [],
            'constraint-measure': {
                type: 'de.evoal.optimisation.core.exact-measure',
                attributes: {
                    'equality-tolerance': 0.0001
                }
            },
            'evaluation-strategy': {
                type: 'de.evoal.optimisation.core.single-evaluation',
                attributes: {}
            },
            'neighbour-choosing-strategy': {
                type: 'de.evoal.optimisation.local_search.optimisation.moore-neighbourhood',
                attributes: {
                    'step-size': [
                        {
                            type: 'de.evoal.optimisation.core.variable',
                            attributes: {
                                var: 'x:0',
                                val: 0.1
                            }
                        },
                        {
                            type: 'de.evoal.optimisation.core.variable',
                            attributes: {
                                var: 'x:1',
                                val: 0.1
                            }
                        }
                    ],
                    'neighbour-order': 'fixed'
                }
            },
            'accepting-strategy': {
                type: 'de.evoal.optimisation.local_search.optimisation.hill-climber',
                attributes: {}
            },
            'neighbour-evaluation': {
                type: 'de.evoal.optimisation.local_search.optimisation.sequential-evaluation',
                attributes: {}
            }
        }
    },
    documentation: [
        {
            type: 'de.evoal.optimisation.core.candidates-per-iteration',
            attributes: {
                'prefix-data': false,
                'store-search-space': true,
                'store-optimisation-space': true
            }
        },
        {
            type: 'de.evoal.optimisation.core.best-candidate-per-iteration',
            attributes: {
                'prefix-data': false,
                'store-search-space': true,
                'store-optimisation-space': true
            }
        },
        {
            type: 'de.evoal.optimisation.core.memory-model',
            attributes: {
                steps: false,
                texts: []
            }
        }
    ],
    citations: [
        'berger2024evoal',
        'zaitsev2017generalized',
        'lewis1999pattern',
        'hoos2005sls',
        'rosenbrock1960automatic',
        'kok2009locating',
        'shang2006note'
    ],
    searchSpace: [
        {
            name: 'x:0',
            type: 'real',
            scale: 'quotient',
            lowerBound: {
                value: -5.12,
                inclusive: true
            },
            upperBound: {
                value: 5.12,
                inclusive: true
            }
        },
        {
            name: 'x:1',
            type: 'real',
            scale: 'quotient',
            lowerBound: {
                value: -5.12,
                inclusive: true
            },
            upperBound: {
                value: 5.12,
                inclusive: true
            }
        }
    ],
    optimisationSpace: [
        {
            name: 'y:0',
            type: 'real',
            scale: 'quotient'
        }
    ],
    fitness: {
        components: [
            {
                name: 'y:0',
                goal: 'y:0'
            }
        ],
        steps: []
    },
    metricDefinitions: [
        {
            name: 'evaluations.real',
            kind: 'counter',
            valueType: 'integer',
            scope: 'iteration',
            description: 'Number of evaluations of the real optimisation function.'
        },
        {
            name: 'evaluations.surrogate',
            kind: 'counter',
            valueType: 'integer',
            scope: 'iteration',
            description: 'Number of predictions of a surrogate model.'
        },
        {
            name: 'run.start',
            kind: 'measure',
            valueType: 'integer',
            scope: 'execution',
            description: 'The time when the run started, in milliseconds since 1970-01-01T00:00:00Z (Unix time, UTC), read from the system clock. It is recorded before the run publishes its start, so the first file of the run has it.'
        },
        {
            name: 'iteration.end',
            kind: 'counter',
            valueType: 'integer',
            scope: 'iteration',
            description: 'The time when the iteration finished, in milliseconds since 1970-01-01T00:00:00Z (Unix time, UTC), also for an iteration that an exhausted budget interrupted. It is the start of the run plus the elapsed time of a monotonic clock, so it never decreases within a run.'
        },
        {
            name: 'run.end',
            kind: 'measure',
            valueType: 'integer',
            scope: 'execution',
            description: 'The time when the run finished, in milliseconds since 1970-01-01T00:00:00Z (Unix time, UTC), recorded after its last iteration. It is the start of the run plus the elapsed time of a monotonic clock.'
        },
        {
            name: 'iterations.budget',
            kind: 'measure',
            valueType: 'integer',
            scope: 'execution',
            description: 'The number of the last iteration the run can reach, the iteration maximum of the \'stopping-criteria\' (\'iteration-count\', combined by \'any-of\' and \'all-of\'). Iteration 0 is the initial population, so the run records at most the iterations 0 to this value. An algorithm can stop earlier. No value if no stopping criterion sets an iteration maximum.'
        },
        {
            name: 'evaluations.real.budget',
            kind: 'measure',
            valueType: 'integer',
            scope: 'execution',
            description: 'The maximum number of evaluations of the real optimisation function (\'evaluation-budget\' with \'counted-evaluations\' real). With the exhaustion \'finish-iteration\' the last iteration can use more evaluations, and inside an \'all-of\' such a budget is no maximum. No value if no stopping criterion sets this budget.'
        },
        {
            name: 'evaluations.surrogate.budget',
            kind: 'measure',
            valueType: 'integer',
            scope: 'execution',
            description: 'The maximum number of predictions of a surrogate model (\'evaluation-budget\' with \'counted-evaluations\' surrogate). With the exhaustion \'finish-iteration\' the last iteration can use more evaluations, and inside an \'all-of\' such a budget is no maximum. No value if no stopping criterion sets this budget.'
        },
        {
            name: 'evaluations.all.budget',
            kind: 'measure',
            valueType: 'integer',
            scope: 'execution',
            description: 'The maximum number of all evaluations together, real and surrogate (\'evaluation-budget\' with \'counted-evaluations\' all). It also bounds the real and the surrogate evaluations. With the exhaustion \'finish-iteration\' the last iteration can use more evaluations, and inside an \'all-of\' such a budget is no maximum. No value if no stopping criterion sets this budget.'
        }
    ],
    metrics: {
        'iterations.budget': 10,
        'run.start': 0
    },
    setup: {
        evoalVersion: '${evoal.version}',
        seed: '42',
        run: 1,
        repetition: 0,
        numberOfRepetitions: 1,
        target: 1,
        numberOfTargets: 2
    }
} satisfies ExecutionInformation;
