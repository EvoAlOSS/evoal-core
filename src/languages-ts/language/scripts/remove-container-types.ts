/**
 * Removes the declarations of `$container` from the generated `src/generated/ast.ts`, so that the
 *   interfaces keep the type `AstNode` of Langium's `AstNode.$container`. Langium 4.5.0 gives a type
 *   containers that its supertypes lack (e.g. `ValueDefinition` and `Definition`), and TypeScript then
 *   rejects the interfaces. The script fails when there is nothing to remove, so that the workaround
 *   goes once Langium is fixed.
 */
import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const AST_FILE = join(dirname(fileURLToPath(import.meta.url)), '../src/generated/ast.ts');
const CONTAINER_DECLARATION = /^ *readonly \$container: .*\n/gm;

const ast = readFileSync(AST_FILE, 'utf-8');
const declarations = ast.match(CONTAINER_DECLARATION) ?? [];
if(declarations.length === 0) {
    throw new Error(`${AST_FILE} declares no $container: remove this workaround of Langium 4.5.0.`);
}

writeFileSync(AST_FILE, ast.replace(CONTAINER_DECLARATION, ''));
