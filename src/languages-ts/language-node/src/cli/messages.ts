import { isAbsolute, relative, sep } from 'node:path';

import { JAR_SCHEME, type OverrideResult } from '@evoal/language';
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
    /** The number of the override in whose text the message is, from 1 on, `undefined` for a message in the file. */
    readonly override?: number;
    /** The line, from 1 on, in the file or in the text of the override. */
    readonly line: number;
    /** The column, from 1 on. */
    readonly column: number;
    readonly severity: 'error' | 'warning';
    readonly text: string;
}

/**
 * @param documents The documents, which are built with their checks.
 * @param overridden The results of the overrides by the documents that they changed. A message of such a document
 *   is at its place in the file or in the text of an override, and the problems of the overrides are errors.
 * @returns Their errors and warnings in the order of the files and positions, those of the overrides after those of
 *   the file in the order of the overrides. Warnings of files in jars are left out, since the user of a configuration
 *   cannot change them, and information and hints of all files.
 */
export function messagesOf(documents: readonly LangiumDocument[],
                           overridden: ReadonlyMap<LangiumDocument, OverrideResult> = new Map()): Message[] {
    return documents.flatMap(document => messagesIn(document, overridden.get(document))).toSorted(compareMessages);
}

/**
 * @returns The message on one line, e.g. `search.ol:12:5: error: 'rate' expects a real, …`, or for a message in an
 *   override `search.ol (override 2):1:38: error: …`.
 */
export function describeMessage({ file, override, line, column, severity, text }: Message): string {
    const place = override === undefined ? file : `${file} (override ${override})`;

    return `${place}:${line}:${column}: ${severity}: ${text.replaceAll(/\s*[\r\n]\s*/g, ' ')}`;
}

/**
 * @param result The result of the overrides that changed the document, if any.
 * @returns The errors and warnings of the document, for a file in a jar only the errors, and the problems of the
 *   overrides.
 */
function messagesIn(document: LangiumDocument, result: OverrideResult | undefined): Message[] {
    const file = pathOf(document.uri);
    const isInJar = document.uri.scheme === JAR_SCHEME;
    const problems = (result?.diagnostics ?? []).map(problem => ({
        file,
        override: problem.override,
        line: problem.line + 1,
        column: problem.character + 1,
        severity: 'error' as const,
        text: problem.message
    }));
    const messages = (document.diagnostics ?? []).flatMap(({ message, range, severity: number }) => {
        const severity = SEVERITIES.get(number);
        if(severity === undefined || (isInJar && severity === 'warning')) {
            return [];
        }

        const text = typeof message === 'string' ? message : message.value;
        const place = result === undefined ? range.start : result.placeOf(range.start);
        const override = 'override' in place ? place.override : undefined;

        return [{ file, override, line: place.line + 1, column: place.character + 1, severity, text }];
    });

    return [...problems, ...messages];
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
 * Compares messages by their files, then the messages of a file before those of its overrides, these by the numbers of
 *   the overrides, then by lines and columns.
 */
function compareMessages(first: Message, second: Message): number {
    if(first.file !== second.file) {
        return first.file < second.file ? -1 : 1;
    }

    const firstOverride = first.override ?? 0;
    const secondOverride = second.override ?? 0;

    return firstOverride - secondOverride || first.line - second.line || first.column - second.column;
}
