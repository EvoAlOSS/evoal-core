import { isAbsolute, relative, sep } from 'node:path';

import { JAR_SCHEME } from '@evoal/language';
import type { LangiumDocument, URI } from 'langium';

import { jarEntryOf } from '../jar-source.js';

/** The severities that the tool prints, by the number that LSP gives them. */
const SEVERITIES: ReadonlyMap<number | undefined, 'error' | 'warning'> = new Map([[1, 'error'], [2, 'warning']]);

/**
 * An error or a warning at a position of a file.
 */
export interface Message {
    /** The path of the file, see {@link pathOf}. */
    readonly file: string;
    /** The line, from 1 on. */
    readonly line: number;
    /** The column, from 1 on. */
    readonly column: number;
    readonly severity: 'error' | 'warning';
    readonly text: string;
}

/**
 * @param documents The documents, which are built with their checks.
 * @returns Their errors and warnings in the order of the files and positions. Warnings of files in jars are
 *   left out, since the user of a configuration cannot change them, and information and hints of all files.
 */
export function messagesOf(documents: readonly LangiumDocument[]): Message[] {
    return documents.flatMap(messagesIn).toSorted(compareMessages);
}

/**
 * @returns The message on one line, e.g. `search.ol:12:5: error: 'rate' expects a real, …`.
 */
export function describeMessage({ file, line, column, severity, text }: Message): string {
    return `${file}:${line}:${column}: ${severity}: ${text.replaceAll(/\s*[\r\n]\s*/g, ' ')}`;
}

/**
 * @returns The errors and warnings of the document, for a file in a jar only the errors.
 */
function messagesIn(document: LangiumDocument): Message[] {
    const file = pathOf(document.uri);
    const isInJar = document.uri.scheme === JAR_SCHEME;

    return (document.diagnostics ?? []).flatMap(({ message, range, severity: number }) => {
        const severity = SEVERITIES.get(number);
        if(severity === undefined || (isInJar && severity === 'warning')) {
            return [];
        }

        const text = typeof message === 'string' ? message : message.value;

        return [{ file, line: range.start.line + 1, column: range.start.character + 1, severity, text }];
    });
}

/**
 * @returns The path of the file, relative to the current folder if the file is in it. The path of a file in
 *   a jar is the path of the jar, `!/` and the path in the jar.
 */
function pathOf(uri: URI): string {
    const inJar = jarEntryOf(uri);

    return inJar === undefined ? shortPathOf(uri.fsPath) : `${shortPathOf(inJar.jar)}!/${inJar.entry}`;
}

/**
 * @returns The path relative to the current folder if it is in this folder, otherwise the path itself.
 */
function shortPathOf(path: string): string {
    const shortPath = relative(process.cwd(), path);
    const isOutside = isAbsolute(shortPath) || shortPath.split(sep)[0] === '..';

    return isOutside ? path : shortPath;
}

/**
 * Compares messages by their files, lines and columns.
 */
function compareMessages(first: Message, second: Message): number {
    if(first.file !== second.file) {
        return first.file < second.file ? -1 : 1;
    }

    return first.line - second.line || first.column - second.column;
}
