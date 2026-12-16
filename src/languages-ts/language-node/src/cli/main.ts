#!/usr/bin/env node
/**
 * Starts the command-line tool `evoal-lang`, e.g. `evoal-lang check search.ol`. It sets the exit code without
 *   a top-level `await`, which esbuild cannot write as CommonJS, so that the release bundles this file as
 *   `evoal-lang.cjs` (`scripts/bundle-server.ts`).
 */
import { runEvoalLang } from './evoal-lang.js';

void runEvoalLang(process.argv.slice(2)).then(code => {
    process.exitCode = code;
});
