import type { LangiumDocument } from 'langium';
import { describe, expect, test } from 'vitest';

import { exportModels } from '../src/export/index.js';
import { applyOverrides, parseOverride, type OverrideResult } from '../src/overrides/index.js';
import { Workspace } from './workspace.js';

/** The types of the configurations. */
const TYPES = `
    module 'types' {
        type 'test-problem' { 'dimension' : optional integer; }
        type 'test-function' {}
        abstract type criterion {}
        type 'iteration-count' extends criterion { 'maximum-iterations' : integer := 100; }
        type 'evaluation-budget' extends criterion { 'maximum-evaluations' : integer := 1000; }
        type 'special-budget' extends 'evaluation-budget' {}
        type 'any-of' extends criterion { 'criteria' : array instance criterion; }
        abstract type mover {}
        type 'basic-mover' extends mover { 'c1' : real := 1.5; 'c2' : real := 1.5; }
        type 'swarm' { 'x' : optional integer; }
        abstract type strategy {}
        type 'single-evaluation' extends strategy {}
        type 'writer' {}
        type 'metrics' extends 'writer' {}
        type 'test-algorithm' {
            'size-of-population' : integer := 20;
            'swarm' : instance 'swarm';
            'mover' : instance mover;
            'stopping-criteria' : array instance criterion;
            'checks' : array instance criterion := [];
            'weights' : array real := [1.0, 2.0];
            'evaluation-strategy' : instance strategy := 'single-evaluation' {};
            'matrix' : optional array array real;
            'values' : optional array real;
            'inputs' : optional array data;
        }
        def real 'limit-of-the-run'();
        const array real 'pair' := [5.0, 6.0];
    }`;

/** The data of the problems. */
const DATA = `
    module 'data' {
        data:
            real data 'x';
            real data 'y';
            real data 'z';
    }`;

/** The attributes of the algorithm of {@link search}, unless a test gives others. */
const ATTRIBUTES = `
            'size-of-population' := 20;
            'swarm' := 'swarm' {};
            'mover' := 'basic-mover' { 'c1' := 1.5; };
            'stopping-criteria' := [
                'iteration-count' { 'maximum-iterations' := 50; },
                'evaluation-budget' { 'maximum-evaluations' := 500; }
            ];`;

/**
 * @param attributes The attributes of the algorithm.
 * @param more What the module has before the problem, e.g. constants.
 * @returns A configuration of the test algorithm, with `document := [ 'metrics' {} ];` in its `configure` block.
 */
function search(attributes = ATTRIBUTES, more = ''): string {
    return `import "definitions" from 'types';
import "data" from 'data';
module 'search' {
    ${more}
    specify 'test-problem' 'p' {
        search for data 'x', data 'y'
        map with 'test-function' {}
        and minimise data 'z'
    }
    configure 'test-algorithm' for 'p' {${attributes}
        document := [ 'metrics' {} ];
    }
}`;
}

/** What applying overrides to a configuration gives. */
interface Overridden {
    /** The text of the overridden document. */
    readonly text: string;

    /** The problems of the overrides, e.g. `(override 1):1:12: The path …`. */
    readonly problems: readonly string[];

    /** The errors and warnings of the checks, at their places, e.g. `(override 1):1:38: error: …` or `12:5: …`. */
    readonly messages: readonly string[];

    readonly document: LangiumDocument;
    readonly result: OverrideResult;
    readonly workspace: Workspace;
}

/**
 * Applies the overrides to the configuration `search.ol` and validates the documents.
 */
async function override(configuration: string, ...overrides: string[]): Promise<Overridden> {
    const workspace = new Workspace(true).write({ 'types.dl': TYPES, 'data.ddl': DATA, 'search.ol': configuration });
    const document = await workspace.build('search.ol');
    const shared = workspace.services.shared;
    const result = await applyOverrides(document, overrides.map(parseOverride), shared);
    await shared.workspace.DocumentBuilder.build(shared.workspace.LangiumDocuments.all.toArray(), { validation: true });
    const problems = result.diagnostics.map(diagnostic => `(override ${diagnostic.override}):${diagnostic.line + 1}:`
                                                          + `${diagnostic.character + 1}: ${diagnostic.message}`);
    // the types of the tests extend no types of EvoAl, whose checks the tests leave out
    const messages = (document.diagnostics ?? []).filter(diagnostic => (diagnostic.severity ?? 1) <= 2
                                                                       && !String(diagnostic.message)
                                                                               .includes('does not extend'))
                                                 .map(diagnostic => {
                                                     const place = result.placeOf(diagnostic.range.start);
                                                     const prefix = place.override === undefined
                                                                    ? '' : `(override ${place.override}):`;
                                                     const severity = diagnostic.severity === 2 ? 'warning' : 'error';

                                                     return `${prefix}${place.line + 1}:${place.character + 1}: `
                                                            + `${severity}: ${diagnostic.message}`;
                                                 });

    return { text: document.textDocument.getText(), problems, messages, document, result, workspace };
}

/**
 * @returns The problems of the overrides on the configuration, which stays as it is.
 */
async function problemsOf(configuration: string, ...overrides: string[]): Promise<readonly string[]> {
    const overridden = await override(configuration, ...overrides);
    expect(overridden.text).toBe(configuration);

    return overridden.problems;
}

describe('given an override with :=', () => {
    test.each([
        ["/algorithm/'size-of-population' := 40", "'size-of-population' := 40;"],
        ['algorithm/size-of-population:=40', "'size-of-population' := 40;"],
        ["/algorithm/'stopping-criteria'[iteration-count]/'maximum-iterations' := 200",
         "'iteration-count' { 'maximum-iterations' := 200; },"],
        ["/algorithm/'stopping-criteria'[evaluation-budget] := 'evaluation-budget' { 'maximum-evaluations' := 9; }",
         "'evaluation-budget' { 'maximum-evaluations' := 9; }\n"],
        ["/algorithm/'stopping-criteria'[2]/'maximum-evaluations' := 150", "'maximum-evaluations' := 150;"],
        ["/algorithm/'stopping-criteria'[2][evaluation-budget]/'maximum-evaluations' := 7", "'maximum-evaluations' := 7;"],
        ['/algorithm/mover/c2 := 2.0', "'basic-mover' { 'c1' := 1.5; 'c2' := 2.0; }"],
        ['/algorithm/swarm/x := 1', "'swarm' { 'x' := 1;}"],
        ['/algorithm/documentation := []', 'document := [];'],
        ["/problem/optimisationFunction := 'test-function' { }", "map with 'test-function' { }\n"],
        ["/problem/problemData := 'test-function' {}", "minimise data 'z' given 'test-function' {}\n"],
        ["/algorithm/'size-of-population' := 40 // forty", "'size-of-population' := 40 // forty\n;"]
    ])('%s changes the file to have %j', async (text, expected) => {
        // when
        const { text: result, problems } = await override(search(), text);

        // then
        expect(problems).toEqual([]);
        expect(result).toContain(expected);
    });

    test("an attribute is inserted after the last attribute of a 'configure' block with 'document'", async () => {
        // when
        const { text, problems, messages } = await override(search(), '/algorithm/checks := []');

        // then
        expect(problems).toEqual([]);
        expect(messages).toEqual([]);
        expect(text).toContain("            ]; 'checks' := [];\n        document := [ 'metrics' {} ];");
    });

    test('the n-th number of an array of reals is replaced', async () => {
        // given
        const configuration = search(`${ATTRIBUTES} 'weights' := [1.0, 2.0, 3.0];`);

        // when
        const { text, problems } = await override(configuration, '/algorithm/weights[2] := 5.0');

        // then
        expect(problems).toEqual([]);
        expect(text).toContain("'weights' := [1.0, 5.0, 3.0];");
    });

    test('a missing value of a feature is inserted with its keyword', async () => {
        // when
        const { text, problems } = await override(search(), "/problem/documentation := ['metrics' {}]");

        // then
        expect(problems).toEqual([]);
        expect(text).toContain("and minimise data 'z'\n    document := ['metrics' {}]; }");
    });

    test.each([
        ["/algorithm/documentation[1] := 'writer' {}", search(), "document := [ 'writer' {} ];"],
        ["/problem/documentation[2] := 'metrics' {}",
         search().replace("minimise data 'z'\n", "minimise data 'z'\n        document := [ 'metrics' {}, 'writer' {} ];\n"),
         "document := [ 'metrics' {}, 'metrics' {} ];"]
    ])('%s replaces an element of the array of document', async (text, configuration, expected) => {
        // when
        const { text: result, problems } = await override(configuration, text);

        // then
        expect(problems).toEqual([]);
        expect(result).toContain(expected);
    });

    test.each([
        ['/problem/optimisationSpace[1]/value := 2.0', 'towards 2.0 with'],
        ["/problem/optimisationSpace[1]/distance := 'swarm' { 'x' := 1; }", "with 'swarm' { 'x' := 1; }\n"]
    ])('%s changes a feature of a target goal', async (text, expected) => {
        // given
        const configuration = search().replace("minimise data 'z'", "optimise data 'z' towards 1.0 with 'swarm' {}");

        // when
        const { text: result, problems } = await override(configuration, text);

        // then
        expect(problems).toEqual([]);
        expect(result).toContain(expected);
    });

    test('a written place counts before an attribute that an instance does not set', async () => {
        // given
        const configuration = search(`${ATTRIBUTES} 'checks' := [ 'iteration-count' {} ];`);

        // when
        const { text, problems } = await override(configuration, "//'maximum-iterations' := 7");

        // then
        expect(problems).toEqual([]);
        expect(text).toContain("'iteration-count' { 'maximum-iterations' := 7; },");
        expect(text).toContain("'checks' := [ 'iteration-count' {} ];");
    });
});

describe('given an override that ends in a line comment', () => {
    test.each([
        ["/algorithm/'size-of-population' := 40 // forty", "'size-of-population' := 40 // forty\n;"],
        ["/algorithm/'stopping-criteria' += 'iteration-count' {} // one more",
         "'iteration-count' {} // one more\n\n            ];"]
    ])('%s gets a line break after the comment and the file stays valid', async (text, expected) => {
        // when
        const { text: result, problems, messages } = await override(search(), text);

        // then
        expect(problems).toEqual([]);
        expect(messages).toEqual([]);
        expect(result).toContain(expected);
    });
});

describe('given an override with +=', () => {
    test.each([
        ["/algorithm/'stopping-criteria' += 'any-of' { 'criteria' := []; }",
         "'evaluation-budget' { 'maximum-evaluations' := 500; }, 'any-of' { 'criteria' := []; }\n"],
        ["/algorithm/documentation += 'writer' {}", "document := [ 'metrics' {}, 'writer' {} ];"],
        ["/problem/documentation += 'metrics' {}", "minimise data 'z'\n    document := ['metrics' {}]; }"],
        ["/algorithm/checks += 'iteration-count' {}", "]; 'checks' := ['iteration-count' {}];"]
    ])('%s changes the file to have %j', async (text, expected) => {
        // when
        const { text: result, problems } = await override(search(), text);

        // then
        expect(problems).toEqual([]);
        expect(result).toContain(expected);
    });

    test('an element is inserted into an empty array', async () => {
        // when
        const { text, problems } = await override(search(`${ATTRIBUTES} 'values' := [];`), '/algorithm/values += 1.0');

        // then
        expect(problems).toEqual([]);
        expect(text).toContain("'values' := [1.0];");
    });

    test.each([
        ['/algorithm/weights += 3.0', 12, "The path \"/algorithm/weights\" selects a place where the instance does not set "
                                          + "'weights', whose DL default is not empty: set it with ':=' instead."],
        ["/algorithm/'size-of-population' += 3", 12, "The path \"/algorithm/'size-of-population'\" selects a place "
                                                     + "where '+=' appends to an array that the file writes as a literal, "
                                                     + "but the value is no array literal: set the whole array with ':='."],
        ["/problem/problemData += 'test-function' {}", 10, "The path \"/problem/problemData\" selects a place where "
                                                           + "'given' holds one instance: set it with ':='."],
        ["/algorithm/'stopping-criteria'[1] += 'iteration-count' {}", 12,
         "The path \"/algorithm/'stopping-criteria'[1]\" of '+=' has to end in the name of an array."]
    ])('%s is an error', async (text, column, message) => {
        expect(await problemsOf(search(), text)).toEqual([`(override 1):1:${column}: ${message}`]);
    });
});

describe('given an override with -=', () => {
    /** The attributes with three stopping criteria. */
    const three = search(`
            'swarm' := 'swarm' {};
            'mover' := 'basic-mover' {};
            'stopping-criteria' := [ 'iteration-count' {}, 'evaluation-budget' {}, 'special-budget' {} ];`);

    test.each([
        ["/algorithm/'stopping-criteria' -= [iteration-count]", "[ 'evaluation-budget' {}, 'special-budget' {} ]"],
        ["/algorithm/'stopping-criteria' -= [2]", "[ 'iteration-count' {}, 'special-budget' {} ]"],
        ["/algorithm/'stopping-criteria' -= [3]", "[ 'iteration-count' {}, 'evaluation-budget' {} ]"],
        ["/algorithm/'stopping-criteria' -= [exactly evaluation-budget]", "[ 'iteration-count' {}, 'special-budget' {} ]"],
        ["/algorithm/'stopping-criteria' -= [evaluation-budget][2]", "[ 'iteration-count' {}, 'evaluation-budget' {} ]"],
        ["/algorithm/'stopping-criteria' -= [ 1 ]  ", "[ 'evaluation-budget' {}, 'special-budget' {} ]"],
        ['/algorithm/documentation -= [metrics]', 'document := [];']
    ])('%s leaves %j', async (text, expected) => {
        // when
        const { text: result, problems } = await override(three, text);

        // then
        expect(problems).toEqual([]);
        expect(result).toContain(expected);
    });

    test('removing the only element leaves an empty array', async () => {
        // given
        const configuration = search(`${ATTRIBUTES} 'values' := [ 1.0 /* one */ ];`);

        // when
        const { text, problems } = await override(configuration, '/algorithm/values -= [1]');

        // then
        expect(problems).toEqual([]);
        expect(text).toContain("'values' := [];");
    });

    test.each([
        ["/algorithm/'stopping-criteria' -= [evaluation-budget]", 36,
         "The filters \"[evaluation-budget]\" after '-=' select 2 elements: search.ol:13:60 and search.ol:13:84."],
        ["/algorithm/'stopping-criteria' -= [any-of]", 36, "The filters \"[any-of]\" after '-=' select no element."],
        ["/algorithm/'stopping-criteria' -= [4]", 36,
         "The filters \"[4]\" after '-=' select no element: [4] finds no value, the step finds 3."],
        ["/algorithm/'stopping-criteria' -= [unknown]", 36,
         "The type 'unknown' of a filter is unknown: neither the file nor the modules that it imports declare it."],
        ["/algorithm/'stopping-criteria'[1] -= [1]", 12,
         "The path \"/algorithm/'stopping-criteria'[1]\" of '-=' has to end in the name of an array: write the filters "
         + "on the right side of '-='."],
        ['/algorithm/weights -= [1]', 12, "The path \"/algorithm/weights\" selects a place where the instance does not "
                                          + "set 'weights', whose elements are those of the DL default: set it with "
                                          + "':=' instead."],
        ['/algorithm/mover -= [1]', 12, "The path \"/algorithm/mover\" selects a place where '-=' removes from an array "
                                        + 'that the file writes as a literal, but the value is no array literal: set '
                                        + "the whole array with ':='."],
        ["/algorithm/stopping-criteria-= [1]", 30, "Expected ':=', '+=' or '-=' after the path "
                                                   + "\"/algorithm/stopping-criteria-\", but found '='. Write a space "
                                                   + "before '-=': a name without quotes can end in '-'."],
        ["/algorithm/'stopping-criteria' -= [1] x", 39, "The filters \"[1] x\" after '-=' are invalid: expected '[' or "
                                                        + "the end, but found 'x'."],
        ["/algorithm/'stopping-criteria' -= [1];", 38, "The filters \"[1];\" after '-=' are invalid: expected '[' or "
                                                       + "the end, but found ';'. An override has no ';' at its end."]
    ])('%s is an error', async (text, column, message) => {
        expect(await problemsOf(three, text)).toEqual([`(override 1):1:${column}: ${message}`]);
    });
});

describe('given an override that cannot be applied', () => {
    test.each([
        ['/algorithm/unknown := 1', 12,
         "The path \"/algorithm/unknown\" selects no place: 'unknown' is no attribute of 'test-algorithm'."],
        ['/algorithm/unknown[2] := 1', 12,
         "The path \"/algorithm/unknown[2]\" selects no place: 'unknown' is no attribute of 'test-algorithm'."],
        ["/algorithm/'stopping-criteria'[3]/'maximum-iterations' := 1", 35,
         "The path \"/algorithm/'stopping-criteria'[3]/'maximum-iterations'\" selects no place: [3] finds no value, "
         + 'the step finds 2.'],
        ["/algorithm/'stopping-criteria'[criterion] := 'iteration-count' {}", 12,
         "The path \"/algorithm/'stopping-criteria'[criterion]\" selects 2 places: search.ol:15:17 and search.ol:16:17."],
        ["/algorithm/'stopping-criteria'[3] := 'iteration-count' {}", 12,
         "The path \"/algorithm/'stopping-criteria'[3]\" selects no place: [3] finds no value, the step finds 2."],
        ["/algorithm/'evaluation-strategy'[single-evaluation] := 'single-evaluation' {}", 12,
         "The path \"/algorithm/'evaluation-strategy'[single-evaluation]\" selects a place that an override cannot "
         + "change: it is in the DL default of 'evaluation-strategy', which the file does not set: set "
         + "'evaluation-strategy' first."],
        ["/algorithm[test-algorithm] := 'test-algorithm' {}", 2,
         "The path \"/algorithm[test-algorithm]\" selects a place that an override cannot change: the 'configure' "
         + 'block is no value, an override cannot replace its type.'],
        ["/problem/searchSpace := data 'x'", 10,
         "The path \"/problem/searchSpace\" selects a place that an override cannot change: 'searchSpace' is a list of "
         + 'the ProblemInstance, no value: select one of its instances with a type filter or a position.'],
        ['/problem/dimension := 2', 10,
         "The path \"/problem/dimension\" selects a place that an override cannot change: the 'specify' block has no "
         + "attributes, so 'dimension' cannot be set."],
        ['/algorithm/problem := 1', 12,
         "The path \"/algorithm/problem\" selects a place that an override cannot change: 'problem' is a reference of "
         + 'the AlgorithmInstance, no value.'],
        ['/algorithm/* := 1', 12,
         'The path "/algorithm/*" has to end in a name, a type filter or a position, which names the place.'],
        ["/algorithm/'stopping-criteria'(.)[2] := 1", 12,
         "The last step of the path \"/algorithm/'stopping-criteria'(.)[2]\" with a position has to be a name followed "
         + 'by filters and positions, without a group.'],
        ['/algorithm/mover | /algorithm/swarm := 1', 1,
         "The path \"/algorithm/mover | /algorithm/swarm\" of an override has '|' outside of parentheses, but has to "
         + 'select one place.'],
        ['/algorithm/mover otherwise /algorithm/swarm := 1', 1,
         "The path \"/algorithm/mover otherwise /algorithm/swarm\" of an override has 'otherwise' outside of "
         + 'parentheses, but has to select one place.'],
        ["/algorithm/'stopping-criteria'[unknown]/x := 1", 32,
         "The type 'unknown' of a filter is unknown: neither the file nor the modules that it imports declare it."],
        ['/algorithm/x otherwise := 1', 14, "Expected ':=', '+=' or '-=' after the path \"/algorithm/x\", but found 'o'."],
        ['(/algorithm/swarm)+= 1', 20, "Expected ':=', '+=' or '-=' after the path \"(/algorithm/swarm)+\", but found "
                                       + "'='. Write a space before '+=': '+' after a group repeats the group."],
        ['/algorithm/[1] := 1', 13, 'Invalid path "/algorithm/[1]": the step selects at most the object itself, so [1] '
                                    + 'counts nothing: write the selection in parentheses for the n-th of all of it, '
                                    + 'e.g. (//[T])[1].'],
        ['/algorithm/2 := 1', 12, "Invalid path \"/algorithm/2\": a name does not start with a digit, a position is "
                                  + "written as '[2]'."],
        ["/algorithm/'size-of-population' :=", 35, "The override has no expression after ':='."],
        ["/algorithm/'size-of-population' := 40; 'x' := 1", 38,
         'Expecting end of file but found `;`.'],
        ["/algorithm/'size-of-population' := 40; ", 38,
         "Expecting end of file but found `;`. An override has no ';' at its end."]
    ])('%s is an error at column %d', async (text, column, message) => {
        expect(await problemsOf(search(), text)).toEqual([`(override 1):1:${column}: ${message}`]);
    });

    test('a value of a constant is no target', async () => {
        // given
        const configuration = search(ATTRIBUTES.replace("'swarm' {}", "'shared'"),
                                     "const instance 'swarm' 'shared' := 'swarm' { 'x' := 7; };");

        // when
        const problems = await problemsOf(configuration, '/algorithm/swarm/x := 1', '//x := 1', '/constants[1]/value := 1');

        // then
        expect(problems).toEqual([
            "(override 1):1:18: The path \"/algorithm/swarm/x\" selects a place that an override cannot change: it is in "
            + "the value of the constant 'shared': set the attributes that use the constant instead.",
            "(override 2):1:3: The path \"//x\" selects no place: '//' and '*' do not walk into the constants of the "
            + 'module.',
            "(override 3):1:15: The path \"/constants[1]/value\" selects a place that an override cannot change: it is "
            + "in the definition of the constant 'shared': set the attributes that use the constant instead."
        ]);
    });

    test('a written place counts, not the place in a constant', async () => {
        // given
        const configuration = search(ATTRIBUTES.replace("'swarm' {}", "'swarm' { 'x' := 3; }"),
                                     "const instance 'swarm' 'shared' := 'swarm' { 'x' := 7; };");

        // when
        const { text, problems } = await override(configuration, '//x := 1');

        // then
        expect(problems).toEqual([]);
        expect(text).toContain("'swarm' := 'swarm' { 'x' := 1; };");
        expect(text).toContain("'swarm' { 'x' := 7; };");
    });

    test('a path that meets a name that links to nothing is an error with the reason', async () => {
        // given
        const configuration = search(ATTRIBUTES.replace("'basic-mover' {", "'basic-mvoer' {"));

        // when
        const problems = await problemsOf(configuration, "//'maximum-iterations' := 1");

        // then
        expect(problems).toEqual(["(override 1):1:1: The path \"//'maximum-iterations'\" cannot be evaluated: the type "
                                  + 'basic-mvoer links to nothing.']);
    });

    test.each([
        ["'values' := ['limit-of-the-run'(), 5.0];", '/algorithm/values[2] := 1.0'],
        ["'matrix' := [[1.0], [2.0]];", '/algorithm/matrix[2] := 0.5'],
        ["'values' := ['pair', 3.0];", '/algorithm/values[2] := 1.0'],
        ["'inputs' := [data 'x', data 'x', data 'y'];", "/algorithm/inputs[3] := data 'z'"]
    ])('a position behind an element that does not give one value is an error in %s', async (attributes, text) => {
        // when
        const problems = await problemsOf(search(`${ATTRIBUTES} ${attributes}`), text);

        // then
        expect(problems).toEqual([`(override 1):1:12: The path "${text.split(' ')[0]}" selects a place that an override `
                                  + "cannot change: The position in '" + text.split('/')[2].split('[')[0] + "' counts "
                                  + 'values of an element that does not give exactly one value of its own, e.g. a '
                                  + "constant with a list, a nested array or a value of the run: set the whole array with "
                                  + "':='."]);
    });

    test('a document that is open in the text documents of the workspace is rejected', async () => {
        // given
        const workspace = new Workspace(true).write({ 'types.dl': TYPES, 'data.ddl': DATA, 'search.ol': search() });
        const document = await workspace.build('search.ol');
        workspace.services.shared.workspace.TextDocuments.set(document.textDocument);

        // when
        const applying = applyOverrides(document, [parseOverride("/algorithm/'size-of-population' := 40")],
                                        workspace.services.shared);

        // then
        await expect(applying).rejects.toThrow('The overrides need a workspace of their own, as in evoal-lang');
        expect(document.textDocument.getText()).toBe(search());
    });

    test('an override with an error does not stop the overrides after it', async () => {
        // when
        const { text, problems } = await override(search(), '/algorithm/unknown := 1',
                                                  "/algorithm/'size-of-population' := 40");

        // then
        expect(problems).toEqual(["(override 1):1:12: The path \"/algorithm/unknown\" selects no place: 'unknown' is "
                                  + "no attribute of 'test-algorithm'."]);
        expect(text).toContain("'size-of-population' := 40;");
    });
});

describe('given several overrides and the messages of the checks', () => {
    /** The attributes with a wrong value of 'c1' in line 14, after an array over three lines. */
    const WRONG_C1 = `
            'size-of-population' := 20;
            'checks' := [ 'iteration-count' {},
                          'evaluation-budget' {} ];
            'mover' := 'basic-mover' { 'c1' := true; };
            'swarm' := 'swarm' {};
            'stopping-criteria' := [ 'iteration-count' {} ];`;

    test('an override changes what an override before it added', async () => {
        // when
        const { text, problems } = await override(search(), '/algorithm/mover/c2 := 2.0', '/algorithm/mover/c2 := 3.0');

        // then
        expect(problems).toEqual([]);
        expect(text).toContain("'c1' := 1.5; 'c2' := 3.0; }");
    });

    test('a message of an overridden value is in the override, one of the file at its line', async () => {
        // when
        const { messages, problems } = await override(search(WRONG_C1),
                                                      "/algorithm/'size-of-population' := 4 *\n\n\n10",
                                                      "/algorithm/'stopping-criteria'[1]/'maximum-iterations' := 2.5");

        // then
        expect(problems).toEqual([]);
        expect(messages).toEqual(["14:48: error: 'c1' expects a real, but the value is a boolean.",
                                  "(override 2):1:59: error: 'maximum-iterations' expects an integer, but the value is "
                                  + '2.5.']);
    });

    test('a message behind a removal keeps its line and column', async () => {
        // when
        const { messages, problems } = await override(search(WRONG_C1), "/algorithm/checks -= [1]");

        // then
        expect(problems).toEqual([]);
        expect(messages).toEqual(["14:48: error: 'c1' expects a real, but the value is a boolean."]);
    });

    test('a position in text that the splice writes is at the last step of the path', async () => {
        // given
        const { text, problems, document, result } = await override(search(), '/algorithm/values := [1.0]');
        const inserted = text.indexOf("'values' := ");

        // when
        const place = result.placeOf(document.textDocument.positionAt(inserted + 2));

        // then
        expect(problems).toEqual([]);
        expect(place).toEqual({ override: 1, line: 0, character: 11 });
    });

    test('the export has the text of the override and the lines of the file', async () => {
        // given
        const { document, result, workspace } = await override(search(),
                                                               "/algorithm/'size-of-population' := 4 *\n\n10");

        // when
        const models = await exportModels(document, workspace.services.shared.imports.ImportedModules,
                                          new Map([[document, result.lineOf]]));

        // then
        const sources = Object.values(models.at(-1)!.elements).filter(source => source.length === 2);
        expect(sources).toContainEqual([11, '4 * 10']);
        expect(sources).toContainEqual([13, '1.5']);
    });
});

describe('given a generator and a machine learning module', () => {
    /** A machine learning module that assesses its model with a 'swarm'. */
    const MODEL = `import "definitions" from 'types';
import "data" from 'data';
module model {
    specify learning-task {
        input features 'x'
        output features 'y'
        learning from ["a.csv"]
        assessing with [ 'swarm' {} ]
        serialise to "m.pson"
    }
    specify model 'test-function' {}
}`;

    /**
     * Applies the override to the machine learning module.
     *
     * @returns The text of the overridden document and the messages of the override.
     */
    async function overrideModel(text: string): Promise<{ text: string; problems: string[] }> {
        const workspace = new Workspace(true).write({ 'types.dl': TYPES, 'data.ddl': DATA, 'model.mll': MODEL });
        const document = await workspace.build('model.mll');
        const result = await applyOverrides(document, [parseOverride(text)], workspace.services.shared);

        return { text: document.textDocument.getText(), problems: result.diagnostics.map(problem => problem.message) };
    }

    test("the count of a 'write' is a target", async () => {
        // given
        const workspace = new Workspace(true).write({ 'run.generator': `module run {
    pipeline 'p' [ ]
    begin
        write "a.csv" with 10 samples from executing ['p'];
    end
}` });
        const document = await workspace.build('run.generator');

        // when
        const result = await applyOverrides(document, [parseOverride('/body/statements[1]/count := 20')],
                                            workspace.services.shared);

        // then
        expect(result.diagnostics).toEqual([]);
        expect(document.textDocument.getText()).toContain('write "a.csv" with 20 samples');
    });

    test.each([
        ["/model := 'swarm' {}", "specify model 'swarm' {}\n"],
        ["/task/resampling[swarm] := 'swarm' { 'x' := 2; }", "assessing with [ 'swarm' { 'x' := 2; } ]"]
    ])('%s changes the module to have %j', async (text, expected) => {
        // when
        const { text: result, problems } = await overrideModel(text);

        // then
        expect(problems).toEqual([]);
        expect(result).toContain(expected);
    });

    test.each([
        ['/validation/name := 1', 'The path "/validation/name" selects a place that an override cannot change: it is '
                                  + 'not written in the file.'],
        ['/task/resampling := []', 'The path "/task/resampling" selects a place that an override cannot change: '
                                   + "'resampling' is a list of the TaskDescription, no value: select one of its "
                                   + 'instances with a type filter or a position.']
    ])('%s is an error', async (text, message) => {
        // when
        const { text: result, problems } = await overrideModel(text);

        // then
        expect(problems).toEqual([message]);
        expect(result).toBe(MODEL);
    });

    /**
     * Applies the override to the generator.
     *
     * @returns The text of the overridden document and the messages of the override.
     */
    async function overrideGenerator(generator: string, text: string): Promise<{ text: string; problems: string[] }> {
        const workspace = new Workspace(true).write({ 'types.dl': TYPES, 'run.generator': generator });
        const document = await workspace.build('run.generator');
        const result = await applyOverrides(document, [parseOverride(text)], workspace.services.shared);

        return { text: document.textDocument.getText(), problems: result.diagnostics.map(problem => problem.message) };
    }

    test.each([
        ['/body/statements[1]/count := 20', 'write 20 samples'],
        ["/body/statements[1]/scheme := 'swarm' { 'x' := 1; }", "split with 'swarm' { 'x' := 1; } into"],
        ['/body/statements[1]/targets[2]/share := 0.3', '"b.csv" with 0.3;']
    ])('%s changes a split of a write', async (text, expected) => {
        // given
        const generator = `import "definitions" from 'types';
module run {
    pipeline 'p' [ ]
    begin
        write 10 samples from executing ['p'] split with 'swarm' {} into "a.csv" with 0.8, "b.csv" with 0.2;
    end
}`;

        // when
        const { text: result, problems } = await overrideGenerator(generator, text);

        // then
        expect(problems).toEqual([]);
        expect(result).toContain(expected);
    });

    describe('given a call with an array of steps', () => {
        /** A generator whose call has an array of steps. */
        const STEPS = `import "definitions" from 'types';
module run {
    begin
        'limit-of-the-run'([step { component 'swarm' { 'x' := 1; } }]);
    end
}`;

        test.each([
            '/body/statements[1]/parameters[1] := 1',
            '/body/statements[1]/parameters[1][1] := 1',
            "/body/statements[1]/parameters += step { component 'swarm' {} }",
            '/body/statements[1]/parameters -= [1]'
        ])('%s is an error', async text => {
            // when
            const { text: result, problems } = await overrideGenerator(STEPS, text);

            // then
            const path = text.split(' ')[0];
            expect(problems).toEqual([`The path "${path}" selects a place that an override cannot change: a step of a `
                                      + 'pipeline is no value, an override cannot replace it.']);
            expect(result).toBe(STEPS);
        });

        test('a value inside a step is a target', async () => {
            // when
            const { text, problems } = await overrideGenerator(STEPS, '/body/statements[1]/parameters[1]/instance/x := 2');

            // then
            expect(problems).toEqual([]);
            expect(text).toContain("component 'swarm' { 'x' := 2; }");
        });
    });

    test('the parameters of a call are no target', async () => {
        // given
        const workspace = new Workspace(true).write({ 'types.dl': TYPES, 'run.generator': `import "definitions" from 'types';
module run {
    begin
        'limit-of-the-run'();
    end
}` });
        const document = await workspace.build('run.generator');

        // when
        const result = await applyOverrides(document, [parseOverride('/body/statements[1]/parameters := 1')],
                                            workspace.services.shared);

        // then
        expect(result.diagnostics.map(diagnostic => diagnostic.message)).toEqual([
            'The path "/body/statements[1]/parameters" selects a place that an override cannot change: \'parameters\' '
            + 'is a list of the Call, no value: select one of its instances with a type filter or a position.'
        ]);
    });
});
