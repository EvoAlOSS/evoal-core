import { AstUtils, type AstNode, type LangiumDocument } from 'langium';
import { beforeAll, describe, expect, test } from 'vitest';

import {
    isCallStatement,
    isDefinitionModule,
    isInstance,
    isOptimisationModule,
    type Attribute,
    type Instance
} from '../src/generated/ast.js';
import {
    evaluatePath,
    InstanceEvaluator,
    isNode,
    parsePath,
    textOfValue,
    type Evaluation,
    type KnownTypes,
    type Value
} from '../src/interpreter/index.js';
import { describeEvaluation } from './expressions.js';
import { uriOf, Workspace } from './workspace.js';

/** The files that the paths of the tests select from. */
const FILES = {
    'de/evoal/core/constraints.dl': `
        module 'de.evoal.core.constraints' {
            abstract type Constraint {}
            type MultiVariateConstraint extends Constraint { 'expression' : expression; }
            def integer count(path selection);
            def boolean exists(path selection);
            def real max(path selection);
            def real min(path selection);
        }`,
    'types.dl': `
        import "definitions" from 'de.evoal.core.constraints';
        module 'types' {
            type 'test-problem' {}
            type 'test-function' {}
            abstract type criterion {}
            type 'count-criterion' extends criterion { 'maximum' : integer := 10; }
            type 'any-of' extends criterion { 'criteria' : array instance criterion; }
            type 'all-of' extends criterion { 'criteria' : array instance criterion; }
            abstract type mover {}
            type 'basic-mover' extends mover {}
            type 'special-mover' extends 'basic-mover' {}
            type 'swarm' { 'size' : integer := 5; 'limit' : optional real; }
            @MultiVariateConstraint {
                'expression' := count(path "/algorithm/criteria([any-of]/criteria)*[count-criterion]") = 0
                                OR self.'iterations'
                                   <= min(path "/algorithm/criteria([any-of]/criteria)*[count-criterion]/maximum");
            }
            type 'decrease' { 'iterations' : integer; }
            type 'test-algorithm' {
                'swarm' : instance 'swarm';
                'mover' : instance mover;
                'criteria' : array instance criterion;
                'features' : array data;
                'decreases' : array instance 'decrease';
            }
            def void group(literal value);
            def real 'limit-of-the-run'();
        }`,
    'data.ddl': `
        module 'data' {
            types:
                ordinal type 'unused';
            data:
                quotient real data 'x';
                real data 'y';
                quotient real data 'z';
        }`,
    'problem.ol': `
        import "definitions" from 'types';
        import "data" from 'data';
        module problem {
            specify 'test-problem' 'p' {
                search for data 'x', data 'y'
                map with 'test-function' {}
                and minimise data 'z'
            }
        }`,
    'configuration.ol': configuration(`
        'swarm' := 'swarm' {};
        'mover' := 'special-mover' {};
        'criteria' := [
            'count-criterion' { 'maximum' := 100; },
            'any-of' { 'criteria' := [ 'count-criterion' { 'maximum' := 50; },
                                       'any-of' { 'criteria' := [ 'count-criterion' {} ]; } ]; },
            'all-of' { 'criteria' := [ 'count-criterion' { 'maximum' := 1; } ]; }
        ];
        'features' := [ data 'x', data 'y' ];
        'decreases' := [ 'decrease' { 'iterations' := 10; }, 'decrease' { 'iterations' := 11; } ];`),
    'calls.generator': `
        import "definitions" from 'types';
        module calls {
            begin
                for i in [1] begin
                    group('basic-mover' {});
                end
                group('swarm' { 'size' := 3; });
                group(['decrease' { 'iterations' := 1; }, 'decrease' { 'iterations' := 2; }]);
                group(group('special-mover' {}));
            end
        }`
};

/** The types of `types.dl`, as if every import was found. */
const KNOWN_TYPES: KnownTypes = {
    names: new Set([...FILES['types.dl'].matchAll(/type '?([\w-]+)'?/g)].map(match => match[1])),
    isComplete: true
};

let algorithm: Instance;
let mover: Instance;
let workspace: Workspace;

/**
 * @returns A configuration of the algorithm with the attributes.
 */
function configuration(attributes: string): string {
    return `
        import "definitions" from 'types';
        import "data" from 'data';
        import "optimisation" from 'problem';
        module configuration {
            configure 'test-algorithm' for 'p' { ${attributes} }
        }`;
}

/**
 * @returns The algorithm of the configuration.
 */
function algorithmOf(document: LangiumDocument): Instance {
    const root = document.parseResult.value;
    if(!isOptimisationModule(root) || root.algorithm === undefined) {
        throw new Error('The document configures no algorithm.');
    }

    return root.algorithm;
}

/**
 * @returns The value of the attribute of the instance, as written.
 */
function valueOf(instance: Instance, name: string): Attribute['value'] {
    return instance.attributes.find(attribute => attribute.definition?.ref?.name === name)?.value;
}

/**
 * @returns The selected nodes and values: the name of a definition or of the type of an instance, the class
 *   of another node, or the text of a value.
 */
function namesOf(evaluation: Evaluation<readonly Value[]>): string[] | string {
    if(evaluation.kind !== 'value') {
        return describeEvaluation(evaluation);
    }

    return evaluation.value.map(textOfValue);
}

/**
 * @returns What the path selects from the mover of the configuration.
 */
function select(path: string, start: AstNode = mover, knownTypes = KNOWN_TYPES): string[] | string {
    const evaluation = evaluatePath(path, start, knownTypes);

    return namesOf(evaluation);
}

beforeAll(async () => {
    workspace = new Workspace().write(FILES);
    const document = await workspace.build('configuration.ol');
    algorithm = algorithmOf(document);
    mover = valueOf(algorithm, 'mover') as Instance;
});

describe('given a well-formed path', () => {
    test('a descendants step is a step between the others', () => {
        expect(parsePath('//[count-criterion]')).toEqual({ kind: 'value', value: {
            kind: 'sequence',
            steps: [{ kind: 'root' }, { kind: 'descendants' },
                    { kind: 'typeFilter', typeName: 'count-criterion', exactly: false, offset: 3 }]
        } });
    });

    test('a group after a step is repeated', () => {
        expect(parsePath('/algorithm/stopping-criteria([any-of]/criteria)*[iteration-count]')).toEqual({
            kind: 'value',
            value: {
                kind: 'sequence',
                steps: [{ kind: 'root' }, { kind: 'child', name: 'algorithm' }, { kind: 'sequence', steps: [
                    { kind: 'child', name: 'stopping-criteria' },
                    { kind: 'repetition', atLeastOnce: false, path: { kind: 'sequence', steps: [
                        { kind: 'typeFilter', typeName: 'any-of', exactly: false, offset: 30 },
                        { kind: 'child', name: 'criteria' }
                    ] } },
                    { kind: 'typeFilter', typeName: 'iteration-count', exactly: false, offset: 49 }
                ] }]
            }
        });
    });

    test('a repetition at least once is a repetition', () => {
        expect(parsePath('(criteria)+')).toEqual({ kind: 'value', value: {
            kind: 'repetition', atLeastOnce: true, path: { kind: 'child', name: 'criteria' }
        } });
    });

    test('the keyword in quotes or alone is a type name', () => {
        const filter = { kind: 'typeFilter', typeName: 'exactly', exactly: false, offset: 1 };

        expect(parsePath("['exactly']")).toEqual({ kind: 'value', value: filter });
        expect(parsePath('[exactly]')).toEqual({ kind: 'value', value: filter });
    });

    test('an exact filter keeps only the type name', () => {
        expect(parsePath('..[exactly  basic-mover]')).toEqual({ kind: 'value', value: {
            kind: 'sequence',
            steps: [{ kind: 'parent' }, { kind: 'typeFilter', typeName: 'basic-mover', exactly: true, offset: 12 }]
        } });
    });

    test.each([
        ["../'maximum-iterations'", '../maximum-iterations'],
        [' .. / mover ', '../mover'],
        ['((mover))', 'mover']
    ])('%j means the same as %j', (path, same) => {
        expect(parsePath(path)).toEqual(parsePath(same));
    });

    test('the root alone is a path', () => {
        expect(parsePath('/')).toEqual({ kind: 'value', value: { kind: 'root' } });
    });

    test('a union separates its alternatives', () => {
        expect(parsePath('a | b')).toEqual({ kind: 'value', value: {
            kind: 'union', alternatives: [{ kind: 'child', name: 'a' }, { kind: 'child', name: 'b' }]
        } });
    });

    test("'otherwise' separates its paths", () => {
        expect(parsePath('a otherwise b')).toEqual({ kind: 'value', value: {
            kind: 'otherwise', paths: [{ kind: 'child', name: 'a' }, { kind: 'child', name: 'b' }]
        } });
    });

    test("'otherwise' binds less tightly than a union", () => {
        expect(parsePath('a | b otherwise c')).toEqual({ kind: 'value', value: {
            kind: 'otherwise',
            paths: [{ kind: 'union', alternatives: [{ kind: 'child', name: 'a' }, { kind: 'child', name: 'b' }] },
                    { kind: 'child', name: 'c' }]
        } });
    });

    test("a group holds an 'otherwise'", () => {
        expect(parsePath('(a otherwise b)/c')).toEqual({ kind: 'value', value: {
            kind: 'sequence',
            steps: [{ kind: 'otherwise', paths: [{ kind: 'child', name: 'a' }, { kind: 'child', name: 'b' }] },
                    { kind: 'child', name: 'c' }]
        } });
    });

    test("a chain of 'otherwise' has all paths", () => {
        expect(parsePath('a otherwise b otherwise c')).toEqual({ kind: 'value', value: {
            kind: 'otherwise',
            paths: [{ kind: 'child', name: 'a' }, { kind: 'child', name: 'b' }, { kind: 'child', name: 'c' }]
        } });
    });

    test.each([
        ["'otherwise'", { kind: 'child', name: 'otherwise' }],
        ['a/otherwise', { kind: 'sequence', steps: [{ kind: 'child', name: 'a' },
                                                    { kind: 'child', name: 'otherwise' }] }],
        ['otherwise/x', { kind: 'sequence', steps: [{ kind: 'child', name: 'otherwise' },
                                                    { kind: 'child', name: 'x' }] }],
        ['otherwise otherwise b', { kind: 'otherwise', paths: [{ kind: 'child', name: 'otherwise' },
                                                               { kind: 'child', name: 'b' }] }],
        ['a | otherwise', { kind: 'union', alternatives: [{ kind: 'child', name: 'a' },
                                                          { kind: 'child', name: 'otherwise' }] }],
        ['..otherwise b', { kind: 'otherwise', paths: [{ kind: 'parent' }, { kind: 'child', name: 'b' }] }]
    ])("'otherwise' in %j is a keyword only between two paths", (path, expected) => {
        expect(parsePath(path)).toEqual({ kind: 'value', value: expected });
    });
});

describe('given a malformed path', () => {
    test.each([
        ['mover)', 6, "unexpected ')'"],
        ['..[mover', 9, "expected ']'"],
        ["'maximum", 1, 'the quoted name is not closed'],
        ["''", 1, 'the quoted name is empty'],
        ['../mover/', 10, 'expected a step'],
        ['../?', 4, "expected a step, but found '?'"],
        ['..[1]', 4, "expected a name, but found '1'"],
        ['..[', 4, 'expected a name'],
        ['', 1, 'expected a step'],
        ['a |', 4, 'expected a step'],
        ['a otherwise', 12, 'expected a step'],
        ['a otherwisex', 3, "unexpected 'o'"],
        ['a otherwise-b', 3, "unexpected 'o'"]
    ])('%j is invalid at position %d: %s', (path, position, problem) => {
        expect(parsePath(path)).toEqual({
            kind: 'invalid', message: `Invalid path "${path}" at position ${position}: ${problem}.`
        });
    });
});

describe('given the mover of the configuration as the start of a path', () => {
    test.each([
        ['../*[criterion]', ["'count-criterion'", "'any-of'", "'all-of'"]],
        ['../features', ["'x'", "'y'"]],
        ['../swarm/size', ['5']],
        ['../swarm/limit', []],
        ['../unknown', []],
        ['//[count-criterion]/maximum', ['100', '50', '10', '1']],
        ['/algorithm/problem/searchSpace', ["'x'", "'y'"]],
        ['/algorithm/problem/searchSpace/scale', ['quotient', 'nominal']],
        ['/algorithm/problem/..', ['OptimisationModule']],
        ['..', ["'test-algorithm'"]],
        ['../swarm/size/..', []],
        ['/', ['OptimisationModule']],
        ['/algorithm', ["'test-algorithm'"]],
        ['/name', ['configuration']],
        ['/problem', []],
        ['.', ["'special-mover'"]],
        ['../mover[exactly basic-mover]', []],
        ['../mover[exactly special-mover]', ["'special-mover'"]],
        ['..[test-algorithm]', ["'test-algorithm'"]],
        ['../mover[basic-mover]', ["'special-mover'"]],
        ['../mover[mover]', ["'special-mover'"]],
        ['/algorithm/criteria([any-of]/criteria)+[count-criterion]/maximum', ['50', '10']],
        ['/algorithm/criteria([any-of]/criteria)*[count-criterion]/maximum', ['100', '50', '10']],
        ['../mover | ../swarm | ../mover', ["'special-mover'", "'swarm'"]]
    ])('%s selects %j', (path, expected) => {
        expect(select(path)).toEqual(expected);
    });

    test('an unknown type is invalid, with its position', () => {
        expect(select('..[unknown-mover]'))
            .toBe('invalid: Invalid path "..[unknown-mover]" at position 4: unknown type \'unknown-mover\'.');
    });

    test.each([
        ['../swarm otherwise ../mover', ["'swarm'"]],
        ['../unknown otherwise ../swarm', ["'swarm'"]],
        ['../unknown otherwise ../swarm/limit otherwise ../features', ["'x'", "'y'"]],
        ['../criteria/(criteria otherwise maximum)', ['100', "'count-criterion'", "'any-of'", "'count-criterion'"]]
    ])("%s selects %j: 'otherwise' takes the next path for each object for which a path selects nothing",
       (path, expected) => {
        expect(select(path)).toEqual(expected);
    });

    test("an unknown type in a path of an 'otherwise' that is not used is invalid", () => {
        expect(select('../swarm otherwise ..[unknown-mover]'))
            .toBe('invalid: Invalid path "../swarm otherwise ..[unknown-mover]" at position 23: unknown type '
                  + "'unknown-mover'.");
    });

    test('an unknown type is no error if a module is not found', () => {
        expect(select('..[unknown-mover]', mover, { ...KNOWN_TYPES, isComplete: false })).toBe('incomplete');
    });
});

describe('given statements that call functions with instances', () => {
    let generator: AstNode;

    beforeAll(async () => {
        const document = await workspace.build('calls.generator');
        generator = document.parseResult.value;
    });

    test.each([
        ['//[mover]', ["'basic-mover'"]],
        ['//[decrease]', ["'decrease'", "'decrease'"]],
        ['/body/statements/parameters', ["'swarm'", "'decrease'", "'decrease'"]],
        ['/body/statements/parameters/size', ['3']]
    ])('%s selects %j: an argument belongs to its statement, not one of a call in an expression', (path, expected) => {
        expect(select(path, generator)).toEqual(expected);
    });

    test('the parent of an argument is its statement', () => {
        // given
        const swarm = AstUtils.streamAst(generator)
                              .filter(isInstance)
                              .find(instance => instance.definition?.ref?.name === 'swarm')!;

        // when
        const parents = evaluatePath('..', swarm, KNOWN_TYPES);

        // then
        expect(parents.kind === 'value' && parents.value.length === 1 && isNode(parents.value[0])
               && isCallStatement(parents.value[0])).toBe(true);
        expect(select('../parameters', swarm)).toEqual(["'swarm'"]);
    });
});

describe('given a file that is not finished', () => {
    /**
     * @returns What the path selects from the algorithm with the attributes.
     */
    async function selectFrom(attributes: string, path: string): Promise<string[] | string> {
        const text = configuration(attributes);
        const uri = uriOf('unfinished.ol');
        workspace.write({ 'unfinished.ol': text });
        await workspace.build('unfinished.ol');
        const document = await workspace.update('unfinished.ol');
        expect(document.uri.toString()).toBe(uri.toString());

        return select(path, algorithmOf(document));
    }

    test.each([
        ['a misspelled type', "'mover' := 'special-mvoer' {};", 'mover[special-mover]'],
        ['a misspelled attribute', "'movre' := 'special-mover' {};", 'mover[special-mover]'],
        ['a required attribute without a value', "'swarm' := 'swarm' {};", 'mover[special-mover]'],
        ['an attribute without its expression', "'mover' := ;", 'mover'],
        ['data without a name', "'features' := [data ];", 'features'],
        ['a misspelled name in an array', "'features' := [data 'x', data 'w'];", 'features'],
        ['a misspelled name below the selection', "'swarm' := 'swarm' { 'size' := 'missing'; };", '//swarm/size']
    ])('a path that meets %s selects nothing reliable', async (_, attributes, path) => {
        expect(await selectFrom(attributes, path)).toBe('incomplete');
    });

    test('a path that does not meet the missing value is evaluated', async () => {
        expect(await selectFrom("'mover' := 'special-mvoer' {}; 'swarm' := 'swarm' {};", 'swarm/size')).toEqual(['5']);
    });

    test("a missing value in the first path of an 'otherwise' leaves it incomplete", async () => {
        expect(await selectFrom("'mover' := 'special-mvoer' {}; 'swarm' := 'swarm' {};",
                                'mover[special-mover] otherwise swarm')).toBe('incomplete');
    });

    test("a missing value in a path of an 'otherwise' that is not used does not", async () => {
        expect(await selectFrom("'mover' := 'special-mvoer' {}; 'swarm' := 'swarm' {};",
                                'swarm otherwise mover[special-mover]')).toEqual(["'swarm'"]);
    });

    test("a value of the run in the first path of an 'otherwise' leaves it incomplete", async () => {
        // given
        const attributes = "'swarm' := 'swarm' { 'limit' := 'limit-of-the-run'(); };";

        // when
        const alone = await selectFrom(attributes, 'swarm/limit');
        const first = await selectFrom(attributes, 'swarm/limit otherwise swarm/size');

        // then
        expect(alone).toEqual([]);
        expect(first).toBe('incomplete');
    });
});

describe('given the condition of a type that uses paths', () => {
    /**
     * @returns The evaluation of the condition of `'decrease'` on the decrease at the index.
     */
    async function conditionOn(index: number): Promise<string> {
        const document = await workspace.build('types.dl');
        const module = document.parseResult.value;
        if(!isDefinitionModule(module)) {
            throw new Error('types.dl has no definitions.');
        }

        const type = module.types.find(candidate => candidate.name === 'decrease')!;
        const condition = valueOf(type.constraints[0], 'expression');
        const decreases = evaluatePath('decreases', algorithm, KNOWN_TYPES);
        const self = decreases.kind === 'value' ? decreases.value[index] as Instance : algorithm;
        const evaluation = new InstanceEvaluator(self, KNOWN_TYPES).evaluate(condition);

        return describeEvaluation(evaluation);
    }

    test('the smallest maximum of the criteria limits the iterations', async () => {
        expect(await conditionOn(0)).toBe('true');
        expect(await conditionOn(1)).toBe('false');
    });
});

describe('given a condition on an instance', () => {
    /** The definitions before the types of a test. */
    const PREFIX = "import \"definitions\" from 'de.evoal.core.constraints'; module 'condition' {";

    /**
     * @returns The evaluation of the condition on the instance, both of the type `T`.
     */
    async function evaluateOn(condition: string, instance: string): Promise<string> {
        const text = `${PREFIX}
            type 'P' { 'size' : real := 2.5; }
            @MultiVariateConstraint { 'expression' := ${condition}; }
            type 'T' { 'a' : real := 1.0; 'b' : optional real; 'p' : instance 'P' := 'P' {}; 'l' : array real := []; }
            const instance 'T' 'i' := ${instance};
        }`;
        workspace.write({ 'condition.dl': text });
        await workspace.build('condition.dl');
        const module = (await workspace.update('condition.dl')).parseResult.value;
        if(!isDefinitionModule(module)) {
            throw new Error('condition.dl has no definitions.');
        }

        const expression = valueOf(module.types[1].constraints[0], 'expression');
        const self = module.constants[0].value as Instance;

        return describeEvaluation(new InstanceEvaluator(self, KNOWN_TYPES).evaluate(expression));
    }

    test.each([
        ["self.'a' + 1", "'T' {}", 'real 2.0'],
        ["self.'a' + 1", "'T' { 'a' := 2; }", 'int 3'],
        ["'a' + 1", "'T' { 'a' := 2.0; }", 'real 3.0'],
        ["self.'a' + 1", "'T' { 'aa' := 2.0; }", 'incomplete'],
        ["self.'p'.'size'", "'T' { 'p' := 'P' { 'sise' := 1.0; }; }", 'incomplete'],
        ["self.'p'.'size'", "'T' {}", 'real 2.5'],
        ["self.'p'.'size'", "'T' { 'p' := 'P' { 'size' := 1.0; }; }", 'real 1.0'],
        ["self.'b'", "'T' {}", 'incomplete'],
        ['count(path "l")', "'T' { 'l' := [1.0, 2.0]; }", 'int 2'],
        ['exists(path "l")', "'T' {}", 'false'],
        ['max(path "l")', "'T' { 'l' := [1.0, 3.0, 2.0]; }", 'real 3.0'],
        ['min(path "l")', "'T' { 'l' := [1.0, 3.0, 0.5]; }", 'real 0.5'],
        ['min(path "l")', "'T' {}", 'not computable'],
        ['max(path "p")', "'T' {}", 'not computable'],
        ['count(1)', "'T' {}", 'not computable'],
        ['exists(path "[")', "'T' {}", 'invalid: Invalid path "[" at position 2: expected a name.']
    ])('%s on %s is %s', async (condition, instance, expected) => {
        expect(await evaluateOn(condition, instance)).toBe(expected);
    });
});
