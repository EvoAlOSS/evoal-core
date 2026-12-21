import { beforeEach, describe, expect, test } from 'vitest';

import { describeDiagnostic, linksOf, Workspace } from './workspace.js';

const LEARNING_TASK = `specify learning-task {
    input features 'x' output features 'y' learning from ["d.csv"] serialise to "m.pson"
}`;

/** The files that the modules with constants import. */
const FILES = {
    'types.dl': `module 'types' {
        type 'T' { 'a' : real; }
        const real 'limit' := 1.0;
    }`,
    'space.ddl': `module 'space' {
        const real 'limit' := 2.0;
        const data 'chosen' := data 'x';
        data: quotient real data 'x'; quotient real data 'y';
    }`,
    'shared.ol': `
        import "data" from 'space';
        module 'shared' { const real 'rate' := 0.5; }`
};

let workspace: Workspace;

beforeEach(() => {
    workspace = new Workspace().write(FILES);
});

/**
 * @returns The errors of the file with the text.
 */
async function errorsOf(path: string, text: string): Promise<string[]> {
    const diagnostics = await workspace.write({ [path]: text }).validate(path);

    return diagnostics.map(describeDiagnostic)
                      .filter(diagnostic => diagnostic.startsWith('error'));
}

describe('given a name of a constant', () => {
    /**
     * @returns The links of the values of the constants in the module.
     */
    async function valuesOf(path: string, text: string): Promise<string[]> {
        const document = await workspace.write({ [path]: text }).build(path);

        return linksOf(document).filter(link => link.includes('ConstantDefinition') || link.includes('(none)'));
    }

    test.each([
        ['test.ddl', ''],
        ['test.ol', ''],
        ['test.generator', 'begin end'],
        ['test.mll', `${LEARNING_TASK} specify model 'm' {}`]
    ])('%s finds its own constants and those of the modules that it imports', async (path, contents) => {
        // when
        const links = await valuesOf(path, `
            import "definitions" from 'types';
            import "data" from 'space';
            module 'test' {
                const real 'own' := 'later' + 'types.limit' + 'space'.'limit' + 'limit';
                const data 'target' := 'chosen';
                const real 'later' := 1.0;
                ${contents}
            }`);

        // then: two imported modules define 'limit', so the short name finds none of them
        expect(links.filter(link => !link.includes("'m'"))).toEqual([
            "'later' -> ConstantDefinition test.later",
            "'types.limit' -> ConstantDefinition types.limit",
            "'space'.'limit' -> ConstantDefinition space.limit",
            "'limit' -> (none)",
            "'chosen' -> ConstantDefinition space.chosen"
        ]);
    });

    test('an OL file finds the constants of an imported OL file, but not those that this file imports', async () => {
        // when
        const links = await valuesOf('test.ol', `
            import "optimisation" from 'shared';
            module 'test' { const array real 'all' := ['rate', 'limit']; }`);

        // then
        expect(links).toEqual(["'rate' -> ConstantDefinition shared.rate", "'limit' -> (none)"]);
    });

    test('a constant of the module hides an imported one, which its full name finds', async () => {
        // when
        const links = await valuesOf('test.ddl', `
            import "definitions" from 'types';
            module 'test' {
                const real 'limit' := 'types.limit' / 2;
                const real 'half' := 'limit' / 2;
            }`);

        // then
        expect(links).toEqual([
            "'types.limit' -> ConstantDefinition types.limit",
            "'limit' -> ConstantDefinition test.limit"
        ]);
    });

    test('a loop variable hides a constant in the body of its loop', async () => {
        // when
        const document = await workspace.write({
            'functions.dl': "module 'functions' { def void 'f'(real 'v'); }",
            'test.generator': `
                import "definitions" from 'functions';
                module 'test' {
                    const real 'i' := 3.0;
                    begin
                        for i in [1.0 to i increment by 1.0] begin 'f'(i); end
                        'f'(i);
                    end
                }`
        }).build('test.generator');

        // then
        expect(linksOf(document).filter(link => link.startsWith('i '))).toEqual([
            'i -> ConstantDefinition test.i',
            'i -> NamedVariable i in line 6',
            'i -> ConstantDefinition test.i'
        ]);
    });
});

describe('given constants with the same name in one module', () => {
    test.each([
        ['test.dl', "type 'U' {}"],
        ['test.ddl', "data: real data 'x';"],
        ['test.ol', ''],
        ['test.generator', 'begin end']
    ])('%s has an error at each but the first', async (path, contents) => {
        // when
        const errors = await errorsOf(path, `module 'test' {
            const real 'a' := 1.0; const string 'a' := "a"; const real 'b' := 1.0; const real 'a' := 2.0;
            ${contents}
        }`);

        // then
        const message = "error: The constant 'a' is defined twice in 'test'.";
        expect(errors).toEqual([message, message]);
    });

    test('a constant and data of the same name have no error', async () => {
        // when
        const errors = await errorsOf('test.ddl', `module 'test' {
            const real 'x' := 1.0;
            data: real data 'x';
        }`);

        // then
        expect(errors).toEqual([]);
    });
});

describe('given a constant with the name of a pipeline', () => {
    test('a generator file has an error at the constant', async () => {
        // when
        const errors = await errorsOf('test.generator', `module 'test' {
            const real 'p' := 1.0; const real 'q' := 1.0;
            pipeline 'p' []
            begin end
        }`);

        // then
        expect(errors).toEqual(["error: The constant 'p' has the same name as a pipeline of the module. Rename it."]);
    });

    /**
     * @returns The errors of an MLL module with the constant and the sections. Its model has a type that is missing.
     */
    async function learningErrors(name: string, sections: string): Promise<string[]> {
        const errors = await errorsOf('test.mll', `
            import "data" from 'space';
            module 'test' {
                const real '${name}' := 1.0;
                ${LEARNING_TASK}
                ${sections}
                specify model 'm' {}
            }`);

        return errors.filter(error => !error.includes("'m'"));
    }

    test.each(['validation', 'preparation'])("an MLL file has an error for '%s'", async name => {
        // when
        const written = await learningErrors(name, `specify ${name} steps []`);
        const missing = await learningErrors(name, '');

        // then
        const message = `error: The constant '${name}' has the same name as a pipeline of the module.`;
        expect(written).toEqual([`${message} Rename it.`]);
        expect(missing).toEqual([
            `${message} Every MLL module has the pipeline '${name}', also without the section '${name}'. Rename it.`
        ]);
    });
});

describe('given an imported constant with the full name of a pipeline', () => {
    const LEVEL = "module 'search' { const real 'level' := 1.0; }";

    /**
     * @returns The text of a generator module that runs its pipeline 'level' and has a constant with the value.
     */
    function generatorWith(module: string, value: string): string {
        return `
            import "data" from 'search';
            import "definitions" from 'functions';
            module '${module}' {
                const real 'mine' := ${value};
                pipeline 'level' []
                begin 'execute'('level'); end
            }`;
    }

    beforeEach(() => {
        workspace.write({ 'functions.dl': "module 'functions' { def void 'execute'(expression 'pipeline'); }" });
    });

    test('a generator file has an error at the import', async () => {
        // given
        workspace.write({ 'search.ddl': LEVEL, 'search.generator': generatorWith('search', '1.0') });

        // when
        const diagnostics = await workspace.validate('search.generator');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([
            "error: The constant 'search.level' of the module 'search' has the same full name as the pipeline 'level' "
            + 'of this module, so it has no name in this file. Rename one of them.'
        ]);
        expect(diagnostics[0].range.start.line).toBe(1);
    });

    test('a module with another name has no error: the pipeline hides only the short name', async () => {
        // given
        workspace.write({ 'search.ddl': LEVEL, 'test.generator': generatorWith('test', "'search.level'") });

        // when
        const document = await workspace.build('test.generator');
        const diagnostics = await workspace.validate('test.generator');

        // then
        const links = linksOf(document);
        expect(links).toContain("'search.level' -> ConstantDefinition search.level");
        expect(links).toContain("'level' -> PipelineDefinition test.level");
        expect(diagnostics).toEqual([]);
    });

    test.each(['validation', 'preparation'])("an MLL file has an error for '%s'", async name => {
        // given
        workspace.write({ 'search.ddl': `module 'search' { const real '${name}' := 1.0; }` });
        const contents = (sections: string) => `
            import "data" from 'space';
            import "data" from 'search';
            module 'search' { ${LEARNING_TASK} ${sections} specify model 'm' {} }`;

        // when
        const written = await errorsOf('search.mll', contents(`specify ${name} steps []`));
        const missing = await errorsOf('search.mll', contents(''));

        // then
        const message = `error: The constant 'search.${name}' of the module 'search' has the same full name as the `
                        + `pipeline '${name}' of this module, so it has no name in this file.`;
        const reason = `Every MLL module has the pipeline '${name}', also without the section '${name}'.`;
        expect(written.filter(error => !error.includes("'m'"))).toEqual([`${message} Rename one of them.`]);
        expect(missing.filter(error => !error.includes("'m'"))).toEqual([`${message} ${reason} Rename one of them.`]);
    });
});

describe('given constants with the same full name in two modules', () => {
    beforeEach(() => {
        workspace.write({
            'search.dl': "module 'search' { const real 'limit' := 1.0; }",
            'search.ddl': "module 'search' { const real 'limit' := 1.0; const real 'other' := 1.0; }"
        });
    });

    test('a constant with the full name of an imported one is an error at the constant', async () => {
        // when
        const errors = await errorsOf('search.ol', `
            import "data" from 'search';
            module 'search' { const real 'limit' := 2.0; const real 'mine' := 'other'; }`);

        // then
        expect(errors).toEqual([
            "error: The constant 'limit' has the same full name 'search.limit' as a constant of the module of "
            + "import \"data\" from 'search', which has no name in this file then. Rename one of them."
        ]);
    });

    test('two imported constants with the same full name are an error at the second import', async () => {
        // given
        const text = `import "data" from 'search';
                      import "definitions" from 'search';
                      module 'test' {}`;

        // when
        const diagnostics = await workspace.write({ 'test.ol': text }).validate('test.ol');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([
            "error: The constant 'search.limit' of the module has the same full name as a constant of the module of "
            + "import \"data\" from 'search', so only one of them has a name in this file. Rename one of them."
        ]);
        expect(diagnostics[0].range.start.line).toBe(1);
    });

    test('the same module imported twice has no error', async () => {
        // when
        const errors = await errorsOf('test.ol', `
            import "data" from 'search';
            import "data" from 'search';
            module 'test' { const real 'mine' := 'limit'; }`);

        // then
        expect(errors).toEqual([]);
    });
});
