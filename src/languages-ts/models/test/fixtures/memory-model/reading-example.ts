/**
 * The example of `README.md`, "The memory model", which `test/memory-model.test.ts` compares with this file
 *   after this comment. `npm run lint` compiles it.
 */
import type { ExecutionInformation } from '@evoal/models/memory-model';
import { FORMAT_VERSION, ITERATIONS_BUDGET } from '@evoal/models/memory-model';

/**
 * @param text The content of `execution-information.json`.
 * @returns The execution information, or `undefined` if the file has another format version.
 */
export function readExecutionInformation(text: string): ExecutionInformation | undefined {
    const json: unknown = JSON.parse(text);
    const isObject = typeof json === 'object' && json !== null;
    const isOfThisFormat = isObject && 'formatVersion' in json && json.formatVersion === FORMAT_VERSION;
    if(!isOfThisFormat) {
        return undefined;
    }

    // unchecked: a validator with SCHEMAS checks the properties as well
    return json as ExecutionInformation;
}

/** @returns The number of the last iteration that the run can reach, `undefined` if it has no maximum. */
export function lastIteration(information: ExecutionInformation): number | undefined {
    // folders of nightly builds can lack metrics
    const budget = information.metrics?.[ITERATIONS_BUDGET];

    return typeof budget === 'number' ? budget : undefined;
}
