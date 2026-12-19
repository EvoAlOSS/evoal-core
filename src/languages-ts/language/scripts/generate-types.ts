/**
 * Writes Langium's declared types of the parsed languages to `src/grammars/generated/types.langium`,
 *   from their metamodels, the `.ecore` files of `de.evoal.languages.models`. A class becomes an
 *   interface, an enum a union of its literals. Operations, data types and transient features are
 *   left out.
 *
 * It also writes `src/interpreter/generated/ast-switch.ts` with the visitor of these classes,
 *   `AstSwitch`, and their features, `AST_FEATURES`. The file is not in `src/generated`, the output
 *   folder of Langium: `langium generate` asks before it deletes a file there that it does not know.
 */
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

import { XMLParser } from 'fast-xml-parser';

const PACKAGE_FOLDER = join(dirname(fileURLToPath(import.meta.url)), '..');
const MODEL_FOLDER = join(PACKAGE_FOLDER, '../../evoal/models/de.evoal.languages.models/model');
const SWITCH_FILE = join(PACKAGE_FOLDER, 'src/interpreter/generated/ast-switch.ts');
const TYPES_FILE = join(PACKAGE_FOLDER, 'src/grammars/generated/types.langium');

/** The metamodels of the languages, without the runtime models. */
const METAMODELS = ['base', 'definitions', 'expressions', 'types', 'dl', 'ddl', 'ol', 'execution', 'generator', 'mll'];

/** The classes that only the runtime creates. */
const RUNTIME_CLASSES = new Set(['Program', 'Function', 'ModelFunction', 'CallModelFunction']);

/**
 * Features that the metamodel requires, but that a file may leave out: the linker of MLL adds the
 *   missing sections, and a number without an SI prefix has the prefix None.
 */
const OPTIONAL_FEATURES = new Set([
    'MachineLearningModule.validation',
    'MachineLearningModule.preparation',
    'MachineLearningModule.gof',
    'NumberLiteral.prefix'
]);

/** Features with another type than in the metamodel: the grammar accepts any name as SI prefix. */
const TYPE_OVERRIDES = new Map([['NumberLiteral.prefix', 'string']]);

const PRIMITIVE_TYPES = new Map([
    ['EString', 'string'],
    ['EBoolean', 'boolean'],
    ['EInt', 'number'],
    ['EDouble', 'number']
]);

interface EcoreElement {
    name: string;
    'xsi:type': string;
    eType?: string;
    eSuperTypes?: string;
    lowerBound?: string;
    upperBound?: string;
    containment?: string;
    defaultValueLiteral?: string;
    transient?: string;
    literal?: string;
    eStructuralFeatures?: EcoreElement[];
    eLiterals?: EcoreElement[];
}

const parser = new XMLParser({
    ignoreAttributes: false,
    attributeNamePrefix: '',
    htmlEntities: true,
    isArray: name => ['eClassifiers', 'eStructuralFeatures', 'eLiterals'].includes(name)
});

/**
 * @returns The name of the classifier that a reference such as `ecore:EClass definitions.ecore#//Instance`
 *   names.
 */
function classifierName(reference: string): string {
    return reference.substring(reference.lastIndexOf('//') + 2);
}

/**
 * @returns The classifiers of the metamodel: the classes, enums and data types of its `.ecore` file.
 */
function classifiersOf(metamodel: string): EcoreElement[] {
    const text = readFileSync(join(MODEL_FOLDER, `${metamodel}.ecore`), 'utf-8');

    return parser.parse(text)['ecore:EPackage'].eClassifiers;
}

/**
 * @returns The entries of `RUNTIME_CLASSES`, `OPTIONAL_FEATURES` and `TYPE_OVERRIDES` that name no class
 *   or no feature of the classifiers, e.g. after a class or a feature was renamed in the metamodel.
 */
function unknownEntriesOf(classifiers: EcoreElement[]): string[] {
    const classes = classifiers.filter(classifier => classifier['xsi:type'] === 'ecore:EClass');
    const classNames = new Set(classes.map(eClass => eClass.name));
    const featureNames = new Set(classes.flatMap(featureNamesOf));
    const unknownClasses = [...RUNTIME_CLASSES].filter(name => !classNames.has(name));
    const unknownFeatures = [...OPTIONAL_FEATURES, ...TYPE_OVERRIDES.keys()].filter(name => !featureNames.has(name));

    return [...unknownClasses, ...unknownFeatures];
}

/**
 * @returns The names of the features that the class declares, qualified by the class, e.g.
 *   `NumberLiteral.prefix`.
 */
function featureNamesOf(eClass: EcoreElement): string[] {
    return (eClass.eStructuralFeatures ?? []).map(feature => `${eClass.name}.${feature.name}`);
}

/**
 * @returns The names of the direct supertypes of the class, in the order of the metamodel.
 */
function superTypeNamesOf(eClass: EcoreElement): string[] {
    return (eClass.eSuperTypes ?? '').split(' ')
                                     .filter(superType => superType !== '')
                                     .map(classifierName);
}

/**
 * @returns The interface of the class: its supertypes and its features without the transient ones.
 */
function toInterface(eClass: EcoreElement): string {
    const superTypes = superTypeNamesOf(eClass);
    const extendsClause = superTypes.length === 0 ? '' : ` extends ${superTypes.join(', ')}`;
    const properties = (eClass.eStructuralFeatures ?? []).filter(feature => feature.transient !== 'true')
                                                         .map(feature => toProperty(eClass.name, feature));

    return `interface ${eClass.name}${extendsClause} {\n${properties.join('')}}\n`;
}

/**
 * @returns Whether the feature is a list: it has an upper bound above 1 or none (-1).
 */
function isManyValued(feature: EcoreElement): boolean {
    const upperBound = Number(feature.upperBound ?? '1');

    return upperBound === -1 || upperBound > 1;
}

/**
 * @returns Whether every finished file sets the single-valued feature: the metamodel gives it a lower
 *   bound and `OPTIONAL_FEATURES` does not name it.
 */
function isRequired(qualifiedName: string, feature: EcoreElement): boolean {
    return !isManyValued(feature) && feature.lowerBound !== undefined && !OPTIONAL_FEATURES.has(qualifiedName);
}

/**
 * @returns The property of the feature. A feature with an upper bound above 1 or without one (-1) is an
 *   array, which is never optional, since Langium creates an empty array. A single-valued feature is
 *   required if the metamodel gives it a lower bound and `OPTIONAL_FEATURES` does not name it, otherwise
 *   it is optional (`?`). `TYPE_OVERRIDES` replaces the type of the metamodel.
 */
function toProperty(className: string, feature: EcoreElement): string {
    const qualifiedName = `${className}.${feature.name}`;
    const isMany = isManyValued(feature);
    const isOptional = !isMany && !isRequired(qualifiedName, feature);
    const type = TYPE_OVERRIDES.get(qualifiedName) ?? toType(feature);

    return `    ${feature.name}${isOptional ? '?' : ''}: ${type}${isMany ? '[]' : ''};\n`;
}

/**
 * @returns The type of the feature: the class of a containment, a cross-reference (`@`) to the class of
 *   any other reference, the name of an enum of the metamodels, or the TypeScript type of an Ecore data
 *   type. It fails for an Ecore data type without one.
 */
function toType(feature: EcoreElement): string {
    const typeName = classifierName(feature.eType ?? '');
    if(feature['xsi:type'] === 'ecore:EReference') {
        return feature.containment === 'true' ? typeName : `@${typeName}`;
    }

    const isEcoreType = feature.eType?.includes('http://www.eclipse.org/emf/2002/Ecore') ?? false;
    if(!isEcoreType) {
        return typeName;
    }

    const primitiveType = PRIMITIVE_TYPES.get(typeName);
    if(primitiveType === undefined) {
        throw new Error(`The data type ${typeName} of the feature ${feature.name} has no Langium type.`);
    }

    return primitiveType;
}

/**
 * @returns The type of the enum: the union of its literals, as the grammars write them.
 */
function toUnion(eEnum: EcoreElement): string {
    const literals = (eEnum.eLiterals ?? []).map(literal => `'${literal.literal ?? literal.name}'`);

    return `type ${eEnum.name} = ${literals.join(' | ')};\n`;
}

/**
 * @returns The declaration of the classifier, or `undefined` for a class that only the runtime creates and
 *   for a data type.
 */
function toDeclaration(classifier: EcoreElement): string | undefined {
    switch(classifier['xsi:type']) {
        case 'ecore:EClass':
            return RUNTIME_CLASSES.has(classifier.name) ? undefined : toInterface(classifier);
        case 'ecore:EEnum':
            return toUnion(classifier);
        default:
            return undefined;
    }
}

/**
 * @returns The declarations of the classifiers, in their order.
 */
function declarationsOf(classifiers: EcoreElement[]): string[] {
    return classifiers.map(toDeclaration)
                      .filter(declaration => declaration !== undefined);
}

/**
 * The visitor of the classes and the features of the classes, as TypeScript.
 */
class SwitchWriter {
    private readonly classes: Map<string, EcoreElement>;
    private readonly enums: Map<string, EcoreElement>;

    /**
     * @param classifiers The classifiers of all metamodels.
     */
    constructor(classifiers: EcoreElement[]) {
        const classes = classifiers.filter(classifier => classifier['xsi:type'] === 'ecore:EClass')
                                   .filter(eClass => !RUNTIME_CLASSES.has(eClass.name))
                                   .map(eClass => [eClass.name, eClass] as const);
        const enums = classifiers.filter(classifier => classifier['xsi:type'] === 'ecore:EEnum')
                                 .map(eEnum => [eEnum.name, eEnum] as const);
        this.classes = new Map(classes);
        this.enums = new Map(enums);
    }

    /**
     * @returns The features of the class by their qualified names, e.g. `Definition.name`, without the
     *   transient ones, those of its supertypes first, as `getEAllStructuralFeatures` of Ecore gives them.
     */
    private allFeaturesOf(className: string): Map<string, EcoreElement> {
        const eClass = this.classNamed(className);
        const inherited = superTypeNamesOf(eClass).flatMap(superType => [...this.allFeaturesOf(superType)]);
        const features = eClass.eStructuralFeatures ?? [];
        const own = features.filter(feature => feature.transient !== 'true')
                            .map(feature => [`${className}.${feature.name}`, feature] as const);

        return new Map([...inherited, ...own]);
    }

    /**
     * @returns The methods that a node of the class visits: the one of the class, then those of its
     *   supertypes, each class before its own supertypes.
     */
    private casesOf(className: string): string[] {
        const visited: string[] = [];
        const visit = (name: string) => {
            if(!visited.includes(name)) {
                const eClass = this.classNamed(name);
                superTypeNamesOf(eClass).toReversed()
                                        .forEach(visit);
                visited.push(name);
            }
        };
        visit(className);

        return visited.toReversed();
    }

    /**
     * @returns The class of the metamodels with the name.
     */
    private classNamed(name: string): EcoreElement {
        const eClass = this.classes.get(name);
        if(eClass === undefined) {
            throw new Error(`The metamodels have no class ${name} for the syntax tree.`);
        }

        return eClass;
    }

    /**
     * @returns The value of the feature if a file does not set it, as in Ecore: `false` or a literal of
     *   the enum, `undefined` for every other feature and for a list.
     */
    private defaultOf(feature: EcoreElement): string | undefined {
        if(isManyValued(feature)) {
            return undefined;
        }

        const typeName = classifierName(feature.eType ?? '');
        const eEnum = this.enums.get(typeName);
        if(eEnum !== undefined) {
            const first = eEnum.eLiterals?.[0];

            return `'${feature.defaultValueLiteral ?? first?.literal ?? first?.name}'`;
        }

        return typeName === 'EBoolean' ? 'false' : undefined;
    }

    /**
     * @returns The branch of `doSwitch` for the nodes of the class.
     */
    private toBranch(className: string): string {
        const calls = this.casesOf(className).map(name => `this.case${name}(node as ast.${name})`);

        return `            case '${className}':\n                return ${calls.join('\n                    ?? ')}\n`
               + '                    ?? this.defaultCase(node);\n';
    }

    /**
     * @returns The features of the class as an entry of `AST_FEATURES`.
     */
    private toFeatures(className: string): string {
        const features = [...this.allFeaturesOf(className)].map(([qualifiedName, feature]) => {
            const defaultValue = this.defaultOf(feature);
            const defaultProperty = defaultValue === undefined ? '' : `, defaultValue: ${defaultValue}`;
            const isContainment = feature.containment === 'true';
            const isRequiredFeature = isRequired(qualifiedName, feature);

            return `        { name: '${feature.name}', isContainment: ${isContainment}, `
                   + `isRequired: ${isRequiredFeature}${defaultProperty} }`;
        });

        return `    ['${className}', [\n${features.join(',\n')}\n    ]]`;
    }

    /**
     * @returns The method of the class.
     */
    private toMethod(className: string): string {
        return `    case${className}(_node: ast.${className}): T | undefined {\n        return undefined;\n    }\n`;
    }

    /**
     * @returns The text of the file.
     */
    write(): string {
        const names = [...this.classes.keys()];

        return `// Generated by scripts/generate-types.ts from the .ecore files of de.evoal.languages.models.

import type { AstNode } from 'langium';

import type * as ast from '../../generated/ast.js';

/**
 * A feature of a class of the metamodels, which is a property of its nodes.
 */
export interface AstFeature {
    readonly name: string;

    /** Whether a node contains the values, \`false\` for a cross-reference and for an attribute. */
    readonly isContainment: boolean;

    /** Whether every finished file sets the feature. A list is never required, since it can be empty. */
    readonly isRequired: boolean;

    /** The value of a feature that the file does not set, as in Ecore. */
    readonly defaultValue?: string | boolean;
}

/**
 * The features of each class by its name, inherited ones first, in the order of the metamodels.
 */
export const AST_FEATURES: ReadonlyMap<string, readonly AstFeature[]> = new Map<string, readonly AstFeature[]>([
${names.map(name => this.toFeatures(name)).join(',\n')}
]);

/**
 * A visitor of the nodes of all languages, as the switch classes that EMF generates: \`doSwitch\` calls
 *   the method of the node's class. A method that returns \`undefined\` hands over to the methods of the
 *   supertypes, and the last one to \`defaultCase\`.
 */
export abstract class AstSwitch<T> {
${names.map(name => this.toMethod(name)).join('\n')}
    /**
     * @returns The result of a node that no other method handles.
     */
    abstract defaultCase(node: AstNode): T;

    /**
     * @returns The result of the first method that handles the node.
     */
    doSwitch(node: AstNode): T {
        switch(node.$type) {
${names.map(name => this.toBranch(name)).join('')}            default:
                return this.defaultCase(node);
        }
    }
}
`;
    }
}

const classifiers = METAMODELS.flatMap(classifiersOf);
const unknownEntries = unknownEntriesOf(classifiers);
if(unknownEntries.length > 0) {
    throw new Error(`The metamodels have no class or feature ${unknownEntries.join(', ')}: `
                    + 'update RUNTIME_CLASSES, OPTIONAL_FEATURES or TYPE_OVERRIDES of scripts/generate-types.ts.');
}

const header = '// Generated by scripts/generate-types.ts from the .ecore files of de.evoal.languages.models.\n\n';
const declarations = declarationsOf(classifiers);

mkdirSync(dirname(TYPES_FILE), { recursive: true });
writeFileSync(TYPES_FILE, header + declarations.join('\n'));

const switchText = new SwitchWriter(classifiers).write();
mkdirSync(dirname(SWITCH_FILE), { recursive: true });
writeFileSync(SWITCH_FILE, switchText);
