import type { Value } from './values.js';

/** The expression has a value. */
export interface Computed<V> {
    readonly kind: 'value';
    readonly value: V;

    /**
     * A warning about the value, e.g. that a path selects nothing since a position finds no value: `that selects nothing:
     *   [3] finds no value, the step finds 2`. The check that uses the value reports it.
     */
    readonly note?: string;
}

/** The expression has no value before the run, or the file is not finished. */
export interface NotComputable {
    readonly kind: 'notComputable';
    readonly reason: string;

    /**
     * Whether the file is the reason, e.g. a name that links to nothing or a missing value. Another
     *   check reports it.
     */
    readonly isIncomplete: boolean;
}

/** The expression is wrong as it is written, e.g. it compares the literals of two enums. */
export interface Invalid {
    readonly kind: 'invalid';
    readonly message: string;
}

/**
 * The result of an evaluation. No evaluation throws an error, since Langium would report it in the file.
 */
export type Evaluation<V = Value> = Computed<V> | NotComputable | Invalid;

/**
 * @param note A warning about the value, see {@link Computed.note}.
 * @returns The evaluation of an expression with the value.
 */
export function computed<V>(value: V, note?: string): Computed<V> {
    return note === undefined ? { kind: 'value', value } : { kind: 'value', value, note };
}

/**
 * @returns The evaluation of an expression that uses something that is missing in the file.
 */
export function incomplete(reason: string): NotComputable {
    return { kind: 'notComputable', reason, isIncomplete: true };
}

/**
 * @returns The evaluation of an expression that is wrong as it is written.
 */
export function invalid(message: string): Invalid {
    return { kind: 'invalid', message };
}

/**
 * @returns The evaluation of an expression without a value before the run.
 */
export function notComputable(reason: string): NotComputable {
    return { kind: 'notComputable', reason, isIncomplete: false };
}

/**
 * @returns What the function makes of the value, or the evaluation itself if it has none.
 */
export function andThen<V, R>(evaluation: Evaluation<V>, next: (value: V) => Evaluation<R>): Evaluation<R> {
    return evaluation.kind === 'value' ? next(evaluation.value) : evaluation;
}

/**
 * @returns The values of all evaluations, or the first evaluation without a value.
 */
export function allOf<V>(evaluations: Iterable<Evaluation<V>>): Evaluation<V[]> {
    const values: V[] = [];
    for(const evaluation of evaluations) {
        if(evaluation.kind !== 'value') {
            return evaluation;
        }

        values.push(evaluation.value);
    }

    return computed(values);
}
