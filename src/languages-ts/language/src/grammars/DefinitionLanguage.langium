/*
 * The definition language (DL).
 */
grammar DefinitionLanguage

import './BaseLanguage';

entry DefinitionModelRule returns DefinitionModule:
    (imports += ImportRule)*
    'module' name = QualifiedName '{'
        ((enums += EnumTypeDefinitionRule) | (types += ClassDefinitionRule) | (functions += FunctionDefinitionRule) | constants += ConstantDefinitionRule)*
    '}'
;

ClassDefinitionRule returns ClassDefinition:
    (constraints += ConstraintRule)*
    (abstract ?= 'abstract')? 'type' name = StringOrId ('extends' superType = [ClassDefinition:QualifiedName])? '{'
        attributes += AttributeDefinitionRule*
    '}'
;

AttributeDefinitionRule returns AttributeDefinition:
    (constraints += ConstraintRule)*
    name = StringOrId ':' (optional ?= 'optional')? type = TypeRule (':=' initialisation = ExpressionRule)? ';'
;

TypeRule returns Type:
    ArrayTypeRule
    | BaseTypeRule
    | TypeReferenceRule
    | EnumReferenceRule
    | ExpressionTypeRule
    | LiteralTypeRule
    | DataTypeRule
    | PathTypeRule
;

BaseTypeRule returns BaseType:
    StringTypeRule
    | IntTypeRule
    | RealTypeRule
    | BooleanTypeRule
    | VoidTypeRule
;

EnumReferenceRule returns EnumDefinitionReference:
    'enum' definition = [EnumDefinition:QualifiedName]
;

TypeReferenceRule returns ClassDefinitionReference:
    'instance' definition = [ClassDefinition:QualifiedName]
;

LiteralTypeRule returns LiteralType:
    {LiteralType} 'literal'
;

DataTypeRule returns DataType:
    {DataType} 'data'
;

PathTypeRule returns PathType:
    {PathType} 'path'
;

StringTypeRule returns StringType:
    {StringType} 'string'
;

ExpressionTypeRule returns ExpressionType:
    {ExpressionType} 'expression'
;

/*
 * The type of whole numbers. 'int' is its old name, which a check reports as deprecated.
 */
IntTypeRule returns IntType:
    {IntType} ('integer' | 'int')
;

RealTypeRule returns RealType:
    {RealType} 'real'
;

BooleanTypeRule returns BooleanType:
    {BooleanType} 'boolean'
;

VoidTypeRule returns VoidType:
    {VoidType} 'void'
;

ArrayTypeRule returns ArrayType:
    'array' elements = TypeRule
;

FunctionDefinitionRule returns FunctionDefinition:
    (constraints += ConstraintRule)*
    'def' type = TypeRule name = StringOrId '(' (parameters += ParameterRule (',' parameters += ParameterRule)*)? ')' ';'
;

ConstantDefinitionRule returns ConstantDefinition:
    'const' type = TypeRule name = StringOrId ':=' value = ExpressionRule ';'
;

ParameterRule returns Parameter:
    (constraints += ConstraintRule)*
    type = TypeRule name = StringOrId
;
