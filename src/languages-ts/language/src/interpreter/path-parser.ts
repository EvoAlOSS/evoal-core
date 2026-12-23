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
 * A step of a path, or several of them:
 *
 * - `self` (`.`): the object itself.
 * - `parent` (`..`): the containing object.
 * - `root` (`/` at the start): the module of the file.
 * - `allChildren` (`*`): all children.
 * - `descendants` (`//`): the object and all objects below it.
 * - `child` (`name`): the child of the name, without its quotes.
 * - `repetition` (`(p)*` or `(p)+`): the path any number of times, at least once for `+`.
 * - `sequence` (`p1/p2`): the steps one after the other.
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
    | { readonly kind: 'union'; readonly alternatives: readonly Path[] }
    | { readonly kind: 'otherwise'; readonly paths: readonly Path[] };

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
 * Parses the text of a path expression (`path "…"`), with the syntax of Java's `PathParser`. It follows
 *   XPath, with groups and repetitions of the property paths of SPARQL 1.1:
 *
 * ```
 * path     := union ('otherwise' union)*
 * union    := sequence ('|' sequence)*
 * sequence := ('/' | '//')? step? (('/' | '//') step)*
 * step     := primary postfix*
 * primary  := '.' | '..' | '*' | name | filter | group
 * postfix  := filter | group
 * filter   := '[' 'exactly'? name ']'
 * group    := '(' path ')' ('*' | '+')?
 * name     := an unquoted name of letters, digits, '_' and '-' | a name in single quotes
 * ```
 *
 * A `/` at the start is the module of the file, and `//` selects the objects and all objects below them
 *   before the next step. A `*` directly after a group is the repetition, everywhere else it selects all
 *   children. `otherwise` binds less tightly than `|`, as in XPath 4.0, and is a keyword only between two
 *   paths, as a whole unquoted name: elsewhere `otherwise` is the name of a step.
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
 * @param offset The position of the problem in the text, starting at 0.
 * @param problem What is wrong, e.g. `expected ']'`.
 * @returns The invalid evaluation of the path, with the message of Java's `PathException`.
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
        default: return [];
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
    private position = 0;

    constructor(private readonly text: string) {
    }

    private current(): string {
        return this.text.charAt(this.position);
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

    private filter(): Path {
        this.expect('[');
        this.skip(WHITESPACE);
        let offset = this.position;
        let typeName = this.name();
        this.skip(WHITESPACE);
        const isFollowedByName = !this.isAtEnd() && this.current() !== ']';
        // a type named 'exactly' is written alone
        const exactly = typeName === EXACTLY && isFollowedByName;
        if(exactly) {
            offset = this.position;
            typeName = this.name();
        }

        this.expect(']');

        return { kind: 'typeFilter', typeName, exactly, offset };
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

    parse(): Path {
        const path = this.path();
        this.skip(WHITESPACE);
        if(!this.isAtEnd()) {
            throw this.error(`unexpected '${this.current()}'`);
        }

        return path;
    }

    private path(): Path {
        const paths = [this.union()];
        while(this.readsOtherwise()) {
            paths.push(this.union());
        }

        return paths.length === 1 ? paths[0] : { kind: 'otherwise', paths };
    }

    private primary(): Path {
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
        if(!isKeyword) {
            this.position = start;
        }

        return isKeyword;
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
        if(!this.isStepStart()) {
            const problem = this.isAtEnd() ? 'expected a step' : `expected a step, but found '${this.current()}'`;
            throw this.error(problem);
        }

        const steps = [this.primary()];
        for(;;) {
            this.skip(WHITESPACE);
            if(this.current() === '[') {
                steps.push(this.filter());
            } else if(this.current() === '(') {
                steps.push(this.group());
            } else {
                return toPath(steps);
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
