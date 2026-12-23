import { AstUtils, type LangiumCoreServices, type ValidationAcceptor } from 'langium';

import {
    isApplyStatement,
    isMachineLearningModule,
    isSplitWriteStatement,
    type EvoalAstType,
    type Expression,
    type SplitWriteStatement,
    type WriteStatement
} from '../generated/ast.js';
import type { ConstantEvaluator } from '../interpreter/constant-evaluator.js';
import { isNumber, textOfReal, textOfValue, toDouble, type Value } from '../interpreter/values.js';
import { qualifiedNameOf } from '../names.js';
import { supertypesOf } from '../scope-provider.js';
import { Settings } from './settings.js';

/** The type of the split schemes. */
export const SPLIT_SCHEME = 'de.evoal.pipeline.split.split-scheme';

/** The tolerance of the sum of the shares of a split, as in `SplitWriter` of Java. */
export const SHARE_TOLERANCE = 1e-9;

/** A file of a split and the node of its name. */
interface NamedFile {
    readonly name: string | undefined;
}

/**
 * Registers the checks of `write` with the language: the files, the shares and the scheme of a split, and that an MLL
 *   file has no `write`.
 */
export function registerWriteChecks(services: LangiumCoreServices, evaluator: ConstantEvaluator): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({
        SplitWriteStatement: (statement, accept) => {
            checkFiles(statement, accept);
            checkShares(statement, evaluator, accept);
            checkScheme(statement, accept);
        },
        WriteStatement: checkNotInMachineLearning
    });
}

/**
 * Reports a split with fewer than two files, and each file that an earlier one names already.
 */
function checkFiles(statement: SplitWriteStatement, accept: ValidationAcceptor): void {
    const text = statementText(statement);
    if(statement.targets.length < 2) {
        accept('error', `A split needs at least two files, but ${text} has ${statement.targets.length}.`,
               { node: statement, property: 'targets' });
    }

    for(const problem of twiceNamedFiles(statement.targets.map(({ file }) => ({ name: file })))) {
        const message = `The files ${problem.first + 1} and ${problem.second + 1} of ${text} are both `
                        + `"${problem.name}". Every target needs a file of its own.`;
        accept('error', message, { node: statement.targets[problem.second], property: 'file' });
    }
}

/**
 * Reports an MLL file with `write`: the training does not run it (`ExecutionModelConverter` of Java has no case for
 *   it).
 */
function checkNotInMachineLearning(statement: WriteStatement, accept: ValidationAcceptor): void {
    const root = AstUtils.findRootNode(statement);
    if(isMachineLearningModule(root)) {
        accept('error', "An MLL file cannot use 'write'. Only a generator file writes data files with it.",
               { node: statement, keyword: 'write' });
    }
}

/**
 * Reports a scheme that is no split scheme, and a scheme with groups in `write n samples`, which can end in the
 *   middle of a group.
 */
function checkScheme(statement: SplitWriteStatement, accept: ValidationAcceptor): void {
    const scheme = statement.scheme;
    const type = scheme?.definition?.ref;
    if(type === undefined) {
        return;
    }

    const isScheme = supertypesOf(type).some(supertype => qualifiedNameOf(supertype) === SPLIT_SCHEME);
    if(!isScheme) {
        accept('error', `The scheme of ${statementText(statement)} has to be an instance of 'split-scheme', but `
                        + `'${type.name}' is no split scheme.`,
               { node: scheme });

        return;
    }

    const hasGroups = new Settings(scheme).valueOf('groups') !== undefined;
    if(hasGroups && !statement.all) {
        accept('error', `'${type.name}' with 'groups' needs 'write all samples': 'write n samples' stops after n rows, `
                        + 'which can divide the last group.',
               { node: statement, property: 'count' });
    }
}

/**
 * Reports each share that is known before the run and is no number in (0, 1], and shares that do not add up to 1.
 *   The step `'split-writer'` of Java checks the shares that only the run knows.
 */
function checkShares(statement: SplitWriteStatement, evaluator: ConstantEvaluator, accept: ValidationAcceptor): void {
    const text = statementText(statement);
    const numbers: number[] = [];
    for(const target of statement.targets) {
        const number = shareOf(target.share, evaluator);
        if(number === undefined) {
            continue;
        }

        if(!isShare(number.value)) {
            accept('error',
                   `The share of "${target.file}" in ${text} has to be a number in (0, 1], but it is `
                   + `'${number.text}'.`,
                   { node: target.share });
        }

        numbers.push(number.value);
    }

    const areKnown = numbers.length === statement.targets.length && numbers.every(isShare);
    const sum = numbers.reduce((total, share) => total + share, 0);
    if(areKnown && Math.abs(sum - 1) > SHARE_TOLERANCE) {
        accept('error', sumMessage(`The shares of ${text}`, sum), { node: statement, property: 'targets' });
    }
}

/**
 * @returns Whether the number is a share, a number in (0, 1].
 */
export function isShare(number: number): boolean {
    return number > 0 && number <= 1;
}

/**
 * @returns The share and its text, `undefined` if it is only known during the run or no number, which the check of
 *   the types reports.
 */
function shareOf(share: Expression | undefined,
                 evaluator: ConstantEvaluator): { value: number; text: string } | undefined {
    const evaluation = evaluator.evaluate(share);
    if(evaluation.kind !== 'value' || !isNumber(evaluation.value)) {
        return undefined;
    }

    return { value: toDouble(evaluation.value), text: textOfValue(evaluation.value) };
}

/**
 * @returns The text of the statement in messages, as Java writes it, e.g. `'write "a.csv"'` or
 *   `'write ... into "a.csv", "b.csv"'`.
 */
export function statementText(statement: WriteStatement): string {
    if(isApplyStatement(statement)) {
        return `'write "${statement.file}"'`;
    }

    const targets = isSplitWriteStatement(statement) ? statement.targets : [];
    const files = targets.map(({ file }) => `"${file}"`)
                         .join(', ');
    const samples = statement.all ? 'all samples ...' : '...';

    return `'write ${samples} into ${files}'`;
}

/**
 * @param subject What adds up, e.g. `The shares of 'write ... into "a.csv", "b.csv"'`.
 * @returns The message for shares that do not add up to 1.
 */
export function sumMessage(subject: string, sum: number): string {
    return `${subject} add up to ${textOfReal(sum)}, but they have to add up to 1.`;
}

/**
 * @returns The key of a file name, as Java compares them: the path without `.` segments, with `..` resolved where
 *   it can be, in lower case, since names that differ only in case are the same file on the default file systems
 *   of macOS and Windows.
 */
export function fileKey(name: string): string {
    const parts: string[] = [];
    for(const part of name.split('/')) {
        const last = parts.at(-1);
        if(part === '.' || (part === '' && parts.length > 0)) {
            continue;
        }

        if(part === '..' && last !== undefined && last !== '..' && last !== '') {
            parts.pop();
            continue;
        }

        parts.push(part);
    }

    return parts.join('/')
                .toLowerCase();
}

/**
 * @returns The positions of each file that an earlier one names already, with the position of the earlier one.
 *   Names are compared by {@link fileKey}.
 */
export function twiceNamedFiles(files: readonly NamedFile[]): { first: number; second: number; name: string }[] {
    const positions = new Map<string, number>();
    const result: { first: number; second: number; name: string }[] = [];
    for(const [index, { name }] of files.entries()) {
        if(name === undefined) {
            continue;
        }

        const key = fileKey(name);
        const first = positions.get(key);
        if(first === undefined) {
            positions.set(key, index);
        } else {
            result.push({ first, second: index, name });
        }
    }

    return result;
}

/**
 * @returns The values of an array, empty for any other value.
 */
export function valuesOf(value: Value | undefined): readonly Value[] {
    return Array.isArray(value) ? value as readonly Value[] : [];
}
