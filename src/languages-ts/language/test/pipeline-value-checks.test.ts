import { beforeEach, describe, expect, test } from 'vitest';

import { describeDiagnostic, Workspace } from './workspace.js';

const DEFINITIONS = `
    module 'types' {
        type 'model' {}
        type 'source' { 'start' : real; 'starts' : array real; }
        def void 'execute'(expression 'pipeline');
        def void 'generate'(string 'file', array literal 'pipelines');
        def void 'wait'(real 'seconds');
        def real 'twice'(expression 'value');
    }`;

let workspace: Workspace;

beforeEach(() => {
    const data = "module 'data' { data: real data 'x'; real data 'y'; }";
    workspace = new Workspace().write({ 'types.dl': DEFINITIONS, 'data.ddl': data });
});

/**
 * @returns The message for the pipeline that is used as a value.
 */
function messageFor(name: string): string {
    return `error: '${name}' is a pipeline and has no value. Name a constant or write a value here.`;
}

describe('given a generator file with a pipeline', () => {
    /**
     * @returns The diagnostics of a generator module with the constants, the attributes of its step and the statements.
     */
    async function generatorDiagnostics(constants: string,
                                        attributes: string,
                                        statements: string): Promise<string[]> {
        workspace.write({
            'test.generator': `
                import "definitions" from 'types';
                import "data" from 'data';
                module 'test' {
                    ${constants}
                    pipeline 'steps' [
                        step { component 'source' { ${attributes} } writes [data 'x']; }
                    ]
                    begin ${statements} end
                }`
        });
        const diagnostics = await workspace.validate('test.generator');

        return diagnostics.map(describeDiagnostic);
    }

    const valid = "'start' := 1.0; 'starts' := [1.0];";

    test.each([
        "const real 'wrong' := 'steps';",
        "const expression 'wrong' := 'steps';",
        "const array real 'wrong' := ['steps'];",
        "const real 'wrong' := 1.0 + 'steps';",
        "const real 'wrong' := 'twice'('steps');"
    ])('%s is an error', async constant => {
        // when
        const diagnostics = await generatorDiagnostics(constant, valid, '');

        // then
        expect(diagnostics).toEqual([messageFor('steps')]);
    });

    test.each([
        "'start' := 'steps'; 'starts' := [1.0];",
        "'start' := 'steps' + 1.0; 'starts' := [1.0];",
        "'start' := 1.0; 'starts' := ['steps'];"
    ])('the attributes %s of a step are an error', async attributes => {
        // when
        const diagnostics = await generatorDiagnostics('', attributes, '');

        // then
        expect(diagnostics).toEqual([messageFor('steps')]);
    });

    test.each([
        "'wait'('steps');",
        "write \"a.csv\" with 'steps' samples from executing ['steps'];",
        "for i in [1 to 'steps' increment by 1] begin 'wait'(1.0); end"
    ])('the statement %s is an error', async statement => {
        // when
        const diagnostics = await generatorDiagnostics('', valid, statement);

        // then
        expect(diagnostics).toEqual([messageFor('steps')]);
    });

    test.each([
        "'execute'('steps');",
        "'generate'(\"a.csv\", ['steps']);",
        "for p in ['steps'] begin 'execute'(p); end",
        "write \"a.csv\" with 5 samples from executing ['steps'];"
    ])('the statement %s, which names the pipeline, has no error', async statement => {
        // when
        const diagnostics = await generatorDiagnostics('', valid, statement);

        // then
        expect(diagnostics).toEqual([]);
    });
});

describe('given an MLL file', () => {
    /**
     * @returns The diagnostics of an MLL module with the constant, the sections and the statements of the learning.
     */
    async function learningDiagnostics(constant: string, sections: string, statements: string): Promise<string[]> {
        workspace.write({
            'test.mll': `
                import "definitions" from 'types';
                import "data" from 'data';
                module 'test' {
                    ${constant}
                    specify learning-task {
                        input features 'x'
                        output features 'y'
                        learning from [ "data.csv" ]
                        serialise to "model.pson"
                    }
                    ${sections}
                    specify model 'model' {}
                    use cases
                        specify learning begin ${statements} end;
                    end
                }`
        });
        const diagnostics = await workspace.validate('test.mll');

        return diagnostics.map(describeDiagnostic);
    }

    test.each(['specify validation steps []', ''])(
        "the pipeline 'validation' as the value of a constant is one error with the sections '%s'",
        async sections => {
            // when
            const diagnostics = await learningDiagnostics("const real 'wrong' := 'validation';", sections, '');

            // then: a missing section has no warning as well
            expect(diagnostics).toEqual([messageFor('validation')]);
        });

    test('a statement can name the pipeline', async () => {
        // when
        const diagnostics = await learningDiagnostics('', 'specify validation steps []', "'execute'('validation');");

        // then
        expect(diagnostics).toEqual([]);
    });
});
