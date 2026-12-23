import { beforeAll, describe, expect, test } from 'vitest';

import { coreDefinitions } from './core-definitions.js';
import { describeDiagnostic, Workspace } from './workspace.js';

const CORE = 'core/de.evoal.core.main';

/** The DL files of EvoAl with `'execute'`, a model, a constant, functions and data. */
const MODULES = {
    'de/evoal/core/base.dl': coreDefinitions(CORE, 'de/evoal/core/base.dl'),
    'de/evoal/core/constraints.dl': coreDefinitions(CORE, 'de/evoal/core/constraints.dl'),
    'de/evoal/pipeline/base.dl': coreDefinitions('plugins/de.evoal.generator.main', 'de/evoal/pipeline/base.dl'),
    'de/evoal/pipeline/split.dl': coreDefinitions('plugins/de.evoal.generator.main', 'de/evoal/pipeline/split.dl'),
    'types.dl': `
        module 'types' {
            type 'model' {}
            const string 'pipeline-name' := "validation";
            def real 'score'();
            def void trace(expression 'value');
        }`,
    'data.ddl': "module 'data' { data: real data 'x'; real data 'y'; }"
};

let workspace: Workspace;

beforeAll(() => {
    workspace = new Workspace().write(MODULES);
});

/**
 * @returns The diagnostics of an MLL module whose learning runs the statements in a loop over `i`.
 */
async function learningDiagnostics(statements: string): Promise<string[]> {
    workspace.write({
        'test.mll': `
            import "definitions" from 'de.evoal.pipeline.base';
            import "definitions" from 'types';
            import "data" from 'data';
            module 'test' {
                specify learning-task {
                    input features 'x'
                    output features 'y'
                    learning from [ "data.csv" ]
                    serialise to "model.pson"
                }
                specify validation steps []
                specify preparation steps []
                specify model 'model' {}
                use cases
                    specify learning begin for i in [1] begin ${statements} end end;
                    specify predicting begin end;
                end
            }`
    });
    const diagnostics = await workspace.validate('test.mll');

    return diagnostics.map(describeDiagnostic);
}

describe("given 'execute' in a use case of an MLL file", () => {
    test.each([
        "'execute'('validation');",
        "'execute'('preparation');",
        "'execute'('predicting');",
        "'execute'([pipeline 'validation']);",
        "'execute'([pipeline 'validation', pipeline 'preparation']);",
        "trace(\"validation\");",
        "trace(['validation']);"
    ])('%s has no error', async statement => {
        // when
        const diagnostics = await learningDiagnostics(statement);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        'i',
        '1',
        '[]',
        "['validation']",
        '["validation"]',
        "'score'()",
        '"validation"',
        '"vali" + "dation"',
        '"validation" + i',
        'i + "validation"',
        "'pipeline-name'"
    ])('%s is no pipeline or array of steps', async argument => {
        // when
        const diagnostics = await learningDiagnostics(`'execute'(${argument});`);

        // then
        expect(diagnostics).toEqual([
            `error: ${argument} is no pipeline or array of steps, e.g. 'validation' or [pipeline 'validation'].`
        ]);
    });

    test.each(["'execute'();", "'execute'('validation', 'preparation');"])(
        '%s has only the error of its number of arguments', async statement => {
            // when
            const diagnostics = await learningDiagnostics(statement);

            // then
            expect(diagnostics).toHaveLength(1);
            expect(diagnostics[0]).toContain("'execute' expects 1 argument");
        });

    test("a name that links to nothing has only the error of its link", async () => {
        // when
        const diagnostics = await learningDiagnostics("'execute'('missing');");

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).not.toContain('is no pipeline');
    });
});

describe("given 'execute' in a generator file", () => {
    test('the name of a pipeline as a string has no error', async () => {
        // given
        const text = `
            import "definitions" from 'de.evoal.pipeline.base';
            module 'test' {
                pipeline 'main' []
                begin
                    'execute'("main");
                    'execute'('main');
                end
            }`;

        // when
        const diagnostics = await workspace.write({ 'test.generator': text }).validate('test.generator');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([]);
    });
});
