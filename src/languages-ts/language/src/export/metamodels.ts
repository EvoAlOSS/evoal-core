import {
    base,
    ddl,
    definitions,
    dl,
    execution,
    expressions,
    generator,
    mll,
    ol,
    types
} from '@evoal/models';
import { isEClass, type EClass, type EObject, type EPackage, type EStructuralFeature } from '@typemf/core';

/** The metamodels of the languages. */
export const METAMODELS: readonly EPackage[] = [
    base.BasePackageImpl.eINSTANCE,
    ddl.DdlPackageImpl.eINSTANCE,
    definitions.DefinitionsPackageImpl.eINSTANCE,
    dl.DlPackageImpl.eINSTANCE,
    execution.ExecutionPackageImpl.eINSTANCE,
    expressions.ExpressionsPackageImpl.eINSTANCE,
    generator.GeneratorPackageImpl.eINSTANCE,
    mll.MllPackageImpl.eINSTANCE,
    ol.OlPackageImpl.eINSTANCE,
    types.TypesPackageImpl.eINSTANCE
];

/**
 * The classes of the metamodels by their names. A name is the type of the nodes of the class, since the
 *   types of the syntax tree are generated from the same `.ecore` files.
 */
const CLASSES: ReadonlyMap<string | undefined, EClass> = new Map(
    METAMODELS.flatMap(metamodel => [...metamodel.getEClassifiers()])
              .filter(isEClass)
              .map(eClass => [eClass.getName(), eClass])
);

/**
 * @returns A new object of the class with the name, e.g. `IntegerLiteral`.
 * @throws Error If the metamodels have no such class.
 */
export function createObject(className: string): EObject {
    const eClass = CLASSES.get(className);
    const factory = eClass?.getEPackage()?.getEFactoryInstance();
    if(eClass === undefined || factory === undefined) {
        throw new Error(`The metamodels of the languages have no class '${className}'.`);
    }

    return factory.create(eClass);
}

/**
 * @returns The feature of the class with the name, also an inherited one.
 * @throws Error If the class has no such feature, or if XMI files leave the feature out.
 */
export function featureOf(eClass: EClass, name: string): EStructuralFeature {
    const feature = eClass.getEStructuralFeature(name);
    if(feature === undefined || feature.isTransient()) {
        throw new Error(`The class '${eClass.getName()}' of the metamodels has no feature '${name}' to export.`);
    }

    return feature;
}
