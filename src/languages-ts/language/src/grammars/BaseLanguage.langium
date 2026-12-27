/*
 * The rules that all languages share. The file has no grammar header, since it has no entry rule: the
 *   languages import it.
 */
import './generated/types';

/*
 * The expressions, from the lowest to the highest precedence. An object of a level exists only if
 *   its operator occurs: '3' is an IntegerLiteral, and '1 + 2 + 3' is one AddOrSubtractExpression.
 *   Parentheses have no object of their own.
 */
ExpressionRule returns Expression:
    OrExpressionRule
;

OrExpressionRule returns Expression:
    XorExpressionRule
    ({OrExpression.subExpressions += current} ('OR' subExpressions += XorExpressionRule)+)?
;

XorExpressionRule returns Expression:
    AndExpressionRule
    ({XorExpression.subExpressions += current} ('XOR' subExpressions += AndExpressionRule)+)?
;

AndExpressionRule returns Expression:
    NotExpressionRule
    ({AndExpression.subExpressions += current} ('AND' subExpressions += NotExpressionRule)+)?
;

NotExpressionRule returns Expression:
    ComparisonExpressionRule
    | {NotExpression} '!' operand = ComparisonExpressionRule
;

ComparisonExpressionRule returns Expression:
    AddOrSubtractExpressionRule
    ({ComparisonExpression.leftOperand = current} (comparison += PartialComparisonExpressionRule)+)?
;

PartialComparisonExpressionRule returns PartialComparisonExpression:
    operator = ComparisonOperatorRule subExpression = AddOrSubtractExpressionRule
;

ComparisonOperatorRule returns ComparisonOperator:
    '>' | '>=' | '=' | '!=' | '<=' | '<'
;

AddOrSubtractExpressionRule returns Expression:
    MultiplyDivideModuloExpressionRule
    ({AddOrSubtractExpression.leftOperand = current}
     (operators += AddOrSubtractOperatorRule operands += MultiplyDivideModuloExpressionRule)+)?
;

AddOrSubtractOperatorRule returns AddOrSubtractOperator:
    '+' | '-'
;

MultiplyDivideModuloExpressionRule returns Expression:
    PowerOfExpressionRule
    ({MultiplyDivideModuloExpression.leftOperand = current}
     (operators += MultiplyDivideModuloOperatorRule operands += PowerOfExpressionRule)+)?
;

MultiplyDivideModuloOperatorRule returns MultiplyDivideModuloOperator:
    '*' | '/' | '%'
;

PowerOfExpressionRule returns Expression:
    UnaryAddOrSubtractExpressionRule
    ({PowerOfExpression.leftOperand = current} '^' rightOperand = PowerOfExpressionRule)?
;

UnaryAddOrSubtractExpressionRule returns Expression:
    PrimaryExpressionRule
    | {UnaryAddOrSubtractExpression} (operators += AddOrSubtractOperatorRule)+ subExpression = PrimaryExpressionRule
;

PrimaryExpressionRule returns Expression:
    ArrayRule
    | CallRule
    | LiteralRule
    | '(' ExpressionRule ')'
    | PathExpressionRule
    | ReferenceRule
;

/*
 * An array whose elements are expressions (e.g. [-1.0, 2 * 3, data 'x']).
 */
ArrayRule returns ArrayExpression:
    {ArrayExpression}
    '[' (values += ExpressionRule (',' values += ExpressionRule)*)? ']'
;

/*
 * A path expression, e.g. path "../mover[attractive-repulsive-mover]". The path is a string because '//'
 *   starts a comment and '/' is the division. The interpreter parses it.
 */
PathExpressionRule returns PathExpression:
    'path' path = STRING
;

CallRule returns Call:
    function = [FunctionDefinition:QualifiedName] '(' (parameters += ExpressionRule (',' parameters += ExpressionRule)*)? ')'
;

ReferenceRule returns Expression:
    ValueDefinitionReferenceRule
    | TypeDefinitionReferenceRule
    | AttributeReferenceRule
;

/*
 * An attribute of the object that a constraint checks, e.g. self.'lower', or of an object in one
 *   of its attributes, e.g. self.'range'.'lower'. Every name is an attribute of the type of the one
 *   before it. In the annotations @OneOf and @WithinBoundariesOf on an attribute, self is the object
 *   that has the attribute.
 */
AttributeReferenceRule returns AttributeReference:
    'self' '.' attribute = [AttributeDefinition:StringOrId]
    ({AttributeReference.target = current} '.' attribute = [AttributeDefinition:StringOrId])*
;

/*
 * A named value: a constant, an enum literal, an attribute of the type that an annotation is on,
 *   a loop variable or a pipeline. In the annotations @OneOf and @WithinBoundariesOf on an
 *   attribute also an attribute of any type, with the name of its type, e.g. 'my-problem'.signals.
 */
ValueDefinitionReferenceRule returns ValueDefinitionReference:
    definition = [ValueDefinition:QualifiedName]
;

TypeDefinitionReferenceRule returns TypeDefinitionReference:
    BaseDataReferenceRule
    | StructuredDataDescriptionReferenceRule
;

BaseDataReferenceRule returns TypeDefinitionReference:
    'data' definition = [BaseDataDescription:QualifiedName]
;

StructuredDataDescriptionReferenceRule returns TypeDefinitionReference:
    'instance' definition = [StructuredDataDescription:QualifiedName]
;

LiteralRule returns Literal:
    NumberLiteralRule
    | StringLiteralRule
    | BooleanLiteralRule
    | InstanceLiteralRule
;

InstanceLiteralRule returns Instance:
    definition = [ClassDefinition:QualifiedName] '{'
        attributes += AttributeRule*
    '}'
;

AttributeRule returns Attribute:
    definition = [AttributeDefinition:StringOrId] ':=' value = ExpressionRule ';'
;

NumberLiteralRule returns NumberLiteral:
    RealLiteralRule | IntegerLiteralRule
;

RealLiteralRule returns RealLiteral:
    literal = DOUBLE (prefix = SiPrefixRule)?
;

IntegerLiteralRule returns IntegerLiteral:
    literal = INT (prefix = SiPrefixRule)?
;

StringLiteralRule returns StringLiteral:
    literal = STRING
;

/*
 * The SI prefix after a number, e.g. the 'k' of '2.5k' or '2.5 k'. The symbols are names, not
 *   keywords, so that single letters stay free for names. Micro can be written with the micro sign
 *   (U+00B5) or the Greek mu (U+03BC). 'E' (exa) needs a space after the number, since '2E' starts
 *   an exponent.
 */
SiPrefixRule returns string:
    ID | 'µ' | 'μ'
;

BooleanLiteralRule returns BooleanLiteral:
    {BooleanLiteral} (literal ?= 'true' | 'false')
;

ConstraintRule returns Instance:
    '@' InstanceLiteralRule
;

EnumTypeDefinitionRule returns EnumDefinition:
    (constraints += ConstraintRule)*
    scale = EnumScale
    'enum' name = StringOrId '(' literals += EnumLiteralRule (',' literals += EnumLiteralRule)* ')'
    ';'
;

EnumLiteralRule returns EnumLiteralDefinition:
    name = StringOrId
;

EnumScale returns ScaleType:
    'nominal' | 'ordinal'
;

/*
 * A constant. In every language but the DL, the constants stand at the start of the module, before everything else.
 */
ConstantDefinitionRule returns ConstantDefinition:
    'const' type = TypeRule name = StringOrId ':=' value = ExpressionRule ';'
;

/*
 * The type of a constant. The DL has a rule of its own with the same types, which also accepts the old name of
 *   'integer'.
 */
TypeRule returns Type:
    ArrayTypeRule
    | ElementaryTypeRule
;

ArrayTypeRule returns ArrayType:
    'array' elements = TypeRule
;

/*
 * Any type but an array.
 */
ElementaryTypeRule returns Type:
    BaseTypeRule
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

IntTypeRule returns IntType:
    {IntType} 'integer'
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

ImportRule returns Import:
    'import' language = STRING 'from' importedNamespace = ImportTarget ';'
;

/*
 * The imported module, e.g. 'de.evoal.core.math': the whole name in one pair of quotes.
 */
ImportTarget returns string:
    QUOTED_ID
;

QualifiedName returns string:
    StringOrId ('.' StringOrId)*
;

StringOrId returns string:
    QUOTED_ID | ID
;

/*
 * Whitespace is a space, a tab or a line break: a no-break space or a byte order mark is a syntax error.
 */
hidden terminal WS: /[ \t\r\n]+/;
hidden terminal ML_COMMENT: /\/\*[\s\S]*?\*\//;
hidden terminal SL_COMMENT: /\/\/[^\n\r]*/;

/*
 * A name. It has no escape '^', which is the operator of powers: a keyword as a name is written in
 *   quotes, e.g. 'data'.
 */
terminal ID: /[a-zA-Z_][a-zA-Z_0-9]*/;

/*
 * Numbers have no sign: a negative number is a unary minus applied to the number, so that '4-1' is
 *   a subtraction. An 'e' or 'E' after the digits starts an exponent: '2E' and
 *   '1.5E' are errors, exa needs a space ('2 E').
 */
terminal DOUBLE returns number: /[0-9]+(\.[0-9]*)?[eE][+-]?[0-9]+|[0-9]+\.[0-9]*(?![0-9eE])/;
terminal INT returns number: /[0-9]+(?![0-9eE])/;

terminal STRING: /"(\\[\s\S]|[^"\\])*"/;
terminal QUOTED_ID: /'(\\[\s\S]|[^'\\])*'/;
