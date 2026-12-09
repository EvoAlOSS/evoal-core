/**
 * Writes Langium's declared types of the parsed languages to `src/grammars/generated/types.langium`,
 *   from their metamodels, the `.ecore` files of `de.evoal.languages.models`. A class becomes an
 *   interface, an enum a union of its literals. Operations, data types and transient features are
 *   left out.
 */
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

import { XMLParser } from 'fast-xml-parser';

const PACKAGE_FOLDER = join(dirname(fileURLToPath(import.meta.url)), '..');
const MODEL_FOLDER = join(PACKAGE_FOLDER, '../../languages/de.evoal.languages.models/model');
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
 * @returns The interface of the class: its supertypes and its features without the transient ones.
 */
function toInterface(eClass: EcoreElement): string {
    const superTypes = (eClass.eSuperTypes ?? '').split(' ')
                                                .filter(superType => superType !== '')
                                                .map(classifierName);
    const extendsClause = superTypes.length === 0 ? '' : ` extends ${superTypes.join(', ')}`;
    const properties = (eClass.eStructuralFeatures ?? []).filter(feature => feature.transient !== 'true')
                                                         .map(feature => toProperty(eClass.name, feature));

    return `interface ${eClass.name}${extendsClause} {\n${properties.join('')}}\n`;
}

/**
 * @returns The property of the feature. A feature with an upper bound above 1 or without one (-1) is an
 *   array, which is never optional, since Langium creates an empty array. A single-valued feature is
 *   required if the metamodel gives it a lower bound and `OPTIONAL_FEATURES` does not name it, otherwise
 *   it is optional (`?`). `TYPE_OVERRIDES` replaces the type of the metamodel.
 */
function toProperty(className: string, feature: EcoreElement): string {
    const qualifiedName = `${className}.${feature.name}`;
    const upperBound = Number(feature.upperBound ?? '1');
    const isMany = upperBound === -1 || upperBound > 1;
    const isRequired = feature.lowerBound !== undefined && !OPTIONAL_FEATURES.has(qualifiedName);
    const isOptional = !isMany && !isRequired;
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
