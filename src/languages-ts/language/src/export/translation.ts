import {
    isEEnum,
    isEReference,
    type EClassifier,
    type EList,
    type EObject,
    type EReference,
    type EStructuralFeature
} from '@typemf/core';
import type { AstNode, Reference } from 'langium';

import { createObject, featureOf } from './metamodels.js';

/**
 * Translates syntax trees into objects of the metamodels, as Xtext creates them. A node becomes an object
 *   of the class with the name of its type, and each property a feature of the same name. A value that the
 *   file does not give stays unset, so the default of the metamodel holds, e.g. the SI prefix `None`.
 *
 * @param roots The roots of the files. The files that they refer to have to be among them.
 * @returns The object of each node, the containers before their contents.
 * @throws Error If the metamodels lack the class, the feature or the enum literal of a value, or if a name
 *   links to nothing or into another file, so that nothing is left out unnoticed.
 */
export function translate(roots: readonly AstNode[]): ReadonlyMap<AstNode, EObject> {
    const objects = new Map<AstNode, EObject>();
    roots.forEach(root => translateNode(root, objects));
    // the files can refer to each other, so the references come after the objects of all files
    objects.forEach((object, node) => setReferences(node, object, objects));

    return objects;
}

/**
 * Creates the object of the node with its attributes and its contents, without its references.
 *
 * @param objects Receives the object of the node and of each node inside.
 */
function translateNode(node: AstNode, objects: Map<AstNode, EObject>): EObject {
    const object = createObject(node.$type);
    objects.set(node, object);
    for(const { feature, values } of propertiesOf(node, object)) {
        if(!isEReference(feature)) {
            const type = feature.getEType();
            setAttribute(object, feature, values.map(value => attributeValueOf(type, value)));
        } else if(feature.isContainment()) {
            const contents = values.map(value => translateNode(value as AstNode, objects));
            setObjects(object, feature, contents);
        }
    }

    return object;
}

/**
 * Sets the references of the object that do not contain their targets.
 *
 * @param objects The object of each node of all files.
 */
function setReferences(node: AstNode, object: EObject, objects: ReadonlyMap<AstNode, EObject>): void {
    for(const { feature, values } of propertiesOf(node, object)) {
        if(isEReference(feature) && !feature.isContainment()) {
            const targets = values.map(value => targetOf(value as Reference, objects));
            setObjects(object, feature, targets);
        }
    }
}

/** A feature of an object and its values in the syntax tree, one for a single-valued feature. */
interface Property {
    readonly feature: EStructuralFeature;
    readonly values: readonly unknown[];
}

/**
 * @returns The properties of the node that the file gives. Langium's own ones, e.g. `$container`, are no
 *   features.
 */
function propertiesOf(node: AstNode, object: EObject): Property[] {
    return Object.entries(node)
                 .filter(([name, value]) => !name.startsWith('$') && value !== undefined)
                 .map(([name, value]) => {
                     const feature = featureOf(object.eClass(), name);

                     return { feature, values: feature.isMany() ? value as unknown[] : [value] };
                 });
}

/**
 * @returns The value of the attribute for a value of the syntax tree, for an enum its literal.
 * @throws Error If the enum has no such literal.
 */
function attributeValueOf(type: EClassifier | undefined, value: unknown): unknown {
    return isEEnum(type)
           ? type.getEPackage()?.getEFactoryInstance()?.createFromString(type, String(value))
           : value;
}

/**
 * @returns The object that the name links to.
 * @throws Error If the name links to nothing or to a node without an object.
 */
function targetOf(reference: Reference, objects: ReadonlyMap<AstNode, EObject>): EObject {
    const target = reference.ref;
    const object = target === undefined ? undefined : objects.get(target);
    if(object === undefined) {
        const reason = target === undefined ? 'links to nothing' : 'links into a file that is not exported';
        throw new Error(`The name '${reference.$refText}' ${reason}.`);
    }

    return object;
}

/**
 * Sets the values of the attribute. As with Xtext, a list without duplicates gets a value once, e.g. the
 *   files of `learning from`.
 */
function setAttribute(object: EObject, attribute: EStructuralFeature, values: readonly unknown[]): void {
    if(attribute.isMany()) {
        (object.eGet(attribute) as EList<unknown>).addAll(values);
    } else {
        object.eSet(attribute, values[0]);
    }
}

/**
 * Sets the objects of the reference. As with Xtext, a list keeps an object that the file names twice, e.g.
 *   in `input features`.
 */
function setObjects(object: EObject, reference: EReference, values: readonly EObject[]): void {
    if(reference.isMany()) {
        const list = object.eGet(reference) as EList<EObject>;
        values.forEach(value => list.addUnique(value));
    } else {
        object.eSet(reference, values[0]);
    }
}
