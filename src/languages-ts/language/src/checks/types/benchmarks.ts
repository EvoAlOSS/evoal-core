import { isAttribute, isDataDescription, isInstance, type Instance } from '../../generated/ast.js';
import { qualifiedNameOf } from '../../names.js';
import { supertypesOf } from '../../scope-provider.js';
import { Settings } from '../settings.js';
import type { TypeChecker } from '../type-checker.js';
import { valuesOf } from '../write-checks.js';
import { stepOf } from './step-data.js';

/** The module of the benchmarks. */
const BENCHMARKS_MODULE = 'de.evoal.pipeline.benchmarks';

/** The type that binds a benchmark of a `'benchmark-function'` to its data. */
const BENCHMARK_CONFIGURATION = 'de.evoal.pipeline.optimisation.benchmark-configuration';

/** The numbers of data that a benchmark reads and writes, as `BenchmarkCounts` of Java. */
interface Counts {
    /** The number of read data, the smallest one if `moreReads`. */
    readonly reads: number;

    /** Whether the benchmark may read more than `reads` data. */
    readonly moreReads: boolean;

    /** The number of written data. */
    readonly writes: number;
}

/**
 * @returns The checker of a benchmark of EvoAl: it reads and writes the numbers of distinct data, wherever its instance
 *   is, in a step of a pipeline or in a `'benchmark-configuration'` of a `'benchmark-function'`. The message is that of
 *   `BenchmarkCounts` of Java. An instance in another place, e.g. in a constant, has no data and is not checked.
 */
function benchmark(name: string, counts: Counts): TypeChecker {
    return {
        type: `${BENCHMARKS_MODULE}.${name}`,
        check: (instance, accept) => {
            const data = dataOf(instance);
            if(data === undefined) {
                return;
            }

            const { reads, writes } = data;
            const readsFit = counts.moreReads ? reads >= counts.reads : reads === counts.reads;
            if(!readsFit || writes !== counts.writes) {
                const least = counts.moreReads ? 'at least ' : '';
                accept('error',
                       `'${name}' reads ${least}${counts.reads} data and writes ${counts.writes} data, but it reads `
                       + `${reads} and writes ${writes}.`,
                       { node: instance, property: 'definition' });
            }
        }
    };
}

/**
 * @returns The numbers of distinct data that the benchmark reads and writes, `undefined` if they are unknown: the
 *   instance is in another place, or a name links to nothing or a value is only known during the run.
 */
function dataOf(instance: Instance): { reads: number; writes: number } | undefined {
    const step = stepOf(instance);
    if(step !== undefined) {
        const reads = distinctCount(step.reads.map(reference => reference.definition?.ref));
        const writes = distinctCount(step.writes.map(reference => reference.definition?.ref));

        return reads === undefined || writes === undefined ? undefined : { reads, writes };
    }

    const configuration = configurationOf(instance);
    if(configuration === undefined) {
        return undefined;
    }

    const settings = new Settings(configuration);
    const reads = distinctCount(valuesOf(settings.valueOf('reads')));
    const writes = distinctCount(valuesOf(settings.valueOf('writes')));

    return reads === undefined || writes === undefined ? undefined : { reads, writes };
}

/**
 * @returns The `'benchmark-configuration'` whose `function` is the instance, `undefined` if it is none.
 */
function configurationOf(instance: Instance): Instance | undefined {
    const attribute = instance.$container;
    if(!isAttribute(attribute) || attribute.definition?.ref?.name !== 'function') {
        return undefined;
    }

    const configuration = attribute.$container;
    const isConfiguration = isInstance(configuration)
                            && supertypesOf(configuration.definition?.ref)
                                .some(type => qualifiedNameOf(type) === BENCHMARK_CONFIGURATION);

    return isConfiguration ? configuration : undefined;
}

/**
 * @returns The number of distinct data, as Java's `Space` counts them, `undefined` if one of the values is no data.
 */
function distinctCount(values: readonly unknown[]): number | undefined {
    return values.every(isDataDescription) ? new Set(values).size : undefined;
}

/** `ackley` reads n >= 1 variables and writes one value. */
export const ACKLEY = benchmark('ackley', { reads: 1, moreReads: true, writes: 1 });

/** `forrester` reads one variable and writes one value. */
export const FORRESTER = benchmark('forrester', { reads: 1, moreReads: false, writes: 1 });

/** `rastrigin` reads n >= 1 variables and writes one value. */
export const RASTRIGIN = benchmark('rastrigin', { reads: 1, moreReads: true, writes: 1 });

/** `rosenbrock` reads n >= 2 variables and writes one value, since the chained form needs two. */
export const ROSENBROCK = benchmark('rosenbrock', { reads: 2, moreReads: true, writes: 1 });

/** `'weighted-sphere'` reads n >= 1 variables and writes one value. */
export const WEIGHTED_SPHERE = benchmark('weighted-sphere', { reads: 1, moreReads: true, writes: 1 });

/** `zdt1` reads n >= 2 variables and writes its two objectives. */
export const ZDT1 = benchmark('zdt1', { reads: 2, moreReads: true, writes: 2 });

/** `zdt2` reads n >= 2 variables and writes its two objectives. */
export const ZDT2 = benchmark('zdt2', { reads: 2, moreReads: true, writes: 2 });
