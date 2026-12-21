import { AstUtils, type AstNode, type LangiumCoreServices, type ValidationAcceptor } from 'langium';

import {
    isModule,
    isPipelineDefinition,
    type ConstantDefinition,
    type EvoalAstType,
    type Import,
    type Module,
    type PipelineDefinition
} from '../generated/ast.js';
import type { ImportedModules } from '../imports.js';
import { qualifiedNameOf } from '../names.js';

/** An import with the constants of its module by their full names. */
interface ImportedConstants {
    readonly importStatement: Import;

    /** The name of the imported module. */
    readonly module: string | undefined;

    readonly names: ReadonlySet<string>;
}

/**
 * Registers the checks of the names of constants with the language. A constant of the module hides an imported one of
 *   the same name, which can still be named by its full name. The checks report the constants that no name finds.
 *
 * @param importedModules The modules that the documents import.
 */
export function registerConstantNameChecks(services: LangiumCoreServices, importedModules: ImportedModules): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({
        Module: (module, accept) => {
            checkNamesInModule(module, accept);
            checkImportedNames(module, importedModules, accept);
        }
    });
}

/**
 * Reports each constant with the full name of a constant of an imported module, and each import whose module has a
 *   constant with the full name of a pipeline of the module or of a constant of another import before it. The same
 *   module imported twice is no error.
 */
function checkImportedNames(module: Module, importedModules: ImportedModules, accept: ValidationAcceptor): void {
    const imports = importedConstantsOf(module, importedModules);
    for(const constant of module.constants) {
        const fullName = qualifiedNameOf(constant);
        const other = imports.find(({ names }) => fullName !== undefined && names.has(fullName));
        if(other !== undefined) {
            accept('error',
                   `The constant '${constant.name}' has the same full name '${fullName}' as a constant of the module `
                   + `of ${textOfImport(other)}, which has no name in this file then. Rename one of them.`,
                   { node: constant, property: 'name' });
        }
    }

    const pipelines = pipelinesOf(module);
    for(const [index, { importStatement, module: importedModule, names }] of imports.entries()) {
        const before = imports.slice(0, index);
        for(const name of names) {
            const pipeline = pipelines.find(candidate => qualifiedNameOf(candidate) === name);
            if(pipeline !== undefined) {
                accept('error',
                       `The constant '${name}' of the module '${importedModule}' has the same full name as the `
                       + `pipeline '${pipeline.name}' of this module, so it has no name in this file.`
                       + `${reasonFor(pipeline)} Rename one of them.`,
                       { node: importStatement, property: 'importedNamespace' });
            }

            const other = before.find(candidate => candidate.names.has(name));
            if(other !== undefined) {
                accept('error',
                       `The constant '${name}' of the module has the same full name as a constant of the module of `
                       + `${textOfImport(other)}, so only one of them has a name in this file. Rename one of them.`,
                       { node: importStatement, property: 'importedNamespace' });
            }
        }
    }
}

/**
 * Reports each constant with the name of a constant before it or of a pipeline of the module.
 */
function checkNamesInModule(module: Module, accept: ValidationAcceptor): void {
    const pipelines = pipelinesOf(module);
    const names = new Set<string>();
    for(const constant of module.constants.filter(({ name }) => name !== undefined)) {
        const name = constant.name!;
        const pipeline = pipelines.find(candidate => candidate.name === name);
        if(names.has(name)) {
            accept('error', `The constant '${name}' is defined twice in '${module.name}'.`,
                   { node: constant, property: 'name' });
        } else if(pipeline !== undefined) {
            accept('error',
                   `The constant '${name}' has the same name as a pipeline of the module.${reasonFor(pipeline)} `
                   + 'Rename it.',
                   { node: constant, property: 'name' });
        }

        names.add(name);
    }
}

/**
 * @returns The constants of each module that the module imports, each module once, without the module itself.
 */
function importedConstantsOf(module: Module, importedModules: ImportedModules): ImportedConstants[] {
    const known = new Set<AstNode>([module]);
    const imports: ImportedConstants[] = [];
    for(const importStatement of module.imports) {
        const root = importedModules.documentOf(importStatement)?.parseResult.value;
        if(isModule(root) && !known.has(root)) {
            known.add(root);
            imports.push({ importStatement, module: root.name, names: fullNamesOf(root.constants) });
        }
    }

    return imports;
}

/**
 * @returns The full names of the constants, each once.
 */
function fullNamesOf(constants: readonly ConstantDefinition[]): Set<string> {
    const names = constants.map(qualifiedNameOf)
                           .filter(name => name !== undefined);

    return new Set(names);
}

/**
 * @returns The pipelines of the module, also the empty ones of the sections that an MLL file leaves out.
 */
function pipelinesOf(module: Module): PipelineDefinition[] {
    return AstUtils.streamContents(module)
                   .filter(isPipelineDefinition)
                   .toArray();
}

/**
 * @returns Why the module has the pipeline if the file does not write it, as a sentence for a message. The document
 *   factory adds the pipelines of the sections that an MLL file leaves out.
 */
function reasonFor({ $cstNode, name }: PipelineDefinition): string {
    return $cstNode === undefined
           ? ` Every MLL module has the pipeline '${name}', also without the section '${name}'.`
           : '';
}

/**
 * @returns The import as it is written, e.g. `import "data" from 'search'`.
 */
function textOfImport({ importStatement }: ImportedConstants): string {
    return `import "${importStatement.language}" from '${importStatement.importedNamespace}'`;
}
