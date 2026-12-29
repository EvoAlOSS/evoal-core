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
            | (constants += ConstantDefinitionRule)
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
    name = StringOrId ':' (optional ?= 'optional')? type = TypeRule
        (':=' initialisation = ExpressionRule)? ';'
;

FunctionDefinitionRule returns FunctionDefinition:
    (constraints += ConstraintRule)*
    'def' type = TypeRule name = StringOrId
        '(' (parameters += ParameterRule (',' parameters += ParameterRule)*)? ')' ';'
;

ParameterRule returns Parameter:
    (constraints += ConstraintRule)*
    type = TypeRule name = StringOrId
;
