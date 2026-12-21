/*
 * The data description language (DDL).
 */
grammar DataDescriptionLanguage

import './BaseLanguage';

entry DataDescriptionModelRule returns DataDescriptionModule:
    (imports += ImportRule)*
    'module' name = QualifiedName '{'
        (constants += ConstantDefinitionRule)*
        ('types' ':' (types += DataTypeDefinitionRule)*)?
        ('data' ':' (descriptions += DataDescriptionRule)*)?
        ('constraints' ':' (constraints += CallRule ';')*)?
    '}'
;

RepresentationType returns RepresentationType:
    'real' | 'integer' | 'boolean' | 'string'
;

ScaleType returns ScaleType:
    'nominal' | 'ordinal' | 'cardinal' | 'quotient'
;

DataTypeDefinitionRule returns Definition:
    BaseDataTypeTypeDefinitionRule | EnumTypeDefinitionRule
;

BaseDataTypeTypeDefinitionRule returns DataTypeTypeDefinition:
    (constraints += ConstraintRule)*
    scale = ScaleType
    'type' name = StringOrId
    ';'
;

DataDescriptionRule returns DataDescription:
    TypedBaseDataDescriptionRule | UntypedBaseDataDescriptionRule | EnumDataDescriptionRule | StructuredDataDescriptionRule
;

TypedBaseDataDescriptionRule returns TypedBaseDataDescription:
    (constraints += ConstraintRule)*
    representation = RepresentationType 'data' name = StringOrId
    'of' 'type' type = [DataTypeTypeDefinition:QualifiedName] ';'
;

UntypedBaseDataDescriptionRule returns UntypedBaseDataDescription:
    (constraints += ConstraintRule)*
    (scale = ScaleType)? representation = RepresentationType 'data' name = StringOrId
    ';'
;

EnumDataDescriptionRule returns EnumDataDescription:
    (constraints += ConstraintRule)*
    'data' name = StringOrId
    'of' representation = EnumRepresentation type = [EnumDefinition:QualifiedName] ';'
;

/*
 * The representation of enum data: the keyword 'enum' after 'of'.
 */
EnumRepresentation returns RepresentationType:
    'enum'
;

StructuredDataDescriptionRule returns StructuredDataDescription:
    (constraints += ConstraintRule)*
    'data' name = StringOrId 'of' 'instance' type = [ClassDefinition:QualifiedName] ';'
;
