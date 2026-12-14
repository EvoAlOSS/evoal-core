#!/usr/bin/env node
/**
 * Starts the command-line tool `evoal-lang`, e.g. `evoal-lang check search.ol`.
 */
import { runEvoalLang } from './evoal-lang.js';

process.exitCode = await runEvoalLang(process.argv.slice(2));
