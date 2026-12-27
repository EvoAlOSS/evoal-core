import {
    parseFilters,
    parsePathAtStart,
    type Path,
    type Position,
    type TypeFilter
} from '../interpreter/path-parser.js';

/**
 * The operator of an override: `:=` sets a value, `+=` appends one element to an array and `-=` removes one element
 *   of an array.
 */
export type OverrideOperator = ':=' | '+=' | '-=';

/**
 * An override of a value of a configuration file, e.g. `/algorithm/'size-of-population' := 40`. Every offset is one
 *   in {@link text}, from which the line and the column of a message follow.
 */
export interface Override {
    readonly kind: 'override';

    /** The whole text of the override, e.g. what follows `-Bcore:override=`. */
    readonly text: string;

    /** The path to the place that the override changes. */
    readonly path: Path;

    /** Where the path starts. */
    readonly pathOffset: number;

    /** Where the path ends, before the whitespace after it. */
    readonly pathEnd: number;

    /** Where the last step of the path starts, the place of a message about the target. */
    readonly lastStep: number;

    readonly operator: OverrideOperator;

    /** The expression after `:=` or `+=`, `undefined` for `-=`. */
    readonly expression?: OverrideExpression;

    /** The filters after `-=`, e.g. `[T][2]`, none for `:=` and `+=`. */
    readonly filters: readonly (TypeFilter | Position)[];
}

/** The expression of an override, as written. */
export interface OverrideExpression {
    readonly text: string;

    /** Where the expression starts in the text of the override. */
    readonly offset: number;
}

/** A syntax error of an override. */
export interface OverrideProblem {
    readonly kind: 'problem';

    /** The whole text of the override. */
    readonly text: string;

    /** Where the problem is in the text of the override. */
    readonly offset: number;

    /** The message, a sentence. */
    readonly message: string;
}

/** The hint for an override that ends in `;`, as a statement of a file does. */
export const FINAL_SEMICOLON_HINT = "An override has no ';' at its end.";

/** The operators, each with its length of 2. */
const OPERATORS: readonly OverrideOperator[] = [':=', '+=', '-='];

/** The whitespace between the parts of an override. */
const WHITESPACE = /[ \t\n\v\f\r]*/y;

/**
 * Reads the text of an override:
 *
 * ```
 * override := path ws* (assign ws* expression | '-=' ws* filter (ws* filter)* ws*)
 * assign   := ':=' | '+='
 * filter   := '[' 'exactly'? name ']' | '[' position ']'
 * ```
 *
 * The path parser decides where the path ends, after `:=` and `+=` everything is the expression, which may contain
 *   `:=`, `+=`, `-=` and `;` itself. The expression is not parsed here, since its grammar rule follows the place that
 *   the path selects. A path with `|` or `otherwise` outside parentheses is an error, since it is meant to select
 *   several places.
 *
 * @returns The override, or the first syntax error of its path, of its operator or of its filters.
 */
export function parseOverride(text: string): Override | OverrideProblem {
    const pathOffset = skipWhitespace(text, 0);
    const parsedPath = parsePathAtStart(text, pathOffset);
    if(parsedPath.kind === 'problem') {
        return invalidPath(text, pathOffset, parsedPath.offset, parsedPath.problem);
    }

    const { path, end, lastStep } = parsedPath.value;
    const pathEnd = pathOffset + text.substring(pathOffset, end).trimEnd().length;
    const pathText = text.substring(pathOffset, pathEnd);
    if(path.kind === 'union' || path.kind === 'otherwise') {
        const operator = path.kind === 'union' ? "'|'" : "'otherwise'";

        return problem(text, pathOffset, `The path "${pathText}" of an override has ${operator} outside of parentheses, `
                                   + 'but has to select one place.');
    }

    const operator = OPERATORS.find(candidate => text.startsWith(candidate, end));
    if(operator === undefined) {
        return missingOperator(text, end, pathText);
    }

    const afterOperator = skipWhitespace(text, end + operator.length);
    const common = { kind: 'override', text, path, pathOffset, pathEnd, lastStep, operator } as const;
    if(operator !== '-=') {
        return { ...common, expression: { text: text.substring(afterOperator), offset: afterOperator }, filters: [] };
    }

    const filters = parseFilters(text, afterOperator);
    if(filters.kind === 'problem') {
        const isFinalSemicolon = text.charAt(filters.offset) === ';' && filters.offset === text.trimEnd().length - 1;
        const hint = isFinalSemicolon ? ` ${FINAL_SEMICOLON_HINT}` : '';

        return problem(text, filters.offset, `The filters "${text.substring(afterOperator).trim()}" after '-=' are `
                                       + `invalid: ${filters.problem}.${hint}`);
    }

    return { ...common, filters: filters.value };
}

/**
 * @param pathOffset Where the path starts.
 * @param offset Where the problem is.
 * @returns The problem of a path with a syntax error. It quotes the text up to the first operator, since the path ends
 *   there at the latest.
 */
function invalidPath(text: string, pathOffset: number, offset: number, problemText: string): OverrideProblem {
    const operator = firstOperatorOutsideQuotes(text, pathOffset);
    const path = text.substring(pathOffset, operator ?? text.length).trim();

    return problem(text, offset, `Invalid path "${path}": ${problemText}.`);
}

/**
 * @returns Where the first operator outside of single quotes starts, `undefined` if there is none.
 */
function firstOperatorOutsideQuotes(text: string, start: number): number | undefined {
    let isQuoted = false;
    for(let offset = start; offset < text.length - 1; ++offset) {
        if(text.charAt(offset) === "'") {
            isQuoted = !isQuoted;
        }

        const isOperator = OPERATORS.some(operator => text.startsWith(operator, offset));
        if(!isQuoted && isOperator) {
            return offset;
        }
    }

    return undefined;
}

/**
 * @param end Where the path ends, after the whitespace that follows it.
 * @returns The problem of a path without an operator after it, with a hint if a character of the path belongs to the
 *   operator: `+` after a group repeats the group, and an unquoted name can end in `-`.
 */
function missingOperator(text: string, end: number, pathText: string): OverrideProblem {
    const found = end < text.length ? `'${text.charAt(end)}'` : 'the end';
    const message = `Expected ':=', '+=' or '-=' after the path "${pathText}", but found ${found}.`;
    const isEqualsSign = text.charAt(end) === '=';
    const before = text.charAt(end - 1);
    if(isEqualsSign && before === '+') {
        return problem(text, end, `${message} Write a space before '+=': '+' after a group repeats the group.`);
    }

    if(isEqualsSign && before === '-') {
        return problem(text, end, `${message} Write a space before '-=': a name without quotes can end in '-'.`);
    }

    return problem(text, end, message);
}

/**
 * @returns The problem at the offset of the text.
 */
function problem(text: string, offset: number, message: string): OverrideProblem {
    return { kind: 'problem', text, offset, message };
}

/**
 * @returns The offset after the whitespace at the offset.
 */
function skipWhitespace(text: string, offset: number): number {
    WHITESPACE.lastIndex = offset;

    return offset + (WHITESPACE.exec(text)?.[0].length ?? 0);
}
