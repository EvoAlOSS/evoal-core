import { describe, expect, test } from 'vitest';

import { exportModels, type ExportedModel } from '../src/export/export.js';
import { filesOf } from '../src/export/configuration-files.js';
import { translate } from '../src/export/translation.js';
import { SI_PREFIXES } from '../src/interpreter/si-prefixes.js';
import { coreDefinitions } from './core-definitions.js';
import { describeModel, featuresOutOfBounds, loadModels } from './exported-models.js';
import { describeDiagnostic, Workspace } from './workspace.js';

/** A module with definitions that the other files use. */
const DEFINITIONS = {
    'de/x/m.dl': `
        module 'de.x.m' {
            type 'N' { 'n' : real; }
            type 'A' extends 'N' { 'a' : integer := 2; 'b' : optional array instance 'N'; }
            type 'P' {}
            const real 'c' := 1.0;
            def void 'f'(real 'x');
            def void 'g'(expression 'x');
        }`,
    'data.ddl': `
        module 'data' {
            types:
                ordinal enum 'size' ( 'small', 'large' );
            data:
                real data 'x';
                real data 'y';
                data 's' of enum 'size';
        }`,
    'de/evoal/core/base.dl': coreDefinitions('core/de.evoal.core.main', 'de/evoal/core/base.dl'),
    'de/evoal/core/constraints.dl': coreDefinitions('core/de.evoal.core.main', 'de/evoal/core/constraints.dl'),
    'de/evoal/pipeline/split.dl': coreDefinitions('plugins/de.evoal.generator.main', 'de/evoal/pipeline/split.dl'),
    'de/evoal/optimisation/core.dl': coreDefinitions('plugins/de.evoal.optimisation.api',
                                                     'de/evoal/optimisation/core.dl'),
    'de/x/o.dl': `
        import "definitions" from 'de.evoal.core.base';
        import "definitions" from 'de.evoal.optimisation.core';
        module 'de.x.o' {
            type 'D' extends 'problem-data' {}
            type 'W' extends 'statistics-writer' {}
            type 'F' extends 'optimisation-function' {}
            type 'T' extends 'target-distance' {}
            type 'S' extends configuration { 'n' : real; }
        }`
};

/** The import of the types, the constant and the functions. */
const IMPORT_DEFINITIONS = "import \"definitions\" from 'de.x.m';";

/** The imports of both modules. */
const IMPORTS = `${IMPORT_DEFINITIONS} import "data" from 'data';`;

/**
 * Builds the files and exports the last one with the files that it imports.
 *
 * @param files The files by their paths, without errors.
 * @returns The models.
 */
async function exportFiles(files: Record<string, string>): Promise<ExportedModel[]> {
    const path = Object.keys(files).at(-1)!;
    const workspace = new Workspace().write({ ...DEFINITIONS, ...files });
    const diagnostics = await workspace.validate(path);
    expect(diagnostics.map(describeDiagnostic).filter(text => text.startsWith('error'))).toEqual([]);

    const document = await workspace.build(path);

    return exportModels(document, workspace.services.shared.imports.ImportedModules);
}

/**
 * Exports the files as {@link exportFiles}, loads the XMI again and expects the same models.
 *
 * @returns The lines of each loaded model, see {@link describeModel}.
 */
async function loadedModelsOf(files: Record<string, string>): Promise<string[][]> {
    const models = await exportFiles(files);
    const loaded = (await loadModels(models)).map(describeModel);
    expect(loaded).toEqual(models.map(model => describeModel(model.root)));

    return loaded;
}

/**
 * @returns The lines of the model of the module `test` with the content, in a file with the extension.
 */
async function loadedModelOf(extension: string, content: string, imports = ''): Promise<string[]> {
    const models = await loadedModelsOf({ [`test.${extension}`]: `${imports} module 'test' { ${content} }` });

    return models.at(-1)!;
}

describe('given an expression', () => {
    test.each([
        ['1', ['IntegerLiteral literal=1']],
        ['2.5', ['RealLiteral literal=2.5']],
        ['1E+30', ['RealLiteral literal=1e+30']],
        ['true', ['BooleanLiteral literal=true']],
        ['false', ['BooleanLiteral']],
        ['"a <&> \\"b\\" \\t\\n\\r\\u00e4 \\uD83D\\uDE00"',
         [`StringLiteral literal=${JSON.stringify('a <&> "b" \t\n\rä \u{1f600}')}`]],
        ['""', ['StringLiteral literal=""']],
        ['path "../x"', ['PathExpression path="../x"']],
        ['[1, 1]', ['ArrayExpression', '/@values.0 IntegerLiteral literal=1', '/@values.1 IntegerLiteral literal=1']],
        ['[]', ['ArrayExpression']],
        ['1 + 2 - 3 - 4', [
            'AddOrSubtractExpression operators="+","-","-"',
            '/@leftOperand IntegerLiteral literal=1',
            '/@operands.0 IntegerLiteral literal=2',
            '/@operands.1 IntegerLiteral literal=3',
            '/@operands.2 IntegerLiteral literal=4'
        ]],
        ['1 * 2 / 3 % 4', [
            'MultiplyDivideModuloExpression operators="*","/","%"',
            '/@leftOperand IntegerLiteral literal=1',
            '/@operands.0 IntegerLiteral literal=2',
            '/@operands.1 IntegerLiteral literal=3',
            '/@operands.2 IntegerLiteral literal=4'
        ]],
        ['-2^+-3', [
            'PowerOfExpression',
            '/@leftOperand UnaryAddOrSubtractExpression operators="-"',
            '/@leftOperand/@subExpression IntegerLiteral literal=2',
            '/@rightOperand UnaryAddOrSubtractExpression operators="+","-"',
            '/@rightOperand/@subExpression IntegerLiteral literal=3'
        ]],
        ['(1)', ['IntegerLiteral literal=1']],
        ["'c'", ['ValueDefinitionReference definition=0.xmi#//@constants.0']],
        ["'de.x.m.P' {}", ['Instance definition=0.xmi#//@types.2']],
        ["'A' { 'n' := 1.0; 'a' := 3; }", [
            'Instance definition=0.xmi#//@types.1',
            '/@attributes.0 Attribute definition=0.xmi#//@types.0/@attributes.0',
            '/@attributes.0/@value RealLiteral literal=1',
            '/@attributes.1 Attribute definition=0.xmi#//@types.1/@attributes.0',
            '/@attributes.1/@value IntegerLiteral literal=3'
        ]]
    ])('%s has the expected objects', async (text, expected) => {
        // when
        const model = await loadedModelOf('dl', `const expression 'v' := ${text};`, IMPORT_DEFINITIONS);

        // then
        const value = '//@constants.0/@value';
        const lines = model.filter(line => line.startsWith(value))
                           .map(line => line.substring(value.length).trimStart());
        expect(lines).toEqual(expected);
    });

    test.each(['>', '>=', '=', '!=', '<=', '<'])('a comparison has the operator %s', async operator => {
        // when
        const model = await loadedModelOf('dl', `const boolean 'v' := 1 ${operator} 2;`);

        // then
        const literal = operator === '>' ? '' : ` operator="${operator}"`;
        expect(model.slice(-4)).toEqual([
            '//@constants.0/@value ComparisonExpression',
            '//@constants.0/@value/@leftOperand IntegerLiteral literal=1',
            `//@constants.0/@value/@comparison.0 PartialComparisonExpression${literal}`,
            '//@constants.0/@value/@comparison.0/@subExpression IntegerLiteral literal=2'
        ]);
    });
});

describe('given logical expressions, calls and references to attributes', () => {
    test('they have the expected objects', async () => {
        // when
        const model = await loadedModelOf('dl', `
            type 'Check' { 'expression' : expression; }
            type 'R' { 'r' : real; }
            @'Check' { 'expression' := !(self.'s'.'r' < 1) AND true XOR false OR 't' > 2; }
            type 'S' { 's' : instance 'R'; 't' : real; }`);

        // then
        const value = '//@types.2/@constraints.0/@attributes.0/@value';
        expect(model.filter(line => line.startsWith(value)).map(line => line.substring(value.length))).toEqual([
            ' OrExpression',
            '/@subExpressions.0 XorExpression',
            '/@subExpressions.0/@subExpressions.0 AndExpression',
            '/@subExpressions.0/@subExpressions.0/@subExpressions.0 NotExpression',
            '/@subExpressions.0/@subExpressions.0/@subExpressions.0/@operand ComparisonExpression',
            '/@subExpressions.0/@subExpressions.0/@subExpressions.0/@operand/@leftOperand AttributeReference '
            + 'attribute=0.xmi#//@types.1/@attributes.0',
            '/@subExpressions.0/@subExpressions.0/@subExpressions.0/@operand/@leftOperand/@target AttributeReference '
            + 'attribute=0.xmi#//@types.2/@attributes.0',
            '/@subExpressions.0/@subExpressions.0/@subExpressions.0/@operand/@comparison.0 '
            + 'PartialComparisonExpression operator="<"',
            '/@subExpressions.0/@subExpressions.0/@subExpressions.0/@operand/@comparison.0/@subExpression '
            + 'IntegerLiteral literal=1',
            '/@subExpressions.0/@subExpressions.0/@subExpressions.1 BooleanLiteral literal=true',
            '/@subExpressions.0/@subExpressions.1 BooleanLiteral',
            '/@subExpressions.1 ComparisonExpression',
            '/@subExpressions.1/@leftOperand ValueDefinitionReference definition=0.xmi#//@types.2/@attributes.1',
            '/@subExpressions.1/@comparison.0 PartialComparisonExpression',
            '/@subExpressions.1/@comparison.0/@subExpression IntegerLiteral literal=2'
        ]);
    });

    test('the annotations that name an attribute refer to the attribute', async () => {
        // when
        const models = await exportFiles({
            'references.dl': `
                import "definitions" from 'de.evoal.optimisation.core';
                module 'references' {
                    type 'G' extends 'problem-data' { 'signals' : array data; }
                    type 'C' {
                        @OneOf { values := 'G'.'signals'; }
                        'signal' : data;
                        @WithinBoundariesOf { feature := self.'signal'; }
                        'threshold' : real;
                    }
                }`
        });

        // then
        const text = new TextDecoder().decode(models.at(-1)!.xmi);
        expect(text).toContain('"expr:ValueDefinitionReference" definition="//@types.0/@attributes.0"');
        expect(text).toContain('"expr:AttributeReference" attribute="//@types.1/@attributes.0"');
    });

    test('a loop variable is the argument of a call, and a statement keeps pipelines that it names twice', async () => {
        // when
        const model = await loadedModelOf('generator', `
            pipeline 'p' [ ]
            begin
                for 'i' in [1 to 3 increment by 1] begin
                    'f'('i');
                    write "\${i}.csv" with all samples from executing ['p', 'p'];
                end
            end`, IMPORT_DEFINITIONS);

        // then
        expect(model).toEqual([
            '/ GeneratorModule name="test"',
            '//@imports.0 Import language="definitions" importedNamespace="de.x.m"',
            '//@pipelines.0 PipelineDefinition name="p"',
            '//@body Block',
            '//@body/@statements.0 ForStatement',
            '//@body/@statements.0/@var NamedVariable name="i"',
            '//@body/@statements.0/@range CounterRange',
            '//@body/@statements.0/@range/@start IntegerLiteral literal=1',
            '//@body/@statements.0/@range/@end IntegerLiteral literal=3',
            '//@body/@statements.0/@range/@increment IntegerLiteral literal=1',
            '//@body/@statements.0/@body Block',
            '//@body/@statements.0/@body/@statements.0 CallStatement',
            '//@body/@statements.0/@body/@statements.0/@call Call function=0.xmi#//@functions.0',
            '//@body/@statements.0/@body/@statements.0/@call/@parameters.0 ValueDefinitionReference '
            + 'definition=1.xmi#//@body/@statements.0/@var',
            '//@body/@statements.0/@body/@statements.1 ApplyStatement all=true '
            + 'pipelines=1.xmi#//@pipelines.0,1.xmi#//@pipelines.0 file="${i}.csv"'
        ]);
    });

    test('a write statement that splits its rows keeps its scheme and its files with their shares', async () => {
        // when
        const model = await loadedModelOf('generator', `
            pipeline 'p' [ ]
            begin
                write 10 samples from executing ['p'] split with 'random-split' { }
                    into "a.csv" with 0.8, "b.csv" with 0.2;
            end`, "import \"definitions\" from 'de.evoal.pipeline.split';");

        // then
        expect(model).toEqual([
            '/ GeneratorModule name="test"',
            '//@imports.0 Import language="definitions" importedNamespace="de.evoal.pipeline.split"',
            '//@pipelines.0 PipelineDefinition name="p"',
            '//@body Block',
            '//@body/@statements.0 SplitWriteStatement pipelines=3.xmi#//@pipelines.0',
            '//@body/@statements.0/@count IntegerLiteral literal=10',
            '//@body/@statements.0/@scheme Instance definition=2.xmi#//@types.1',
            '//@body/@statements.0/@targets.0 SplitTarget file="a.csv"',
            '//@body/@statements.0/@targets.0/@share RealLiteral literal=0.8',
            '//@body/@statements.0/@targets.1 SplitTarget file="b.csv"',
            '//@body/@statements.0/@targets.1/@share RealLiteral literal=0.2'
        ]);
    });
});

describe('given scales and enums', () => {
    test('data has its scale, and nominal is the default', async () => {
        // when
        const model = await loadedModelOf('ddl', `
            types:
                ordinal enum 'size' ( 'small', 'medium', 'large' );
                nominal enum 'colour' ( 'red' );
                cardinal type 't';
            data:
                nominal real data 'a';
                ordinal integer data 'b';
                cardinal boolean data 'c';
                quotient string data 'd';
                real data 'e';
                integer data 'f' of type 't';
                data 'g' of enum 'size';`);

        // then
        expect(model).toEqual([
            '/ DataDescriptionModule name="test"',
            '//@types.0 EnumDefinition name="size" scale="ordinal"',
            '//@types.0/@literals.0 EnumLiteralDefinition name="small"',
            '//@types.0/@literals.1 EnumLiteralDefinition name="medium"',
            '//@types.0/@literals.2 EnumLiteralDefinition name="large"',
            '//@types.1 EnumDefinition name="colour"',
            '//@types.1/@literals.0 EnumLiteralDefinition name="red"',
            '//@types.2 DataTypeTypeDefinition name="t" scale="cardinal"',
            '//@descriptions.0 UntypedBaseDataDescription name="a"',
            '//@descriptions.1 UntypedBaseDataDescription name="b" representation="integer" scale="ordinal"',
            '//@descriptions.2 UntypedBaseDataDescription name="c" representation="boolean" scale="cardinal"',
            '//@descriptions.3 UntypedBaseDataDescription name="d" representation="string" scale="quotient"',
            '//@descriptions.4 UntypedBaseDataDescription name="e"',
            '//@descriptions.5 TypedBaseDataDescription name="f" representation="integer" type=0.xmi#//@types.2',
            '//@descriptions.6 EnumDataDescription name="g" representation="enum" type=0.xmi#//@types.0'
        ]);
    });

    test('data and enums of an imported DDL are references to its model', async () => {
        // when
        const models = await loadedModelsOf({
            'other.ddl': `
                import "definitions" from 'de.x.m';
                import "data" from 'data';
                module 'other' {
                    data:
                        data 't' of enum 'size';
                    constraints:
                        'de.x.m.g'(data 'x');
                        'g'('size.large');
                }`
        });

        // then
        expect(models.at(-1)).toEqual([
            '/ DataDescriptionModule name="other"',
            '//@imports.0 Import language="definitions" importedNamespace="de.x.m"',
            '//@imports.1 Import language="data" importedNamespace="data"',
            '//@descriptions.0 EnumDataDescription name="t" representation="enum" type=1.xmi#//@types.0',
            '//@constraints.0 Call function=0.xmi#//@functions.1',
            '//@constraints.0/@parameters.0 TypeDefinitionReference definition=1.xmi#//@descriptions.0',
            '//@constraints.1 Call function=0.xmi#//@functions.1',
            '//@constraints.1/@parameters.0 ValueDefinitionReference definition=1.xmi#//@types.0/@literals.1'
        ]);
    });
});

describe('given a number with an SI prefix', () => {
    test.each([...SI_PREFIXES.keys()])('the prefix %s is kept', async symbol => {
        // when
        const model = await loadedModelOf('dl', `const real 'v' := 2.5 ${symbol};`);

        // then
        expect(model.at(-1)).toBe(`//@constants.0/@value RealLiteral prefix="${symbol}" literal=2.5`);
    });

    test('the Greek mu is the micro sign, and a number without a prefix has the default', async () => {
        // when
        const model = await loadedModelOf('dl', "const array real 'v' := [100μ, 100];");

        // then
        expect(model.slice(-2)).toEqual([
            '//@constants.0/@value/@values.0 IntegerLiteral prefix="µ" literal=100',
            '//@constants.0/@value/@values.1 IntegerLiteral literal=100'
        ]);
    });
});

describe('given an MLL module', () => {
    test('the sections that it leaves out are empty and have no line', async () => {
        // given
        const text = `${IMPORTS} module 'test' {
            specify learning-task {
                input features 'x', 'y', 'x'
                output features 's'
                learning from [ "a.csv", "b.csv", "a.csv" ]
                serialise to "m.pson"
            }
            specify model 'P' {}
        }`;

        // when
        const models = await exportFiles({ 'test.mll': text });
        const loaded = await loadModels(models);

        // then
        expect(describeModel(loaded.at(-1)!)).toEqual([
            '/ MachineLearningModule name="test"',
            '//@imports.0 Import language="definitions" importedNamespace="de.x.m"',
            '//@imports.1 Import language="data" importedNamespace="data"',
            '//@task TaskDescription name="learning-task" '
            + 'inputs=1.xmi#//@descriptions.0,1.xmi#//@descriptions.1,1.xmi#//@descriptions.0 '
            + 'outputs=1.xmi#//@descriptions.2 learningData="a.csv","b.csv" modelFile="m.pson"',
            '//@validation PipelineDefinition name="validation"',
            '//@preparation PipelineDefinition name="preparation"',
            '//@model Instance definition=0.xmi#//@types.2',
            '//@gof Block'
        ]);
        expect(models.at(-1)!.elements).toEqual({
            '/': [1],
            '//@imports.0': [1],
            '//@imports.1': [1],
            '//@task': [2],
            '//@model': [8, "'P' {}"]
        });
    });
});

describe('given an OL module', () => {
    test('its problem and its algorithm have the expected objects', async () => {
        // when
        const model = await loadedModelOf('ol', `
            specify 'P' 'p' {
                search for data 'x', data 'y'
                map with 'F' {}
                and minimise data 'x', maximise data 'y', optimise data 'x' towards 2.0 with 'T' {},
                    optimise data 'x' towards target with 'T' {}
                given 'D' {}
                document := [ 'W' {} ];
            }
            configure 'S' for 'p' { 'n' := 1.0; }`, `${IMPORTS} import "definitions" from 'de.x.o';`);

        // then
        expect(model.slice(4)).toEqual([
            '//@algorithm AlgorithmInstance definition=5.xmi#//@types.4 problem=6.xmi#//@problem',
            '//@algorithm/@attributes.0 Attribute definition=5.xmi#//@types.4/@attributes.0',
            '//@algorithm/@attributes.0/@value RealLiteral literal=1',
            '//@problem ProblemInstance definition=0.xmi#//@types.2 name="p"',
            '//@problem/@documentation ArrayExpression',
            '//@problem/@documentation/@values.0 Instance definition=5.xmi#//@types.1',
            '//@problem/@optimisationFunction Instance definition=5.xmi#//@types.2',
            '//@problem/@optimisationSpace.0 MinimiseGoal',
            '//@problem/@optimisationSpace.0/@data TypeDefinitionReference definition=1.xmi#//@descriptions.0',
            '//@problem/@optimisationSpace.1 MaximiseGoal',
            '//@problem/@optimisationSpace.1/@data TypeDefinitionReference definition=1.xmi#//@descriptions.1',
            '//@problem/@optimisationSpace.2 TargetGoal',
            '//@problem/@optimisationSpace.2/@data TypeDefinitionReference definition=1.xmi#//@descriptions.0',
            '//@problem/@optimisationSpace.2/@value RealLiteral literal=2',
            '//@problem/@optimisationSpace.2/@distance Instance definition=5.xmi#//@types.3',
            '//@problem/@optimisationSpace.3 TargetGoal fromEvaluation=true',
            '//@problem/@optimisationSpace.3/@data TypeDefinitionReference definition=1.xmi#//@descriptions.0',
            '//@problem/@optimisationSpace.3/@distance Instance definition=5.xmi#//@types.3',
            '//@problem/@problemData Instance definition=5.xmi#//@types.0',
            '//@problem/@searchSpace.0 TypeDefinitionReference definition=1.xmi#//@descriptions.0',
            '//@problem/@searchSpace.1 TypeDefinitionReference definition=1.xmi#//@descriptions.1'
        ]);
    });
});

describe('given the files of a configuration', () => {
    /**
     * @returns A DDL module with one data and the imports.
     */
    function moduleWith(name: string, ...imports: string[]): string {
        const statements = imports.map(imported => `import "data" from '${imported}';`);

        return `${statements.join(' ')} module '${name}' { data: real data 'x'; }`;
    }

    /**
     * @param imports The modules that each module imports. The last module is the configuration.
     * @returns The path and the imports of each exported model.
     */
    async function filesWith(imports: Record<string, string[]>): Promise<[path: string, ...imports: string[]][]> {
        const files = Object.entries(imports).map(([name, imported]) => [`${name}.ddl`, moduleWith(name, ...imported)]);
        const models = await exportFiles(Object.fromEntries(files));
        const paths = new Map(models.map(model => [model.name, model.uri.path.substring(1)]));

        return models.map(model => [paths.get(model.name)!, ...model.imports.map(name => paths.get(name)!)]);
    }

    test('two files that import each other are exported once, the configuration last', async () => {
        expect(await filesWith({ second: ['first'], first: ['second'] })).toEqual([
            ['second.ddl', 'first.ddl'],
            ['first.ddl', 'second.ddl']
        ]);
    });

    test('a file that two files import is exported once, before both', async () => {
        expect(await filesWith({ bottom: [], left: ['bottom'], right: ['bottom'], top: ['left', 'right'] })).toEqual([
            ['bottom.ddl'],
            ['left.ddl', 'bottom.ddl'],
            ['right.ddl', 'bottom.ddl'],
            ['top.ddl', 'left.ddl', 'right.ddl']
        ]);
    });

    test('a file comes after its imports also if it is imported first', async () => {
        expect(await filesWith({ last: [], middle: ['last'], main: ['middle', 'last'] })).toEqual([
            ['last.ddl'],
            ['middle.ddl', 'last.ddl'],
            ['main.ddl', 'middle.ddl', 'last.ddl']
        ]);
    });

    test('imports that no name uses are exported, also if one name is the end of the other', async () => {
        // when
        const files = await filesWith({ 'a-data': [], data: [], main: ['a-data', 'data'] });

        // then
        expect(files).toEqual([
            ['a-data.ddl'],
            ['data.ddl'],
            ['main.ddl', 'a-data.ddl', 'data.ddl']
        ]);
    });

    test('a file that is imported twice or imports itself is exported once and named for each import', async () => {
        expect(await filesWith({ data: [], main: ['data', 'main', 'data'] })).toEqual([
            ['data.ddl'],
            ['main.ddl', 'data.ddl', 'main.ddl', 'data.ddl']
        ]);
    });

    test('a file that is not found stops the export', async () => {
        // given
        const workspace = new Workspace().write({ 'main.ddl': moduleWith('main', 'nowhere') });
        const document = await workspace.build('main.ddl');
        const importedModules = workspace.services.shared.imports.ImportedModules;

        // when, then
        expect(() => filesOf(document, importedModules)).toThrow("The file of the import of 'nowhere' is not found.");
        await expect(exportModels(document, importedModules)).rejects.toThrow("the import of 'nowhere'");
    });
});

describe('given the lines and the texts of a file', () => {
    test('an expression has its text without comments, with its parentheses and one space for each gap', async () => {
        // given
        const text = `module 'test' {
            const real 'v' :=
                (1 +   // one
                 2)
                * /* three */ -3;
            type 'T' {
                'a' : real := 2.50;
            }
        }`;

        // when
        const [model] = await exportFiles({ 'test.dl': text });

        // then
        expect(model.elements).toEqual({
            '/': [1],
            '//@constants.0': [2],
            '//@constants.0/@type': [2],
            '//@constants.0/@value': [3, '(1 + 2) * -3'],
            '//@constants.0/@value/@leftOperand': [3, '(1 + 2)'],
            '//@constants.0/@value/@leftOperand/@leftOperand': [3, '1'],
            '//@constants.0/@value/@leftOperand/@operands.0': [4, '2'],
            '//@constants.0/@value/@operands.0': [5, '-3'],
            '//@constants.0/@value/@operands.0/@subExpression': [5, '3'],
            '//@types.0': [6],
            '//@types.0/@attributes.0': [7],
            '//@types.0/@attributes.0/@type': [7],
            '//@types.0/@attributes.0/@initialisation': [7, '2.50']
        });
    });
});

describe('given a syntax tree that the metamodels do not know', () => {
    test('a name that links to nothing stops the export', async () => {
        // given
        const workspace = new Workspace().write({ 'test.dl': "module 'test' { const real 'v' := 'missing'; }" });
        const document = await workspace.build('test.dl');

        // when, then
        expect(() => translate([document.parseResult.value])).toThrow("The name 'missing' links to nothing.");
    });

    test('a name in a file that is left out stops the export', async () => {
        // given
        const workspace = new Workspace().write({
            ...DEFINITIONS,
            'test.dl': "import \"definitions\" from 'de.x.m'; module 'test' { const real 'v' := 'c'; }"
        });
        const document = await workspace.build('test.dl');

        // when, then
        expect(() => translate([document.parseResult.value]))
            .toThrow("The name 'c' links into a file that is not exported.");
    });

    test.each([
        ['a class', { $type: 'Unknown' }, "The metamodels of the languages have no class 'Unknown'."],
        ['a feature', { $type: 'StringLiteral', text: 'a' },
         "The class 'StringLiteral' of the metamodels has no feature 'text' to export."],
        ['a feature that XMI leaves out', { $type: 'ClassDefinition', eAnnotations: [] },
         "The class 'ClassDefinition' of the metamodels has no feature 'eAnnotations' to export."],
        ['a literal', { $type: 'IntegerLiteral', literal: 1, prefix: 'x' },
         "'x' is not a valid value of the datatype 'SiPrefix'."]
    ])('%s that does not exist stops the export', (_, node, message) => {
        expect(() => translate([node])).toThrow(message);
    });
});

describe('given the type integer', () => {
    test.each([
        ['an attribute', "type 'T' { 'a' : integer; }", ['//@types.0/@attributes.0/@type IntType']],
        ['an optional array with a default value', "type 'T' { 'a' : optional array integer := [1]; }",
         ['//@types.0/@attributes.0/@type ArrayType', '//@types.0/@attributes.0/@type/@elements IntType']],
        ['a constant', "const integer 'c' := 1;", ['//@constants.0/@type IntType']],
        ['a function', "def integer 'f'();", ['//@functions.0/@type IntType']],
        ['a parameter', "def void 'f'(integer 'p');",
         ['//@functions.0/@type VoidType', '//@functions.0/@parameters.0/@type IntType']]
    ])('%s is exported as an IntType', async (_, definition, expected) => {
        // when
        const model = await loadedModelOf('dl', definition);

        // then
        const types = model.filter(line => /\/@type(\/|$)/.test(line.split(' ')[0]));
        expect(types).toEqual(expected);
    });
});

describe('given the bounds of the features of the metamodels', () => {
    // 'abstract', 'optional', the literal of a boolean, the prefix of a number and the sections of an MLL file are
    // required, but a file can leave them out
    test.each([
        ['an MLL file without its sections', 'test.mll', `${IMPORTS} module 'test' {
            specify learning-task {
                input features 'x'
                output features 's'
                learning from [ "a.csv" ]
                serialise to "m.pson"
            }
            specify model 'P' {}
        }`],
        ['a DL file with false and a number without a prefix', 'test.dl',
         "module 'test' { type 'T' { 'x' : real; } const boolean 'b' := false; const integer 'i' := 1; }"]
    ])('%s has a value for each required feature in its models', async (_, path, text) => {
        // given
        const models = await exportFiles({ [path]: text });

        // when
        const loaded = await loadModels(models);

        // then
        expect(loaded.flatMap(featuresOutOfBounds)).toEqual([]);
    });

    test('a required feature without a value is found', async () => {
        // given
        const models = await exportFiles({ 'test.dl': "module 'test' {}" });
        const [root] = await loadModels(models);
        root.eUnset(root.eClass().getEStructuralFeature('name')!);

        // when
        const problems = featuresOutOfBounds(root);

        // then
        expect(problems).toEqual(['/ DefinitionModule name: 0 values, but the bounds are 1..1']);
    });
});
