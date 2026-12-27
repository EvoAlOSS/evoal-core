import { beforeAll, describe, expect, test } from 'vitest';

import { CONSTRAINTS, coreDefinitions } from './core-definitions.js';
import { describeDiagnostic, Workspace } from './workspace.js';

const OPTIMISATION = 'plugins/de.evoal.optimisation.api';

/** The DL files of EvoAl that the constraints and the problems use, a function and a constant. */
const MODULES = {
    ...CONSTRAINTS,
    'de/evoal/core/base.dl': coreDefinitions('core/de.evoal.core.main', 'de/evoal/core/base.dl'),
    'de/evoal/optimisation/core.dl': coreDefinitions(OPTIMISATION, 'de/evoal/optimisation/core.dl'),
    'de/evoal/optimisation/constraint.dl': coreDefinitions(OPTIMISATION, 'de/evoal/optimisation/constraint.dl'),
    'de/x/functions.dl': `
        module 'de.x.functions' {
            def real 'sine'(real 'x');
            const real 'limit' := 2.0;
            const integer 'half' := 7 / 2;
            const real 'negative-limit' := -'limit' * 2;
            const real 'called' := 'sine'(1);
            const real 'remainder' := 5 % 0;
            const string 'text' := "a";
            const boolean 'yes' := true;
            const array real 'reals' := [1.0];
            const expression 'any' := 1.0;
            const expression 'any-text' := "a";
            const real 'hidden-text' := 'any-text';
            const real 'wrong' := "a";
            const real 'uses-wrong' := 'wrong';
            const real 'calculates-with-wrong' := -'wrong' * 2;
        }`
};

let workspace: Workspace;

beforeAll(() => {
    workspace = new Workspace().write(MODULES);
});

/**
 * @returns The diagnostics of the file with the text.
 */
async function diagnosticsOf(path: string, text: string): Promise<string[]> {
    const diagnostics = await workspace.write({ [path]: text }).validate(path);

    return diagnostics.map(describeDiagnostic);
}

describe('given the comparison of a constraint in a DDL module', () => {
    /**
     * @returns The diagnostics of a DDL module whose constraints section declares the constraint.
     */
    function constraintDiagnostics(comparison: string): Promise<string[]> {
        return diagnosticsOf('test.ddl', `
            import "definitions" from 'de.evoal.optimisation.constraint';
            import "definitions" from 'de.x.functions';
            module test {
                const integer own := 2 * 3;
                const data 'named' := data 'x1';
                types:
                    ordinal enum 'size' ( small, large );
                data:
                    quotient real data 'x0';
                    quotient real data 'x1';
                    ordinal integer data 'n';
                    boolean data 'b';
                    nominal string data 'w';
                    data 's' of enum 'size';
                constraints:
                    constraint(${comparison}, "group");
            }`);
    }

    /**
     * @returns The errors of a DDL module whose constraints section declares the constraint.
     */
    async function errorsOf(comparison: string): Promise<string[]> {
        const diagnostics = await constraintDiagnostics(comparison);

        return diagnostics.filter(diagnostic => diagnostic.startsWith('error'));
    }

    /**
     * @returns The error of the constraint with the reason.
     */
    function errorOf(comparison: string, reason: string): string {
        return `error: The constraint '${comparison}' cannot be used: ${reason}`;
    }

    test.each([
        "data 'x0' < 'limit'",
        "data 'x0' * 'half' >= 'negative-limit' + 1",
        "data 'x0' < own",
        "data 'x0' < 'de.x.functions'.'limit'",
        "data 'x0' < data 'x1'",
        "data 'x0' <= 1",
        "data 'x0' > -data 'x1'",
        "data 'x0' >= 2 ^ data 'x1'",
        "data 'x0' = 1.5",
        "(data 'x0' + data 'x1') * 2 / 3 % 4 - +1 >= 0",
        '1 < 2',
        "data 'n' <= 2 * data 'x0'",
        "data 'n' / 2 = data 'n' % 3"
    ])('%s has no error', async comparison => {
        // when
        const errors = await errorsOf(comparison);

        // then
        expect(errors).toEqual([]);
    });

    test.each([
        ["data 'x0' < 1 AND data 'x1' > 0", "'AND' is not supported."],
        ["data 'x0' < 1 OR data 'x1' > 0", "'OR' is not supported."],
        ["data 'x0' < 1 XOR data 'x1' > 0", "'XOR' is not supported."],
        ["!(data 'x0' < 1)", "'!' is not supported."],
        ["data 'x0' != data 'x1'", "'!=' is not supported in a constraint."],
        ["data 'x0' + 1", "a constraint needs a comparison ('<', '<=', '>', '>=' or '=')."],
        ['1', "a constraint needs a comparison ('<', '<=', '>', '>=' or '=')."],
        ["data 'b'", "a constraint needs a comparison ('<', '<=', '>', '>=' or '=')."],
        ["'sine'(1) < data 'x0'", "''sine'(1)' (Call) is not supported."],
        ["data 'x0' < 'named'", "''named'' (ValueDefinitionReference) is not supported."],
        ["data 'x0' < 'any'", "''any'' (ValueDefinitionReference) is not supported."],
        ["data 'x0' < 'called'", "the value of the constant 'called' is not known before the run."],
        ["data 'x0' < 'remainder'", "the value of the constant 'remainder' is not known before the run."],
        ["data 'x0' < 'hidden-text'", "the value of the constant 'hidden-text' is no number."],
        ["data 'x0' < path \"a\"", "'path \"a\"' (PathExpression) is not supported."]
    ])('%s is an error: %s', async (comparison, reason) => {
        // when
        const errors = await errorsOf(comparison);

        // then
        expect(errors).toEqual([errorOf(comparison, reason)]);
    });

    test.each([
        ["data 'x0' < data 'x1' < 2", 'a chain of comparisons is not supported.'],
        ["data 'x0' = data 'x1' = data 'b'", 'a chain of comparisons is not supported.'],
        ["-(data 'x0' < 1) = -(data 'x1' < 1)", 'a constraint contains exactly one comparison.']
    ])('%s is an error, also of its types: %s', async (comparison, reason) => {
        // when
        const errors = await errorsOf(comparison);

        // then
        expect(errors).toContain(errorOf(comparison, reason));
        expect(errors.filter(error => error.includes('cannot be used'))).toHaveLength(1);
    });

    test.each([
        ["(data 'x0' < 1) = data 'x1'", "'(data 'x0' < 1)' is a boolean"],
        ["data 'x0' >= (data 'x1' = 1)", "'(data 'x1' = 1)' is a boolean"],
        ["(data 'x0' < 1 AND data 'x1' > 0) = 1", "'(data 'x0' < 1 AND data 'x1' > 0)' is a boolean"],
        ["data 'b' = 1", "the data 'b' is a boolean"],
        ["data 'x0' < data 'b'", "the data 'b' is a boolean"],
        ["data 'w' = 1", "the data 'w' is a string"],
        ["data 's' > 0", "the data 's' is of the enum 'size'"],
        ["data 'x0' < \"a\"", "'\"a\"' is a string"],
        ["data 'x0' < 'text'", "''text'' is a string"],
        ["data 'x0' < 'yes'", "''yes'' is a boolean"],
        ["data 'x0' < 'reals'", "''reals'' is an array"],
        ["data 'x0' + \"a\" < 1", "'data 'x0' + \"a\"' is a string"],
        ["true = data 'x0'", "'true' is a boolean"],
        ["data 'x0' < 'size.large'", "''size.large'' is a literal of the enum 'size'"],
        ["[data 'x0'] < 1", "'[data 'x0']' is an array"]
    ])('%s is an error of the type of a side: %s', async (comparison, reason) => {
        // when
        const diagnostics = await constraintDiagnostics(comparison);

        // then: no other check reports the side or the comparison
        expect(diagnostics).toEqual([errorOf(comparison, `${reason}, and a constraint compares only numbers.`)]);
    });

    test('both sides that are no numbers have their errors, and nothing inside them', async () => {
        // given
        const comparison = "(data 'x0' < 'limit') = (data 'x1' != 1)";

        // when
        const diagnostics = await constraintDiagnostics(comparison);

        // then
        expect(diagnostics.toSorted()).toEqual([
            errorOf(comparison, "'(data 'x0' < 'limit')' is a boolean, and a constraint compares only numbers."),
            errorOf(comparison, "'(data 'x1' != 1)' is a boolean, and a constraint compares only numbers.")
        ]);
    });

    test.each([
        ["data 'x0' * \"a\" < 1", "The operator '*' expects a number, but the value is the string \"a\"."],
        ["-data 'b' < 1", "The operator '-' expects a number, but the value is a boolean."],
        ["(data 'x0' < 1) + 1 >= 0", "The operator '+' expects a number, but the value is a boolean."]
    ])('a part inside a side that is no number has only the error of its type: %s', async (comparison, message) => {
        // when
        const diagnostics = await constraintDiagnostics(comparison);

        // then
        expect(diagnostics).toEqual([`error: ${message}`]);
    });

    test.each(['wrong', 'uses-wrong', 'calculates-with-wrong'])(
        "the constant '%s' with a value of the wrong type has its error only where it is defined",
        async name => {
            // when
            const errors = await errorsOf(`data 'x0' < '${name}'`);

            // then
            expect(errors).toEqual([]);
        });

    test('a side that links to nothing has only the error of its link', async () => {
        // when
        const diagnostics = await constraintDiagnostics("data 'missing' < 1");

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).not.toContain('constraint');
    });

    test('each part that cannot be used has its error', async () => {
        // given
        const comparison = "data 'x0' + 'named' != 'named'";

        // when
        const errors = await errorsOf(comparison);

        // then
        expect(errors.toSorted()).toEqual([
            errorOf(comparison, "'!=' is not supported in a constraint."),
            errorOf(comparison, "''named'' (ValueDefinitionReference) is not supported."),
            errorOf(comparison, "''named'' (ValueDefinitionReference) is not supported.")
        ]);
    });

    test('a part that cannot be used has no errors inside', async () => {
        // given
        const comparison = "data 'x0' < 'limit' AND data 'x1' != 1";

        // when
        const errors = await errorsOf(comparison);

        // then
        expect(errors).toEqual([errorOf(comparison, "'AND' is not supported.")]);
    });

    test('the data of an enum and the literal of an enum are both errors', async () => {
        // given
        const comparison = "'size.large' > data 's'";

        // when
        const errors = await errorsOf(comparison);

        // then
        expect(errors.toSorted()).toEqual([
            errorOf(comparison, "''size.large'' is a literal of the enum 'size', and a constraint compares only numbers."),
            errorOf(comparison, "the data 's' is of the enum 'size', and a constraint compares only numbers.")
        ]);
    });

    test('a comparison of values that are never equal outside of a constraint is still a warning', async () => {
        // when
        const diagnostics = await diagnosticsOf('other.ddl', `
            import "definitions" from 'de.x.functions';
            module other {
                data:
                    boolean data 'b';
                constraints:
                    'sine'(data 'b' = 1);
            }`);

        // then
        expect(diagnostics.filter(diagnostic => diagnostic.startsWith('warning'))).toEqual([
            'warning: The comparison is always false: a boolean is never equal to a number.'
        ]);
    });

    test('the comparison of another function has no error of a constraint', async () => {
        // when
        const diagnostics = await diagnosticsOf('other.ddl', `
            import "definitions" from 'de.x.functions';
            module other {
                data:
                    real data 'x';
                constraints:
                    'sine'(data 'x' != 1 AND true);
            }`);

        // then
        expect(diagnostics.filter(diagnostic => diagnostic.includes('cannot be used'))).toEqual([]);
    });
});

describe('given the constraints of a problem', () => {
    /** The DDL module of the data of the problem, with the constraints. */
    function problemData(...comparisons: string[]): string {
        const constraints = comparisons.map(comparison => `constraint(${comparison}, "group");`);

        return `
            import "definitions" from 'de.evoal.optimisation.constraint';
            module 'de.x.data' {
                data:
                    real data 'x0';
                    real data 'x1';
                    real data 'y';
                    real data 'z';
                    real data 'w';
                constraints:
                    ${constraints.join(' ')}
            }`;
    }

    /**
     * @param files The DDL modules by their paths.
     * @param path The path of the OL module.
     * @returns The diagnostics of the OL module, in a workspace of its own with the files.
     */
    async function diagnosticsWith(files: Record<string, string>, path: string, text: string): Promise<string[]> {
        const diagnostics = await new Workspace().write(MODULES).write(files).write({ [path]: text }).validate(path);

        return diagnostics.map(describeDiagnostic);
    }

    /**
     * @param files The DDL modules by their paths.
     * @param imports The further imports of the OL module, e.g. `import "data" from 'de.x.more';`.
     * @returns The diagnostics of an OL module whose problem 'sphere' searches for `x0` and `x1` and minimises `y`.
     */
    function problemDiagnostics(files: Record<string, string>, imports = ''): Promise<string[]> {
        return diagnosticsWith(files, 'test.ol', `
            import "definitions" from 'de.evoal.optimisation.core';
            import "data" from 'de.x.data';
            ${imports}
            module 'test' {
                specify problem 'sphere' {
                    search for data 'x0', data 'x1'
                    map with 'unknown-function' {}
                    and minimise data 'y'
                }
            }`);
    }

    /**
     * @returns The error of the problem for the data in the constraint of the module.
     */
    function errorOf(comparison: string, module: string, data: string): string {
        return `error: The constraint '${comparison}' of the module '${module}' cannot be used: the data '${data}' is `
               + 'neither searched for nor an objective of the problem.';
    }

    test('constraints of the searched data and the objectives have no error', async () => {
        // given
        const files = { 'de/x/data.ddl': problemData("data 'x0' < data 'x1'", "data 'y' + data 'x0' <= 1") };

        // when
        const diagnostics = await problemDiagnostics(files);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('data that is neither searched for nor an objective is an error of the problem', async () => {
        // given
        const files = { 'de/x/data.ddl': problemData("data 'x0' < data 'x1'", "data 'z' > 0") };

        // when
        const diagnostics = await problemDiagnostics(files);

        // then
        expect(diagnostics).toEqual([errorOf("data 'z' > 0", 'de.x.data', 'z')]);
    });

    test('each data outside of the problem is an error once', async () => {
        // given
        const comparison = "data 'z' + data 'z' > data 'w' - data 'x0'";
        const files = { 'de/x/data.ddl': problemData(comparison) };

        // when
        const diagnostics = await problemDiagnostics(files);

        // then
        expect(diagnostics).toEqual([
            errorOf(comparison, 'de.x.data', 'z'),
            errorOf(comparison, 'de.x.data', 'w')
        ]);
    });

    test('the constraints of a DDL module that the OL module imports belong to the problem', async () => {
        // given
        const files = {
            'de/x/data.ddl': problemData(),
            'de/x/more.ddl': `
                import "definitions" from 'de.evoal.optimisation.constraint';
                import "data" from 'de.x.data';
                module 'de.x.more' {
                    constraints:
                        constraint(data 'x0' < 1, "group");
                        constraint(data 'z' < 1, "group");
                }`
        };

        // when
        const diagnostics = await problemDiagnostics(files, "import \"data\" from 'de.x.more';");

        // then
        expect(diagnostics).toEqual([errorOf("data 'z' < 1", 'de.x.more', 'z')]);
    });

    test('the constraints of a DDL module that the OL module does not import do not belong to the problem',
         async () => {
             // given
             const files = {
                 'de/x/data.ddl': problemData(),
                 'de/x/other.ddl': `
                     import "definitions" from 'de.evoal.optimisation.constraint';
                     import "data" from 'de.x.data';
                     module 'de.x.other' {
                         constraints:
                             constraint(data 'z' < 1, "group");
                     }`
             };

             // when
             const diagnostics = await problemDiagnostics(files);

             // then
             expect(diagnostics).toEqual([]);
         });

    test('a problem with data of two modules reads the constraints of both', async () => {
        // given
        const files = {
            'de/x/data.ddl': problemData(),
            'de/x/second.ddl': `
                import "definitions" from 'de.evoal.optimisation.constraint';
                module 'de.x.second' {
                    data:
                        real data 'v';
                        real data 'u';
                    constraints:
                        constraint(data 'v' < data 'u', "group");
                }`
        };

        // when
        const diagnostics = await diagnosticsWith(files, 'two.ol', `
            import "definitions" from 'de.evoal.optimisation.core';
            import "data" from 'de.x.data';
            import "data" from 'de.x.second';
            module 'two' {
                specify problem 'sphere' {
                    search for data 'x0', data 'v'
                    map with 'unknown-function' {}
                    and minimise data 'y'
                }
            }`);

        // then
        expect(diagnostics).toEqual([errorOf("data 'v' < data 'u'", 'de.x.second', 'u')]);
    });

    test.each([
        ["data 's' < data 'x0'", "data 's' of enum 'size';"],
        ["data 'b' = data 'x0'", "boolean data 'b';"],
        ["data 'x0' * data 'b' < 1", "boolean data 'b';"]
    ])('data that is no number has only the error of its type in its module: %s', async (comparison, data) => {
        // given
        const files = {
            'de/x/data.ddl': `
                import "definitions" from 'de.evoal.optimisation.constraint';
                module 'de.x.data' {
                    types:
                        ordinal enum 'size' ( small, large );
                    data:
                        real data 'x0';
                        real data 'x1';
                        real data 'y';
                        ${data}
                    constraints:
                        constraint(${comparison}, "group");
                }`
        };

        // when
        const diagnostics = await problemDiagnostics(files);

        // then
        expect(diagnostics).toEqual([]);
    });
});

describe('given the constraint groups that an algorithm names', () => {
    /** Types that handle a constraint group, and types that hold them. */
    const HANDLING = `
        import "definitions" from 'de.evoal.core.base';
        module 'de.x.handling' {
            type 'handling' extends configuration { group : string; }
            type 'optional-handling' extends configuration { group : optional string; }
            type 'default-handling' extends configuration { group : string := "default"; }
            type 'holder' extends configuration {
                part : optional instance configuration;
                parts : optional array instance configuration;
            }
            type 'other-search' extends configuration {
                part : optional instance configuration;
                parts : optional array instance configuration;
                group : optional string;
            }
            def string 'group-of-the-run'();
            const instance 'handling' 'shared' := 'handling' { group := "shared"; };
            const string 'named' := "constant";
        }`;

    /** The data of the problem with constraints in the groups `a` and `b`. */
    const DATA = `
        import "definitions" from 'de.evoal.optimisation.constraint';
        module 'de.x.data' {
            data:
                real data 'x0';
                real data 'y';
            constraints:
                constraint(data 'x0' < 1, "a");
                constraint(data 'x0' > -1, "b");
                constraint(data 'y' >= 0, "a");
        }`;

    /**
     * @param attributes The attributes of the algorithm 'other-search'.
     * @param data The DDL module 'de.x.data' of the data.
     * @returns The text of an OL module whose algorithm has the attributes.
     */
    function configuration(attributes: string): string {
        return `
            import "definitions" from 'de.evoal.optimisation.core';
            import "definitions" from 'de.x.handling';
            import "data" from 'de.x.data';
            module 'groups' {
                specify problem 'sphere' {
                    search for data 'x0'
                    map with 'unknown-function' {}
                    and minimise data 'y'
                }
                configure 'other-search' for 'sphere' { ${attributes} }
            }`;
    }

    /**
     * @param data The DDL module 'de.x.data' of the data.
     * @returns Each diagnostic of the OL module with the text at its place, e.g. `"g" error: …`.
     */
    async function diagnosticsOf(attributes: string, data = DATA): Promise<string[]> {
        const text = configuration(attributes);
        const files = { 'de/x/handling.dl': HANDLING, 'de/x/data.ddl': data, 'groups.ol': text };
        const diagnostics = await new Workspace().write(MODULES).write(files).validate('groups.ol');
        const lines = text.split('\n');

        return diagnostics.map(diagnostic => {
            const { start, end } = diagnostic.range;
            const place = start.line === end.line
                          ? lines[start.line].substring(start.character, end.character)
                          : lines[start.line].substring(start.character);

            return `${place} ${describeDiagnostic(diagnostic)}`;
        });
    }

    /**
     * @returns The error of the group, with the groups that the DDL declares.
     */
    function errorOf(group: string, declaration = "declares only the groups 'a', 'b'"): string {
        return `error: The algorithm names the constraint group '${group}', but the DDL of problem 'sphere' `
               + `${declaration}.`;
    }

    test.each([
        ['nothing', ''],
        ['a declared group', 'group := "a";'],
        ['declared groups in instances', `part := 'handling' { group := "b"; };
                                          parts := [ 'holder' { part := 'handling' { group := "a"; }; } ];`],
        ['a group that is only known during the run', "group := 'group-of-the-run'();"],
        ['an optional group without a value', "part := 'optional-handling' {};"]
    ])('%s has no error', async (_, attributes) => {
        // when
        const diagnostics = await diagnosticsOf(attributes);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a group that the DDL does not declare is an error at its value', async () => {
        // when
        const diagnostics = await diagnosticsOf('group := "c";');

        // then
        expect(diagnostics).toEqual([`"c" ${errorOf('c')}`]);
    });

    test('a group in an instance of an array of an instance is an error at its value', async () => {
        // when
        const diagnostics = await diagnosticsOf(`parts := [ 'handling' { group := "a"; },
                                                            'holder' { part := 'handling' { group := "c"; }; } ];`);

        // then
        expect(diagnostics).toEqual([`"c" ${errorOf('c')}`]);
    });

    test('each place of a group that the DDL does not declare has its error', async () => {
        // when
        const diagnostics = await diagnosticsOf(`group := "c"; part := 'handling' { group := "d"; };
                                                 parts := [ 'handling' { group := "c"; } ];`);

        // then: in the order of the attributes of the type, as Java walks them
        expect(diagnostics).toEqual([`"d" ${errorOf('d')}`, `"c" ${errorOf('c')}`, `"c" ${errorOf('c')}`]);
    });

    test.each([
        ['the default of a group', "part := 'default-handling' {};"],
        ['a group with the value of its default', "part := 'default-handling' { group := \"default\"; };"]
    ])('%s does not count, as in Java', async (_, attributes) => {
        // when
        const diagnostics = await diagnosticsOf(attributes);

        // then: Java's runtime object calls such a group unset
        expect(diagnostics).toEqual([]);
    });

    test('a group with another value than its default counts', async () => {
        // when
        const diagnostics = await diagnosticsOf("part := 'default-handling' { group := \"c\"; };");

        // then
        expect(diagnostics).toEqual([`"c" ${errorOf('c')}`]);
    });

    test('the value of a constant counts and is an error at the constant', async () => {
        // when
        const diagnostics = await diagnosticsOf("group := 'named'; part := 'shared';");

        // then
        expect(diagnostics).toEqual([
            `'shared' ${errorOf('shared').replace('error: ', "error: In the constant 'shared': ")}`,
            `'named' ${errorOf('constant')}`
        ]);
    });

    test('a DDL without constraint groups declares none', async () => {
        // given
        const data = "module 'de.x.data' { data: real data 'x0'; real data 'y'; }";

        // when
        const diagnostics = await diagnosticsOf('group := "a";', data);

        // then
        expect(diagnostics).toEqual([`"a" ${errorOf('a', 'declares no constraint group')}`]);
    });

    test('a group of the DDL that is only known during the run leaves the groups unchecked', async () => {
        // given
        const data = `
            import "definitions" from 'de.evoal.optimisation.constraint';
            import "definitions" from 'de.x.handling';
            module 'de.x.data' {
                data:
                    real data 'x0';
                    real data 'y';
                constraints:
                    constraint(data 'x0' < 1, 'group-of-the-run'());
            }`;

        // when
        const diagnostics = await diagnosticsOf('group := "c";', data);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('the groups of a constant and of a DDL module that the OL module imports are declared', async () => {
        // given
        const more = `
            import "definitions" from 'de.evoal.optimisation.constraint';
            import "definitions" from 'de.x.handling';
            import "data" from 'de.x.data';
            module 'de.x.more' {
                constraints:
                    constraint(data 'x0' < 2, "more");
                    constraint(data 'x0' < 3, 'named');
            }`;
        const imports = "import \"data\" from 'de.x.data'; import \"data\" from 'de.x.more';";
        const text = configuration('group := "more"; parts := [ \'handling\' { group := "constant"; } ];')
            .replace("import \"data\" from 'de.x.data';", imports);
        const files = { 'de/x/handling.dl': HANDLING, 'de/x/data.ddl': DATA, 'de/x/more.ddl': more, 'groups.ol': text };

        // when
        const diagnostics = await new Workspace().write(MODULES).write(files).validate('groups.ol');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([]);
    });

    test('the groups of the shipped types of an algorithm are checked', async () => {
        // given
        const text = `
            import "definitions" from 'de.evoal.optimisation.core';
            import "definitions" from 'de.x.search';
            import "data" from 'de.x.data';
            module 'shipped' {
                specify problem 'sphere' {
                    search for data 'x0'
                    map with 'unknown-function' {}
                    and minimise data 'y'
                }
                configure 'search' for 'sphere' {
                    'initialisation' := 'random-population' {};
                    'optimisation-function' := 'problem-function' {};
                    'comparator' := 'feasibility-comparator' { group := "a"; };
                    'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];
                    'fitness-pipeline' := [ 'constraint-penalty' { group := "c"; weight := 1.0; } ];
                    'candidate-checks' := [ 'constraint-check' {
                        group := "b";
                        reaction := 'check-reaction.warn';
                        'replacement-source' := 'random-population' {};
                    } ];
                }
            }`;
        const search = `
            import "definitions" from 'de.evoal.optimisation.core';
            module 'de.x.search' { type 'search' extends algorithm {} }`;
        const files = { 'de/x/data.ddl': DATA, 'de/x/search.dl': search, 'shipped.ol': text };

        // when
        const diagnostics = await new Workspace().write(MODULES).write(files).validate('shipped.ol');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([errorOf('c')]);
    });

    test('an algorithm for a problem that links to nothing has no error of its groups', async () => {
        // given
        const text = configuration('group := "c";').replace("for 'sphere'", "for 'missing'");
        const files = { 'de/x/handling.dl': HANDLING, 'de/x/data.ddl': DATA, 'groups.ol': text };

        // when
        const diagnostics = await new Workspace().write(MODULES).write(files).validate('groups.ol');

        // then
        expect(diagnostics.map(describeDiagnostic).filter(diagnostic => diagnostic.includes('group'))).toEqual([]);
    });
});

describe("given a 'learned-linkage' (de.evoal.optimisation.cma_es.optimisation)", () => {
    /** The DL file of CMA-ES with the writer. */
    const CMA_ES = {
        'de/evoal/optimisation/cma_es/optimisation.dl': coreDefinitions('plugins/de.evoal.optimisation.cma_es',
                                                                        'de/evoal/optimisation/cma_es/optimisation.dl')
    };

    /** The error of a writer of the problem 'sphere' without building blocks and correlations. */
    const WITHOUT_LINKAGE = "error: 'learned-linkage' needs building blocks or correlations, but the DDL of problem "
                            + "'sphere' declares none.";

    /**
     * @returns The DDL module of the data of the problem, with the constraints.
     */
    function problemData(constraints: string): string {
        return `
            import "definitions" from 'de.evoal.optimisation.constraint';
            module 'de.x.data' {
                data:
                    quotient real data 'x0';
                    quotient real data 'x1';
                    quotient real data 'y';
                ${constraints === '' ? '' : `constraints: ${constraints}`}
            }`;
    }

    /**
     * @param files The further files, e.g. the DDL module 'de.x.data'.
     * @param problem The end of the problem 'sphere', e.g. its statistics writers.
     * @param rest The rest of the OL module, e.g. an algorithm.
     * @returns The diagnostics of the OL module about building blocks or correlations.
     */
    async function linkageDiagnostics(files: Record<string, string>, problem: string, rest = ''): Promise<string[]> {
        const text = `
            import "definitions" from 'de.evoal.optimisation.core';
            import "definitions" from 'de.evoal.optimisation.cma_es.optimisation';
            import "data" from 'de.x.data';
            ${files['de/x/linkage.ddl'] === undefined ? '' : "import \"data\" from 'de.x.linkage';"}
            module 'test' {
                const instance 'statistics-writer' 'writer' := 'learned-linkage' {};
                specify problem 'sphere' {
                    search for data 'x0', data 'x1'
                    map with 'unknown-function' {}
                    and minimise data 'y'
                    ${problem}
                }
                ${rest}
            }`;
        const diagnostics = await new Workspace().write(MODULES).write(CMA_ES).write(files).write({ 'test.ol': text })
                                                 .validate('test.ol');

        return diagnostics.map(describeDiagnostic)
                          .filter(diagnostic => diagnostic.includes('building blocks or correlations'));
    }

    test.each([
        ['a building block', "'building-block'([data 'x0', data 'x1']);"],
        ['a correlation', "correlation(data 'x0', data 'x1', 0.5);"]
    ])('a problem with %s has no error', async (_, constraints) => {
        // when
        const diagnostics = await linkageDiagnostics({ 'de/x/data.ddl': problemData(constraints) },
                                                     "document := ['learned-linkage' {}];");

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a correlation in a DDL module that the OL module imports counts', async () => {
        // given
        const files = {
            'de/x/data.ddl': problemData(''),
            'de/x/linkage.ddl': `
                import "definitions" from 'de.evoal.optimisation.constraint';
                import "data" from 'de.x.data';
                module 'de.x.linkage' { constraints: correlation(data 'x0', data 'x1', 0.5); }`
        };

        // when
        const diagnostics = await linkageDiagnostics(files, "document := ['learned-linkage' {}];");

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['the writer of the problem', "document := ['learned-linkage' {}];", ''],
        ['the writer of the algorithm', '', "configure 'cma-es' for 'sphere' { document := ['learned-linkage' {}]; }"],
        ['the writer in a constant', "document := ['writer'];", '']
    ])('without building blocks and correlations %s is an error', async (_, problem, rest) => {
        // when
        const diagnostics = await linkageDiagnostics({ 'de/x/data.ddl': problemData('') }, problem, rest);

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain(WITHOUT_LINKAGE.replace('error: ', ''));
    });

    test('other statistics writers need no building blocks', async () => {
        // when
        const diagnostics = await linkageDiagnostics({ 'de/x/data.ddl': problemData('') },
                                                     "document := ['metrics-per-iteration' {}];");

        // then
        expect(diagnostics).toEqual([]);
    });
});
