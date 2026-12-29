/**
 * Model objects of genetic programming, from the regression `gp-two-inputs` of `de.evoal.optimisation.gp`:
 *   an iteration whose individuals are trees of model objects, with recombinations and their partners, and an
 *   individual with the readable texts of its model from the example `genetic-programming`.
 */
import type { Individual, Iteration } from '../../../src/memory-model/index.js';

/** The reference file that `iteration` copies, from the root of the repository. */
export const iterationReference =
    'src/evoal/plugins/de.evoal.optimisation.gp/src/test/regressions/gp-two-inputs/'
    + 'expected/search/memory-model/iteration-1.json';

/** The content of `iterationReference`, which `test/memory-model.test.ts` compares with it. */
export const iteration = {
    formatVersion: '2027.4.0',
    number: 1,
    individuals: [
        {
            id: 25,
            input: {
                'regression-function': {
                    type: 'de.evoal.optimisation.gp.genetic-programming.protected-power',
                    values: {
                        left: {
                            type: 'de.evoal.optimisation.gp.genetic-programming.variable',
                            values: {
                                input: 'x1'
                            }
                        },
                        right: {
                            type: 'de.evoal.optimisation.gp.genetic-programming.protected-square-root',
                            values: {
                                operand: {
                                    type: 'de.evoal.optimisation.gp.genetic-programming.variable',
                                    values: {
                                        input: 'x0'
                                    }
                                }
                            }
                        }
                    }
                }
            },
            output: {
                error: 137.69291223447559
            },
            fitness: [137.69291223447559],
            relationships: [
                {
                    kind: 'identity',
                    targets: [1]
                }
            ]
        },
        {
            id: 17,
            input: {
                'regression-function': {
                    type: 'de.evoal.optimisation.gp.genetic-programming.plus',
                    values: {
                        left: {
                            type: 'de.evoal.optimisation.gp.genetic-programming.protected-division',
                            values: {
                                left: {
                                    type: 'de.evoal.optimisation.gp.genetic-programming.variable',
                                    values: {
                                        input: 'x0'
                                    }
                                },
                                right: {
                                    type: 'gp-two-inputs.c',
                                    values: {
                                        value: 2.2157052605732144
                                    }
                                }
                            }
                        },
                        right: {
                            type: 'de.evoal.optimisation.gp.genetic-programming.protected-square-root',
                            values: {
                                operand: {
                                    type: 'de.evoal.optimisation.gp.genetic-programming.variable',
                                    values: {
                                        input: 'x1'
                                    }
                                }
                            }
                        }
                    }
                }
            },
            output: {
                error: 214.1114670456165
            },
            fitness: [214.1114670456165],
            relationships: [
                {
                    kind: 'recombination',
                    targets: [0, 7],
                    partner: 24,
                    properties: {
                        operators: ['subtree-crossover'],
                        'changed-features': ['regression-function']
                    }
                }
            ]
        },
        {
            id: 9,
            input: {
                'regression-function': {
                    type: 'de.evoal.optimisation.gp.genetic-programming.plus',
                    values: {
                        left: {
                            type: 'de.evoal.optimisation.gp.genetic-programming.protected-division',
                            values: {
                                left: {
                                    type: 'de.evoal.optimisation.gp.genetic-programming.variable',
                                    values: {
                                        input: 'x1'
                                    }
                                },
                                right: {
                                    type: 'gp-two-inputs.c',
                                    values: {
                                        value: 4.127309827257916
                                    }
                                }
                            }
                        },
                        right: {
                            type: 'de.evoal.optimisation.gp.genetic-programming.protected-square-root',
                            values: {
                                operand: {
                                    type: 'de.evoal.optimisation.gp.genetic-programming.variable',
                                    values: {
                                        input: 'x1'
                                    }
                                }
                            }
                        }
                    }
                }
            },
            output: {
                error: 221.23758120101763
            },
            fitness: [221.23758120101763],
            relationships: [
                {
                    kind: 'identity',
                    targets: [0]
                }
            ]
        },
        {
            id: 20,
            input: {
                'regression-function': {
                    type: 'de.evoal.optimisation.gp.genetic-programming.plus',
                    values: {
                        left: {
                            type: 'de.evoal.optimisation.gp.genetic-programming.protected-division',
                            values: {
                                left: {
                                    type: 'de.evoal.optimisation.gp.genetic-programming.variable',
                                    values: {
                                        input: 'x1'
                                    }
                                },
                                right: {
                                    type: 'gp-two-inputs.c',
                                    values: {
                                        value: 4.127309827257916
                                    }
                                }
                            }
                        },
                        right: {
                            type: 'de.evoal.optimisation.gp.genetic-programming.protected-square-root',
                            values: {
                                operand: {
                                    type: 'de.evoal.optimisation.gp.genetic-programming.variable',
                                    values: {
                                        input: 'x1'
                                    }
                                }
                            }
                        }
                    }
                }
            },
            output: {
                error: 221.23758120101763
            },
            fitness: [221.23758120101763],
            relationships: [
                {
                    kind: 'recombination',
                    targets: [3, 0],
                    partner: 21,
                    properties: {
                        operators: ['subtree-crossover'],
                        'changed-features': ['regression-function']
                    }
                }
            ]
        },
        {
            id: 10,
            input: {
                'regression-function': {
                    type: 'de.evoal.optimisation.gp.genetic-programming.protected-square-root',
                    values: {
                        operand: {
                            type: 'de.evoal.optimisation.gp.genetic-programming.plus',
                            values: {
                                left: {
                                    type: 'de.evoal.optimisation.gp.genetic-programming.variable',
                                    values: {
                                        input: 'x0'
                                    }
                                },
                                right: {
                                    type: 'de.evoal.optimisation.gp.genetic-programming.variable',
                                    values: {
                                        input: 'x0'
                                    }
                                }
                            }
                        }
                    }
                }
            },
            output: {
                error: 227.7873120154489
            },
            fitness: [227.7873120154489],
            relationships: [
                {
                    kind: 'identity',
                    targets: [3]
                }
            ]
        },
        {
            id: 21,
            input: {
                'regression-function': {
                    type: 'de.evoal.optimisation.gp.genetic-programming.protected-square-root',
                    values: {
                        operand: {
                            type: 'de.evoal.optimisation.gp.genetic-programming.plus',
                            values: {
                                left: {
                                    type: 'de.evoal.optimisation.gp.genetic-programming.variable',
                                    values: {
                                        input: 'x0'
                                    }
                                },
                                right: {
                                    type: 'de.evoal.optimisation.gp.genetic-programming.variable',
                                    values: {
                                        input: 'x0'
                                    }
                                }
                            }
                        }
                    }
                }
            },
            output: {
                error: 227.7873120154489
            },
            fitness: [227.7873120154489],
            relationships: [
                {
                    kind: 'recombination',
                    targets: [0, 3],
                    partner: 20,
                    properties: {
                        operators: ['subtree-crossover'],
                        'changed-features': ['regression-function']
                    }
                }
            ]
        },
        {
            id: 8,
            input: {
                'regression-function': {
                    type: 'de.evoal.optimisation.gp.genetic-programming.protected-division',
                    values: {
                        left: {
                            type: 'de.evoal.optimisation.gp.genetic-programming.variable',
                            values: {
                                input: 'x0'
                            }
                        },
                        right: {
                            type: 'gp-two-inputs.c',
                            values: {
                                value: 2.2157052605732144
                            }
                        }
                    }
                }
            },
            output: {
                error: 236.26558727703988
            },
            fitness: [236.26558727703988],
            relationships: [
                {
                    kind: 'identity',
                    targets: [7]
                }
            ]
        },
        {
            id: 24,
            input: {
                'regression-function': {
                    type: 'de.evoal.optimisation.gp.genetic-programming.protected-division',
                    values: {
                        left: {
                            type: 'de.evoal.optimisation.gp.genetic-programming.variable',
                            values: {
                                input: 'x1'
                            }
                        },
                        right: {
                            type: 'gp-two-inputs.c',
                            values: {
                                value: 4.19055866872541
                            }
                        }
                    }
                }
            },
            output: {
                error: 241.55694499602072
            },
            fitness: [241.55694499602072],
            relationships: [
                {
                    kind: 'recombination',
                    targets: [7, 0],
                    partner: 17,
                    properties: {
                        operators: ['subtree-crossover', 'gaussian-mutation'],
                        'changed-features': ['regression-function']
                    }
                }
            ]
        }
    ],
    steps: [],
    ranks: [
        {
            number: 0,
            members: [25]
        },
        {
            number: 1,
            members: [17]
        },
        {
            number: 2,
            members: [9, 20]
        },
        {
            number: 3,
            members: [10, 21]
        },
        {
            number: 4,
            members: [8]
        },
        {
            number: 5,
            members: [24]
        }
    ],
    bestSoFar: 1,
    metrics: {
        'evaluations.real': 16,
        'evaluations.surrogate': 0,
        'iteration.end': 0
    }
} satisfies Iteration;

/** The reference file that `individualWithTexts` copies, from the root of the repository. */
export const individualWithTextsReference =
    'src/evoal/plugins/de.evoal.optimisation.gp/src/main/examples/genetic-programming/'
    + 'expected/gp-example/memory-model/iteration-2.json#/individuals/0';

/** The content of `individualWithTextsReference`, which `test/memory-model.test.ts` compares with it. */
export const individualWithTexts = {
    id: 100,
    input: {
        'regression-function': {
            type: 'de.evoal.optimisation.gp.genetic-programming.plus',
            values: {
                left: {
                    type: 'de.evoal.optimisation.gp.genetic-programming.protected-square-root',
                    values: {
                        operand: {
                            type: 'de.evoal.optimisation.gp.genetic-programming.protected-square-root',
                            values: {
                                operand: {
                                    type: 'de.evoal.optimisation.gp.genetic-programming.protected-power',
                                    values: {
                                        left: {
                                            type: 'de.evoal.optimisation.gp.genetic-programming.variable',
                                            values: {
                                                input: 'x0'
                                            }
                                        },
                                        right: {
                                            type: 'gp-example.c',
                                            values: {
                                                value: -42.67342855165025
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                right: {
                    type: 'de.evoal.optimisation.gp.genetic-programming.plus',
                    values: {
                        left: {
                            type: 'de.evoal.optimisation.gp.genetic-programming.plus',
                            values: {
                                left: {
                                    type: 'de.evoal.optimisation.gp.genetic-programming.variable',
                                    values: {
                                        input: 'x0'
                                    }
                                },
                                right: {
                                    type: 'gp-example.c',
                                    values: {
                                        value: 16.286898343175867
                                    }
                                }
                            }
                        },
                        right: {
                            type: 'de.evoal.optimisation.gp.genetic-programming.plus',
                            values: {
                                left: {
                                    type: 'de.evoal.optimisation.gp.genetic-programming.multiply',
                                    values: {
                                        left: {
                                            type: 'de.evoal.optimisation.gp.genetic-programming.variable',
                                            values: {
                                                input: 'x0'
                                            }
                                        },
                                        right: {
                                            type: 'de.evoal.optimisation.gp.genetic-programming.variable',
                                            values: {
                                                input: 'x0'
                                            }
                                        }
                                    }
                                },
                                right: {
                                    type: 'de.evoal.optimisation.gp.genetic-programming.plus',
                                    values: {
                                        left: {
                                            type: 'gp-example.c',
                                            values: {
                                                value: -6.845145923243209
                                            }
                                        },
                                        right: {
                                            type: 'de.evoal.optimisation.gp.genetic-programming.multiply',
                                            values: {
                                                left: {
                                                    type: 'gp-example.c',
                                                    values: {
                                                        value: 32.44493290334067
                                                    }
                                                },
                                                right: {
                                                    type: 'de.evoal.optimisation.gp.genetic-programming.multiply',
                                                    values: {
                                                        left: {
                                                            type: 'gp-example.c',
                                                            values: {
                                                                value: 49.17922195877084
                                                            }
                                                        },
                                                        right: {
                                                            type: 'de.evoal.optimisation.gp.genetic-programming.variable',
                                                            values: {
                                                                input: 'x0'
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    },
    output: {
        error: 1254205347602.2258
    },
    texts: {
        'regression-function': '(psqrt(psqrt(ppow(x0, -42.67342855165025))) + ((x0 + 16.286898343175867) + ((x0 * x0) + (-6.845145923243209 + (32.44493290334067 * (49.17922195877084 * x0))))))'
    },
    fitness: [1254205347602.2258],
    relationships: [
        {
            kind: 'recombination',
            targets: [54, 31],
            properties: {
                operators: ['subtree-crossover'],
                'changed-features': ['regression-function']
            }
        }
    ]
} satisfies Individual;
