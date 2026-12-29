/**
 * An iteration that an exhausted evaluation budget interrupted (metric `interrupted`), from the regression
 *   `random-search-surrogate-budget` of `de.evoal.optimisation.random_search`.
 */
import type { Iteration } from '../../../src/memory-model/index.js';

/** The reference file that `iteration` copies, from the root of the repository. */
export const iterationReference =
    'src/evoal/plugins/de.evoal.optimisation.random_search/src/test/regressions/random-search-surrogate-budget/'
    + 'expected/search/memory-model/iteration-2.json';

/** The content of `iterationReference`, which `test/memory-model.test.ts` compares with it. */
export const iteration = {
    formatVersion: '2027.4.0',
    number: 2,
    individuals: [
        {
            id: 30,
            input: {
                'x:0': 0.6795744510998977
            },
            output: {
                'y:0': -2.5987415153455737
            },
            fitness: [-2.5987415153455737],
            relationships: [
                {
                    kind: 'identity',
                    targets: [10]
                }
            ]
        },
        {
            id: 36,
            input: {
                'x:0': 0.825866961059822
            },
            output: {
                'y:0': -1.0792582607970904
            },
            fitness: [-1.0792582607970904],
            relationships: [
                {
                    kind: 'identity',
                    targets: [16]
                }
            ]
        },
        {
            id: 33,
            input: {
                'x:0': 0.1282929462078849
            },
            output: {
                'y:0': -0.9800084389017365
            },
            fitness: [-0.9800084389017365],
            relationships: [
                {
                    kind: 'identity',
                    targets: [13]
                }
            ]
        },
        {
            id: 31,
            input: {
                'x:0': 0.12249998684579289
            },
            output: {
                'y:0': -0.9418261739010565
            },
            fitness: [-0.9418261739010565],
            relationships: [
                {
                    kind: 'identity',
                    targets: [11]
                }
            ]
        },
        {
            id: 34,
            input: {
                'x:0': 0.2129659542444874
            },
            output: {
                'y:0': -0.5059599386733002
            },
            fitness: [-0.5059599386733002],
            relationships: [
                {
                    kind: 'identity',
                    targets: [14]
                }
            ]
        },
        {
            id: 37,
            input: {
                'x:0': 0.8353314018912708
            },
            output: {
                'y:0': -0.41679389153056823
            },
            fitness: [-0.41679389153056823],
            relationships: [
                {
                    kind: 'identity',
                    targets: [17]
                }
            ]
        },
        {
            id: 32,
            input: {
                'x:0': 0.5983405659615659
            },
            output: {
                'y:0': -0.10675298684387613
            },
            fitness: [-0.10675298684387613],
            relationships: [
                {
                    kind: 'identity',
                    targets: [12]
                }
            ]
        },
        {
            id: 38,
            input: {
                'x:0': 0.2928397261839043
            },
            output: {
                'y:0': -0.021282769057099138
            },
            fitness: [-0.021282769057099138],
            relationships: [
                {
                    kind: 'identity',
                    targets: [18]
                }
            ]
        },
        {
            id: 39,
            input: {
                'x:0': 0.5781843465705924
            },
            output: {
                'y:0': 0.35036270744959896
            },
            fitness: [0.35036270744959896],
            relationships: [
                {
                    kind: 'identity',
                    targets: [19]
                }
            ]
        },
        {
            id: 35,
            input: {
                'x:0': 0.4447663216412959
            },
            output: {
                'y:0': 0.4771348638736179
            },
            fitness: [0.4771348638736179],
            relationships: [
                {
                    kind: 'identity',
                    targets: [15]
                }
            ]
        }
    ],
    steps: [],
    ranks: [
        {
            number: 0,
            members: [30]
        },
        {
            number: 1,
            members: [36]
        },
        {
            number: 2,
            members: [33]
        },
        {
            number: 3,
            members: [31]
        },
        {
            number: 4,
            members: [34]
        },
        {
            number: 5,
            members: [37]
        },
        {
            number: 6,
            members: [32]
        },
        {
            number: 7,
            members: [38]
        },
        {
            number: 8,
            members: [39]
        },
        {
            number: 9,
            members: [35]
        }
    ],
    bestSoFar: 10,
    metrics: {
        interrupted: 1,
        'evaluations.real': 0,
        'evaluations.surrogate': 25,
        'iteration.end': 0
    }
} satisfies Iteration;
