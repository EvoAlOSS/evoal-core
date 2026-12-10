import { builtinModules } from 'node:module';

import js from '@eslint/js';
import { defineConfig } from 'eslint/config';
import tseslint from 'typescript-eslint';

/**
 * @param name The name of a package that runs in the browser.
 * @param folder The folder of the package.
 * @returns The configuration that forbids the sources of the package to import Node or VS Code.
 */
function browserOnly(name, folder) {
    const message = `${name} runs in the browser: it imports neither Node nor VS Code.`;
    return {
        files: [`${folder}/src/**/*.ts`],
        rules: {
            'no-restricted-imports': ['error', {
                paths: ['vscode', ...builtinModules].map(module => ({ name: module, message })),
                patterns: [{ group: ['node:*', 'vscode/*'], message }]
            }]
        }
    };
}

export default defineConfig(
    {
        ignores: ['**/out/', '**/generated/']
    },
    js.configs.recommended,
    tseslint.configs.recommended,
    browserOnly('@evoal/language', 'language'),
    browserOnly('@evoal/models', 'models')
);
