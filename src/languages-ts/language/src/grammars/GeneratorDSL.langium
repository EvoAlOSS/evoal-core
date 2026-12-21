/*
 * The generator language.
 */
grammar GeneratorDSL

import './BaseLanguage';

entry GeneratorModuleRule returns GeneratorModule:
    (imports += ImportRule)*

    'module' name = QualifiedName '{'
        (constants += ConstantDefinitionRule)*

        (pipelines += PipelineDefinitionRule)*

        body = BodyRule
    '}'
;

PipelineDefinitionRule returns PipelineDefinition:
    'pipeline' name = StringOrId '['
        steps += StepRule*
    ']'
;

StepRule returns Step:
    ConcreteStepRule | PipelineStepRule
;

ConcreteStepRule returns ConcreteStep:
    'step' '{'
        'component' instance = InstanceLiteralRule
        ('reads' '[' (reads += BaseDataReferenceRule (',' reads += BaseDataReferenceRule)*)? ']' ';')?
        ('writes' '[' (writes += BaseDataReferenceRule (',' writes += BaseDataReferenceRule)*)? ']' ';')?
    '}'
;

PipelineStepRule returns PipelineStep:
    'pipeline' definition = [PipelineDefinition:QualifiedName]
;

BodyRule returns Block:
    {Block}
    'begin'
        (statements += StatementRule)*
    'end'
;

StatementRule returns Statement:
    ForStatementRule | ApplyStatementRule | CallStatementRule
;

ForStatementRule returns ForStatement:
    'for' var = NamedVariableRule 'in' range = RangeRule
        body = BodyRule
;

NamedVariableRule returns NamedVariable:
    name = StringOrId
;

RangeRule returns Range:
    CounterRangeRule | LiteralRangeRule
;

LiteralRangeRule returns ValueRange:
    '[' elements += ExpressionRule (',' elements += ExpressionRule)* ']'
;

CounterRangeRule returns CounterRange:
    '[' start = ExpressionRule 'to' end = ExpressionRule 'increment' 'by' increment = ExpressionRule ']'
;

ApplyStatementRule returns ApplyStatement:
    'write' file = STRING 'with' (all ?= 'all' | count = ExpressionRule) 'samples' 'from' 'executing'
    '[' pipelines += [PipelineDefinition:StringOrId] (',' pipelines += [PipelineDefinition:StringOrId])* ']' ';'
;

CallStatementRule returns CallStatement:
    call = StatementCallRule ';'
;

StatementCallRule returns Call:
    function = [FunctionDefinition:QualifiedName]
    '(' (parameters += ArgumentRule (',' parameters += ArgumentRule)*)? ')'
;

/*
 * An argument of a call statement. Only here, an array may contain steps, e.g.
 *   execute([step { component 'reader' { ... } }]).
 */
ArgumentRule returns Expression:
    StepArrayRule | ExpressionRule
;

StepArrayRule returns ArrayExpression:
    '[' values += StepRule (',' values += StepRule)* ']'
;
