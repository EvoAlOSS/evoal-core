import { builtinModules } from 'node:module';

import js from '@eslint/js';
import { defineConfig } from 'eslint/config';
import tseslint from 'typescript-eslint';

const BROWSER_ONLY = '@evoal/language runs in the browser: it imports neither Node nor VS Code.';

export default defineConfig(
    {
        ignores: ['**/out/', '**/generated/']
    },
    js.configs.recommended,
    tseslint.configs.recommended,
    {
        files: ['language/src/**/*.ts'],
        rules: {
            'no-restricted-imports': ['error', {
                paths: ['vscode', ...builtinModules].map(name => ({ name, message: BROWSER_ONLY })),
                patterns: [{ group: ['node:*', 'vscode/*'], message: BROWSER_ONLY }]
            }]
        }
    }
);
