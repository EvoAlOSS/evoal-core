/*
 * The definition language (DL).
 */
grammar DefinitionLanguage

import './BaseLanguage';

entry DefinitionModelRule returns DefinitionModule:
    (imports += ImportRule)*
    'module' name = QualifiedName '{'
        (
            (enums += EnumTypeDefinitionRule)
            | (types += ClassDefinitionRule)
            | (functions += FunctionDefinitionRule)
            | (constants += DefinitionConstantRule)
        )*
    '}'
;

/*
 * A type. An abstract type has no instances, and no type extends a final one. A check rejects a type that is both.
 */
ClassDefinitionRule returns ClassDefinition:
    (constraints += ConstraintRule)*
    (abstract ?= 'abstract')? (final ?= 'final')?
        'type' name = StringOrId ('extends' superType = [ClassDefinition:QualifiedName])? '{'
        attributes += AttributeDefinitionRule*
    '}'
;

AttributeDefinitionRule returns AttributeDefinition:
    (constraints += ConstraintRule)*
    name = StringOrId ':' (optional ?= 'optional')? type = DefinitionTypeRule
        (':=' initialisation = ExpressionRule)? ';'
;

/*
 * A type of the DL: a shared one, or 'int', the old name of 'integer', which only the DL still accepts. A check reports
 *   it as deprecated.
 */
DefinitionTypeRule returns Type:
    DefinitionArrayTypeRule
    | ElementaryTypeRule
    | {IntType} 'int'
;

DefinitionArrayTypeRule returns ArrayType:
    'array' elements = DefinitionTypeRule
;

FunctionDefinitionRule returns FunctionDefinition:
    (constraints += ConstraintRule)*
    'def' type = DefinitionTypeRule name = StringOrId
        '(' (parameters += ParameterRule (',' parameters += ParameterRule)*)? ')' ';'
;

/*
 * A constant as in the other languages, whose type can be written with 'int'.
 */
DefinitionConstantRule returns ConstantDefinition:
    'const' type = DefinitionTypeRule name = StringOrId ':=' value = ExpressionRule ';'
;

ParameterRule returns Parameter:
    (constraints += ConstraintRule)*
    type = DefinitionTypeRule name = StringOrId
;
