import { computed, invalid, type Evaluation, type Invalid } from './evaluation.js';

/** `[T]` or `[exactly T]`: keeps the instances of the DL type. */
export interface TypeFilter {
    readonly kind: 'typeFilter';

    /** The name of the DL type. */
    readonly typeName: string;

    /** Whether only instances of exactly that type are kept, not those of a subtype. */
    readonly exactly: boolean;

    /** The position of the type name in the text of the path, starting at 0. */
    readonly offset: number;
}

/**
 * `[n]`: keeps the n-th of the values that the step selected from one object, counted from 1 after the filters and
 *   groups before it in the same step. It is no path of its own, only a postfix of a step.
 */
export interface Position {
    readonly kind: 'position';

    /** The number in the brackets, from 1 on. */
    readonly index: number;

    /** The position of the number in the text of the path, starting at 0. */
    readonly offset: number;
}

/** What follows the primary of a step: a filter, a position or a group. */
export type Postfix = Path | Position;

/**
 * A step of a path, or several of them:
 *
 * - `self` (`.`): the object itself.
 * - `parent` (`..`): the containing object.
 * - `root` (`/` at the start): the module of the file.
 * - `allChildren` (`*`): all children.
 * - `descendants` (`//`): the object and all objects below it.
 * - `child` (`name`): the child of the name, without its quotes.
 * - `repetition` (`(p)*` or `(p)+`): the path any number of times, at least once for `+`.
 * - `sequence` (`p1/p2`): the steps one after the other. A step with filters or groups after its primary is a
 *   sequence of its own, e.g. `x[T]`.
 * - `step` (`x[2]`, `x[T][2]`): a step with a position among its postfixes. Its postfixes are applied to what the
 *   primary selects from each object on its own, so that a position counts per object.
 * - `union` (`p1 | p2`): the selections of all paths.
 * - `otherwise` (`p1 otherwise p2`): for each object, what the first path selects, or what the next one selects if
 *   it selects nothing (the operator `otherwise` of XPath 4.0).
 */
export type Path =
    { readonly kind: 'self' | 'parent' | 'root' | 'allChildren' | 'descendants' }
    | { readonly kind: 'child'; readonly name: string }
    | TypeFilter
    | { readonly kind: 'repetition'; readonly path: Path; readonly atLeastOnce: boolean }
    | { readonly kind: 'sequence'; readonly steps: readonly Path[] }
    | PositionStep
    | { readonly kind: 'union'; readonly alternatives: readonly Path[] }
    | { readonly kind: 'otherwise'; readonly paths: readonly Path[] };

/** A step with a position among its postfixes, e.g. `x[T][2]`. */
export interface PositionStep {
    readonly kind: 'step';
    readonly primary: Path;
    readonly postfixes: readonly Postfix[];
}

/**
 * The path at the start of a text, see {@link parsePathAtStart}.
 */
export interface PathAtStart {
    readonly path: Path;

    /** Where the path ends in the text, after the whitespace that follows it. */
    readonly end: number;

    /** Where the last step of the path starts in the text. */
    readonly lastStep: number;
}

/**
 * A part of a text that the parser read, or the problem that it found.
 */
export type ParsedPart<V> =
    { readonly kind: 'parsed'; readonly value: V }
    | { readonly kind: 'problem'; readonly offset: number; readonly problem: string };

/** The digits of a position. */
const DIGITS = /[0-9]+/y;

/** The keyword of a filter that keeps only instances of exactly the type. */
const EXACTLY = 'exactly';

/** The keyword between the paths of an `otherwise`. */
const OTHERWISE = 'otherwise';

/** The first character of a name without quotes. */
const NAME_START = /[\p{L}_]/u;

/** A name without quotes. */
const NAME = /[\p{L}\p{Nd}_-]*/uy;

/** The characters with which a step starts. */
const STEP_START = /[.*[('\p{L}_]/u;

/** The whitespace between the tokens. */
const WHITESPACE = /[ \t\n\v\f\r]*/y;

/**
 * Parses the text of a path expression (`path "…"`). It follows
 *   XPath, with groups and repetitions of the property paths of SPARQL 1.1:
 *
 * ```
 * path     := union ('otherwise' union)*
 * union    := sequence ('|' sequence)*
 * sequence := ('/' | '//')? step? (('/' | '//') step)*
 * step     := primary postfix*
 * primary  := '.' | '..' | '*' | name | filter | group
 * postfix  := filter | position | group
 * filter   := '[' 'exactly'? name ']'
 * position := '[' the ASCII digits of a number from 1 on ']'
 * group    := '(' path ')' ('*' | '+')?
 * name     := an unquoted name of letters, digits, '_' and '-' | a name in single quotes
 * ```
 *
 * A `/` at the start is the module of the file, and `//` selects the objects and all objects below them
 *   before the next step. A `*` directly after a group is the repetition, everywhere else it selects all
 *   children. `otherwise` binds less tightly than `|`, as in XPath 4.0, and is a keyword only between two
 *   paths, as a whole unquoted name: elsewhere `otherwise` is the name of a step.
 *
 * A position `[n]` counts as in XPath: from 1 on, for each object among what the step selected from it, after the
 *   filters and groups before the position in the same step. So `//x[1]` is the first value of `x` in each object and
 *   `(//x)[1]` the first `x` of the whole selection. A position in a step that selects at most the object itself,
 *   e.g. `.[1]` or `//[T][1]`, is an error. A name never starts with a digit, so no path that is valid without
 *   positions changes its meaning.
 *
 * @returns The path, or an invalid evaluation that names the position of the problem.
 */
export function parsePath(text: string): Evaluation<Path> {
    try {
        const path = new PathParser(text).parse();

        return computed(path);
    } catch(error) {
        if(error instanceof PathError) {
            return invalidPath(text, error.offset, error.message);
        }

        throw error;
    }
}

/**
 * Parses the longest path at the start of the text of an override, e.g. `/algorithm/x` of `/algorithm/x := 1`, with
 *   the grammar of {@link parsePath}. The keyword `otherwise` is read only if a path follows it, so that the text
 *   after the path can be an operator.
 *
 * @param start Where the path starts in the text.
 * @returns The path with the offsets in the whole text, or the problem with its offset in the whole text.
 */
export function parsePathAtStart(text: string, start = 0): ParsedPart<PathAtStart> {
    return parsePart(() => {
        const parser = new PathParser(text, start, true);
        const path = parser.path();

        return { path, end: parser.offset(), lastStep: parser.lastStepStart() };
    });
}

/**
 * Parses one or more filters and positions, e.g. `[T][2]`, with whitespace between and after them, up to the end of
 *   the text, e.g. the right side of an override with `-=`.
 *
 * @param start Where the first filter starts in the text.
 * @returns The filters and positions with the offsets in the whole text, or the problem with its offset in the whole
 *   text.
 */
export function parseFilters(text: string, start = 0): ParsedPart<readonly (TypeFilter | Position)[]> {
    return parsePart(() => new PathParser(text, start, true).filters());
}

/**
 * @param offset The position of the problem in the text, starting at 0.
 * @param problem What is wrong, e.g. `expected ']'`.
 * @returns The invalid evaluation of the path, with the position of the problem in the path.
 */
export function invalidPath(text: string, offset: number, problem: string): Invalid {
    return invalid(`Invalid path "${text}" at position ${offset + 1}: ${problem}.`);
}

/**
 * @returns The type filters of the path and of the paths in it.
 */
export function typeFiltersOf(path: Path): TypeFilter[] {
    switch(path.kind) {
        case 'typeFilter': return [path];
        case 'repetition': return typeFiltersOf(path.path);
        case 'sequence': return path.steps.flatMap(typeFiltersOf);
        case 'union': return path.alternatives.flatMap(typeFiltersOf);
        case 'otherwise': return path.paths.flatMap(typeFiltersOf);
        case 'step': return [path.primary, ...path.postfixes].flatMap(typeFiltersOfPostfix);
        default: return [];
    }
}

/**
 * @returns The type filters of the postfix of a step, none for a position.
 */
function typeFiltersOfPostfix(postfix: Postfix): TypeFilter[] {
    return postfix.kind === 'position' ? [] : typeFiltersOf(postfix);
}

/**
 * @returns The value that the parser makes, or the problem at which it stops.
 */
function parsePart<V>(parse: () => V): ParsedPart<V> {
    try {
        return { kind: 'parsed', value: parse() };
    } catch(error) {
        if(error instanceof PathError) {
            return { kind: 'problem', offset: error.offset, problem: error.message };
        }

        throw error;
    }
}

/** Ends the parser at a problem. It never leaves {@link parsePath}. */
class PathError extends Error {
    constructor(readonly offset: number, problem: string) {
        super(problem);
    }
}

/** Parses one text from left to right. */
class PathParser {
    /** Where the last step that the parser read starts. */
    private lastStep: number;

    private position: number;

    /**
     * @param start Where the parser starts in the text.
     * @param isInOverride Whether the path is the start of an override, so that `otherwise` without a path after it is
     *   no keyword.
     */
    constructor(private readonly text: string, start = 0, private readonly isInOverride = false) {
        this.position = start;
        this.lastStep = start;
    }

    private current(): string {
        return this.text.charAt(this.position);
    }

    /**
     * @returns The digits at the position, without reading them, an empty text if there are none.
     */
    private digitsAhead(): string {
        return this.digitsAheadOf(this.position);
    }

    /**
     * @returns The digits at the offset, without reading them.
     */
    private digitsAheadOf(offset: number): string {
        DIGITS.lastIndex = offset;

        return DIGITS.exec(this.text)?.[0] ?? '';
    }

    /**
     * @returns The problem of a step that starts with a digit, e.g. `/2`.
     */
    private digitStep(): PathError {
        return this.error(`a name does not start with a digit, a position is written as '[${this.digitsAhead()}]'`);
    }

    private error(problem: string): PathError {
        return new PathError(this.position, problem);
    }

    private expect(expected: string): void {
        this.skip(WHITESPACE);
        if(this.current() !== expected) {
            throw this.error(`expected '${expected}'`);
        }

        this.position++;
    }

    private filter(): TypeFilter | Position {
        this.expect('[');
        this.skip(WHITESPACE);
        if(this.digitsAhead() !== '') {
            return this.positionFilter();
        }

        const isSigned = this.current() === '-' || this.current() === '+';
        if(isSigned && this.digitsAheadOf(this.position + 1) !== '') {
            throw this.error('positions start at 1');
        }

        let offset = this.position;
        let typeName = this.name();
        this.skip(WHITESPACE);
        const isFollowedByName = !this.isAtEnd() && this.current() !== ']';
        // a type named 'exactly' is written alone
        const exactly = typeName === EXACTLY && isFollowedByName;
        if(exactly) {
            if(this.digitsAhead() !== '') {
                throw this.error("'exactly' takes a type, not a position");
            }

            offset = this.position;
            typeName = this.name();
        }

        this.expect(']');

        return { kind: 'typeFilter', typeName, exactly, offset };
    }

    /**
     * @returns The filters and positions up to the end of the text.
     */
    filters(): (TypeFilter | Position)[] {
        const filters: (TypeFilter | Position)[] = [];
        do {
            filters.push(this.filter());
            this.skip(WHITESPACE);
        } while(this.current() === '[');

        if(!this.isAtEnd()) {
            throw this.error(`expected '[' or the end, but found '${this.current()}'`);
        }

        return filters;
    }

    private group(): Path {
        this.expect('(');
        const path = this.path();
        this.expect(')');
        if(this.reads('*')) {
            return { kind: 'repetition', path, atLeastOnce: false };
        }

        return this.reads('+') ? { kind: 'repetition', path, atLeastOnce: true } : path;
    }

    private isAtEnd(): boolean {
        return this.position >= this.text.length;
    }

    private isStepStart(): boolean {
        this.skip(WHITESPACE);

        return STEP_START.test(this.current());
    }

    /**
     * @returns Where the last step that the parser read starts.
     */
    lastStepStart(): number {
        return this.lastStep;
    }

    private name(): string {
        this.skip(WHITESPACE);
        if(this.isAtEnd()) {
            throw this.error('expected a name');
        }

        if(this.current() === "'") {
            return this.quotedName();
        }

        if(!NAME_START.test(this.current())) {
            throw this.error(`expected a name, but found '${this.current()}'`);
        }

        return this.skip(NAME);
    }

    /**
     * @returns Where the parser is in the text.
     */
    offset(): number {
        return this.position;
    }

    parse(): Path {
        const path = this.path();
        this.skip(WHITESPACE);
        if(!this.isAtEnd()) {
            throw this.error(`unexpected '${this.current()}'`);
        }

        return path;
    }

    path(): Path {
        const paths = [this.union()];
        while(this.readsOtherwise()) {
            paths.push(this.union());
        }

        return paths.length === 1 ? paths[0] : { kind: 'otherwise', paths };
    }

    /**
     * Reads a position, e.g. `[2]`, after its `[`.
     */
    private positionFilter(): Position {
        const offset = this.position;
        const digits = this.skip(DIGITS);
        const index = Number(digits);
        if(index === 0) {
            throw new PathError(offset, 'positions start at 1');
        }

        if(!Number.isSafeInteger(index)) {
            throw new PathError(offset, 'the position is too large');
        }

        this.expect(']');

        return { kind: 'position', index, offset };
    }

    private primary(): Path | Position {
        this.skip(WHITESPACE);
        if(this.reads('..')) {
            return { kind: 'parent' };
        }

        if(this.reads('.')) {
            return { kind: 'self' };
        }

        if(this.reads('*')) {
            return { kind: 'allChildren' };
        }

        switch(this.current()) {
            case '[': return this.filter();
            case '(': return this.group();
            default: return { kind: 'child', name: this.name() };
        }
    }

    private quotedName(): string {
        const end = this.text.indexOf("'", this.position + 1);
        if(end < 0) {
            throw this.error('the quoted name is not closed');
        }

        const name = this.text.substring(this.position + 1, end);
        if(name === '') {
            throw this.error('the quoted name is empty');
        }

        this.position = end + 1;

        return name;
    }

    /**
     * Reads the token if it is next.
     */
    private reads(token: string): boolean {
        const isNext = this.text.startsWith(token, this.position);
        if(isNext) {
            this.position += token.length;
        }

        return isNext;
    }

    /**
     * Reads the keyword `otherwise` if the next unquoted name is exactly it, so that e.g. `otherwisex` is no keyword.
     */
    private readsOtherwise(): boolean {
        this.skip(WHITESPACE);
        const start = this.position;
        if(!NAME_START.test(this.current())) {
            return false;
        }

        const isKeyword = this.skip(NAME) === OTHERWISE;
        // in an override, an operator can follow the path, e.g. in "/a/otherwise := 1"
        const isFollowedByPath = !this.isInOverride || this.isStepStart() || this.current() === '/';
        if(!isKeyword || !isFollowedByPath) {
            this.position = start;
        }

        return isKeyword && isFollowedByPath;
    }

    /**
     * Reads a separator and adds the descendants step of a `//`.
     *
     * @returns Whether there was a separator.
     */
    private readsSeparator(steps: Path[]): boolean {
        this.skip(WHITESPACE);
        if(this.reads('//')) {
            steps.push({ kind: 'descendants' });

            return true;
        }

        return this.reads('/');
    }

    private sequence(): Path {
        const steps: Path[] = [];
        this.skip(WHITESPACE);
        if(this.current() === '/') {
            steps.push({ kind: 'root' });
            this.readsSeparator(steps);
            this.skip(WHITESPACE);
            if(this.digitsAhead() !== '') {
                throw this.digitStep();
            }

            if(!this.isStepStart()) {
                return toPath(steps);
            }
        }

        steps.push(this.step());
        while(this.readsSeparator(steps)) {
            steps.push(this.step());
        }

        return toPath(steps);
    }

    /**
     * Skips the characters that the sticky expression matches.
     *
     * @returns The skipped text.
     */
    private skip(expression: RegExp): string {
        expression.lastIndex = this.position;
        const skipped = expression.exec(this.text)?.[0] ?? '';
        this.position += skipped.length;

        return skipped;
    }

    private step(): Path {
        this.skip(WHITESPACE);
        if(this.digitsAhead() !== '') {
            throw this.digitStep();
        }

        if(!this.isStepStart()) {
            const problem = this.isAtEnd() ? 'expected a step' : `expected a step, but found '${this.current()}'`;
            throw this.error(problem);
        }

        const start = this.position;
        const primary = this.primary();
        const postfixes: Postfix[] = [];
        for(;;) {
            this.skip(WHITESPACE);
            if(this.current() === '[') {
                postfixes.push(this.filter());
            } else if(this.current() === '(') {
                postfixes.push(this.group());
            } else {
                // a group in the step has steps of its own
                this.lastStep = start;

                return toStep(primary, postfixes);
            }
        }
    }

    private union(): Path {
        const alternatives = [this.sequence()];
        this.skip(WHITESPACE);
        while(this.reads('|')) {
            alternatives.push(this.sequence());
            this.skip(WHITESPACE);
        }

        return alternatives.length === 1 ? alternatives[0] : { kind: 'union', alternatives };
    }
}

/**
 * @returns The only step, or the sequence of the steps.
 */
function toPath(steps: readonly Path[]): Path {
    return steps.length === 1 ? steps[0] : { kind: 'sequence', steps };
}

/**
 * @returns The step of the primary and its postfixes: a {@link PositionStep} if one of them is a position, otherwise
 *   the primary alone or the sequence of the primary and the postfixes.
 * @throws PathError If a position is in a step that selects at most the object itself.
 */
function toStep(primary: Path | Position, postfixes: readonly Postfix[]): Path {
    if(primary.kind === 'position') {
        throw selectsAtMostItself(primary);
    }

    const firstPosition = postfixes.findIndex(postfix => postfix.kind === 'position');
    if(firstPosition < 0) {
        return toPath([primary, ...(postfixes as Path[])]);
    }

    const selectsItself = primary.kind === 'self' || primary.kind === 'parent' || primary.kind === 'typeFilter';
    const isFilteredOnly = postfixes.slice(0, firstPosition)
                                    .every(postfix => postfix.kind === 'typeFilter');
    if(selectsItself && isFilteredOnly) {
        throw selectsAtMostItself(postfixes[firstPosition] as Position);
    }

    return { kind: 'step', primary, postfixes };
}

/**
 * @returns The problem of a position in a step that selects at most the object that it starts from, e.g. `.[1]`,
 *   `[T][1]` or `//[T][1]`, where the position keeps that object or nothing.
 */
function selectsAtMostItself(position: Position): PathError {
    return new PathError(position.offset,
                         `the step selects at most the object itself, so [${position.index}] counts nothing: write `
                         + `the selection in parentheses for the n-th of all of it, e.g. (//[T])[${position.index}]`);
}
