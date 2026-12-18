import type { ClassDefinition, DataDescription, EnumDefinition, FunctionDefinition } from '../generated/ast.js';
import { qualifiedNameOf } from '../names.js';
import { supertypesOf } from '../scope-provider.js';

/** A real number. */
export interface RealNumber {
    readonly kind: 'real';

    /**
     * Whether only integers are computed and a division among them gives the real, e.g. `n / 4`. Where an
     *   integer is expected, the fraction of such a real is cut.
     */
    readonly isIntDivision: boolean;
}

/** An array whose elements have the type. */
export interface ArrayOf {
    readonly kind: 'array';
    readonly elements: EvoalType;
}

/** An instance of the DL type or of a subtype. */
export interface InstanceOf {
    readonly kind: 'instance';
    readonly definition: ClassDefinition;
}

/** A literal of the enum. */
export interface LiteralOf {
    readonly kind: 'enum';
    readonly definition: EnumDefinition;
}

/** A reference to data. The type `data` of the DL is data without a description. */
export interface DataOf {
    readonly kind: 'data';
    readonly description?: DataDescription;
}

/** The result of a function without one. */
export interface Nothing {
    readonly kind: 'void';
    readonly definition?: FunctionDefinition;
}

/**
 * A type without parts: the types of the DL, a `step` of a pipeline, and `unknown` for an expression whose
 *   type is not known, e.g. since a name in it links to nothing or another check reports it.
 */
export interface PlainType {
    readonly kind: 'int' | 'string' | 'boolean' | 'literal' | 'path' | 'expression' | 'step' | 'unknown';
}

/**
 * The type of an expression. These are the types of the DL.
 */
export type EvoalType = ArrayOf | DataOf | InstanceOf | LiteralOf | Nothing | PlainType | RealNumber;

export const BOOLEAN: EvoalType = { kind: 'boolean' };

export const INT: EvoalType = { kind: 'int' };

/** A real that is no division of integers. */
export const REAL: EvoalType = { kind: 'real', isIntDivision: false };

export const STRING: EvoalType = { kind: 'string' };

export const UNKNOWN: EvoalType = { kind: 'unknown' };

/**
 * @returns Whether the type is a number.
 */
export function isNumberType(type: EvoalType): boolean {
    return type.kind === 'int' || type.kind === 'real';
}

/**
 * @returns The type of a value for a message, e.g. `a string` or `the data 'x'`.
 */
export function describeType(type: EvoalType): string {
    switch(type.kind) {
        case 'array': return 'an array';
        case 'boolean': return 'a boolean';
        case 'data': return type.description === undefined ? 'data' : `the data '${type.description.name}'`;
        case 'enum': return `a literal of the enum '${type.definition.name}'`;
        case 'instance': return `an instance of '${type.definition.name}'`;
        case 'int':
        case 'real': return 'a number';
        case 'path': return 'a path';
        case 'step': return 'a step of a pipeline';
        case 'string': return 'a string';
        case 'void': return `the result of '${type.definition?.name}', which returns nothing`;
        default: return type.kind;
    }
}

/**
 * @returns Whether the definitions are the same one. The names decide, since a file can be loaded twice, e.g.
 *   from a folder and from a jar.
 */
export function isSameDefinition(first: ClassDefinition | EnumDefinition,
                                 second: ClassDefinition | EnumDefinition): boolean {
    return first === second || qualifiedNameOf(first) === qualifiedNameOf(second);
}

/**
 * @returns Whether the type is the other one or inherits from it.
 */
export function isSubtype(type: ClassDefinition, supertype: ClassDefinition): boolean {
    return supertypesOf(type).some(candidate => isSameDefinition(candidate, supertype));
}

/**
 * @returns The type of a value whose type says nothing about the value itself: an attribute of the type
 *   `literal` or `expression` can hold a number or a text, and a path selects anything. Other types are
 *   returned as they are.
 */
export function withoutOpenType(type: EvoalType): EvoalType {
    const isOpen = type.kind === 'literal' || type.kind === 'expression' || type.kind === 'path';

    return isOpen ? UNKNOWN : type;
}
