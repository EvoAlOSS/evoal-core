/** The micro sign U+00B5, the symbol of micro. */
export const MICRO_SIGN = 'µ';

/** The powers of ten of the SI prefixes by their symbols, as in the enum `SiPrefix` of `expressions.ecore`. */
export const SI_PREFIXES: ReadonlyMap<string, number> = new Map([
    ['Q', 30], ['R', 27], ['Y', 24], ['Z', 21], ['E', 18], ['P', 15], ['T', 12], ['G', 9], ['M', 6],
    ['k', 3], ['h', 2], ['da', 1],
    ['d', -1], ['c', -2], ['m', -3], [MICRO_SIGN, -6], ['n', -9], ['p', -12], ['f', -15], ['a', -18],
    ['z', -21], ['y', -24], ['r', -27], ['q', -30]
]);
