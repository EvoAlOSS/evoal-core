import type { AstNode } from 'langium';

import type { Instance } from '../generated/ast.js';
import type { KnownTypes } from '../interpreter/path-evaluator.js';
import type { Value } from '../interpreter/values.js';
import type { Settings } from './settings.js';

/** The value satisfies the annotation. */
export interface Satisfied {
    readonly kind: 'satisfied';
}

/** The value violates the annotation. */
export interface Violated {
    readonly kind: 'violated';

    /** The message after the subject, without a full stop, e.g. `is 1.3, but must be <= 1.0`. */
    readonly message: string;

    /**
     * What is wrong inside the value, e.g. an entry of a list. It is the place of the message if it is in the file with
     *   the value.
     */
    readonly node?: AstNode;
}

/** The value is only known during the run, or the file is not finished. Nothing is reported. */
export interface NotCheckable {
    readonly kind: 'notCheckable';
    readonly reason: string;
}

/** The result of a check, the `ConstraintCheck` of Java. */
export type CheckResult = NotCheckable | Satisfied | Violated;

/**
 * What a check knows of the file with the value.
 */
export interface CheckContext {
    /** The DL types of the file and of the modules that it imports, directly or through their imports. */
    readonly knownTypes: KnownTypes;

    /**
     * @returns Whether the values that the file gives the attributes of the instance have the right types. Otherwise
     *   their errors are reported already.
     */
    hasWellTypedValues(instance: Instance): boolean;

    /**
     * Reports a warning of the check at the place where it reports a violation, e.g. the note of a path that selects
     *   nothing since a position finds no value.
     *
     * @param warning The message after the subject, without a full stop, e.g. `has a 'features' path "x[3]" that
     *   selects nothing: [3] finds no value, the step finds 2`.
     */
    warn(warning: string): void;
}

/** A checker with the settings of one annotation. */
export interface ConfiguredChecker {
    readonly kind: 'configured';

    /**
     * @param value The value of an attribute or of an argument, or the instance for an annotation on a type.
     */
    check(value: Value, context: CheckContext): CheckResult;
}

/** An annotation whose settings cannot be used. */
export interface InvalidAnnotation {
    readonly kind: 'invalid';

    /** Why, as a sentence. It is missing if another check reports the mistake, e.g. that of the types. */
    readonly message?: string;
}

/**
 * Checks the values that an annotation type is on. A checker is registered in `ANNOTATION_CHECKERS`.
 */
export interface AnnotationChecker {
    /** The qualified name of the annotation type, e.g. `de.evoal.core.constraints.LowerBoundary`. */
    readonly annotation: string;

    /**
     * Reads the settings of an annotation once, for all values that it is checked on.
     */
    configure(settings: Settings): ConfiguredChecker | InvalidAnnotation;
}

/** The module of the annotation types of core. */
export const CONSTRAINTS_MODULE = 'de.evoal.core.constraints';

/** An annotation with a mistake that another check reports. */
export const REPORTED_ELSEWHERE: InvalidAnnotation = { kind: 'invalid' };

/**
 * @returns The configured checker with the check.
 */
export function configured(check: ConfiguredChecker['check']): ConfiguredChecker {
    return { kind: 'configured', check };
}

/**
 * @returns The annotation that the message rejects.
 */
export function invalidAnnotation(message: string): InvalidAnnotation {
    return { kind: 'invalid', message };
}

/**
 * @returns The result of a value that is only known during the run or that the file lacks.
 */
export function notCheckable(reason: string): NotCheckable {
    return { kind: 'notCheckable', reason };
}

/**
 * @returns The result of a valid value.
 */
export function satisfied(): Satisfied {
    return { kind: 'satisfied' };
}

/**
 * @param message The message after the subject, without a full stop.
 * @param node What is wrong inside the value, e.g. an entry of a list.
 * @returns The result of a wrong value.
 */
export function violated(message: string, node?: AstNode): Violated {
    return { kind: 'violated', message, node };
}
