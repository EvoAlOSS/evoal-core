import { beforeEach, describe, expect, test } from 'vitest';

import { describeDiagnostic, Workspace } from './workspace.js';

const DEFINITIONS = `
    module 'types' {
        type 'model' {}
        def void 'execute'(expression 'pipeline');
    }`;

let workspace: Workspace;

beforeEach(() => {
    const data = "module 'data' { data: real data 'x'; real data 'y'; }";
    workspace = new Workspace().write({ 'types.dl': DEFINITIONS, 'data.ddl': data });
});

/**
 * @returns The diagnostics of an MLL module with the sections and the statements of the learning.
 */
async function learningDiagnostics(sections: string, statements: string): Promise<string[]> {
    workspace.write({
        'test.mll': `
            import "definitions" from 'types';
            import "data" from 'data';
            module 'test' {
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

describe('given a pipeline of a section of an MLL file', () => {
    const statements = [
        "'execute'([pipeline 'validation']);",
        "'execute'('validation');",
        "write \"a.csv\" with all samples from executing ['validation'];"
    ];

    test.each(statements)('%s has no warning if the file has the section', async statement => {
        // when
        const diagnostics = await learningDiagnostics('specify validation steps []', statement);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each(statements)('%s is a warning if the section is missing', async statement => {
        // when
        const diagnostics = await learningDiagnostics('specify preparation steps []', statement);

        // then
        expect(diagnostics).toEqual([
            "warning: The module does not specify validation steps, so the pipeline 'validation' is empty."
        ]);
    });

    test('a missing section that nothing names has no warning', async () => {
        // when
        const diagnostics = await learningDiagnostics('', '');

        // then
        expect(diagnostics).toEqual([]);
    });
});
