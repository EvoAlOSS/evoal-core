import type { InsertedPart, Splice } from './splice.js';

/**
 * Where a position of the overridden text comes from: the original text of the file, or the text of an override.
 */
export type Origin =
    { readonly kind: 'file'; readonly offset: number }
    | { readonly kind: 'override'; readonly number: number; readonly offset: number };

/** A splice of an override with its number, from 1 on. */
interface NumberedSplice {
    readonly splice: Splice;
    readonly number: number;

    /** Where the text of the override starts that the splice writes itself, e.g. the last step of its path. */
    readonly writtenOffset: number;
}

/**
 * Maps the positions of the overridden text to the original text of the file and to the texts of the overrides. A
 *   position before a splice stays, one behind it moves by the difference of the lengths, and one inside it belongs to
 *   the override. The maps of several overrides compose.
 */
export class PositionMap {
    private readonly splices: NumberedSplice[] = [];

    /**
     * Adds the splice of the next override.
     *
     * @param number The number of the override, from 1 on.
     * @param writtenOffset Where the text that the splice writes itself belongs in the override, the last step of its
     *   path.
     */
    add(splice: Splice, number: number, writtenOffset: number): void {
        this.splices.push({ splice, number, writtenOffset });
    }

    /**
     * @param offset A position in the overridden text.
     * @returns Where the position comes from.
     */
    originOf(offset: number): Origin {
        let current = offset;
        for(const { splice, number, writtenOffset } of this.splices.toReversed()) {
            const inserted = lengthOf(splice.parts);
            if(current >= splice.offset + inserted) {
                current += splice.removed - inserted;
            } else if(current >= splice.offset) {
                return { kind: 'override', number, offset: offsetInOverride(splice.parts, current - splice.offset,
                                                                            writtenOffset) };
            }
        }

        return { kind: 'file', offset: current };
    }

    /**
     * @param offset A position in the overridden text.
     * @returns The position in the original text: that of the position itself, or for a position in the text of an
     *   override the place where the override changed the text.
     */
    originalOffsetOf(offset: number): number {
        let current = offset;
        for(const { splice } of this.splices.toReversed()) {
            const inserted = lengthOf(splice.parts);
            if(current >= splice.offset + inserted) {
                current += splice.removed - inserted;
            } else if(current >= splice.offset) {
                current = splice.offset;
            }
        }

        return current;
    }
}

/**
 * @returns The text after the splice.
 */
export function applySplice(text: string, splice: Splice): string {
    const inserted = splice.parts.map(part => part.text)
                                 .join('');

    return text.substring(0, splice.offset) + inserted + text.substring(splice.offset + splice.removed);
}

/**
 * @returns The length of the inserted text.
 */
function lengthOf(parts: readonly InsertedPart[]): number {
    return parts.reduce((length, part) => length + part.text.length, 0);
}

/**
 * @param offset A position in the inserted text.
 * @param writtenOffset Where the text that the splice writes itself belongs in the override.
 * @returns The position in the text of the override.
 */
function offsetInOverride(parts: readonly InsertedPart[], offset: number, writtenOffset: number): number {
    let start = 0;
    for(const part of parts) {
        const end = start + part.text.length;
        if(offset < end) {
            return part.overrideOffset === undefined ? writtenOffset : part.overrideOffset + offset - start;
        }

        start = end;
    }

    return writtenOffset;
}
