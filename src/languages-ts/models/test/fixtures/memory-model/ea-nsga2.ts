/**
 * The steps version of NSGA-II, from the regression `ea-nsga2` of `de.evoal.optimisation.ea`: an iteration
 *   with ordered and unordered steps.
 */
import type { Iteration } from '../../../src/memory-model/index.js';

/** The reference file that `iteration` copies, from the root of the repository. */
export const iterationReference =
    'src/evoal/plugins/de.evoal.optimisation.ea/src/test/regressions/ea-nsga2/'
    + 'expected/search/memory-model/iteration-1.json';

/** The content of `iterationReference`, which `test/memory-model.test.ts` compares with it. */
export const iteration = {
    formatVersion: '2027.4.0',
    number: 1,
    individuals: [
        {
            id: 12,
            input: {
                'x:0': 0.44980976525976524,
                'x:1': 0.9446152559457989,
                'x:2': 0.6438922866548904,
                'x:3': 0.679903794564543,
                'x:4': 0.641872324290651
            },
            output: {
                'f:1': 0.44980976525976524,
                'f:2': 5.7055242556122305
            },
            fitness: [0.44980976525976524, 5.7055242556122305],
            relationships: [
                {
                    kind: 'identity',
                    targets: [6]
                }
            ],
            properties: {
                front: 3,
                'crowding-distance': 'Infinity'
            }
        },
        {
            id: 13,
            input: {
                'x:0': 0.4740824811119807,
                'x:1': 0.24108622971261906,
                'x:2': 0.36848008486080597,
                'x:3': 0.05523379088473046,
                'x:4': 0.13006935532289676
            },
            output: {
                'f:1': 0.4740824811119807,
                'f:2': 1.6386918435350901
            },
            fitness: [0.4740824811119807, 1.6386918435350901],
            relationships: [
                {
                    kind: 'identity',
                    targets: [4]
                }
            ],
            properties: {
                front: 1,
                'crowding-distance': 1.076165297593985
            }
        },
        {
            id: 14,
            input: {
                'x:0': 0.9127309827257916,
                'x:1': 0.13363129885180847,
                'x:2': 0.16757436031736206,
                'x:3': 0.5914216989484955,
                'x:4': 0.08353443205944133
            },
            output: {
                'f:1': 0.9127309827257916,
                'f:2': 1.4883182204526961
            },
            fitness: [0.9127309827257916, 1.4883182204526961],
            relationships: [
                {
                    kind: 'identity',
                    targets: [1]
                }
            ],
            properties: {
                front: 1,
                'crowding-distance': 0.6422807421251281
            }
        },
        {
            id: 15,
            input: {
                'x:0': 0.4447663216412959,
                'x:1': 0.825866961059822,
                'x:2': 0.8353314018912708,
                'x:3': 0.2928397261839043,
                'x:4': 0.5781843465705924
            },
            output: {
                'f:1': 0.4447663216412959,
                'f:2': 4.971573873314394
            },
            fitness: [0.4447663216412959, 4.971573873314394],
            relationships: [
                {
                    kind: 'identity',
                    targets: [3]
                }
            ],
            properties: {
                front: 2,
                'crowding-distance': 'Infinity'
            }
        },
        {
            id: 16,
            input: {
                'x:0': 0.9127309827257916,
                'x:1': 0.13363129885180847,
                'x:2': 0.16757436031736206,
                'x:3': 0.5914216989484955,
                'x:4': 0.08353443205944133
            },
            output: {
                'f:1': 0.9127309827257916,
                'f:2': 1.4883182204526961
            },
            fitness: [0.9127309827257916, 1.4883182204526961],
            relationships: [
                {
                    kind: 'identity',
                    targets: [1]
                }
            ],
            properties: {
                front: 1,
                'crowding-distance': 0.6422807421251281
            }
        },
        {
            id: 17,
            input: {
                'x:0': 0.4740824811119807,
                'x:1': 0.24108622971261906,
                'x:2': 0.36848008486080597,
                'x:3': 0.05523379088473046,
                'x:4': 0.13006935532289676
            },
            output: {
                'f:1': 0.4740824811119807,
                'f:2': 1.6386918435350901
            },
            fitness: [0.4740824811119807, 1.6386918435350901],
            relationships: [
                {
                    kind: 'identity',
                    targets: [4]
                }
            ],
            properties: {
                front: 1,
                'crowding-distance': 1.076165297593985
            }
        },
        {
            id: 18,
            input: {
                'x:0': 0.04746342086665756,
                'x:1': 0.7098154339578088,
                'x:2': 0.26422601731071127,
                'x:3': 0.9404484973983425,
                'x:4': 0.9917834711316371
            },
            output: {
                'f:1': 0.04746342086665756,
                'f:2': 6.940924424439814
            },
            fitness: [0.04746342086665756, 6.940924424439814],
            relationships: [
                {
                    kind: 'identity',
                    targets: [10]
                }
            ],
            properties: {
                front: 0,
                'crowding-distance': 'Infinity'
            }
        },
        {
            id: 19,
            input: {
                'x:0': 0.3172933847229259,
                'x:1': 0.7336495806742359,
                'x:2': 0.3155494314112628,
                'x:3': 0.7894669754259858,
                'x:4': 0.888303330690927
            },
            output: {
                'f:1': 0.3172933847229259,
                'f:2': 5.6309868555160465
            },
            fitness: [0.3172933847229259, 5.6309868555160465],
            relationships: [
                {
                    kind: 'identity',
                    targets: [7]
                }
            ],
            properties: {
                front: 1,
                'crowding-distance': 0.5056629419635521
            }
        },
        {
            id: 20,
            input: {
                'x:0': 0.6891982013480747,
                'x:1': 0.22321342218689333,
                'x:2': 0.16655530797408824,
                'x:3': 0.1333480742813673,
                'x:4': 0.717562786123035
            },
            output: {
                'f:1': 0.6891982013480747,
                'f:2': 2.1750158491792764
            },
            fitness: [0.6891982013480747, 2.1750158491792764],
            relationships: [
                {
                    kind: 'identity',
                    targets: [8]
                }
            ],
            properties: {
                front: 3,
                'crowding-distance': 'Infinity'
            }
        },
        {
            id: 21,
            input: {
                'x:0': 0.04746342086665756,
                'x:1': 0.7098154339578088,
                'x:2': 0.26422601731071127,
                'x:3': 0.9404484973983425,
                'x:4': 0.9917834711316371
            },
            output: {
                'f:1': 0.04746342086665756,
                'f:2': 6.940924424439814
            },
            fitness: [0.04746342086665756, 6.940924424439814],
            relationships: [
                {
                    kind: 'identity',
                    targets: [10]
                }
            ],
            properties: {
                front: 0,
                'crowding-distance': 'Infinity'
            }
        },
        {
            id: 22,
            input: {
                'x:0': 0.2677400808164849,
                'x:1': 0.6038995375545722,
                'x:2': 0.5331383889944996,
                'x:3': 0.7221388550806334,
                'x:4': 0.051995680039225944
            },
            output: {
                'f:1': 0.2677400808164849,
                'f:2': 4.108895247870376
            },
            fitness: [0.2677400808164849, 4.108895247870376],
            relationships: [
                {
                    kind: 'identity',
                    targets: [9]
                }
            ],
            properties: {
                front: 0,
                'crowding-distance': 0.5964644360666647
            }
        },
        {
            id: 23,
            input: {
                'x:0': 0.9127309827257916,
                'x:1': 0.13363129885180847,
                'x:2': 0.16757436031736206,
                'x:3': 0.5914216989484955,
                'x:4': 0.08353443205944133
            },
            output: {
                'f:1': 0.9127309827257916,
                'f:2': 1.4883182204526961
            },
            fitness: [0.9127309827257916, 1.4883182204526961],
            relationships: [
                {
                    kind: 'identity',
                    targets: [1]
                }
            ],
            properties: {
                front: 1,
                'crowding-distance': 0.6422807421251281
            }
        },
        {
            id: 24,
            input: {
                'x:0': 0.47478021110400603,
                'x:1': 0.9446152559457989,
                'x:2': 0.3610607370618809,
                'x:3': 0.6423420658148695,
                'x:4': 0.1348940550338366
            },
            output: {
                'f:1': 0.47478021110400603,
                'f:2': 4.043426430002374
            },
            fitness: [0.47478021110400603, 4.043426430002374],
            relationships: [
                {
                    kind: 'recombination',
                    targets: [12, 13],
                    partner: 25,
                    properties: {
                        operators: ['sbx-crossover'],
                        'changed-features': ['x:0', 'x:2', 'x:3', 'x:4']
                    }
                }
            ],
            properties: {
                front: 2,
                'crowding-distance': 1.4303595378591134
            }
        },
        {
            id: 25,
            input: {
                'x:0': 0.4491120352677399,
                'x:1': 0.24108622971261906,
                'x:2': 0.6513116344537997,
                'x:3': 0.09301131899800463,
                'x:4': 0.6370486922490779
            },
            output: {},
            fitness: [],
            relationships: [
                {
                    kind: 'recombination',
                    targets: [13, 12],
                    partner: 24,
                    properties: {
                        operators: ['sbx-crossover'],
                        'changed-features': ['x:0', 'x:2', 'x:3', 'x:4']
                    }
                }
            ]
        },
        {
            id: 26,
            input: {
                'x:0': 0.45332726902741804,
                'x:1': 0.14034429276984428,
                'x:2': 0.16757436031736206,
                'x:3': 0.5914216989484955,
                'x:4': 0.07498565625091441
            },
            output: {},
            fitness: [],
            relationships: [
                {
                    kind: 'recombination',
                    targets: [14, 15],
                    partner: 27,
                    properties: {
                        operators: ['sbx-crossover'],
                        'changed-features': ['x:0', 'x:1', 'x:4']
                    }
                }
            ]
        },
        {
            id: 27,
            input: {
                'x:0': 0.9041631332768734,
                'x:1': 0.8191609269661166,
                'x:2': 0.8353314018912708,
                'x:3': 0.2928397261839043,
                'x:4': 0.5867749128919011
            },
            output: {},
            fitness: [],
            relationships: [
                {
                    kind: 'recombination',
                    targets: [15, 14],
                    partner: 26,
                    properties: {
                        operators: ['sbx-crossover'],
                        'changed-features': ['x:0', 'x:1', 'x:4']
                    }
                }
            ]
        },
        {
            id: 28,
            input: {
                'x:0': 0.9127309827257916,
                'x:1': 0.13358655763861035,
                'x:2': 0.38452700669408163,
                'x:3': 0.5914216989484955,
                'x:4': 0.08325489895012249
            },
            output: {},
            fitness: [],
            relationships: [
                {
                    kind: 'recombination',
                    targets: [14, 13],
                    partner: 29,
                    properties: {
                        operators: ['sbx-crossover'],
                        'changed-features': ['x:1', 'x:2', 'x:4']
                    }
                }
            ]
        },
        {
            id: 29,
            input: {
                'x:0': 0.4740824811119807,
                'x:1': 0.24113097092582253,
                'x:2': 0.15152743862067158,
                'x:3': 0.05523379088473046,
                'x:4': 0.13034888843221562
            },
            output: {
                'f:1': 0.4740824811119807,
                'f:2': 1.2565885668953152
            },
            fitness: [0.4740824811119807, 1.2565885668953152],
            relationships: [
                {
                    kind: 'recombination',
                    targets: [13, 14],
                    partner: 28,
                    properties: {
                        operators: ['sbx-crossover'],
                        'changed-features': ['x:1', 'x:2', 'x:4']
                    }
                }
            ],
            properties: {
                front: 0,
                'crowding-distance': 'Infinity'
            }
        },
        {
            id: 30,
            input: {
                'x:0': 0.28737454149272756,
                'x:1': 0.7098154339578088,
                'x:2': 0.26422601731071127,
                'x:3': 0.9423876497590191,
                'x:4': 0.9917834711316371
            },
            output: {
                'f:1': 0.28737454149272756,
                'f:2': 6.0711319917843465
            },
            fitness: [0.28737454149272756, 6.0711319917843465],
            relationships: [
                {
                    kind: 'recombination',
                    targets: [18, 19],
                    partner: 31,
                    properties: {
                        operators: ['sbx-crossover'],
                        'changed-features': ['x:0', 'x:3']
                    }
                }
            ],
            properties: {
                front: 1,
                'crowding-distance': 0.4007413131910039
            }
        },
        {
            id: 31,
            input: {
                'x:0': 0.07738671994658573,
                'x:1': 0.7336495806742359,
                'x:2': 0.3155494314112628,
                'x:3': 0.7875278010358069,
                'x:4': 0.888303330690927
            },
            output: {},
            fitness: [],
            relationships: [
                {
                    kind: 'recombination',
                    targets: [19, 18],
                    partner: 30,
                    properties: {
                        operators: ['sbx-crossover'],
                        'changed-features': ['x:0', 'x:3']
                    }
                }
            ]
        },
        {
            id: 32,
            input: {
                'x:0': 0.6891982013480747,
                'x:1': 0.22321342218689333,
                'x:2': 0.16655530797408824,
                'x:3': 0.9388295753715498,
                'x:4': 0.717562786123035
            },
            output: {},
            fitness: [],
            relationships: [
                {
                    kind: 'recombination',
                    targets: [20, 18],
                    partner: 33,
                    properties: {
                        operators: ['sbx-crossover'],
                        'changed-features': ['x:3']
                    }
                }
            ]
        },
        {
            id: 33,
            input: {
                'x:0': 0.04746342086665756,
                'x:1': 0.7098154339578088,
                'x:2': 0.26422601731071127,
                'x:3': 0.13445142997660375,
                'x:4': 0.9917834711316371
            },
            output: {},
            fitness: [],
            relationships: [
                {
                    kind: 'recombination',
                    targets: [18, 20],
                    partner: 32,
                    properties: {
                        operators: ['sbx-crossover'],
                        'changed-features': ['x:3']
                    }
                }
            ]
        },
        {
            id: 34,
            input: {
                'x:0': 0.9169603883131466,
                'x:1': 0.12482754917244798,
                'x:2': 0.17088685304350287,
                'x:3': 0.7221388550806334,
                'x:4': 0.08341050360498059
            },
            output: {},
            fitness: [],
            relationships: [
                {
                    kind: 'recombination',
                    targets: [22, 14],
                    partner: 35,
                    properties: {
                        operators: ['sbx-crossover'],
                        'changed-features': ['x:0', 'x:1', 'x:2', 'x:4']
                    }
                }
            ]
        },
        {
            id: 35,
            input: {
                'x:0': 0.2634272726383921,
                'x:1': 0.6127048081335651,
                'x:2': 0.5298259012415216,
                'x:3': 0.5914216989484955,
                'x:4': 0.052119608493686714
            },
            output: {},
            fitness: [],
            relationships: [
                {
                    kind: 'recombination',
                    targets: [14, 22],
                    partner: 34,
                    properties: {
                        operators: ['sbx-crossover'],
                        'changed-features': ['x:0', 'x:1', 'x:2', 'x:4']
                    }
                }
            ]
        },
        {
            id: 36,
            input: {
                'x:0': 0.4491120352677399,
                'x:1': 0.24108622971261906,
                'x:2': 0.6513116344537997,
                'x:3': 0.09301131899800463,
                'x:4': 0.6463518597578694
            },
            output: {
                'f:1': 0.4491120352677399,
                'f:2': 3.2230114629940196
            },
            fitness: [0.4491120352677399, 3.2230114629940196],
            relationships: [
                {
                    kind: 'mutation',
                    targets: [25],
                    properties: {
                        operators: ['polynomial-mutation'],
                        'changed-features': ['x:4']
                    }
                }
            ],
            properties: {
                front: 0,
                'crowding-distance': 0.807706617606063
            }
        },
        {
            id: 37,
            input: {
                'x:0': 0.45332726902741804,
                'x:1': 0.14034429276984428,
                'x:2': 0.16757436031736206,
                'x:3': 0.5920476617597198,
                'x:4': 0.07498565625091441
            },
            output: {
                'f:1': 0.45332726902741804,
                'f:2': 1.9904108779277074
            },
            fitness: [0.45332726902741804, 1.9904108779277074],
            relationships: [
                {
                    kind: 'mutation',
                    targets: [26],
                    properties: {
                        operators: ['polynomial-mutation'],
                        'changed-features': ['x:3']
                    }
                }
            ],
            properties: {
                front: 0,
                'crowding-distance': 0.4044681543802617
            }
        },
        {
            id: 38,
            input: {
                'x:0': 0.9041631332768734,
                'x:1': 0.8191609269661166,
                'x:2': 0.8353314018912708,
                'x:3': 0.2089636259326253,
                'x:4': 0.5759589678014851
            },
            output: {
                'f:1': 0.9041631332768734,
                'f:2': 4.066529891035987
            },
            fitness: [0.9041631332768734, 4.066529891035987],
            relationships: [
                {
                    kind: 'mutation',
                    targets: [27],
                    properties: {
                        operators: ['polynomial-mutation'],
                        'changed-features': ['x:3', 'x:4']
                    }
                }
            ],
            properties: {
                front: 6,
                'crowding-distance': 'Infinity'
            }
        },
        {
            id: 39,
            input: {
                'x:0': 0.9370513573630975,
                'x:1': 0.13358655763861035,
                'x:2': 0.38452700669408163,
                'x:3': 0.5285511000946198,
                'x:4': 0.08325489895012249
            },
            output: {
                'f:1': 0.9370513573630975,
                'f:2': 1.720414836898587
            },
            fitness: [0.9370513573630975, 1.720414836898587],
            relationships: [
                {
                    kind: 'mutation',
                    targets: [28],
                    properties: {
                        operators: ['polynomial-mutation'],
                        'changed-features': ['x:0', 'x:3']
                    }
                }
            ],
            properties: {
                front: 2,
                'crowding-distance': 'Infinity'
            }
        },
        {
            id: 40,
            input: {
                'x:0': 0.07738671994658573,
                'x:1': 0.7125254215662868,
                'x:2': 0.3155494314112628,
                'x:3': 0.7875278010358069,
                'x:4': 0.888303330690927
            },
            output: {
                'f:1': 0.07738671994658573,
                'f:2': 6.3433891448481505
            },
            fitness: [0.07738671994658573, 6.3433891448481505],
            relationships: [
                {
                    kind: 'mutation',
                    targets: [31],
                    properties: {
                        operators: ['polynomial-mutation'],
                        'changed-features': ['x:1']
                    }
                }
            ],
            properties: {
                front: 1,
                'crowding-distance': 'Infinity'
            }
        },
        {
            id: 41,
            input: {
                'x:0': 0.7271473651882517,
                'x:1': 0.22321342218689333,
                'x:2': 0.16655530797408824,
                'x:3': 0.9902889466352998,
                'x:4': 0.717562786123035
            },
            output: {
                'f:1': 0.7271473651882517,
                'f:2': 3.680277132092807
            },
            fitness: [0.7271473651882517, 3.680277132092807],
            relationships: [
                {
                    kind: 'mutation',
                    targets: [32],
                    properties: {
                        operators: ['polynomial-mutation'],
                        'changed-features': ['x:0', 'x:3']
                    }
                }
            ],
            properties: {
                front: 5,
                'crowding-distance': 'Infinity'
            }
        },
        {
            id: 42,
            input: {
                'x:0': 0.05288113999496735,
                'x:1': 0.6633158457568198,
                'x:2': 0.26422601731071127,
                'x:3': 0.13445142997660375,
                'x:4': 0.9917834711316371
            },
            output: {
                'f:1': 0.05288113999496735,
                'f:2': 5.075796135290355
            },
            fitness: [0.05288113999496735, 5.075796135290355],
            relationships: [
                {
                    kind: 'mutation',
                    targets: [33],
                    properties: {
                        operators: ['polynomial-mutation'],
                        'changed-features': ['x:0', 'x:1']
                    }
                }
            ],
            properties: {
                front: 0,
                'crowding-distance': 0.9990674095530736
            }
        },
        {
            id: 43,
            input: {
                'x:0': 0.9169603883131466,
                'x:1': 0.1569115379579873,
                'x:2': 0.17088685304350287,
                'x:3': 0.7221388550806334,
                'x:4': 0.08341050360498059
            },
            output: {
                'f:1': 0.9169603883131466,
                'f:2': 1.7458043132570809
            },
            fitness: [0.9169603883131466, 1.7458043132570809],
            relationships: [
                {
                    kind: 'mutation',
                    targets: [34],
                    properties: {
                        operators: ['polynomial-mutation'],
                        'changed-features': ['x:1']
                    }
                }
            ],
            properties: {
                front: 2,
                'crowding-distance': 0.5696404621408864
            }
        },
        {
            id: 44,
            input: {
                'x:0': 0.2634272726383921,
                'x:1': 0.6127048081335651,
                'x:2': 0.5298259012415216,
                'x:3': 0.626375535355451,
                'x:4': 0.1527168061892821
            },
            output: {
                'f:1': 0.2634272726383921,
                'f:2': 4.139424229712233
            },
            fitness: [0.2634272726383921, 4.139424229712233],
            relationships: [
                {
                    kind: 'mutation',
                    targets: [35],
                    properties: {
                        operators: ['polynomial-mutation'],
                        'changed-features': ['x:3', 'x:4']
                    }
                }
            ],
            properties: {
                front: 0,
                'crowding-distance': 0.6737310199358146
            }
        },
        {
            id: 45,
            input: {
                'x:0': 0.9989191314329042,
                'x:1': 0.0015746177194929656,
                'x:2': 0.012060050380501841,
                'x:3': 0.011798818847748804,
                'x:4': 0.8638677112931828
            },
            output: {
                'f:1': 0.9989191314329042,
                'f:2': 1.2695455638646422
            },
            fitness: [0.9989191314329042, 1.2695455638646422],
            relationships: [
                {
                    kind: 'identity',
                    targets: [0]
                }
            ],
            properties: {
                front: 1,
                'crowding-distance': 'Infinity'
            }
        },
        {
            id: 46,
            input: {
                'x:0': 0.43911232736169137,
                'x:1': 0.7516305099685885,
                'x:2': 0.44732777684382163,
                'x:3': 0.2829455655061457,
                'x:4': 0.7218592700748443
            },
            output: {
                'f:1': 0.43911232736169137,
                'f:2': 4.340926817840136
            },
            fitness: [0.43911232736169137, 4.340926817840136],
            relationships: [
                {
                    kind: 'identity',
                    targets: [5]
                }
            ],
            properties: {
                front: 1,
                'crowding-distance': 0.9569779446838678
            }
        }
    ],
    steps: [
        {
            kind: 'unordered',
            description: 'Selection: select 12 parents by tournament-selection',
            individuals: [12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23]
        },
        {
            kind: 'unordered',
            description: 'Adaption: recombine 6 pairs',
            individuals: [24, 25, 26, 27, 28, 29, 30, 31, 32, 33, 34, 35]
        },
        {
            kind: 'unordered',
            description: 'Adaption: mutate 12 children',
            individuals: [24, 36, 37, 38, 39, 29, 30, 40, 41, 42, 43, 44]
        },
        {
            kind: 'unordered',
            description: 'FitnessCalculation: evaluate the candidates',
            individuals: [24, 36, 37, 38, 39, 29, 30, 40, 41, 42, 43, 44]
        },
        {
            kind: 'unordered',
            description: 'Acceptance: plus-replacement by nsga2-selection',
            individuals: [22, 18, 36, 37, 29, 42, 44, 45, 40, 13, 46, 14]
        }
    ],
    ranks: [
        {
            number: 0,
            members: [22, 18, 36, 37, 29, 42, 44]
        },
        {
            number: 1,
            members: [45, 40, 13, 46, 14]
        }
    ],
    bestSoFar: 29,
    metrics: {
        'evaluations.real': 24,
        'evaluations.surrogate': 0,
        'iteration.end': 0
    }
} satisfies Iteration;
