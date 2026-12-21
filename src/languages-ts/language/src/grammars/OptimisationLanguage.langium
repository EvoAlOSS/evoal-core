/*
 * The optimisation language (OL).
 */
grammar OptimisationLanguage

import './BaseLanguage';

entry OptimisationModelRule returns OptimisationModule:
    (imports += ImportRule)*

    'module' name = QualifiedName '{'
        (constants += ConstantDefinitionRule)*

        (problem = ProblemRule)?

        (algorithm = AlgorithmInstanceRule)?
    '}'
;

ProblemRule returns ProblemInstance:
    'specify' definition = [ClassDefinition:QualifiedName] name = StringOrId '{'
        'search' 'for' searchSpace += TypeDefinitionReferenceRule (',' searchSpace += TypeDefinitionReferenceRule)*

        'map' 'with' optimisationFunction = InstanceLiteralRule

        'and' optimisationSpace += OptimisationGoalRule (',' optimisationSpace += OptimisationGoalRule)*

        ('given' problemData = InstanceLiteralRule)?

        (documentation = DocumentationRule)?
    '}'
;

OptimisationGoalRule returns OptimisationGoal:
    MaximiseGoalRule | MinimiseGoalRule | TargetGoalRule
;

MaximiseGoalRule returns MaximiseGoal:
    'maximise' data = TypeDefinitionReferenceRule
;

MinimiseGoalRule returns MinimiseGoal:
    'minimise' data = TypeDefinitionReferenceRule
;

TargetGoalRule returns TargetGoal:
    'optimise' data = TypeDefinitionReferenceRule
    'towards' (fromEvaluation ?= 'target' | value = ExpressionRule)
    'with' distance = InstanceLiteralRule
;

AlgorithmInstanceRule returns AlgorithmInstance:
    'configure' definition = [ClassDefinition:QualifiedName] 'for' problem = [ProblemInstance:QualifiedName] '{'
        attributes += AttributeRule*

        (documentation = DocumentationRule)?
    '}'
;

/*
 * The statistics writers of a problem or of an algorithm.
 */
DocumentationRule returns ArrayExpression:
    'document' ':=' ArrayRule ';'
;
