import { AstUtils, type AstNode, type LangiumCoreServices, type ValidationAcceptor } from 'langium';

import { comparisonOf, isComparisonOfAConstraint } from '../constraints.js';
import {
    isAddOrSubtractExpression,
    isArrayExpression,
    isAndExpression,
    isComparisonExpression,
    isConstantDefinition,
    isDataDescription,
    isDataDescriptionModule,
    isExpression,
    isInstance,
    isMultiplyDivideModuloExpression,
    isNotExpression,
    isNumberLiteral,
    isOptimisationModule,
    isOrExpression,
    isPowerOfExpression,
    isTypeDefinitionReference,
    isUnaryAddOrSubtractExpression,
    isValueDefinitionReference,
    isXorExpression,
    type AlgorithmInstance,
    type ArrayExpression,
    type Call,
    type ComparisonExpression,
    type DataDescription,
    type DataDescriptionModule,
    type EvoalAstType,
    type Expression,
    type Instance,
    type ProblemInstance,
    type ValueDefinitionReference
} from '../generated/ast.js';
import type { ImportedModules } from '../imports.js';
import { attributeExpressionOf, contentsOf } from '../interpreter/attribute-values.js';
import { ConstantEvaluator } from '../interpreter/constant-evaluator.js';
import { textOfExpression } from '../interpreter/expression-text.js';
import { isList, isNumber, type Value } from '../interpreter/values.js';
import { qualifiedNameOf } from '../names.js';
import { attributesOf, supertypesOf } from '../scope-provider.js';
import { describeType, isNumberType, type EvoalType } from '../types/evoal-type.js';
import type { TypeChecks } from '../types/type-checks.js';
import { operandTypeOf } from '../types/type-inference.js';

/** The attribute that names the constraint group that a part of an algorithm handles. */
const GROUP = 'group';

/** The statistics writer that compares the linkage of the DDL with the one that CMA-ES learned. */
const LEARNED_LINKAGE = 'de.evoal.optimisation.cma_es.optimisation.learned-linkage';

/**
 * The DDL functions that declare a building block or a correlation, by their names, as Java's `CorrelationCompiler`
 *   finds them.
 */
const LINKAGE_FUNCTIONS: ReadonlySet<string> = new Set(['building-block', 'correlation', 'ranged-correlation']);

/** The kind of a constraint that Java compiles: an equality (`=`) or an inequality. */
export type ConstraintKind = 'equality' | 'inequality';

/** Why a part of a constraint cannot be used, at the part. */
interface Violation {
    readonly node: AstNode;
    readonly reason: string;
}

/**
 * Registers the checks of the constraints with the language. Java checks the same when it compiles the constraints at
 *   the start of a run (`ConstraintCompiler`, `ConditionCompiler`, `ConstraintGroupCheck`): the form of each
 *   constraint of a DDL module, that a constraint of a problem uses only its data, and that the DDL declares each
 *   constraint group that the algorithm names. That both sides of a constraint are numbers, Java finds only when it
 *   evaluates the constraint during the run.
 *
 * @param importedModules The modules that the documents import.
 * @param typeChecks Decides whether the value of a constant has an error of its type already.
 */
export function registerConstraintChecks(services: LangiumCoreServices,
                                         importedModules: ImportedModules,
                                         typeChecks: TypeChecks): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({
        AlgorithmInstance: [
            (algorithm, accept) => checkConstraintGroups(algorithm, importedModules, accept),
            (algorithm, accept) => checkLinkageWriters(algorithm.documentation, algorithm.problem?.ref, importedModules,
                                                       accept)
        ],
        Call: (call, accept) => checkConstraint(call, typeChecks, accept),
        ProblemInstance: [
            (problem, accept) => checkDataOfTheProblem(problem, importedModules, accept),
            (problem, accept) => checkLinkageWriters(problem.documentation, problem, importedModules, accept)
        ]
    });
}

/**
 * Reports each part of the comparison of a constraint that a run cannot use. A constraint is exactly one comparison
 *   with `<`, `<=`, `>`, `>=` or `=` of two arithmetic expressions (`+ - * / %`, powers, signs, parentheses) over
 *   number literals, data and constants that are numbers, whose value can be a calculation. Both sides are numbers by
 *   the types of the expressions: Java's `ConditionCompiler` compiles a side that is a boolean, a string or data that
 *   is no number, but the run then stops when it evaluates the constraint (`Constraint.valueOf`, a cast to `Number`).
 *   The reasons follow the messages of Java where it has one (see `README.md`, "Checks").
 */
function checkConstraint(call: Call, typeChecks: TypeChecks, accept: ValidationAcceptor): void {
    const comparison = comparisonOf(call);
    if(comparison === undefined) {
        return;
    }

    const violations: Violation[] = [];
    const hasComparison = new ConditionForm(violations, typeChecks).visit(comparison);
    if(violations.length === 0 && !hasComparison) {
        violations.push({
            node: comparison,
            reason: "a constraint needs a comparison ('<', '<=', '>', '>=' or '=')."
        });
    }

    const text = textOfExpression(comparison);
    for(const { node, reason } of violations) {
        accept('error', `The constraint '${text}' cannot be used: ${reason}`, { node });
    }
}

/**
 * Walks the comparison of a constraint as Java's `ConditionCompiler` compiles it and collects what a run cannot use:
 *   the operators and parts that Java cannot compile, and a side of the comparison that is no number. Java stops at
 *   the first of them, this walk goes on with the other parts, so that each is reported. It does not look into a part
 *   that it reports. A part inside a side that is no number is left to the check of the types, which reports it as
 *   the operand of its operator, e.g. the string of `data 'x' * "a" < 1`.
 */
class ConditionForm {
    /** Whether a comparison was walked completely, as `kind` of Java is set. */
    private comparisonFound = false;

    private readonly evaluator = new ConstantEvaluator();

    /** The kind of the comparison that was walked last, as `kind` of Java. */
    kind: ConstraintKind | undefined;

    /**
     * @param violations The parts that cannot be used, to which the walk adds.
     * @param typeChecks Decides whether the value of a constant has an error of its type already. Without it, a
     *   constant with such an error is a violation as well.
     */
    constructor(private readonly violations: Violation[], private readonly typeChecks?: TypeChecks) {
    }

    /**
     * @returns Whether the expression has a comparison.
     */
    visit(expression: Expression | undefined): boolean {
        this.walk(expression);

        return this.comparisonFound;
    }

    private walk(expression: Expression | undefined): void {
        // a part that the parser could not read has a syntax error already
        if(expression === undefined) {
            return;
        }

        if(isOrExpression(expression) || isXorExpression(expression) || isAndExpression(expression)) {
            const operator = isOrExpression(expression) ? 'OR' : isXorExpression(expression) ? 'XOR' : 'AND';
            this.reject(expression, `'${operator}' is not supported.`);
        } else if(isNotExpression(expression)) {
            this.reject(expression, "'!' is not supported.");
        } else if(isComparisonExpression(expression)) {
            this.walkComparison(expression);
        } else if(isNoNumber(operandTypeOf(expression))) {
            // the check of the types reports it as an operand
        } else if(isAddOrSubtractExpression(expression) || isMultiplyDivideModuloExpression(expression)) {
            this.walk(expression.leftOperand);
            expression.operands.forEach(operand => this.walk(operand));
        } else if(isPowerOfExpression(expression)) {
            this.walk(expression.leftOperand);
            this.walk(expression.rightOperand);
        } else if(isUnaryAddOrSubtractExpression(expression)) {
            this.walk(expression.subExpression);
        } else if(isNumberConstant(expression)) {
            this.walkConstant(expression);
        } else if(!isTypeDefinitionReference(expression) && !isNumberLiteral(expression)) {
            this.reject(expression, `'${textOfExpression(expression)}' (${expression.$type}) is not supported.`);
        }
    }

    /**
     * A comparison has one operator, and a second comparison is an error once the first is walked. A comparison in an
     *   operand of the first one is walked before it, as in Java. Each side of the comparison of the constraint is a
     *   number.
     */
    private walkComparison(comparison: ComparisonExpression): void {
        if(comparison.comparison.length !== 1) {
            this.reject(comparison, 'a chain of comparisons is not supported.');

            return;
        }

        if(this.comparisonFound) {
            this.reject(comparison, 'a constraint contains exactly one comparison.');

            return;
        }

        const [partial] = comparison.comparison;
        const isOfTheConstraint = isComparisonOfAConstraint(comparison);
        for(const side of [comparison.leftOperand, partial.subExpression]) {
            if(isOfTheConstraint) {
                this.walkSide(side);
            } else {
                this.walk(side);
            }
        }

        this.comparisonFound = true;
        this.kind = partial.operator === '=' ? 'equality' : 'inequality';
        if(partial.operator === '!=') {
            this.reject(partial, "'!=' is not supported in a constraint.");
        }
    }

    /**
     * Reports a side of the comparison of the constraint that is no number. An unknown type has an error elsewhere,
     *   e.g. a name that links to nothing, or the side is checked part by part.
     */
    private walkSide(side: Expression | undefined): void {
        const type = operandTypeOf(side);
        if(side === undefined || !isNoNumber(type)) {
            this.walk(side);

            return;
        }

        const data = isTypeDefinitionReference(side) ? side.definition?.ref : undefined;
        const reason = data === undefined
                       ? `'${textOfExpression(side)}' is ${describeType(type)}`
                       : `the data '${data.name}' is ${describeData(type)}`;
        this.reject(side, `${reason}, and a constraint compares only numbers.`);
    }

    /**
     * Reports a constant whose value cannot be computed before the run, e.g. since it calls a function, or is no
     *   number, e.g. since a constant of the type `expression` in it is a text. The value of a constant can be a
     *   calculation, as Java evaluates it (`ParameterEvaluator`). A value that is wrong as it is written, e.g. a string
     *   where a number is expected, has its error at the constant.
     */
    private walkConstant(reference: ValueDefinitionReference): void {
        const evaluation = this.evaluator.evaluate(reference);
        const isNumeric = evaluation.kind === 'value' && isNumber(evaluation.value);
        const isIncomplete = evaluation.kind === 'notComputable' && evaluation.isIncomplete;
        const hasOtherError = isIncomplete || evaluation.kind === 'invalid' || this.hasTypeError(reference);
        if(!isNumeric && !hasOtherError) {
            const name = reference.definition?.ref?.name;
            const reason = evaluation.kind === 'value' ? 'is no number' : 'is not known before the run';
            this.reject(reference, `the value of the constant '${name}' ${reason}.`);
        }
    }

    /**
     * @returns Whether the value of the constant, or of one that it uses, has an error of its type.
     */
    private hasTypeError(reference: ValueDefinitionReference): boolean {
        return contentsOf(reference, isInstance).filter(isExpression)
                                                .filter(({ $container }) => isConstantDefinition($container))
                                                .some(value => this.typeChecks?.isWellTyped(value) === false);
    }

    private reject(node: AstNode, reason: string): void {
        this.violations.push({ node, reason });
    }
}

/**
 * @returns Whether the expression names a constant whose type is a number.
 */
function isNumberConstant(expression: Expression): expression is ValueDefinitionReference {
    return isValueDefinitionReference(expression) && isConstantDefinition(expression.definition?.ref)
           && isNumberType(operandTypeOf(expression));
}

/**
 * @param type The type of the values of the data.
 * @returns The type of the data for a message, e.g. `a boolean` or `of the enum 'size'`.
 */
function describeData(type: EvoalType): string {
    return type.kind === 'enum' ? `of the enum '${type.definition.name}'` : describeType(type);
}

/**
 * @returns Whether the type is known and no number.
 */
function isNoNumber(type: EvoalType): boolean {
    return type.kind !== 'unknown' && !isNumberType(type);
}

/**
 * @param comparison The comparison of a constraint.
 * @returns The kind of the constraint, as Java's `ConditionCompiler` sets it, `undefined` if a run cannot use the
 *   constraint, which has an error of the check of the constraints then.
 */
export function constraintKindOf(comparison: Expression): ConstraintKind | undefined {
    const violations: Violation[] = [];
    const form = new ConditionForm(violations);
    const hasComparison = form.visit(comparison);

    return violations.length === 0 && hasComparison ? form.kind : undefined;
}

/**
 * @returns The data of the problem: the data that it searches for and its objectives.
 */
function dataOf(problem: ProblemInstance): Set<DataDescription> {
    const searched = problem.searchSpace.map(reference => reference.definition?.ref);
    const objectives = problem.optimisationSpace.map(goal => goal.data?.definition?.ref);

    return new Set([...searched, ...objectives].filter(isDataDescription));
}

/**
 * Reports each data in a constraint of the problem that is neither searched for nor an objective of the problem, with
 *   the reason of Java's message. The message names the module instead of the group (see `README.md`, "Checks").
 *   The constraints of a problem are those of the DDL modules that declare its data and of the DDL modules that its
 *   OL module imports. The error is at the name of the problem, since the DDL module can belong to other problems as
 *   well.
 *
 * @param importedModules The modules that the documents import.
 */
function checkDataOfTheProblem(problem: ProblemInstance,
                               importedModules: ImportedModules,
                               accept: ValidationAcceptor): void {
    const dataOfTheProblem = dataOf(problem);
    for(const module of constraintModulesOf(problem, dataOfTheProblem, importedModules)) {
        const comparisons = module.constraints.map(comparisonOf)
                                              .filter(comparison => comparison !== undefined);
        for(const comparison of comparisons) {
            const outside = AstUtils.streamAst(comparison)
                                    .filter(isTypeDefinitionReference)
                                    // data that is no number has an error of its type in its module already
                                    .filter(reference => !isNoNumber(operandTypeOf(reference)))
                                    .map(reference => reference.definition?.ref)
                                    .filter(isDataDescription)
                                    .filter(data => !dataOfTheProblem.has(data))
                                    .distinct();
            for(const data of outside) {
                accept('error',
                       `The constraint '${textOfExpression(comparison)}' of the module '${module.name}' cannot be used: `
                       + `the data '${data.name}' is neither searched for nor an objective of the problem.`,
                       { node: problem, property: 'name' });
            }
        }
    }
}

/**
 * @param dataOfTheProblem The data that the problem searches for and its objectives.
 * @param importedModules The modules that the documents import.
 * @returns The DDL modules whose constraints belong to the problem, each once: the modules of its data and the DDL
 *   modules that its OL module imports, as Java's `ConstraintCompiler` reads them.
 */
function constraintModulesOf(problem: ProblemInstance,
                             dataOfTheProblem: ReadonlySet<DataDescription>,
                             importedModules: ImportedModules): Set<DataDescriptionModule> {
    const modules = new Set<DataDescriptionModule>();
    for(const data of dataOfTheProblem) {
        const module = AstUtils.getContainerOfType(data, isDataDescriptionModule);
        if(module !== undefined) {
            modules.add(module);
        }
    }

    const optimisationModule = AstUtils.getContainerOfType(problem, isOptimisationModule);
    for(const importStatement of optimisationModule?.imports ?? []) {
        const root = importedModules.documentOf(importStatement)?.parseResult.value;
        if(isDataDescriptionModule(root)) {
            modules.add(root);
        }
    }

    return modules;
}

/**
 * Reports each constraint group that the algorithm names and that the DDL does not declare, as Java's
 *   `ConstraintGroupCheck` at the start of an optimisation run. The algorithm names a group in each attribute `group`
 *   with a string, of itself and of every instance in its attributes, also through arrays and constants. The DDL
 *   declares the groups of the constraints of the problem (see {@link checkDataOfTheProblem}). A group that is only
 *   known during the run is not checked, and no group is checked if a group of the DDL is not known before the run.
 *
 * @param importedModules The modules that the documents import.
 */
function checkConstraintGroups(algorithm: AlgorithmInstance,
                               importedModules: ImportedModules,
                               accept: ValidationAcceptor): void {
    const problem = algorithm.problem?.ref;
    if(problem === undefined) {
        return;
    }

    const evaluator = new ConstantEvaluator();
    const named = new NamedGroups(algorithm, evaluator).collect();
    if(named.length === 0) {
        return;
    }

    const declared = declaredGroupsOf(problem, importedModules, evaluator);
    if(declared === undefined) {
        return;
    }

    const groups = [...declared].map(group => `'${group}'`).join(', ');
    const declaration = declared.size === 0 ? 'declares no constraint group' : `declares only the groups ${groups}`;
    for(const { group, node } of named) {
        if(!declared.has(group)) {
            accept('error',
                   `The algorithm names the constraint group '${group}', but the DDL of problem '${problem.name}' `
                   + `${declaration}.`,
                   { node });
        }
    }
}

/**
 * Reports each `'learned-linkage'` in `document := [...]` of a problem or an algorithm if the DDL of the problem
 *   declares neither a building block nor a correlation, as Java's `LearnedLinkageWriter` did at its start. The DDL
 *   is that of the constraints of the problem (see {@link checkDataOfTheProblem}). The error is at the type of the
 *   writer, or at the reference to a constant with the writer.
 *
 * @param documentation The statistics writers of the problem or of the algorithm.
 * @param problem The problem of the writers.
 * @param importedModules The modules that the documents import.
 */
function checkLinkageWriters(documentation: ArrayExpression | undefined,
                             problem: ProblemInstance | undefined,
                             importedModules: ImportedModules,
                             accept: ValidationAcceptor): void {
    if(documentation === undefined || problem === undefined) {
        return;
    }

    const evaluator = new ConstantEvaluator();
    const writers = documentation.values.map(entry => linkageWriterOf(entry, evaluator))
                                        .filter(writer => writer !== undefined);
    if(writers.length === 0) {
        return;
    }

    const modules = [...constraintModulesOf(problem, dataOf(problem), importedModules)];
    const declaresLinkage = modules.some(module => module.constraints.some(isLinkageDeclaration));
    if(declaresLinkage) {
        return;
    }

    for(const writer of writers) {
        accept('error',
               `'${writer.definition?.ref?.name}' needs building blocks or correlations, but the DDL of problem `
               + `'${problem.name}' declares none.`,
               { node: writer, property: 'definition' });
    }
}

/**
 * @returns Whether the call declares a building block or a correlation.
 */
function isLinkageDeclaration(call: Call): boolean {
    return LINKAGE_FUNCTIONS.has(call.function?.ref?.name ?? '');
}

/**
 * @returns The `'learned-linkage'`, or an instance of a subtype, that the entry of `document := [...]` is,
 *   `undefined` for another entry.
 */
function linkageWriterOf(entry: Expression, evaluator: ConstantEvaluator): Instance | undefined {
    const evaluation = evaluator.evaluate(entry);
    const writer = evaluation.kind === 'value' && isInstance(evaluation.value) ? evaluation.value : undefined;
    const types = supertypesOf(writer?.definition?.ref);
    const isLinkageWriter = types.some(type => qualifiedNameOf(type) === LEARNED_LINKAGE);

    return isLinkageWriter ? writer : undefined;
}

/**
 * @param evaluator Evaluates the groups of the constraints.
 * @returns The groups of the constraints of the problem, in the order of the DDL, `undefined` if a group is not known
 *   before the run.
 */
function declaredGroupsOf(problem: ProblemInstance,
                          importedModules: ImportedModules,
                          evaluator: ConstantEvaluator): Set<string> | undefined {
    const groups = new Set<string>();
    for(const module of constraintModulesOf(problem, dataOf(problem), importedModules)) {
        for(const call of module.constraints.filter(constraint => comparisonOf(constraint) !== undefined)) {
            const group = evaluator.evaluate(call.parameters[1]);
            if(group.kind !== 'value' || typeof group.value !== 'string') {
                return undefined;
            }

            groups.add(group.value);
        }
    }

    return groups;
}

/** A constraint group that an algorithm names, with its value for the place of the message. */
interface NamedGroup {
    readonly group: string;
    readonly node: AstNode;
}

/**
 * Collects the constraint groups that an algorithm names, as Java's `ConstraintGroupCheck.handledGroups` walks the
 *   runtime object of the algorithm: the attributes of the algorithm and of every instance that they hold, with the
 *   DL defaults of attributes that an instance does not set. Data is no instance and is not walked. Java skips an
 *   attribute that `eIsSet` calls unset: a `group` that the instance does not set, or sets to the DL default of the
 *   attribute, since the dynamic class has the default as its default value literal. So the default of a `group`
 *   is no named group.
 */
class NamedGroups {
    private readonly groups: NamedGroup[] = [];

    constructor(private readonly algorithm: AlgorithmInstance, private readonly evaluator: ConstantEvaluator) {
    }

    collect(): NamedGroup[] {
        this.walkInstance(this.algorithm);

        return this.groups;
    }

    private walkInstance(instance: Instance): void {
        const names = new Set(attributesOf(instance.definition?.ref).map(attribute => attribute.name));
        for(const name of names) {
            const expression = attributeExpressionOf(instance, name);
            if(expression.kind !== 'value' || expression.value === undefined) {
                continue;
            }

            if(name === GROUP) {
                this.addGroup(instance, expression.value);
            }

            this.walkExpression(expression.value);
        }
    }

    /**
     * Adds the group of the instance if it is a string that differs from the DL default of `group`.
     *
     * @param value The value of `group`, which the instance sets or which is the default.
     */
    private addGroup(instance: Instance, value: Expression): void {
        const group = this.evaluator.evaluate(value);
        if(group.kind !== 'value' || typeof group.value !== 'string') {
            return;
        }

        const initialisation = attributesOf(instance.definition?.ref).find(attribute => attribute.name === GROUP)
                                                                      ?.initialisation;
        const defaultGroup = initialisation === undefined ? undefined : this.evaluator.evaluate(initialisation);
        const isDefault = defaultGroup?.kind === 'value' && defaultGroup.value === group.value;
        if(!isDefault) {
            this.groups.push({ group: group.value, node: value });
        }
    }

    /**
     * Walks the instances of the value of an attribute. The elements of an array are walked one by one, so that an
     *   element that is only known during the run leaves the others.
     */
    private walkExpression(expression: Expression): void {
        if(isArrayExpression(expression)) {
            expression.values.forEach(value => this.walkExpression(value));

            return;
        }

        const evaluation = this.evaluator.evaluate(expression);
        if(evaluation.kind === 'value') {
            this.walkValue(evaluation.value);
        }
    }

    private walkValue(value: Value): void {
        if(isInstance(value)) {
            this.walkInstance(value);
        } else if(isList(value)) {
            value.forEach(element => this.walkValue(element));
        }
    }
}
