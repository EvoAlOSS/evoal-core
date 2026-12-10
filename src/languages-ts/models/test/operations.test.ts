/**
 * The 15 operations with a body in the `.ecore` files, with the values of their Java bodies, e.g. those
 *   of `LiteralValueTest` and `EnumDataTest` of core.main.
 */
import { describe, expect, test } from 'vitest';

import { definitions, expressions, generator, ol } from '../src/index.js';

const definitionsFactory = () => definitions.DefinitionsFactoryImpl.eINSTANCE;
const expressionsFactory = () => expressions.ExpressionsFactoryImpl.eINSTANCE;

/** @returns A class with the attributes of the names and the supertype. */
function classDefinition(name: string, attributes: string[],
                         superType?: definitions.ClassDefinition): definitions.ClassDefinition {
    const type = definitionsFactory().createClassDefinition();
    type.setName(name);
    type.setSuperType(superType);
    for(const attributeName of attributes) {
        type.getAttributes().add(attributeDefinition(attributeName));
    }

    return type;
}

/** @returns An attribute of the name. */
function attributeDefinition(name: string): definitions.AttributeDefinition {
    const attribute = definitionsFactory().createAttributeDefinition();
    attribute.setName(name);

    return attribute;
}

/** @returns An instance of the class with an attribute for each attribute of the class. */
function instanceOf(type: definitions.ClassDefinition): expressions.Instance {
    const instance = expressionsFactory().createInstance();
    instance.setDefinition(type);
    for(const definition of type.getAttributes()) {
        const attribute = expressionsFactory().createAttribute();
        attribute.setDefinition(definition);
        instance.getAttributes().add(attribute);
    }

    return instance;
}

describe('given an integer literal', () => {
    test.each([
        [7, expressions.SiPrefix.None, 7],
        [100, expressions.SiPrefix.Micro, 1.0E-4],
        [1500, expressions.SiPrefix.Milli, 1.5],
        [5, expressions.SiPrefix.Giga, 5.0E9],
        [5, expressions.SiPrefix.Kilo, 5000],
        [3000, expressions.SiPrefix.Milli, 3]
    ])('%d with the prefix %s has the value %d', (value, prefix, expected) => {
        // given
        const literal = expressionsFactory().createIntegerLiteral();
        literal.setLiteral(value);
        literal.setPrefix(prefix);

        // when
        const actual = literal.getValue();

        // then
        expect(actual).toBe(expected);
    });

    test('of an unknown SI prefix, its value throws an error that names the literal', () => {
        // given
        const literal = expressionsFactory().createIntegerLiteral();
        literal.setLiteral(5);
        // SiPrefix is an enum of the symbols, the cast sets a symbol that is none of them, as a broken model could
        literal.setPrefix('x' as expressions.SiPrefix);

        // when
        const value = () => literal.getValue();

        // then
        expect(value).toThrow('Unknown SI prefix x of the integer literal 5');
    });

    test('of a value that is not finite, its value throws an error that names the literal', () => {
        // given
        const literal = expressionsFactory().createIntegerLiteral();
        literal.setLiteral(Number.NaN);
        literal.setPrefix(expressions.SiPrefix.Kilo);

        // when
        const value = () => literal.getValue();

        // then
        expect(value).toThrow('The value of the integer literal NaN with the SI prefix k is not finite');
    });
});

describe('given a real literal', () => {
    test.each([
        [100.0, expressions.SiPrefix.Micro, 1.0E-4],
        [0.1, expressions.SiPrefix.None, 0.1],
        [2.5, expressions.SiPrefix.Kilo, 2500.0],
        [1.0E-7, expressions.SiPrefix.Mega, 0.1],
        [3.3E22, expressions.SiPrefix.Micro, 3.3E16]
    ])('%d with the prefix %s is scaled exactly to %d', (value, prefix, expected) => {
        // given
        const literal = expressionsFactory().createRealLiteral();
        literal.setLiteral(value);
        literal.setPrefix(prefix);

        // when
        const actual = literal.getValue();

        // then
        expect(actual).toBe(expected);
    });

    test('of an unknown SI prefix, its value throws an error that names the literal', () => {
        // given
        const literal = expressionsFactory().createRealLiteral();
        literal.setLiteral(2.5);
        // SiPrefix is an enum of the symbols, the cast sets a symbol that is none of them, as a broken model could
        literal.setPrefix('x' as expressions.SiPrefix);

        // when
        const value = () => literal.getValue();

        // then
        expect(value).toThrow('Unknown SI prefix x of the real literal 2.5');
    });

    test('of a value that is not finite, its value throws an error that names the literal', () => {
        // given
        const literal = expressionsFactory().createRealLiteral();
        // the literal 1e400 is beyond the range of number and is read as Infinity
        literal.setLiteral(Number('1e400'));
        literal.setPrefix(expressions.SiPrefix.None);

        // when
        const value = () => literal.getValue();

        // then
        expect(value).toThrow('The value of the real literal Infinity with the SI prefix None is not finite');
    });
});

describe('given a string literal', () => {
    test('its value is its text', () => {
        // given
        const literal = expressionsFactory().createStringLiteral();
        literal.setLiteral('red');

        // when
        const actual = literal.getValue();

        // then
        expect(actual).toBe('red');
    });
});

describe('given a boolean literal', () => {
    test.each([
        [true, true],
        [false, false]
    ])('of %s, its value is %s', (value, expected) => {
        // given
        const literal = expressionsFactory().createBooleanLiteral();
        literal.setLiteral(value);

        // when
        const actual = literal.getValue();

        // then
        expect(actual).toBe(expected);
    });
});

describe('given an instance', () => {
    const type = classDefinition('range', ['lower', 'upper']);
    const instance = instanceOf(type);

    test('it finds an attribute by the name of its definition', () => {
        // when
        const attribute = instance.findAttribute('upper');

        // then
        expect(attribute).toBe(instance.getAttributes().get(1));
    });

    test('it finds no attribute of an unknown name', () => {
        // when
        const attribute = instance.findAttribute('middle');

        // then
        expect(attribute).toBeUndefined();
    });

    test('it finds an attribute by its definition', () => {
        // when
        const attribute = instance.findAttribute(type.getAttributes().get(0));

        // then
        expect(attribute).toBe(instance.getAttributes().get(0));
    });

    test('it finds no attribute of a definition of another class', () => {
        // given
        const other = classDefinition('other', ['lower']);

        // when
        const attribute = instance.findAttribute(other.getAttributes().get(0));

        // then
        expect(attribute).toBeUndefined();
    });
});

// isEnumLiteralReference names an enum literal, but checks for a LiteralDefinition, of which
//   ConstantDefinition is a subclass too
describe('given a reference to a value definition', () => {
    test.each([
        ['an enum literal', () => definitionsFactory().createEnumLiteralDefinition()],
        ['a constant', () => definitionsFactory().createConstantDefinition()]
    ])('it refers to a literal definition if the definition is %s', (_name, definition) => {
        // given
        const reference = expressionsFactory().createValueDefinitionReference();
        reference.setDefinition(definition());

        // when
        const literal = reference.isEnumLiteralReference();

        // then
        expect(literal).toBe(true);
    });

    test.each([
        ['an attribute', () => definitionsFactory().createAttributeDefinition()],
        ['no definition', () => undefined]
    ])('it refers to no literal definition if the definition is %s', (_name, definition) => {
        // given
        const reference = expressionsFactory().createValueDefinitionReference();
        reference.setDefinition(definition());

        // when
        const literal = reference.isEnumLiteralReference();

        // then
        expect(literal).toBe(false);
    });
});

describe('given a class with supertypes', () => {
    const base = classDefinition('base', ['name', 'size']);
    const middle = classDefinition('middle', ['colour'], base);
    const type = classDefinition('type', ['weight', 'size'], middle);

    test('it finds its own attribute', () => {
        // when
        const attribute = type.findAttribute('weight');

        // then
        expect(attribute).toBe(type.getAttributes().get(0));
    });

    test('it finds an attribute of a supertype of its supertype', () => {
        // when
        const attribute = type.findAttribute('name');

        // then
        expect(attribute).toBe(base.getAttributes().get(0));
    });

    test('its own attribute comes before an attribute of the same name of a supertype', () => {
        // when
        const attribute = type.findAttribute('size');

        // then
        expect(attribute).toBe(type.getAttributes().get(1));
    });

    test('it finds no attribute of an unknown name', () => {
        // when
        const attribute = type.findAttribute('height');

        // then
        expect(attribute).toBeUndefined();
    });

    test('all its attributes are its own, then those of its supertypes, nearest first', () => {
        // when
        const attributes = type.getAllAttributes();

        // then
        expect(attributes.map(attribute => attribute.getName())).toEqual(['weight', 'size', 'colour', 'name', 'size']);
    });

    describe('in a cycle', () => {
        // a extends b and b extends a
        const a = classDefinition('a', ['first']);
        const b = classDefinition('b', ['second'], a);
        a.setSuperType(b);

        test('all its attributes are those of both classes, each once', () => {
            // when
            const attributes = a.getAllAttributes();

            // then
            expect(attributes.map(attribute => attribute.getName())).toEqual(['first', 'second']);
        });

        test('it finds an attribute of its supertype', () => {
            // when
            const attribute = a.findAttribute('second');

            // then
            expect(attribute).toBe(b.getAttributes().get(0));
        });

        test('it finds no attribute of an unknown name', () => {
            // when
            const attribute = a.findAttribute('third');

            // then
            expect(attribute).toBeUndefined();
        });
    });
});

describe('given typed base data', () => {
    test('it has the scale of its type', () => {
        // given
        const dataType = definitionsFactory().createDataTypeTypeDefinition();
        dataType.setScale(definitions.ScaleType.Quotient);
        const data = definitionsFactory().createTypedBaseDataDescription();
        data.setType(dataType);

        // when
        const scale = data.getScale();

        // then
        expect(scale).toBe(definitions.ScaleType.Quotient);
    });

    test('it has no scale without a type', () => {
        // given
        const data = definitionsFactory().createTypedBaseDataDescription();

        // when
        const scale = data.getScale();

        // then
        expect(scale).toBeUndefined();
    });
});

describe('given data of an enum', () => {
    test('it has the scale of its enum', () => {
        // given
        const enumeration = definitionsFactory().createEnumDefinition();
        enumeration.setScale(definitions.ScaleType.Ordinal);
        const data = definitionsFactory().createEnumDataDescription();
        data.setType(enumeration);

        // when
        const scale = data.getScale();

        // then
        expect(scale).toBe(definitions.ScaleType.Ordinal);
    });

    test('it has no scale without an enum', () => {
        // given
        const data = definitionsFactory().createEnumDataDescription();

        // when
        const scale = data.getScale();

        // then
        expect(scale).toBeUndefined();
    });
});

describe('given an optimisation goal', () => {
    const factory = () => ol.OlFactoryImpl.eINSTANCE;

    test.each([
        ['maximise', () => factory().createMaximiseGoal(), ol.Direction.Maximise],
        ['minimise', () => factory().createMinimiseGoal(), ol.Direction.Minimise],
        ['target', () => factory().createTargetGoal(), ol.Direction.Target]
    ])('a goal to %s has its direction', (_name, goal, direction) => {
        // when
        const actual = goal().getDirection();

        // then
        expect(actual).toBe(direction);
    });
});

describe('given a step of a pipeline', () => {
    test('its value is the step itself', () => {
        // given
        const step = generator.GeneratorFactoryImpl.eINSTANCE.createPipelineStep();

        // when
        const value = step.getValue();

        // then
        expect(value).toBe(step);
    });
});
