/**
 * @param names One name or more.
 * @returns The names for a message, e.g. `'x'`, `'x' and 'y'` or `'x', 'y' and 'z'`.
 */
export function listOf(names: readonly string[]): string {
    const last = names[names.length - 1];
    const others = names.slice(0, -1).join(', ');

    return others === '' ? last : `${others} and ${last}`;
}
