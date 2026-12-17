import {
    isEReference,
    ResourceSetImpl,
    URI,
    type EObject,
    type EStructuralFeature,
    type UriConverter
} from '@typemf/core';
import { computeEmfFragment, registerXmiFormat } from '@typemf/xmi';

import type { ExportedModel } from '../src/export/export.js';
import { METAMODELS } from '../src/export/metamodels.js';

/**
 * Loads the XMI of the models again, without the languages, and links the references between them.
 *
 * @param models The models, of an export or read from an exported folder: each with the name of its file,
 *   e.g. `0.xmi`, by which the other models refer to it.
 * @returns The root of each model.
 * @throws Error If a reference names an object that is in no model.
 */
export async function loadModels(models: readonly Pick<ExportedModel, 'name' | 'xmi'>[]): Promise<EObject[]> {
    const files = new Map(models.map(model => [model.name, model.xmi]));
    const resourceSet = new ResourceSetImpl();
    registerXmiFormat(resourceSet.getResourceFactoryRegistry());
    METAMODELS.forEach(metamodel => resourceSet.getPackageRegistry().register(metamodel));
    resourceSet.getUriConverterRegistry().register(converterOf(files));

    const roots: EObject[] = [];
    for(const name of files.keys()) {
        const resource = await resourceSet.getResource(URI.parse(name), true);
        const unresolved = await resourceSet.resolveAll(resource!);
        if(unresolved.length > 0) {
            throw new Error(`The model ${name} refers to ${unresolved.length} objects that are in no model.`);
        }

        roots.push(resource!.getContents().get(0));
    }

    return roots;
}

/**
 * @returns A converter that reads the files by their names.
 */
function converterOf(files: ReadonlyMap<string, Uint8Array>): UriConverter {
    return {
        canHandle: () => true,
        exists: async uri => files.has(uri.toString()),
        readBinary: async uri => files.get(uri.toString())!,
        writeBinary: () => Promise.reject(new Error('The tests write no models.'))
    };
}

/**
 * @returns One line for each object of the model, with its URI fragment, its class and its values, e.g.
 *   `//@types.0 ClassDefinition name="A" superType=1.xmi#//@types.2`. Values that are not set are left out.
 */
export function describeModel(root: EObject): string[] {
    return [root, ...root.eAllContents()].map(object => {
        const values = object.eClass()
                             .getEAllStructuralFeatures()
                             .toArray()
                             .filter(feature => object.eIsSet(feature))
                             .filter(feature => !isEReference(feature) || !feature.isContainment())
                             .map(feature => {
                                 const value = object.eGet(feature);
                                 const described = feature.isMany()
                                                   ? [...value as Iterable<unknown>].map(describeValue)
                                                   : [describeValue(value)];

                                 return `${feature.getName()}=${described.join(',')}`;
                             });

        return [fragmentOf(object), object.eClass().getName(), ...values].join(' ');
    });
}

/**
 * Checks the number of values of each feature of each object of the model against the bounds of the metamodels, as
 *   `validate_MultiplicityConforms` of EMF's `EObjectValidator` does: a list needs at least the lower bound of
 *   values and at most the upper bound, and a required single value is not `null`, or is set if the feature is
 *   unsettable. A boolean, a number or an enum that the file leaves out therefore counts as given, as in Java.
 *
 * @returns One line for each feature whose values are outside its bounds, e.g.
 *   `//@types.0 ClassDefinition name: 0 values, but the bounds are 1..1`.
 */
export function featuresOutOfBounds(root: EObject): string[] {
    return [root, ...root.eAllContents()].flatMap(object => {
        const features = object.eClass().getEAllStructuralFeatures().toArray();

        return features.filter(feature => !isWithinBounds(feature, countOf(object, feature)))
                       .map(feature => describeOutOfBounds(object, feature));
    });
}

/**
 * @returns The number of values of the feature: the length of a list, otherwise 1 for a value that counts as given.
 */
function countOf(object: EObject, feature: EStructuralFeature): number {
    if(feature.isMany()) {
        return [...object.eGet(feature) as Iterable<unknown>].length;
    }

    const isGiven = feature.isUnsettable() ? object.eIsSet(feature) : object.eGet(feature) != null;

    return isGiven ? 1 : 0;
}

/**
 * @returns Whether the number of values is within the bounds of the feature.
 */
function isWithinBounds(feature: EStructuralFeature, count: number): boolean {
    const upper = feature.getUpperBound();
    const isAboveUpper = feature.isMany() && upper !== -1 && count > upper;

    return count >= feature.getLowerBound() && !isAboveUpper;
}

/**
 * @returns The object, the feature, its number of values and its bounds, e.g.
 *   `//@types.0 ClassDefinition name: 0 values, but the bounds are 1..1`.
 */
function describeOutOfBounds(object: EObject, feature: EStructuralFeature): string {
    const upper = feature.getUpperBound() === -1 ? '*' : String(feature.getUpperBound());
    const bounds = `${feature.getLowerBound()}..${upper}`;
    const count = countOf(object, feature);

    return `${fragmentOf(object)} ${object.eClass().getName()} ${feature.getName()}: ${count} values, but the bounds `
           + `are ${bounds}`;
}

/**
 * @returns The value of an attribute as JSON, or the file and the URI fragment of the target of a reference.
 */
function describeValue(value: unknown): string {
    return isObject(value) ? `${value.eResource()?.getURI().toString()}#${fragmentOf(value)}` : JSON.stringify(value);
}

/**
 * @returns The URI fragment of the object in its file, e.g. `//@types.0`.
 */
function fragmentOf(object: EObject): string {
    const roots = object.eResource()!.getContents().toArray();

    return computeEmfFragment(object, roots);
}

/**
 * @returns Whether the value is an object of a model, e.g. the target of a reference.
 */
function isObject(value: unknown): value is EObject {
    return typeof value === 'object' && value !== null && 'eClass' in value;
}
