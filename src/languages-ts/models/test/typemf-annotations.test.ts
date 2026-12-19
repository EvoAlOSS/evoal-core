/**
 * Checks the TypeMF annotations of the `.ecore` files without the generated code, so that it also
 *   runs without a build: TypeMF falls back to the Java body of an operation (the GenModel's `body`)
 *   when the operation has no TypeScript body, and writes the Java class of a data type as its
 *   TypeScript type when the data type has no `type`, both of which do not compile.
 */
import { readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

import { XMLParser } from 'fast-xml-parser';
import { describe, expect, test } from 'vitest';

const MODEL_FOLDER = join(dirname(fileURLToPath(import.meta.url)),
                          '../../../evoal/models/de.evoal.languages.models/model');

/** The language models that `scripts/generate.ts` generates. */
const MODELS = ['base', 'definitions', 'expressions', 'types', 'dl', 'ddl', 'ol', 'execution', 'generator', 'mll'];

const GENMODEL = 'http://www.eclipse.org/emf/2002/GenModel';
const TYPEMF = 'https://typemf.dev/generator';

/**
 * The Java classes of Ecore's data types that TypeMF maps to a TypeScript type that compiles, e.g.
 *   `int` as `EInt` to `number`. Others, e.g. `java.util.Map` or `org.eclipse.emf.common.util.EList`,
 *   need a `type` (TypeMF's README, "Annotations").
 */
const ECORE_CLASSES = new Set([
    'boolean', 'byte', 'char', 'double', 'float', 'int', 'long', 'short', 'byte[]',
    'java.lang.Boolean', 'java.lang.Byte', 'java.lang.Character', 'java.lang.Double', 'java.lang.Float',
    'java.lang.Integer', 'java.lang.Long', 'java.lang.Short', 'java.lang.String', 'java.lang.Object',
    'java.math.BigDecimal', 'java.math.BigInteger', 'java.util.Date'
]);

interface Details {
    key: string;
    value?: string;
}

interface Annotated {
    name: string;
    eAnnotations?: { source: string, details?: Details[] }[];
}

interface Classifier extends Annotated {
    'xsi:type': string;
    instanceClassName?: string;
    instanceTypeName?: string;
    eOperations?: Annotated[];
}

const parser = new XMLParser({
    ignoreAttributes: false,
    attributeNamePrefix: '',
    isArray: name => ['eClassifiers', 'eOperations', 'eAnnotations', 'details'].includes(name)
});

/** @returns Whether the element has an annotation of the source with a non-empty detail of the key. */
function hasDetail(element: Annotated, source: string, key: string): boolean {
    return (element.eAnnotations ?? []).some(annotation => annotation.source === source
        && (annotation.details ?? []).some(detail => detail.key === key && (detail.value ?? '') !== ''));
}

/** @returns The classifiers of an `.ecore` text. */
function classifiersOf(text: string): Classifier[] {
    return parser.parse(text)['ecore:EPackage'].eClassifiers ?? [];
}

/** @returns The operations, as `Class.operation`, that have a Java body but no TypeScript body. */
function operationsWithoutBody(text: string): string[] {
    return classifiersOf(text).flatMap(classifier => (classifier.eOperations ?? [])
        .filter(operation => hasDetail(operation, GENMODEL, 'body') && !hasDetail(operation, TYPEMF, 'body'))
        .map(operation => `${classifier.name}.${operation.name}`));
}

/** @returns The data types with a Java class that TypeMF does not map, but without a TypeScript type. */
function dataTypesWithoutType(text: string): string[] {
    return classifiersOf(text)
        .filter(classifier => classifier['xsi:type'] === 'ecore:EDataType')
        .filter(dataType => {
            const javaClass = dataType.instanceClassName ?? dataType.instanceTypeName?.replace(/<.*$/s, '');
            return javaClass !== undefined && !ECORE_CLASSES.has(javaClass) && !hasDetail(dataType, TYPEMF, 'type');
        })
        .map(dataType => dataType.name);
}

/** @returns The text of the `.ecore` file of a language model. */
function modelText(model: string): string {
    return readFileSync(join(MODEL_FOLDER, `${model}.ecore`), 'utf-8');
}

/** @returns An `.ecore` text with the classifiers. */
function ecore(classifiers: string): string {
    return `<?xml version="1.0" encoding="UTF-8"?>
        <ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI"
            xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
            xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="test" nsURI="https://evoal.de/test" nsPrefix="test">
          ${classifiers}
        </ecore:EPackage>`;
}

describe('given the .ecore files of the language models', () => {
    test.each(MODELS)('every operation of %s with a Java body has a TypeScript body', model => {
        // when
        const missing = operationsWithoutBody(modelText(model));

        // then
        expect(missing).toEqual([]);
    });

    test.each(MODELS)('every data type of %s with a Java class that TypeMF does not map has a TypeScript type', model => {
        // when
        const missing = dataTypesWithoutType(modelText(model));

        // then
        expect(missing).toEqual([]);
    });

    test('the operations with a Java body are found', () => {
        // when
        const operations = MODELS.flatMap(model => classifiersOf(modelText(model)).flatMap(classifier =>
            (classifier.eOperations ?? []).filter(operation => hasDetail(operation, GENMODEL, 'body'))));

        // then
        expect(operations.length).toBeGreaterThanOrEqual(15);
    });
});

describe('given an .ecore text', () => {
    test('an operation with a Java body and no TypeScript body is reported', () => {
        // given
        const text = ecore(`
            <eClassifiers xsi:type="ecore:EClass" name="Goal">
              <eOperations name="getDirection">
                <eAnnotations source="${GENMODEL}">
                  <details key="body" value="return Direction.MAXIMISE;"/>
                </eAnnotations>
                <eAnnotations source="${TYPEMF}">
                  <details key="documentation" value="The direction."/>
                </eAnnotations>
              </eOperations>
              <eOperations name="getName">
                <eAnnotations source="${GENMODEL}">
                  <details key="body" value="return name;"/>
                </eAnnotations>
                <eAnnotations source="${TYPEMF}">
                  <details key="body" value="return this.name;"/>
                </eAnnotations>
              </eOperations>
              <eOperations name="isAbstract"/>
            </eClassifiers>`);

        // when
        const missing = operationsWithoutBody(text);

        // then
        expect(missing).toEqual(['Goal.getDirection']);
    });

    test('a data type with a Java class that TypeMF does not map and no TypeScript type is reported', () => {
        // given
        const text = ecore(`
            <eClassifiers xsi:type="ecore:EDataType" name="Number" instanceClassName="java.lang.Number"/>
            <eClassifiers xsi:type="ecore:EDataType" name="Values" instanceTypeName="java.util.List&lt;java.lang.Double>"/>
            <eClassifiers xsi:type="ecore:EDataType" name="Typed" instanceClassName="java.lang.Number">
              <eAnnotations source="${TYPEMF}">
                <details key="type" value="number"/>
              </eAnnotations>
            </eClassifiers>
            <eClassifiers xsi:type="ecore:EDataType" name="Count" instanceClassName="int"/>
            <eClassifiers xsi:type="ecore:EDataType" name="Text" instanceClassName="java.lang.String"/>
            <eClassifiers xsi:type="ecore:EEnum" name="Direction"/>`);

        // when
        const missing = dataTypesWithoutType(text);

        // then
        expect(missing).toEqual(['Number', 'Values']);
    });
});
