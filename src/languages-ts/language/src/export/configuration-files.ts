import type { LangiumDocument } from 'langium';

import type { Import } from '../generated/ast.js';
import { importsOf, type ImportedModules } from '../imports.js';

/**
 * A file of a configuration with the files that it imports.
 */
export interface ConfigurationFile {
    readonly document: LangiumDocument;

    /** The documents of the files that its imports name, in the order of the imports. */
    readonly imports: readonly LangiumDocument[];
}

/**
 * @param roots The document of the configuration, which is built, or several documents, e.g. modules that a
 *   run loads by name and then the configuration.
 * @param importedModules The modules that the documents import.
 * @returns The files of the configuration, each once. Each file comes after the files that it imports, as
 *   far as cycles of imports allow, and the configuration is the last one, as a run orders them. Of several
 *   documents, each comes after the files of the documents before it, unless one of them imports it.
 * @throws Error If the file of an import is not found.
 */
export function filesOf(roots: LangiumDocument | readonly LangiumDocument[],
                        importedModules: ImportedModules): ConfigurationFile[] {
    const files: ConfigurationFile[] = [];
    const visited = new Set<LangiumDocument>();
    const documents = Array.isArray(roots) ? roots : [roots as LangiumDocument];
    documents.forEach(document => addAfterImports(document, importedModules, visited, files));

    return files;
}

/**
 * Adds the files that the document imports and then the document, unless it was visited already.
 *
 * @param visited The documents that are added or whose imports are added.
 */
function addAfterImports(document: LangiumDocument,
                         importedModules: ImportedModules,
                         visited: Set<LangiumDocument>,
                         files: ConfigurationFile[]): void {
    if(visited.has(document)) {
        return;
    }

    visited.add(document);
    const imports = importsOf(document).map(importStatement => documentOf(importStatement, importedModules));
    imports.forEach(imported => addAfterImports(imported, importedModules, visited, files));
    files.push({ document, imports });
}

/**
 * @returns The document of the file that the import names.
 * @throws Error If the file is not found.
 */
function documentOf(importStatement: Import, importedModules: ImportedModules): LangiumDocument {
    const imported = importedModules.documentOf(importStatement);
    if(imported === undefined) {
        throw new Error(`The file of the import of '${importStatement.importedNamespace}' is not found.`);
    }

    return imported;
}
