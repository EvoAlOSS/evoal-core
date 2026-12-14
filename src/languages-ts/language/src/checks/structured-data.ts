import { isStructuredDataDescription } from '../generated/ast.js';

/**
 * @param values Data and other values, which are ignored, e.g. `undefined` for a reference that links to nothing.
 * @returns The names of the structured data, whose values are models, each once.
 */
export function structuredNamesOf(values: readonly unknown[]): string[] {
    const names = values.filter(isStructuredDataDescription)
                        .map(data => data.name)
                        .filter(name => name !== undefined);

    return [...new Set(names)];
}

/**
 * @param loader The name of the loader's type, e.g. `training-data-loader`.
 * @param names The names of the structured data.
 * @returns The message of the loader's class of Java.
 */
export function loaderMessage(loader: string, names: readonly string[]): string {
    return noModelsMessage(`'${loader}' cannot read`, names, 'Remove it from the input and output features.');
}

/**
 * @param action The component and what it cannot do, e.g. `'writer' cannot write`.
 * @param names The names of the structured data.
 * @param solution What to do instead, one or more sentences.
 * @returns The message of `StructuredData` of Java for a data file, which cannot hold models.
 */
export function noModelsMessage(action: string, names: readonly string[], solution: string): string {
    return `${action} the structured data [${names.join(', ')}], since a data file cannot hold models. ${solution}`;
}
