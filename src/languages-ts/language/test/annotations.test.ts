import { URI } from 'langium';
import { beforeEach, describe, expect, test } from 'vitest';

import { JAR_SCHEME } from '../src/definition-source.js';
import { CONSTRAINTS } from './core-definitions.js';
import { describeDiagnostic, Workspace } from './workspace.js';

let workspace: Workspace;

beforeEach(() => {
    workspace = new Workspace().write(CONSTRAINTS);
});

/**
 * @returns The diagnostics of a DL module `test` with the text inside, which imports the annotation types.
 */
async function diagnosticsOf(text: string): Promise<string[]> {
    const path = 'test.dl';
    const module = `import "definitions" from 'de.evoal.core.constraints'; module 'test' { ${text} }`;
    const diagnostics = await workspace.write({ [path]: module }).validate(path);

    return diagnostics.map(describeDiagnostic);
}

/**
 * @returns The definition of a type `T` whose attribute `x` has the annotations.
 */
function typeWith(annotations: string, type: string): string {
    return `type 'T' { ${annotations} 'x' : ${type}; }`;
}

/**
 * @returns The diagnostics of an instance of a type `T` whose attribute `x` has the annotations and the value.
 */
function valueDiagnostics(annotations: string, type: string, value: string): Promise<string[]> {
    return diagnosticsOf(`${typeWith(annotations, type)} const instance 'T' 'i' := 'T' { 'x' := ${value}; };`);
}

describe('given the boundaries of an attribute', () => {
    test.each([
        ['@LowerBoundary { boundary := 0; }', 'real', '0.0'],
        ['@LowerBoundary { boundary := 0; inclusive := false; }', 'real', '0.1'],
        ['@UpperBoundary { boundary := 1.0; }', 'real', '1'],
        ['@UpperBoundary { boundary := 5 / 2; }', 'real', '2.5'],
        ['@LowerBoundary { boundary := 0; } @UpperBoundary { boundary := 1; }', 'array real', '[0, 0.5, 1]'],
        ['@LowerBoundary { boundary := 0; }', 'array array integer', '[[1], [], [0]]'],
        ['@UpperBoundary { boundary := 2; }', 'integer', '5 / 2 - 0.5'],
        // a value that is only known during the run
        ['@LowerBoundary { boundary := 0; }', 'real', "'f'()"]
    ])('%s accepts the %s %s', async (annotations, type, value) => {
        // given
        const text = `def real 'f'(); ${typeWith(annotations, type)}
                      const instance 'T' 'i' := 'T' { 'x' := ${value}; };`;

        // when
        const diagnostics = await diagnosticsOf(text);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['@UpperBoundary { boundary := 1.0; }', 'real', '1.3', 'is 1.3, but must be <= 1.0'],
        ['@UpperBoundary { boundary := 1.0; inclusive := false; }', 'real', '1', 'is 1, but must be < 1.0'],
        ['@LowerBoundary { boundary := 0; }', 'real', '-1.0E-5', 'is -1.0E-5, but must be >= 0'],
        ['@LowerBoundary { boundary := 0; inclusive := false; }', 'integer', '0', 'is 0, but must be > 0'],
        ['@LowerBoundary { boundary := 0; }', 'array integer', '[1, -2, -3]',
         'has the element [1] = -2, but must be >= 0'],
        ['@UpperBoundary { boundary := 4; }', 'array array real', '[[1], [5.0]]',
         'has the element [1][0] = 5.0, but must be <= 4'],
        ['@LowerBoundary { boundary := 1m; }', 'real', '1µ', 'is 1.0E-6, but must be >= 0.001']
    ])('%s rejects the %s %s', async (annotations, type, value, message) => {
        // when
        const diagnostics = await valueDiagnostics(annotations, type, value);

        // then
        expect(diagnostics).toEqual([`error: 'x' ${message}.`]);
    });

    test('the integer result of a division is compared where an integer is expected', async () => {
        // when
        const diagnostics = await valueDiagnostics('@LowerBoundary { boundary := 3; }', 'integer', '5 / 2');

        // then
        expect(diagnostics).toContain("error: 'x' is 2, but must be >= 3.");
    });
});

describe('given the number of elements of an attribute', () => {
    test.each([
        ['@MinimumNumberOfElements { bound := 1; }', '[]', 'has 0 elements, but needs at least 1'],
        ['@MinimumNumberOfElements { bound := 2; }', '[1]', 'has 1 element, but needs at least 2'],
        ['@MaximumNumberOfElements { bound := 2; }', '[1, 2, 3]', 'has 3 elements, but may have at most 2']
    ])('%s rejects %s', async (annotation, value, message) => {
        // when
        const diagnostics = await valueDiagnostics(annotation, 'array integer', value);

        // then
        expect(diagnostics).toEqual([`error: 'x' ${message}.`]);
    });

    test.each([
        ['@MinimumNumberOfElements { bound := 1; }', '[1]'],
        ['@MaximumNumberOfElements { bound := 2; }', '[]']
    ])('%s accepts %s', async (annotation, value) => {
        // when
        const diagnostics = await valueDiagnostics(annotation, 'array integer', value);

        // then
        expect(diagnostics).toEqual([]);
    });
});

describe('given annotations', () => {
    test('the severity of the annotation is the one of the violation', async () => {
        // given
        const annotation = '@UpperBoundary { boundary := 1; severity := Severity.warning; }';

        // when
        const diagnostics = await valueDiagnostics(annotation, 'integer', '2');

        // then
        expect(diagnostics).toEqual(["warning: 'x' is 2, but must be <= 1."]);
    });

    test('a violation is reported at the value', async () => {
        // given
        const text = `${typeWith('@UpperBoundary { boundary := 1; }', 'integer')}
            const instance 'T' 'i' := 'T' { 'x' := 1 + 1; };`;
        const path = 'position/test.dl';
        const module = `import "definitions" from 'de.evoal.core.constraints'; module 'test' { ${text} }`;

        // when
        const [diagnostic] = await workspace.write({ [path]: module }).validate(path);

        // then
        expect(diagnostic.range.start.character).toBe(module.split('\n')[1].indexOf('1 + 1'));
    });

    test('an inherited attribute keeps its annotations', async () => {
        // given
        const text = `${typeWith('@UpperBoundary { boundary := 1; }', 'integer')}
            type 'U' extends 'T' {}
            const instance 'U' 'i' := 'U' { 'x' := 2; };`;

        // when
        const diagnostics = await diagnosticsOf(text);

        // then
        expect(diagnostics).toEqual(["error: 'x' is 2, but must be <= 1."]);
    });

    test('the default of an attribute is checked in its type, not at each instance', async () => {
        // given
        const type = typeWith('@UpperBoundary { boundary := 1; }', 'integer := 2');
        const text = `${type} const instance 'T' 'i' := 'T' {};`;

        // when
        const diagnostics = await diagnosticsOf(text);

        // then
        expect(diagnostics).toEqual(["error: 'x' is 2, but must be <= 1."]);
    });

    test.each([
        ['@MinimumNumberOfElements { bound := 1; }', '[]', 'has 0 elements, but needs at least 1'],
        ['@MaximumNumberOfElements { bound := 2; }', '[1, 2, 3]', 'has 3 elements, but may have at most 2']
    ])('the default of an attribute is checked against %s in its type, not at each instance',
       async (annotation, value, message) => {
           // given
           const text = `type 'T' { ${annotation} 'x' : array integer := ${value}; } const instance 'T' 'i' := 'T' {};`;

           // when
           const diagnostics = await diagnosticsOf(text);

           // then
           expect(diagnostics).toEqual([`error: 'x' ${message}.`]);
       });

    test.each([
        ['@UpperBoundary { boundary := 1; severity := Severity.warning; }', 'integer', '2',
         "'x' is 2, but must be <= 1"],
        ['@MinimumNumberOfElements { bound := 1; severity := Severity.warning; }', 'array integer', '[]',
         "'x' has 0 elements, but needs at least 1"]
    ])('a default that violates %s gives a warning', async (annotation, type, value, message) => {
        // given
        const text = `type 'T' { ${annotation} 'x' : ${type} := ${value}; } const instance 'T' 'i' := 'T' {};`;

        // when
        const diagnostics = await diagnosticsOf(text);

        // then
        expect(diagnostics).toEqual([`warning: ${message}.`]);
    });

    test('the annotations of an annotation are checked', async () => {
        // when
        const diagnostics = await diagnosticsOf("@Literature { keys := []; } type 'T' {}");

        // then
        expect(diagnostics).toEqual(["error: 'keys' has 0 elements, but needs at least 1."]);
    });

    test('the arguments of a call are checked against the annotations of the parameters', async () => {
        // given
        const text = `
            def integer 'weigh'(@UpperBoundary { boundary := 1.0; } real 'weight', real 'other');
            const expression 'first' := 'weigh'(1.5, 2.0);
            const expression 'valid' := 'weigh'(0.5, 2.0);`;

        // when
        const diagnostics = await diagnosticsOf(text);

        // then
        expect(diagnostics).toEqual(["error: The parameter 'weight' of 'weigh' is 1.5, but must be <= 1.0."]);
    });

    test('only the arguments with a parameter are checked', async () => {
        // given
        const text = `
            def integer 'weigh'(real 'other', @UpperBoundary { boundary := 1.0; } real 'weight');
            const expression 'few' := 'weigh'(2.0);
            const expression 'many' := 'weigh'(2.0, 1.5, 3.0);`;

        // when
        const diagnostics = await diagnosticsOf(text);

        // then
        expect(diagnostics).toEqual([
            "error: 'weigh' expects 2 arguments, but gets 1. Missing: 'weight' (a real).",
            "error: 'weigh' expects 2 arguments, but gets 3.",
            "error: The parameter 'weight' of 'weigh' is 1.5, but must be <= 1.0."
        ]);
    });

    test('an argument is checked against each annotation of its parameter', async () => {
        // given
        const text = `
            def integer 'weigh'(@LowerBoundary { boundary := 0.0; } @UpperBoundary { boundary := 1.0; } real 'weight');
            const expression 'low' := 'weigh'(-0.5);
            const expression 'valid' := 'weigh'(0.5);
            const expression 'high' := 'weigh'(1.5);`;

        // when
        const diagnostics = await diagnosticsOf(text);

        // then
        expect(diagnostics).toEqual([
            "error: The parameter 'weight' of 'weigh' is -0.5, but must be >= 0.0.",
            "error: The parameter 'weight' of 'weigh' is 1.5, but must be <= 1.0."
        ]);
    });

    test('an invalid annotation of a parameter is reported once, where it is written, not at the calls', async () => {
        // given
        const text = `
            def integer 'f'(@UpperBoundary { boundary := "a"; } real 'x');
            const expression 'first' := 'f'(2.0);
            const expression 'second' := 'f'(3.0);`;
        const module = `import "definitions" from 'de.evoal.core.constraints'; module 'test' { ${text} }`;

        // when
        const diagnostics = await workspace.write({ 'test.dl': module }).validate('test.dl');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([
            "error: The annotation @UpperBoundary is invalid: The boundary of a boundary annotation has to be a "
            + 'number, but is \'a\'.'
        ]);
        expect(diagnostics[0].range.start.character).toBe(module.split('\n')[1].indexOf('@UpperBoundary'));
    });

    test('a call of a function that links to nothing has only the error of the name', async () => {
        // when
        const diagnostics = await diagnosticsOf("const expression 'c' := 'missing'(1.5);");

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });

    // Java reported an information that it does not check the argument. Langium reports nothing, as for any value that
    // is only known during the run, so that no tool reports it.
    test('a loop variable in the argument of a call in a generator file is not checked, a literal is', async () => {
        // given
        workspace.write({
            'functions.dl': `
                import "definitions" from 'de.evoal.core.constraints';
                module 'functions' {
                    def void 'group'(@MinimumNumberOfElements { bound := 2; } array integer 'values');
                    def void 'weigh'(@UpperBoundary { boundary := 1.0; } real 'weight');
                }`,
            'test.generator': `
                import "definitions" from 'functions';
                module 'test' {
                    begin
                        'group'([1]);
                        'weigh'(1.5);
                        for i in [1] begin
                            'group'([i]);
                            'group'([2]);
                        end
                        for w in [1.5] begin
                            'weigh'(w);
                        end
                    end
                }`
        });

        // when
        const diagnostics = await workspace.validate('test.generator');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([
            "error: The parameter 'values' of 'group' has 1 element, but needs at least 2.",
            "error: The parameter 'weight' of 'weigh' is 1.5, but must be <= 1.0.",
            "error: The parameter 'values' of 'group' has 1 element, but needs at least 2."
        ]);
    });

    test('an invalid annotation is reported once, where it is written', async () => {
        // given
        const definitions = `
            import "definitions" from 'de.evoal.core.constraints';
            module 'types' { ${typeWith('@UpperBoundary { boundary := "a"; }', 'integer')} }`;
        workspace.write({ 'types.dl': definitions, 'use.dl': `
            import "definitions" from 'types';
            module 'use' {
                const instance 'T' 'i' := 'T' { 'x' := 2; };
                const instance 'T' 'j' := 'T' { 'x' := 3; };
            }` });

        // when
        const inDefinition = await workspace.validate('types.dl');
        const inUse = await workspace.validate('use.dl');

        // then
        expect(inDefinition.map(describeDiagnostic)).toEqual([
            "error: The annotation @UpperBoundary is invalid: The boundary of a boundary annotation has to be a "
            + "number, but is 'a'."
        ]);
        expect(inUse).toEqual([]);
    });

    test.each([
        ["@LowerBoundary { boundary := data 'x'; }", "'boundary' expects a literal, but the value is the data 'x'."],
        ['@LowerBoundary { boundary := [1]; }', "'boundary' expects a literal, but the value is an array."],
        ['@MinimumNumberOfElements { bound := 1.5; }', "'bound' expects an integer, but the value is 1.5."]
    ])('%s has only the error of its type', async (annotation, message) => {
        // given
        workspace.write({
            'data.ddl': "module 'data' { data: real data 'x'; }",
            'test.ddl': `
                import "definitions" from 'de.evoal.core.constraints';
                import "data" from 'data';
                module 'test' { data: ${annotation} real data 'y'; }`
        });

        // when
        const diagnostics = await workspace.validate('test.ddl');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([`error: ${message}`]);
    });

    test.each([
        ['@LowerBoundary { boundary := 1; }', 'integer', '0.5', "'x' expects an integer, but the value is 0.5."],
        ['@LowerBoundary { boundary := 1; }', 'array integer', '[0, 0.5]',
         "'x' expects an integer, but the value is 0.5."],
        ['@MinimumNumberOfElements { bound := 3; }', 'array integer', '[1, "a"]',
         '\'x\' expects an integer, but the value is the string "a".']
    ])('%s is not checked for a value of %s with a wrong type: %s', async (annotation, type, value, message) => {
        // when
        const diagnostics = await valueDiagnostics(annotation, type, value);

        // then
        expect(diagnostics).toEqual([`error: ${message}`]);
    });

    test('a wrong type inside an instance does not hide the annotations of its container', async () => {
        // when
        const diagnostics = await diagnosticsOf(`
            type 'part' { 'n' : integer; }
            type 'T' { @MinimumNumberOfElements { bound := 2; } 'x' : array instance 'part'; }
            const instance 'T' 'i' := 'T' { 'x' := ['part' { 'n' := "a"; }]; };`);

        // then
        expect(diagnostics).toEqual([
            "error: 'x' has 1 element, but needs at least 2.",
            'error: \'n\' expects an integer, but the value is the string "a".'
        ]);
    });

    test('an annotation without its value has only the error of the missing value', async () => {
        // when
        const diagnostics = await valueDiagnostics('@UpperBoundary {}', 'integer', '2');

        // then
        expect(diagnostics).toEqual(["error: The attribute 'boundary' of 'UpperBoundary' needs a value."]);
    });

    test('an annotation with a misspelled attribute has only the error of the name', async () => {
        // when
        const diagnostics = await valueDiagnostics('@UpperBoundary { boundary := 1; severty := Severity.warning; }',
                                                   'integer', '2');

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });

    test('an annotation type that is annotated with itself is checked', async () => {
        // when
        const diagnostics = await diagnosticsOf(`
            @MultiVariateConstraint { 'expression' := self.'v' > 1; }
            @C { 'v' := self.'v'; }
            type C extends Constraint { 'v' : integer; }`);

        // then
        expect(diagnostics).toEqual(["hint: The language packages have no check for @C."]);
    });

    test('a change of an annotation in an imported file checks the values again', async () => {
        // given
        const definitionsWith = (boundary: number) => `
            import "definitions" from 'de.evoal.core.constraints';
            module 'types' { ${typeWith(`@UpperBoundary { boundary := ${boundary}; }`, 'integer')} }`;
        workspace.write({
            'types.dl': definitionsWith(1),
            'use.dl': `
                import "definitions" from 'types';
                module 'use' { const instance 'T' 'i' := 'T' { 'x' := 2; }; }`
        });
        const document = await workspace.update('use.dl');
        const before = document.diagnostics ?? [];

        // when
        await workspace.write({ 'types.dl': definitionsWith(5) }).update('types.dl');

        // then
        expect(before.map(describeDiagnostic)).toEqual(["error: 'x' is 2, but must be <= 1."]);
        expect(document.diagnostics).toEqual([]);
    });

    test('a change of a constant in an imported file checks the values that use it again', async () => {
        // given
        const definitionsWith = (value: number) => `
            import "definitions" from 'de.evoal.core.constraints';
            module 'types' {
                ${typeWith('@UpperBoundary { boundary := 5; }', 'integer')}
                const integer 'base' := ${value};
                const integer 'next' := 'base' + 1;
            }`;
        workspace.write({
            'types.dl': definitionsWith(5),
            'use.dl': `
                import "definitions" from 'types';
                module 'use' { const instance 'T' 'i' := 'T' { 'x' := 'next'; }; }`
        });
        const document = await workspace.update('use.dl');
        const before = document.diagnostics ?? [];

        // when
        await workspace.write({ 'types.dl': definitionsWith(4) }).update('types.dl');

        // then
        expect(before.map(describeDiagnostic)).toEqual(["error: 'x' is 6, but must be <= 5."]);
        expect(document.diagnostics).toEqual([]);
    });
});

describe('given annotation types without a check', () => {
    const definition = "type 'Documented' extends Constraint {}";

    test('an unknown one gets a hint where the annotation is written, not at the values', async () => {
        // when
        const diagnostics = await diagnosticsOf(`${definition} ${typeWith('@Documented {}', 'integer')}
            const instance 'T' 'i' := 'T' { 'x' := 2; };`);

        // then
        expect(diagnostics).toEqual(['hint: The language packages have no check for @Documented.']);
    });

    test('an unknown one in a jar gets no hint', async () => {
        // given
        const { LangiumDocumentFactory, LangiumDocuments, DocumentBuilder } = workspace.services.shared.workspace;
        const uri = URI.from({ scheme: JAR_SCHEME, path: '/core.jar!test.dl' });
        const text = `import "definitions" from 'de.evoal.core.constraints'; module 'test' {
            ${definition} ${typeWith('@Documented {}', 'integer')} }`;
        const document = LangiumDocumentFactory.fromString(text, uri);
        LangiumDocuments.addDocument(document);

        // when
        await DocumentBuilder.build([document], { validation: true });

        // then
        expect(document.diagnostics).toEqual([]);
    });

    test.each([
        "@Literature { keys := [\"a\"]; } type 'T' {}",
        "@RequiresFitnessComponents {} type 'T' {}",
        "type 'T' { @Scale { scale := 'measurement-scale.cardinal'; } 'x' : real; }"
    ])('%s has no check by design and no hint', async text => {
        // when
        const diagnostics = await diagnosticsOf(text);

        // then
        expect(diagnostics).toEqual([]);
    });
});
