import { readFileSync } from 'node:fs';

import { AstUtils } from 'langium';
import { beforeEach, describe, expect, test } from 'vitest';

import { valuesPerSample } from '../src/checks/types/values-per-sample.js';
import { isDefinitionModule, isInstance } from '../src/generated/ast.js';
import { qualifiedNameOf } from '../src/names.js';
import { supertypesOf } from '../src/scope-provider.js';
import { coreDefinitions } from './core-definitions.js';
import { Workspace } from './workspace.js';

const CORE = 'core/de.evoal.core.main';
const GENERATOR = 'plugins/de.evoal.generator.main';

/** The DL files that the distributions need, with their folders. */
const DEFINITIONS = [
    [CORE, 'de/evoal/core/base.dl'],
    [CORE, 'de/evoal/core/constraints.dl'],
    [CORE, 'de/evoal/core/math.dl'],
    [GENERATOR, 'de/evoal/pipeline/base.dl'],
    [GENERATOR, 'de/evoal/pipeline/distributions.dl']
];

/** The table of the values per sample, which the tests of Java read as well. */
const TABLE = new URL(`../../../evoal/${GENERATOR}/src/test/resources/de/evoal/pipeline/test/values-per-sample.txt`,
                      import.meta.url);

/**
 * @returns The values per sample by the names of the distribution types, in the order of the table.
 */
function table(): Map<string, number> {
    const lines = readFileSync(TABLE, 'utf-8').split('\n')
                                              .filter(line => line.trim() !== '' && !line.startsWith('#'));

    return new Map(lines.map(line => {
        const [type, values] = line.split(' ');

        return [type!.replaceAll("'", ''), Number(values)];
    }));
}

/**
 * @returns The text of an instance of the type, built for the values per sample of the table where the type has a
 *   choice: the number of `means`, of `marginals` or of `lower` boundaries.
 */
function distribution(type: string, values: number): string {
    const zeros = `[${Array<string>(values).fill('0.0').join(', ')}]`;
    const attributes: Record<string, string> = {
        'copula-distribution': `marginals := [${Array<string>(values).fill("'normal-distribution' {}").join(', ')}];`,
        'multivariate-normal-distribution': `means := ${zeros};`,
        'random-points': `'lower' := ${zeros};`,
        'sobol-sequence': `'lower' := ${zeros};`
    };

    return `'${type}' { ${attributes[type] ?? ''} }`;
}

let workspace: Workspace;

beforeEach(() => {
    const definitions = DEFINITIONS.map(([folder, path]) => [path, coreDefinitions(folder!, path!)]);
    workspace = new Workspace().write(Object.fromEntries(definitions) as Record<string, string>);
});

describe('given the table of the values per sample', () => {
    test.each([...table()])('%s gives %i values per sample', async (type, values) => {
        // given
        workspace.write({
            'test.dl': `import "definitions" from 'de.evoal.pipeline.distributions';
                        module 'test' { const instance distribution 'd' := ${distribution(type, values)}; }`
        });

        // when
        const document = await workspace.build('test.dl');
        const instance = AstUtils.streamAst(document.parseResult.value)
                                 .filter(isInstance)
                                 .find(node => node.definition?.ref?.name === type);

        // then
        expect(instance).toBeDefined();
        expect(valuesPerSample(instance!)).toBe(values);
    });

    test('it has every distribution type of distributions.dl', async () => {
        // given
        const document = await workspace.build('de/evoal/pipeline/distributions.dl');
        const root = document.parseResult.value;

        // when
        const types = (isDefinitionModule(root) ? root.types : [])
            .filter(type => !type.abstract)
            .filter(type => supertypesOf(type).some(supertype => qualifiedNameOf(supertype)
                                                                 === 'de.evoal.pipeline.distributions.distribution'))
            .map(type => type.name!)
            .sort();

        // then
        expect([...table().keys()]).toEqual(types);
    });
});
