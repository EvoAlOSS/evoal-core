import { isDataDescription, isInstance, type DataDescription, type Instance } from '../../generated/ast.js';
import type { Value } from '../../interpreter/values.js';
import { qualifiedNameOf } from '../../names.js';
import {
    configured,
    CONSTRAINTS_MODULE,
    invalidAnnotation,
    notCheckable,
    REPORTED_ELSEWHERE,
    satisfied,
    violated,
    type AnnotationChecker,
    type CheckContext,
    type CheckResult,
    type NotCheckable,
    type Violated
} from '../annotation-checker.js';
import { NOT_ON_A_TYPE, optionalPathIn, pathIn, type AnnotationPath, type Selected } from './annotation-path.js';
import { selectsNoData } from './feature-requirements.js';
import { listOf } from './lists.js';
import { dataFilterOf, type DataFilter } from './representations.js';

/** The settings of the annotation. */
interface Requirement {
    readonly data: AnnotationPath;
    readonly entries: AnnotationPath;
    readonly features: AnnotationPath;
    readonly filter: DataFilter;
    readonly when?: AnnotationPath;
}

/** An entry of the list with its data. */
interface Entry {
    readonly data: readonly DataDescription[];

    /** The entry in the file. */
    readonly node: Instance;
}

/**
 * `@RequiresOneEntryPerData` on a type: the list that `entries` selects has exactly one entry for each data that
 *   `features` selects, and no other entry. With `when`, it is only checked if that path selects something. An empty
 *   selection of `when` means that the annotation does not apply, so a position in it that finds no value gives no
 *   warning, as for `@Requires` and `@Excludes`. Nothing is reported as long as the data of an entry is not known.
 */
export const REQUIRES_ONE_ENTRY_PER_DATA: AnnotationChecker = {
    annotation: `${CONSTRAINTS_MODULE}.RequiresOneEntryPerData`,
    configure: settings => {
        if(!settings.isOnType()) {
            return invalidAnnotation(NOT_ON_A_TYPE);
        }

        const features = pathIn(settings, 'features');
        if(features.kind === 'invalid') {
            return features;
        }

        const entries = pathIn(settings, 'entries');
        if(entries.kind === 'invalid') {
            return entries;
        }

        const data = pathIn(settings, 'data');
        if(data.kind === 'invalid') {
            return data;
        }

        const when = optionalPathIn(settings, 'when');
        if(when?.kind === 'invalid') {
            return when;
        }

        const filter = dataFilterOf(settings);

        return filter === undefined
               ? REPORTED_ELSEWHERE
               : configured((value, context) => check(value, { data, entries, features, filter, when }, context));
    }
};

/**
 * Checks the annotated instance.
 */
function check(value: Value, requirement: Requirement, context: CheckContext): CheckResult {
    if(!isInstance(value)) {
        return notCheckable('it is only known during the run');
    }

    const condition = requirement.when?.select(value, context);
    if(condition !== undefined && condition.kind !== 'selected') {
        return condition;
    }

    if(condition?.values.length === 0) {
        return satisfied();
    }

    const features = requirement.features.select(value, context);
    if(features.kind !== 'selected') {
        return features;
    }

    if(features.values.length === 0) {
        return notCheckable('the data is not known, e.g. in the default of a type');
    }

    const wrong = features.values.find(feature => !isDataDescription(feature));
    if(wrong !== undefined) {
        // the types report a value that is no data where data is expected
        return context.hasWellTypedValues(value) ? selectsNoData(wrong, requirement.features.text)
                                                 : notCheckable('a value of the instance has a wrong type');
    }

    const entries = entriesOf(value, requirement, context);

    return entries.kind === 'selected'
           ? compare(entries.values, features.values.filter(isDataDescription), requirement)
           : entries;
}

/**
 * Compares the entries with the data that `features` selects.
 *
 * @returns The result of the first entry that is wrong, or that of the data without an entry.
 */
function compare(entries: readonly Entry[],
                 features: readonly DataDescription[],
                 { entries: path, features: featuresPath, filter }: Requirement): CheckResult {
    const known = new Set(features.map(keyOf));
    const named = new Set<unknown>();
    for(const { data, node } of entries) {
        for(const current of data) {
            const key = keyOf(current);
            const entryFor = `entry in ${path.describe()} for '${current.name}'`;
            if(!known.has(key)) {
                return violated(`has an ${entryFor}, but path "${featuresPath.text}" does not select it`, node);
            }

            if(!filter.accepts(current)) {
                return violated(`has an ${entryFor}, but only ${filter.description} data needs one`, node);
            }

            if(named.has(key)) {
                return violated(`has more than one ${entryFor}`, node);
            }

            named.add(key);
        }
    }

    const missing = features.filter(filter.accepts)
                            .filter(feature => !named.has(keyOf(feature)))
                            .map(feature => `'${feature.name}'`);
    const names = [...new Set(missing)];

    return names.length === 0
           ? satisfied()
           : violated(`needs an entry in ${path.describe()} for ${listOf(names)}`);
}

/**
 * @returns The entries of the list with their data. They are not checkable if the data of one of them is not known.
 */
function entriesOf(instance: Instance,
                   { data: path, entries }: Requirement,
                   context: CheckContext): NotCheckable | Selected<Entry> | Violated {
    const selected = entries.select(instance, context);
    if(selected.kind !== 'selected') {
        return selected;
    }

    const values: Entry[] = [];
    for(const entry of selected.values) {
        const data = path.selectData(entry, context);
        if(data.kind !== 'selected') {
            return data;
        }

        // only an instance has data
        values.push({ data: data.values, node: entry as Instance });
    }

    return { kind: 'selected', values };
}

/**
 * @returns What tells the data from other data: its full name, since a file can be loaded twice, e.g. from a folder and
 *   from a jar.
 */
function keyOf(data: DataDescription): unknown {
    return qualifiedNameOf(data) ?? data;
}
