/**
 * The final version of a particle swarm optimisation with influence relationships, from the example
 *   `statistics-output` of `de.evoal.optimisation.api`: the execution information with the plan metrics
 *   and `run.start`, an iteration with `iteration.end` and the end of the run with `run.start` and
 *   `run.end`, every time 0 as the references store them.
 */
import type { ExecutionFinished, ExecutionInformation, Iteration } from '../../../src/memory-model/index.js';

/** The reference file that `executionInformation` copies, from the root of the repository. */
export const executionInformationReference =
    'src/evoal/plugins/de.evoal.optimisation.api/src/main/examples/statistics-output/'
    + 'expected/search/memory-model/execution-information.json';

/** The content of `executionInformationReference`, which `test/memory-model.test.ts` compares with it. */
export const executionInformation = {
    formatVersion: '2027.4.0',
    problem: {
        name: 'rastrigin',
        goals: [
            {
                feature: 'y:0',
                direction: 'minimise'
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
                                type: 'de.evoal.pipeline.benchmarks.rastrigin',
                                attributes: {
                                    a: 10.0
                                }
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
        type: 'de.evoal.optimisation.pso.optimisation.particle-swarm-optimisation',
        attributes: {
            initialisation: {
                type: 'de.evoal.optimisation.core.random-population',
                attributes: {
                    method: null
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
            swarm: {
                type: 'de.evoal.optimisation.pso.optimisation.default-swarm',
                attributes: {}
            },
            'size-of-population': 5,
            mover: {
                type: 'de.evoal.optimisation.pso.optimisation.inertia-weight-mover',
                attributes: {
                    'boundary-handling': 'bounce',
                    'maximum-velocity-fraction': 1.0,
                    'velocity-initialisation': 'zero',
                    'inertia-start': 0.9,
                    'inertia-end': 0.4,
                    'inertia-iterations': 10,
                    c1: 2.0,
                    c2: 2.0
                }
            },
            topology: {
                type: 'de.evoal.optimisation.pso.optimisation.global-topology',
                attributes: {
                    'self-included': true
                }
            }
        }
    },
    documentation: [
        {
            type: 'de.evoal.optimisation.core.best-candidate-per-iteration',
            attributes: {
                'prefix-data': false,
                'store-search-space': true,
                'store-optimisation-space': true
            }
        },
        {
            type: 'de.evoal.optimisation.core.best-candidate-so-far',
            attributes: {
                'prefix-data': false,
                'store-search-space': true,
                'store-optimisation-space': true
            }
        },
        {
            type: 'de.evoal.optimisation.core.candidates-per-iteration',
            attributes: {
                'prefix-data': false,
                'store-search-space': true,
                'store-optimisation-space': true
            }
        },
        {
            type: 'de.evoal.optimisation.core.metrics-per-iteration',
            attributes: {}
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
        'kennedy1995particle',
        'shi1998modified',
        'engelbrecht2007computational',
        'rastrigin1974systems',
        'torn1989global',
        'muhlenbein1991parallel'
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
    propertyDefinitions: [
        {
            name: 'role',
            scope: 'relationship',
            valueType: 'text',
            list: false,
            description: 'The role of the targets of an influence, e.g., personal-best.'
        }
    ],
    setup: {
        evoalVersion: '${evoal.version}',
        seed: '42',
        run: 0
    }
} satisfies ExecutionInformation;

/** The reference file that `iteration` copies, from the root of the repository. */
export const iterationReference =
    'src/evoal/plugins/de.evoal.optimisation.api/src/main/examples/statistics-output/'
    + 'expected/search/memory-model/iteration-1.json';

/** The content of `iterationReference`, which `test/memory-model.test.ts` compares with it. */
export const iteration = {
    formatVersion: '2027.4.0',
    number: 1,
    individuals: [
        {
            id: 9,
            input: {
                'x:0': 0.9361581972325936,
                'x:1': -4.26460741571132
            },
            output: {
                'y:0': 30.7735874363077
            },
            fitness: [30.7735874363077],
            relationships: [
                {
                    kind: 'identity',
                    targets: [4]
                },
                {
                    kind: 'influence',
                    targets: [4],
                    properties: {
                        role: 'personal-best'
                    }
                },
                {
                    kind: 'influence',
                    targets: [4],
                    properties: {
                        role: 'neighbourhood-best'
                    }
                }
            ]
        },
        {
            id: 7,
            input: {
                'x:0': -0.4483674181883708,
                'x:1': -4.226365263112105
            },
            output: {
                'y:0': 46.062001408666944
            },
            fitness: [46.062001408666944],
            relationships: [
                {
                    kind: 'mutation',
                    targets: [2]
                },
                {
                    kind: 'influence',
                    targets: [2],
                    properties: {
                        role: 'personal-best'
                    }
                },
                {
                    kind: 'influence',
                    targets: [4],
                    properties: {
                        role: 'neighbourhood-best'
                    }
                }
            ]
        },
        {
            id: 5,
            input: {
                'x:0': -0.3334600770315541,
                'x:1': -4.77611730310824
            },
            output: {
                'y:0': 46.2957437073519
            },
            fitness: [46.2957437073519],
            relationships: [
                {
                    kind: 'mutation',
                    targets: [0]
                },
                {
                    kind: 'influence',
                    targets: [0],
                    properties: {
                        role: 'personal-best'
                    }
                },
                {
                    kind: 'influence',
                    targets: [4],
                    properties: {
                        role: 'neighbourhood-best'
                    }
                }
            ]
        },
        {
            id: 8,
            input: {
                'x:0': -2.8134592305952246,
                'x:1': -4.375623834556379
            },
            output: {
                'y:0': 50.277919525419634
            },
            fitness: [50.277919525419634],
            relationships: [
                {
                    kind: 'mutation',
                    targets: [3]
                },
                {
                    kind: 'influence',
                    targets: [3],
                    properties: {
                        role: 'personal-best'
                    }
                },
                {
                    kind: 'influence',
                    targets: [4],
                    properties: {
                        role: 'neighbourhood-best'
                    }
                }
            ]
        },
        {
            id: 6,
            input: {
                'x:0': -2.8167786771684082,
                'x:1': -4.411961399819814
            },
            output: {
                'y:0': 51.834521562179646
            },
            fitness: [51.834521562179646],
            relationships: [
                {
                    kind: 'mutation',
                    targets: [1]
                },
                {
                    kind: 'influence',
                    targets: [1],
                    properties: {
                        role: 'personal-best'
                    }
                },
                {
                    kind: 'influence',
                    targets: [4],
                    properties: {
                        role: 'neighbourhood-best'
                    }
                }
            ]
        }
    ],
    steps: [],
    ranks: [
        {
            number: 0,
            members: [9]
        },
        {
            number: 1,
            members: [7]
        },
        {
            number: 2,
            members: [5]
        },
        {
            number: 3,
            members: [8]
        },
        {
            number: 4,
            members: [6]
        }
    ],
    bestSoFar: 4,
    metrics: {
        'evaluations.real': 10,
        'evaluations.surrogate': 0,
        'iteration.end': 0
    }
} satisfies Iteration;

/** The reference file that `executionFinished` copies, from the root of the repository. */
export const executionFinishedReference =
    'src/evoal/plugins/de.evoal.optimisation.api/src/main/examples/statistics-output/'
    + 'expected/search/memory-model/execution-finished.json';

/** The content of `executionFinishedReference`, which `test/memory-model.test.ts` compares with it. */
export const executionFinished = {
    formatVersion: '2027.4.0',
    numberOfIterations: 11,
    best: [54],
    metrics: {
        'iterations.budget': 10,
        'run.start': 0,
        'run.end': 0
    }
} satisfies ExecutionFinished;
