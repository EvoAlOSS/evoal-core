import { AstUtils } from 'langium';

import { comparisonOf } from '../../constraints.js';
import {
    isDataDescription,
    isDataDescriptionModule,
    isTypeDefinitionReference,
    type DataDescription,
    type DataDescriptionModule
} from '../../generated/ast.js';
import { textOfExpression } from '../../interpreter/expression-text.js';
import { constraintKindOf } from '../constraint-checks.js';
import type { TypeChecker } from '../type-checker.js';
import { stepOf } from './step-data.js';

/**
 * A step with `'constraint-validation'` checks the constraints of the DDL modules of the data that it reads. Each of
 *   them compares only read data and is no equality, as `ConstraintValidation` of Java requires at its start. Java
 *   reads the constraints of the modules that declare the read data, in the order of the reads, and stops at the
 *   first constraint with data that the step does not read, before it looks for an equality. A constraint that a run
 *   cannot use, since Java cannot compile it or a side is no number, has the error of the check of the constraints in
 *   its module.
 */
export const CONSTRAINT_VALIDATION: TypeChecker = {
    type: 'de.evoal.pipeline.misc.constraint-validation',
    check: (instance, accept) => {
        const step = stepOf(instance);
        const reads = step?.reads.map(reference => reference.definition?.ref);
        // a read that links to nothing can be the missing one, misspelled
        if(reads === undefined || !reads.every(isDataDescription)) {
            return;
        }

        const read = new Set<DataDescription>(reads);
        for(const module of modulesOf(reads)) {
            for(const call of module.constraints) {
                const comparison = comparisonOf(call);
                if(comparison === undefined) {
                    continue;
                }

                const unread = AstUtils.streamAst(call)
                                       .filter(isTypeDefinitionReference)
                                       .map(reference => reference.definition?.ref)
                                       .filter(isDataDescription)
                                       .filter(data => !read.has(data))
                                       .map(data => `'${data.name}'`)
                                       .distinct()
                                       .toArray()
                                       .sort();
                if(unread.length > 0) {
                    accept('error',
                           `The constraint '${textOfExpression(call)}' of the module '${module.name}' compares the `
                           + `data [${unread.join(', ')}], which the step does not read.`,
                           { node: instance, property: 'definition' });
                } else if(constraintKindOf(comparison) === 'equality') {
                    accept('error',
                           `The constraint '${textOfExpression(comparison)}' of the module '${module.name}' is an `
                           + 'equality, which generated data almost never satisfies exactly. Compute the dependent '
                           + 'data in a step instead.',
                           { node: instance, property: 'definition' });
                }
            }
        }
    }
};

/**
 * @returns The DDL modules that declare the data, each once, in the order of the data.
 */
function modulesOf(data: readonly DataDescription[]): Set<DataDescriptionModule> {
    const modules = new Set<DataDescriptionModule>();
    for(const description of data) {
        const module = AstUtils.getContainerOfType(description, isDataDescriptionModule);
        if(module !== undefined) {
            modules.add(module);
        }
    }

    return modules;
}
