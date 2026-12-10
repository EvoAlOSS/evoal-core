import { describe, expect, test } from 'vitest';

import { base, ddl, definitions, dl, execution, expressions, generator, mll, ol, types } from '../src/index.js';

describe('given the generated models', () => {
    test.each([
        ['base', () => base.BasePackageImpl.eINSTANCE, 'https://evoal.de/v202704/languages/base'],
        ['definitions', () => definitions.DefinitionsPackageImpl.eINSTANCE,
         'https://evoal.de/v202704/languages/base/definitions'],
        ['expressions', () => expressions.ExpressionsPackageImpl.eINSTANCE,
         'https://evoal.de/v202704/languages/base/expressions'],
        ['types', () => types.TypesPackageImpl.eINSTANCE, 'https://evoal.de/v202704/languages/base/types'],
        ['dl', () => dl.DlPackageImpl.eINSTANCE, 'https://evoal.de/v202704/languages/dl'],
        ['ddl', () => ddl.DdlPackageImpl.eINSTANCE, 'https://evoal.de/v202704/languages/ddl'],
        ['ol', () => ol.OlPackageImpl.eINSTANCE, 'https://evoal.de/v202704/languages/ol'],
        ['execution', () => execution.ExecutionPackageImpl.eINSTANCE, 'https://evoal.de/v202704/languages/execution'],
        ['generator', () => generator.GeneratorPackageImpl.eINSTANCE, 'https://evoal.de/v202704/languages/generator'],
        ['mll', () => mll.MllPackageImpl.eINSTANCE, 'https://evoal.de/v202704/languages/mll']
    ])('the eINSTANCE of the package %s has its nsURI', (_name, instance, nsUri) => {
        // when
        const ePackage = instance();

        // then
        expect(ePackage.getNsURI()).toBe(nsUri);
    });

    test('a reference of expressions has the type of the class of definitions', () => {
        // when
        const type = expressions.ExpressionsPackageImpl.eINSTANCE.getInstance_Definition().getEType();

        // then
        expect(type).toBe(definitions.DefinitionsPackageImpl.eINSTANCE.getClassDefinition());
    });

    test('a reference of definitions has the type of the class of expressions', () => {
        // when
        const type = definitions.DefinitionsPackageImpl.eINSTANCE.getConstantDefinition_Value().getEType();

        // then
        expect(type).toBe(expressions.ExpressionsPackageImpl.eINSTANCE.getExpression());
    });

    test('a reference of definitions has the type of the class of types', () => {
        // when
        const type = definitions.DefinitionsPackageImpl.eINSTANCE.getAttributeDefinition_Type().getEType();

        // then
        expect(type).toBe(types.TypesPackageImpl.eINSTANCE.getType());
    });

    test('the data of a problem instance is an optional instance of expressions that it contains', () => {
        // when
        const problemData = ol.OlPackageImpl.eINSTANCE.getProblemInstance_ProblemData();

        // then
        expect(problemData.getEType()).toBe(expressions.ExpressionsPackageImpl.eINSTANCE.getInstance());
        expect(problemData.isContainment()).toBe(true);
        expect(problemData.getLowerBound()).toBe(0);
        expect(problemData.getUpperBound()).toBe(1);
    });

    test('an object of expressions contained by an object of definitions has it as its container', () => {
        // given
        const constant = definitions.DefinitionsFactoryImpl.eINSTANCE.createConstantDefinition();
        const literal = expressions.ExpressionsFactoryImpl.eINSTANCE.createStringLiteral();

        // when
        constant.setValue(literal);

        // then
        expect(literal.eContainer()).toBe(constant);
        expect(constant.eGet(definitions.DefinitionsPackageImpl.eINSTANCE.getConstantDefinition_Value())).toBe(literal);
    });

    test('an object of expressions refers to an object of definitions', () => {
        // given
        const definition = definitions.DefinitionsFactoryImpl.eINSTANCE.createClassDefinition();
        const instance = expressions.ExpressionsFactoryImpl.eINSTANCE.createInstance();

        // when
        instance.setDefinition(definition);

        // then
        expect(instance.getDefinition()).toBe(definition);
        expect(definition.eContainer()).toBeUndefined();
    });
});
