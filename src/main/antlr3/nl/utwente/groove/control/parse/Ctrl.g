grammar Ctrl;

options {
	output=AST;
	k=4;
	ASTLabelType = CtrlTree;
}

tokens {
  IMPORTS;
  RECIPES;
  ARG_OUT;
  ARG_WILD;
  ARG_ID;
  ARG_CALL;
  ARG_METHOD;
  ARG_OP;
  ARG_LIT;
  ARG_SORT;
  ARGS;
  PAR;
  PARS;
	BLOCK;
	CALL;
  DO_WHILE;
  DO_UNTIL;
	FUNCTIONS;
	PROGRAM;
	VAR;
}

@lexer::header {
package nl.utwente.groove.control.parse;
import nl.utwente.groove.control.*;
import nl.utwente.groove.util.antlr.*;
import java.util.LinkedList;
}

@lexer::members {
    /** Name space to record lexer errors. */
    private Namespace namespace;
    
    public void initialise(ParseInfo namespace) {
        this.namespace = (Namespace) namespace;
    }
    
    public void displayRecognitionError(String[] tokenNames,
            RecognitionException e) {
        String hdr = getErrorHeader(e);
        String msg = getErrorMessage(e, tokenNames);
        this.namespace.addError(hdr + " " + msg, e.line, e.charPositionInLine);
    }
}

@header {
package nl.utwente.groove.control.parse;
import nl.utwente.groove.control.*;
import nl.utwente.groove.util.antlr.*;
import java.util.LinkedList;
}

@members {
    /** Helper class to convert AST trees to namespace. */
    private CtrlHelper helper;
    
    public void displayRecognitionError(String[] tokenNames,
            RecognitionException e) {
        String hdr = getErrorHeader(e);
        String msg = getErrorMessage(e, tokenNames);
        this.helper.addError(hdr + " " + msg, e.line, e.charPositionInLine);
    }

    public void initialise(ParseInfo namespace) {
        this.helper = new CtrlHelper((Namespace) namespace);
    }
}

// PARSER ACTIONS

/** @H Main program. */
program
@init { helper.clearErrors(); }
@after { helper.declareProgram($tree); }
  : //@S [package] import* ( function | recipe | stat )*
    //@B Main program, consisting of a sequence top-level statements,
    //@B control function definitions and recipe definitions.
    //@B Java-like packages and imports are provided for modularity. 
    package_decl
    import_decl*
    (function|recipe|stat)* EOF
    { helper.checkEOF($EOF.tree); }
    -> ^( PROGRAM
          package_decl
          ^(IMPORTS import_decl*)
          ^(FUNCTIONS function*) 
          ^(RECIPES recipe*) 
          ^(BLOCK stat*)
        )
  ;

/** @H Package declaration. */
package_decl
  : //@S PACKAGE qual_name
    //@B Causes all rules and procedures to be implicitly qualified by %s
    ( key=PACKAGE qual_name[false] close=SEMI
      { helper.setPackage($qual_name.tree); }
      -> ^(PACKAGE[$key] qual_name SEMI[$close])
    | -> { helper.emptyPackage() }
    )
  ;

/** @H Import statement. */
import_decl
  : //@S IMPORT qual_name
    //@B Declares the last part of %s to stand for the entire name
    IMPORT^ qual_name[false] SEMI
    { helper.addImport($qual_name.tree);
    }
  ;

/** @H Dot-separated sequence of simple names. */
qual_name[boolean any]
  : //@S [qual_name DOT] name
    //@B Name %2$s in namespace %1$s.
    //@P optional namespace
    //@P sub-name; use backward quotes for reserved words, e.g., <tt>`any`</tt> or <tt>`out`</tt>
    ID ( DOT rest=qual_name[any] )?
                     -> { helper.toQualName($ID, $rest.tree) }
  | { any }? ( ASTERISK DOT )?
             ( ANY   -> { helper.toQualName($ASTERISK, $ANY) }
             | OTHER -> { helper.toQualName($ASTERISK, $OTHER) }
             )
  ;

/** @H Recipe declaration.
  * @B During exploration, the body is treated as an atomic transaction.
  */
recipe
  : //@S RECIPE name par_list [PRIORITY int] block
    //@B Declares an atomic rule %s, with parameters %s and body %4$s.
    //@B The optional priority %3$s assigns preference in a group call.
    //@P name of the declared recipe
    //@P parameter list for the recipe
    //@P optional non-negative priority
    //@P recipe body
    RECIPE^ ID par_list (PRIORITY! INT_LIT)?
    { helper.setContext($RECIPE.tree); }
    block
    { helper.resetContext();
      helper.declareCtrlUnit($RECIPE.tree);
    }
  ;

/** @H Function declaration.
  * @B When called, the body of the function is scheduled.
  */
function
  : //@S FUNCTION name par_list block
    //@B Declares the function %s, with parameters %s and body %3$s.
    //@P name of the declared function
    //@P parameter list for the function
    //@P function body
    FUNCTION^ ID par_list 
    { helper.setContext($FUNCTION.tree); }
    block
    { helper.resetContext();
      helper.declareCtrlUnit($FUNCTION.tree);
    }
  ;

/** @H Parameter list 
  * @B List of parameters for a function or recipe declaration. 
  */
par_list
  : //@S [ par (COMMA par)* ]
    //@B Possibly empty, comma-separated list of parameters
    LPAR (par (COMMA par)*)? RPAR
    -> ^(PARS par*)
  ;
  
/** @H Parameter declaration
  * @B Parameter in a function or recipe declaration. 
  */
par
  : //@S OUT var_type id
    //@H Output parameter
    //@B Variable %2$s will receive a value in the course of the function or recipe.
    OUT var_type ID -> ^(PAR OUT var_type ID)
  | //@S var_type id
    //@H Input parameter
    //@B Variable %2$s is initialised by the argument passed into the call.
    var_type ID -> ^(PAR var_type ID)
  ;
  
/** @H Statement block. */
block
  : //@S LCURLY stat* RCURLY
    //@B Possibly empty sequence of statements, surrounded by curly braces.
    open=LCURLY stat* close=RCURLY
    -> ^(BLOCK[$open] stat* TRUE[$close]);

/** @H Atomic statement. */
stat
  : //@S var_decl SEMI
    //@B A variable declaration.
    var_decl SEMI^ // SEMI retained for token positioning
  | //@S block
	  block
	| //@S ALAP stat
	  //@B The body %s is repeated as long as it remains enabled.
	  //@B Enabledness is determined by the first rule of the statement.
	  ALAP^ stat
	| //@S LANGLE stat* RANGLE
	  //@B Atomically evaluated sequence of statements, surrounded by angle brackets.
	  //@B The transitions in the body are only added to the transition system if
	  //@B they complete successfully
	  open=LANGLE stat* close=RANGLE
	  -> ^(ATOM[$open] ^(BLOCK stat* TRUE[$close]))
	| //@S WHILE LPAR cond RPAR stat
	  //@B As long as the condition %1$s is successfully applied,
	  //@B the body %2$s is repeated. 
	  //@B <p>This is equivalent to "ALAP LCURLY %1$s SEMI %2$s RCURLY".
	  WHILE^ LPAR! cond RPAR! stat
	| //@S UNTIL LPAR cond RPAR stat
    //@B As long as the condition %1$s fails, the body %2$s is repeated. 
    //@B Note that if this terminates, the last action is an application of %1$s.
    UNTIL^ LPAR! cond RPAR! stat
	| DO stat 
	  ( //@S DO stat WHILE LPAR cond RPAR
      //@B Statement %s is executed repeatedly, as long as
      //@B afterwards the condition %s is enabled.
      //@B If enabled, %2$s is also executed.<p>
      //@B Equivalent to "%1$s WHILE LPAR %2$s RPAR %1$s"
      WHILE LPAR cond RPAR -> ^(BLOCK stat ^(WHILE cond stat))
	  | //@S DO stat UNTIL LPAR cond RPAR
      //@B Statement %s is executed repeatedly, as long as
      //@B afterwards the condition %s is not enabled.
      //@B Note that if this terminates, the last action is an application of
      //@B %2$s.<p>
      //@B Equivalent to "%1$s UNTIL LPAR %2$s RPAR %1$s"
    UNTIL LPAR cond RPAR -> ^(BLOCK stat ^(UNTIL cond stat))
	  )
  | //@S IF LPAR cond RPAR stat1 [ELSE stat2]
    //@B If condition %1$s is enabled, it is executed and next
    //@B %2$s is executed; otherwise, the optional %3$s is
    //@B executed.
    IF^ LPAR! cond RPAR! stat ( (ELSE) => ELSE! stat )?
  | //@S TRY stat1 [ELSE stat2]
    //@B Statement %s is executed if it is enabled,
    //@B otherwise the (optional) %s is executed.
    TRY^ stat ( (ELSE) => ELSE! stat )?
  | //@S CHOICE stat (OR stat)+
    //@B Nondeterministic choice of statements.
    CHOICE^ stat ( (OR) => OR! stat)+
	| //@S expr SEMI
	  //@B An expression used as a statement.
	  expr SEMI^ // SEMI retained for token positioning
  | //@S HALT
    //@B Stops exploration, without marking the state as final
    HALT
  ;

/** @H Variable declaration with optional initialisation. */
var_decl
  : //@S var_type id (COMMA id)* [ BECOMES call ]
    //@B Declares a list of variables, all of the same %s.
    //@B Optionally simultaneously initialises the declared variables through an assignment call.
    var_decl_pure
    ( -> var_decl_pure
    | BECOMES call -> ^(BECOMES var_decl_pure call) 
    )
  ;

var_decl_pure
  : var_type ID (COMMA ID)* -> ^(VAR var_type ID+)
  ;

/** @H Condition. */
cond
	: //@S cond1 BAR cond2
    //@B Nondeterministic choice between %s and %s.
	  cond_atom 
	  ( (BAR cond_atom)+ -> ^(CHOICE cond_atom cond_atom+)
	  | -> cond_atom
	  )
	;

cond_atom
	: //@S cond: TRUE
	  //@B Condition that always succeeds.
	  TRUE
  | //@S cond: call
    //@B Tests the enabledness of a given function or rule.
    //@B Note that the function or rule is in fact executed if enabled.
    call ;

/** @H Expression. */
expr
	: //@S expr1 BAR expr2
	  //@B Nondeterministic choice between %s and %s.
    //@B <p>Equivalent to "CHOICE %1$s SEMI OR %2$s SEMI",
    //@B except that this is an expression and CHOICE is a statement.
	  expr2
	  ( (BAR expr2)+ -> ^(CHOICE expr2 expr2+)
	  | -> expr2
	  )
	;

expr2
  : //@S expr: expr PLUS
    //@B Nondeterministically executes %s one or more times. <p>
    //@B Equivalent to "%1$s SEMI %1$s ASTERISK".
    //
    //@S expr: expr ASTERISK
    //@B Nondeterministically executes %s zero or more times. <p>
    //@B Note that this is <i>not</i> equivalent to "%1$s SHARP" or
    //@B "ALAP %1$s SEMI".
    e=expr_atom
    ( plus=PLUS -> ^(BLOCK $e ^(STAR[$plus] $e))
    | ast=ASTERISK -> ^(STAR[$ast] $e)
    | -> $e
    )
  | //@S expr: SHARP expr
    //@B Executes %s as long as possible.<p>    
    //@B Equivalent to "ALAP %1$s SEMI",
    //@B except that this is an expression and ALAP is a statement.
    op=SHARP expr_atom -> ^(ALAP[$op] expr_atom)
  ;

expr_atom
	: //@S expr: LPAR expr RPAR
	  //@B Bracketed expression.
	  open=LPAR expr close=RPAR
	  -> ^(BLOCK[$open] expr TRUE[$close])
  | //@S expr: assign
    //@B Invokes a function or rule, assigning the output parameters to target variables 
    assign
	| //@S expr: call
	  //@B Invokes a function or rule.
	  call
	; 

/** @H Call with assignment; syntactic sugar for a call with output parameters. */
assign
  : //@S id1 (COMMA id2)* BECOMES call
    //@B Rule call of %3$s with assignment syntax for output parameters.
    //@B The argument list of %3$s contains only non-output parameters.
    //@B The %1$s/%2$s-list corresponds to the output parameters of the call.
    //@P variable serving as output parameter 
    //@P optional further output parameters
    //@P the call, with only (optionally) non-output arguments
    target (COMMA target)* BECOMES call
    -> ^(BECOMES ^(ARGS target+ RPAR) call)
  ;

target
  : ID -> ^(ARG_OUT ID)
  ;

/** @H Rule, procedure or group call. */
call
	: //@S rule_name [ LPAR arg_list RPAR ]
	  //@B Invokes a rule, procedure or group %s, with optional arguments %s.
	  //@P the rule, procedure or group name
	  //@P optional comma-separated list of arguments
	  rule_name arg_list[true]?
    { helper.registerCall($rule_name.tree); }
	  -> ^(CALL[$rule_name.start] rule_name arg_list?)
	;

/** @H Qualified rule, procedure or group name. */
rule_name
  : //@S [ qual_name DOT ] name
    //@B Explicit rule or procedure (i.e., recipe or function) call of %2$s, optionally qualified with %1$s
    //@P optional (qualified) package name
    //@P rule or procedure name; use backward quotes for reserved words, e.g., <tt>`any`</tt> or <tt>`out`</tt>
    //@S [ qual_name DOT ] [ ASTERISK DOT ] group
    //@B Invokes all (if %2$s is ANY) or all not explicitly invoked (if %2$s is OTHER) actions
    //@B in %1$s (including all subpackages if %2$s is preceded by ASTERISK)
    //@B or in the current scope if %1$s and ASTERISK are absent
    //@P optional (qualified) package name
    //@P ANY or OTHER
    qual_name[true]
    -> { helper.qualify($qual_name.tree) }
  ;

/** @H Argument list 
  * @B List of arguments for a rule, function or recipe call. 
  */
arg_list[boolean out]
  : //@S [ arg (COMMA arg)* ]
    //@B Possibly empty, comma-separated list of arguments
    open=LPAR (arg[out] (COMMA arg[out])*)? close=RPAR
    -> ^(ARGS[$open] arg* RPAR[$close])
  ;

/** @H Argument
  * @B Argument for a rule, procedure or group call. 
  */
arg[boolean out]
  : //@S OUT id
    //@H Output argument
    //@B Variable %s will receive a value through the call.
    { out }? OUT ID -> ^(ARG_OUT ID)
  | //@S DONT_CARE
    //@H Don't-care argument
    //@B The parameter does not affect the match or the control state.
    { out }? UNDER -> ^(ARG_WILD)   
  | in_arg
  ;

/** @H Input argument
  * @B Input argument for a rule, procedure, operator or group call. 
  */
in_arg
  : //@S unary in_arg
    //@H Unary operator expression as input argument
    //@B Applies unary operator %1s to %2s and passes the result into the call
    //@P unary operator symbol
    //@P expression to which %1s is applied
    op1 in_arg -> ^(ARG_OP op1 in_arg)
  | //@S in_arg1 binary in_arg2
    //@H Binary operator expression as input argument
    //@B Applies binary operator %2$s to %1$s and %3$s and passes the result into the call
    //@P first argument for %2$s
    //@P binary operator symbol
    //@P second argument for %2$s
    in_atom ( op2 in_arg -> ^(ARG_OP op2 in_atom in_arg)
            | -> in_atom
            )
  ;

in_atom
  : //@S in_arg: sort COLON in_arg
    //@H Typed input argument
    //@B Declares %2$s to be of type %1$s. This is needed where the type cannot
    //@B be derived, as for the empty sequence: INTSEQ COLON LSQUARE RSQUARE.
    //@P the type: BOOL, INT, REAL, STRING, USER or a sequence type such as INTSEQ
    //@P the typed argument: a variable, constant, operator invocation or parenthesised argument
    sort_prefix COLON in_atom -> ^(ARG_SORT sort_prefix in_atom)
  | // unary cast operator; put LPAR as the operator to ensure the ExprParser has the full text
    LPAR (REAL | INT | STRING) RPAR in_arg -> ^(ARG_OP LPAR in_arg)
  | ( in_prim -> in_prim )
    ( //@S in_arg: in_arg.DOT.op.LPAR.[in_arg (COMMA in_arg)*].RPAR
      //@H Operation of a user value as input argument
      //@B Applies operation %2$s of the user value %1$s to the possibly empty,
      //@B comma-separated list of %3$s, and passes the result into the call.
      //@B This is another way to write the invocation %2$s LPAR %1$s COMMA %3$s RPAR
      //@P the user value on which the operation is invoked
      //@P name of an operation of a user type or user interface
      //@P first argument for %2$s
      //@P optional further arguments for %2$s
      //@S in_arg: in_arg.DOT.field
      //@H Field of a user value as input argument
      //@B Passes the value of field %2$s of the user value %1$s into the call.
      //@P the user value that has the field
      //@P name of a field of a user type
      DOT ID ( arg_list[false] -> ^(ARG_METHOD $in_atom ID arg_list)
             | -> ^(ARG_METHOD $in_atom ID)
             )
    )*
  ;

in_prim
  : //@S in_arg: id
    //@H Variable input argument
    //@B Variable %s must be bound to a value, which will be passed into the call.
    //@S in_arg: op.LPAR.in_arg (COMMA in_arg)*.RPAR
    //@H Operator invocation as input argument
    //@B Applies operator %1s to the comma-separated list of %2s, and passes the result into the call
    //@P operator name
    //@P first argument for %1s
    //@P optional further arguments for %1s
    ID ( arg_list[false] -> ^(ARG_CALL ID arg_list)
       | -> ^(ARG_ID ID)
       )
  | literal -> ^(ARG_LIT literal)
  | //@S in_arg: LPAR in_arg RPAR
    //@H Parenthesised input argument
    LPAR in_arg RPAR -> in_arg
  ;

// Type of a typed input argument
sort_prefix
  : BOOL | INT | REAL | STRING | INTSEQ | REALSEQ | STRINGSEQ | BOOLSEQ | USERSEQ | USER
  ;

// Unary operator
op1
  : MINUS 
  | NOT
  ;

// Binary operator
op2
  : LANGLE | RANGLE | LEQ | GEQ | EQ | NEQ | PLUS | MINUS | PERCENT | ASTERISK | SLASH | AMP | BAR | NOT
  ;

literal
  : //@S arg: TRUE
    //@B Boolean value for truth.
    TRUE
  | //@S arg: FALSE
    //@B Boolean value for falsehood.
    FALSE
  | //@S arg: QUOTE.text.QUOTE
    //@B String constant with value %s.
    STRING_LIT
  | //@S arg: number
    //@B Integer constant with value %s.
    INT_LIT
  | //@S arg: number DOT number
    //@B Real number constant.
    REAL_LIT
  | //@S arg: LSQUARE [in_arg (COMMA in_arg)*] RSQUARE
    //@B Sequence, consisting of a possibly empty, comma-separated list
    //@B of input arguments of one type: integer, real, string, boolean or user-defined.
    //@B The elements may be constants, variables and operator invocations.
    LSQUARE^ (in_arg (COMMA! in_arg)*)? RSQUARE
  ;

/** @H Variable type. */
var_type
	: //@S NODE
	  //@B The type of all non-value nodes.
	  NODE
	| //@S BOOL
	  //@B The type of boolean values.
	  BOOL
	| //@S STRING
	  //@B The type of string values.
	  STRING
	| //@S INT
	  //@B The type of integer values.
	  INT
	| //@S REAL
	  //@B The type of real number values.
	  REAL
	| //@S INTSEQ
	  //@B The type of integer sequence values.
	  INTSEQ
	| //@S REALSEQ
	  //@B The type of real number sequence values.
	  REALSEQ
	| //@S STRINGSEQ
	  //@B The type of string sequence values.
	  STRINGSEQ
	| //@S BOOLSEQ
	  //@B The type of boolean sequence values.
	  BOOLSEQ
	| //@S USERSEQ
	  //@B The type of sequences of user-defined values.
	  //@S USERSEQ.LANGLE.id.RANGLE
	  //@B The type of sequences of user-defined values, declared to hold elements of the user type or user interface %s only.
	  //@P simple name of a user type or user interface
	  USERSEQ
	  ( LANGLE ID RANGLE -> ^(USERSEQ ID)
	  | -> USERSEQ
	  )
	| //@S USER
	  //@B User-defined type.
	  //@S USER.LANGLE.id.RANGLE
	  //@B User-defined type, declared to hold values of the user type or user interface %s only.
	  //@P simple name of a user type or user interface
	  USER
	  ( LANGLE ID RANGLE -> ^(USER ID)
	  | -> USER
	  )
	;

// LEXER RULES
ALAP     : 'alap';
ANY	 : 'any';
ATOM     : 'atomic';
BOOL     : 'bool';
BOOLSEQ  : 'boolseq';
CHOICE   : 'choice';
DO       : 'do';
ELSE     : 'else';
FALSE    : 'false';
FUNCTION : 'function';
HALT     : 'halt';
IF       : 'if';
IMPORT   : 'import';
INT      : 'int';
INTSEQ   : 'intseq';
NODE     : 'node';
OR       : 'or';
OTHER    : 'other';
OUT	 : 'out';
REAL     : 'real';
REALSEQ  : 'realseq';
PACKAGE  : 'package';
PRIORITY : 'priority';
RECIPE   : 'recipe';
STAR     : 'star';
STRING   : 'string';
STRINGSEQ : 'stringseq';
TRY      : 'try';
TRUE     : 'true';
UNTIL    : 'until';
USER     : 'user';
USERSEQ  : 'userseq';
WHILE    : 'while';

fragment Digit : '0'..'9';
fragment PosDigit : '1'..'9';
fragment Letter : 'a'..'z'|'A'..'Z';
fragment IntegerNumber
  : '0' 
  | PosDigit Digit*     
  ;
fragment NonIntegerNumber
    :   IntegerNumber '.' Digit*
    |   '.' Digit+
    ;
fragment EscapeSequence 
  : BSLASH
    ( QUOTE
    | BSLASH 
    )          
  ;    

INT_LIT
  : IntegerNumber 
  ;

REAL_LIT
  : NonIntegerNumber
  ;

STRING_LIT
// @after{ setText(toUnquoted($text)); }
  : QUOTE 
    ( EscapeSequence
    | ~( BSLASH | QUOTE | '\r' | '\n'  )        
    )* 
    QUOTE 
  ;

ID
  : Letter ( Letter | Digit | UNDER | MINUS )*
  | BQUOTE Letter ( Letter | Digit | UNDER | MINUS )* BQUOTE
  ;

AMP       : '&' ;
BECOMES   : ':=' ;
DOT       : '.' ;
NOT       : '!' ;
BAR       : '|' ;
SHARP     : '#' ;
PLUS      : '+' ;
ASTERISK  : '*' ;
PERCENT   : '%' ;
UNDER     : '_' ;
MINUS     : '-' ;
QUOTE     : '"' ;
BQUOTE    : '`' ;
SLASH     : '/';
BSLASH    : '\\';
COMMA     : ',' ;
COLON     : ':' ;
SEMI      : ';' ;
LPAR      : '(' ;
RPAR      : ')' ;
LANGLE    : '<' ;
RANGLE    : '>' ;
LEQ       : '<=' ;
GEQ       : '>=' ;
EQ        : '==' ;
NEQ       : '!=' ;
LCURLY    : '{' ;
RCURLY    : '}' ;
LSQUARE   : '[' ;
RSQUARE   : ']' ;
	
ML_COMMENT : '/*' ( options {greedy=false;} : . )* '*/' { $channel=HIDDEN; };
SL_COMMENT : '//' ~('\n')* { $channel=HIDDEN; };

WS  :   (   ' '
        |   '\t'
        |   '\r'
        |   '\n'
        )+
        { $channel=HIDDEN; }
    ;    
