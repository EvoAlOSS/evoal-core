/**
 * The files of the bundle without their extension `.cjs`, with their entry points relative to the package
 *   folder: the language server (`main.cjs`) and the command-line tool `evoal-lang` (`evoal-lang.cjs`).
 *   `scripts/bundle-server.ts` bundles them, and the test of the language server bundles them in memory.
 */
export const ENTRY_POINTS = { 'main': 'src/main.ts', 'evoal-lang': 'src/cli/main.ts' };
