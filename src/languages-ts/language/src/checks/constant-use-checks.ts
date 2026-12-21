import {
    AstUtils,
    DocumentState,
    WorkspaceCache,
    type AstNode,
    type LangiumCoreServices,
    type ValidationAcceptor
} from 'langium';

import {
    isConstantDefinition,
    isInstance,
    isValueDefinitionReference,
    type ConstantDefinition,
    type EvoalAstType,
    type Instance,
    type ValueDefinitionReference
} from '../generated/ast.js';
import { constantInPlace, holdsInstances, type PlacedValue } from '../interpreter/placed-values.js';
import type { AnnotationChecks } from './annotation-checks.js';
import { checkTypeOf } from './type-checkers.js';

/** An instance of a constant whose checks depend on the place where the constant is used. */
interface OpenInstance {
    /** The references to other constants that lead from the constant to the instance, empty for its own instances. */
    readonly way: readonly ValueDefinitionReference[];

    /** The instance as it is written. */
    readonly instance: Instance;

    /** What is reported already where the instance is written or used by a constant on the way. */
    readonly reported: ReadonlySet<string>;
}

/**
 * Checks the instances of a constant at every reference to the constant, in the place of the reference (see
 *   {@link PlacedValue}): the annotations of their types and attributes and the rules for their types. What is wrong in
 *   any place is reported where the constant is written, and only there.
 *
 * Most instances need no check at a reference: only those with an annotation whose path leaves the constant, and those
 *   of a type with a rule of its own. They are collected once for each constant.
 */
class ConstantUseChecks {
    private readonly openInstances: WorkspaceCache<ConstantDefinition, readonly OpenInstance[]>;

    /** The constants whose open instances are collected at the moment, since a constant can use itself by mistake. */
    private readonly pending = new Set<ConstantDefinition>();

    constructor(services: LangiumCoreServices, private readonly annotationChecks: AnnotationChecks) {
        // the names of the documents link in this phase again, so what was read before can be outdated
        this.openInstances = new WorkspaceCache(services.shared, DocumentState.IndexedReferences);
    }

    /**
     * Reports what is wrong with the instances of the constant in the place of the reference. The document validator
     *   moves the messages to the reference.
     */
    checkUse(reference: ValueDefinitionReference, accept: ValidationAcceptor): void {
        const constant = reference.definition?.ref;
        if(!isConstantDefinition(constant) || !holdsInstances(constant.type)) {
            return;
        }

        for(const { way, instance, reported } of this.openInstancesOf(constant)) {
            const placed = instanceAt([reference, ...way], instance);
            if(placed !== undefined) {
                this.checkInstance(placed, (severity, message, info) => {
                    if(!reported.has(message)) {
                        accept(severity, message, info);
                    }
                });
            }
        }
    }

    /**
     * Checks the instance against the annotations and the rules of its type.
     *
     * @returns Whether the result can be another one in another place.
     */
    private checkInstance(instance: Instance, accept: ValidationAcceptor): boolean {
        const isOpen = this.annotationChecks.checkInstance(instance, accept);
        const hasRule = checkTypeOf(instance, accept);

        return isOpen || hasRule;
    }

    /**
     * @returns The open instances of the constant itself and of the constants that it uses.
     */
    private collect(constant: ConstantDefinition): OpenInstance[] {
        const nodes = constant.value === undefined ? [] : AstUtils.streamAst(constant.value).toArray();
        const nothing: ReadonlySet<string> = new Set();
        const own = nodes.filter(isInstance)
                         .flatMap(instance => this.openInstanceOf(instance, { way: [], instance, reported: nothing }));
        const used = nodes.filter(isValueDefinitionReference)
                          .flatMap(reference => this.collectUsed(reference));

        return [...own, ...used];
    }

    /**
     * @param reference A reference in the value of a constant.
     * @returns The instances of the constant that it refers to that are still open there.
     */
    private collectUsed(reference: ValueDefinitionReference): OpenInstance[] {
        const used = reference.definition?.ref;
        if(!isConstantDefinition(used) || !holdsInstances(used.type)) {
            return [];
        }

        return this.openInstancesOf(used).flatMap(({ way, instance, reported }) => {
            const wayFromHere = [reference, ...way];
            const placed = instanceAt(wayFromHere, instance);

            return placed === undefined ? [] : this.openInstanceOf(placed, { way: wayFromHere, instance, reported });
        });
    }

    /**
     * @param placed The instance in its place.
     * @param known The instance as an open one, without what is reported in this place.
     * @returns The open instance, none if another place cannot change the results.
     */
    private openInstanceOf(placed: Instance, known: OpenInstance): OpenInstance[] {
        const reported = new Set(known.reported);
        const isOpen = this.checkInstance(placed, (_severity, message) => {
            reported.add(message);
        });

        return isOpen ? [{ ...known, reported }] : [];
    }

    /**
     * @returns The open instances of the constant, none while they are collected.
     */
    private openInstancesOf(constant: ConstantDefinition): readonly OpenInstance[] {
        if(this.pending.has(constant)) {
            return [];
        }

        return this.openInstances.get(constant, () => {
            this.pending.add(constant);
            try {
                return this.collect(constant);
            } finally {
                this.pending.delete(constant);
            }
        });
    }
}

/**
 * Registers the checks of the constants in the places of their uses with the language.
 */
export function registerConstantUseChecks(services: LangiumCoreServices, annotationChecks: AnnotationChecks): void {
    const checks = new ConstantUseChecks(services, annotationChecks);
    services.validation.ValidationRegistry.register<EvoalAstType>({
        ValueDefinitionReference: checks.checkUse
    }, checks);
}

/**
 * @param way The reference in its place and the references as they are written that lead from its constant to the
 *   instance.
 * @param instance The instance as it is written.
 * @returns The instance in the place that the references lead to, `undefined` if a constant on the way uses itself.
 */
function instanceAt([first, ...others]: readonly ValueDefinitionReference[], instance: Instance): Instance | undefined {
    let placed: PlacedValue | undefined = first === undefined ? undefined : constantInPlace(first);
    for(const reference of others) {
        const next: AstNode | undefined = placed?.copyOf(reference);
        placed = isValueDefinitionReference(next) ? constantInPlace(next) : undefined;
    }

    const node = placed?.copyOf(instance);

    return isInstance(node) ? node : undefined;
}
