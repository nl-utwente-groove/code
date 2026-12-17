# Typing of user values by their Java class (gh #944)

Design note of 2026-11-15. Revised on 2026-11-16 for the outcome of
gh #933, which is on `release-7`: user types share operations through user interfaces.
Decided on 2026-11-24 (section 6): all four slices, every recommendation accepted.
Section 8, on overloading of user operations as a later extension, was added the same
day; it changes how slice 1 is to be written. Section 9 records the slices as they
are built: all four are on branch `sequence-sorts`. Slice 4 keeps the declared type
of a control variable in the symbol table and in `UnitPar`, not in `CtrlVar` as 4.2
has it (section 9). Since slice 3 a declared node
that is read from an attribute needs the attribute to be declared, which a grammar
without type graph cannot do; decided on 2026-11-25. Slice 2 checks a declaration
against what is known of a value, not against the inferred sets that section 4.3
names; decided on 2026-11-25 to stay that way, with section 10 as a later option.

What the revision changed, for a reader of the earlier version:

- There is subtyping now. A `user`-sorted parameter, result or declared type is a user
  type or a **user interface**; it is an upper bound, no longer an exact class
  (sections 2, 4.3, 4.5).
- The check of slice 1 exists, in a form that knows one bound per expression
  (section 3.1). The slice shrinks to a refinement that is not worth doing on its own.
- Declarations can name a user interface (4.1). That needs the simple names of user
  interfaces to be unique, which nothing ensured; the check was added the same day,
  for the release that introduces user interfaces (decision 8, taken).
- The alternatives for gh #933 and the corrections to an earlier scoping are gone
  (former sections 2.1 and 7).

The examples use the fixtures of gh #933: the user types `UserTypeStack` and
`UserTypeQueue` implement the user interface `UserContainer`, which declares `push`,
`next` and `sameItems`; `UserTypeCounter` has `count`; all three implement `UserNamed`,
which declares `name`.

## 1. Recommendation

Do both, in this order, as four slices that merge independently (section 5):

1. **Inference per rule**, as a compilation stage over the typed level patterns. No new
   syntax. Covers hand-drawn product nodes and variables used more than once, neither of
   which the check on the release line sees.
2. **Declarations in rules**: a node label `user=Stack:` in place of `user:`.
3. **Declarations in type graphs**: `user=Stack:stack` in place of `user:stack`, checked on
   host graphs when they are loaded and on every rule that writes the attribute.
4. **Declarations in control**: `user<Stack> s` in place of `user s`.

A declared type is a user type or a user interface. It is kept as its simple name, never
as a `Class`, and is resolved against `UserSignature` while a model is compiled. `Sort`
and `CtrlType` stay enums. Nothing is checked or stored on the exploration path: all of
it is model compilation.

Declarations are **strict**: a position with a declared type takes only a value whose
class is statically known to fit it. That makes a declared attribute type an invariant
of all reachable states without a run-time check. The price is that a grammar that
declares one attribute must declare what flows into it.

The decisions that are Arend's are in section 6.

## 2. Facts the design rests on

Verified by reading the code of `release-7` (b1b325b55), unless section 7 lists them.

- **Values are records; types form a hierarchy.** A value of sort `user` is an instance
  of a listed `@UserType` record, which is final. A `user`-sorted parameter or result of
  an operation is such a record or a `@UserInterface` interface (`Sort.toSort`), which
  has to be among the user classes, listed or found through the `implements` and
  `extends` clauses of the listed ones (`UserSignature.checkMethod`, `addUserInterfaces`).
  A class `B` in such a position is an upper bound. It denotes the set `S(B)` of loaded
  user types assignable to it: one type if `B` is a user type, its implementors if it
  is a user interface (`UserSignature.getUserTypes`). All reasoning below is in terms of
  such sets of user types; they are finite and known when a grammar is loaded.
- **An operation has one name and one declaration, and Java dispatches.** Operators are
  equal if their sort and name are, and a second operation of the same name is
  "Duplicate user operation" (`addOperator`), unless it implements the operation of a
  user interface above it (`implementsInterfaceOp`). `UserSignature.getImplementations`
  maps each operator to one `Impl`. For an operation of a user interface that is the
  interface method, with the interface as receiver; it is invoked on the first argument.
  `Impl.refine(T)` yields the method as overridden for a receiver type `T`, whose result
  and parameter types can be narrower (a generic interface: `push` of a stack yields a
  stack, `sameItems` of a stack takes a stack).
- **Calls in expressions are checked against the classes, with one bound per
  expression** (`UserSignature.getUserClass`, `checkCall`, from `ExprTree.toCallExprs`).
  The bound of a constant or constructor call is its user type; that of another call is
  the result type of its implementation, refined for the bound of the receiver if that
  is known; a variable or field has none. An argument is rejected if no loaded user
  type fits both its bound and the class required (`isCompatible`), which is
  `S(required) ∩ S(actual) = ∅`.
- **Simple names of user types and user interfaces are unique.** The constructor
  operator of a user type is named by `getSimpleName()`, so two user types of the same
  simple name are duplicate operations. A user interface with the simple name of
  another, or of a user type, is an error of its own (`UserSignature.checkTypeNames`,
  added for this note).
- **An inapplicable operation yields a value, not a failed match.** A first argument
  that does not implement the receiver is refused by `UserOperation.checkReceiver`;
  another argument of the wrong class makes `Method.invoke`, the bridge method of a
  generic interface or `UserSeq.copyOf` throw. `Operation.apply` turns each into
  `ErrorValue` (`NaU`), and `OperatorNodeSearchItem` makes a value node of it. A rule
  with a call that its implementation cannot take still matches and writes `NaU`.
- **Product nodes drawn by hand are checked on sorts only**
  (`AspectNode.checkSignature`). An expression written as text is normalised from a
  parsed expression (`NormalAspectGraph.addCall`) and so passes the check above;
  `PatternBuilder` makes an `OperatorNode` of either.
- **Control arguments are expressions.** `in_arg` in `Ctrl.g` admits operators and calls
  over control variables; `CtrlHelper.parseExpr` parses them with the sort map of the
  symbol table, so the check above runs there as well, with every variable unbounded.
  A user constant can be passed (`r(UserTypeStack("s",1))`).
- **Control typing is by `CtrlType`, an enum** with one `USER` value. `CtrlVar` and
  `UnitPar` hold a `CtrlType`; `UnitPar.compatibleWith` compares by equality. A rule
  parameter takes its type from the sort of its `VariableNode` (`UnitPar.RulePar`).
- **One data type node per sort.** `TypeFactory` creates one per `Sort` value; an
  attribute declaration `user:stack` becomes a `TypeEdge` from the owner to that node
  (`TypeModel.processModelEdge`). A declared type can therefore only refine the edge.
- **Derived states are not re-checked for sorts.** `TypeGraph.check` at run time covers
  multiplicities and containment only. That attribute values have the declared sort
  follows from the static typing of rules and host graphs.
- **Host graph values are closed constructor terms**, with constant arguments of system
  sorts (`ExprTree`, `Aspect.isForNode`). Their user type is always known.
- **User operations require the default algebra family** (`GrammarKey.UserOperationsChecker`,
  `ConfiguredExploreType.checkAlgebra`), so no other family needs considering.
- **Label syntax.** After a sort prefix, `ContentKind.parse` requires `:`; anything else
  is the error "Prefix user should be followed by ':'". So `user=Name:` is free in all
  three graph roles. `user:Name` is not: in a type graph it declares an attribute called
  `Name`; in a rule it is an operator name if `Name` is one, which every user type name
  is as a constructor, and otherwise an expression, a reference to the node with id
  `Name`; in a host graph it is parsed as a constant.

## 3. Question 1: what can be inferred with no new syntax

### 3.1 Expressions: what is there, and what sets would add

The check of the release line (section 2) is this proposal's first slice with the sets
restricted to those that one class or interface denotes. It rejects
`count(push(x,1))`: "User operation 'count' is not implemented for a value of type
UserContainer, only for UserTypeCounter". It is sound in the same sense: a rejected call
yields `NaU` for every valuation. It applies wherever expressions are parsed, rules and
control arguments, and it stops at variables and fields.

Computing a set of user types per expression instead of one bound would be more
precise in one situation: the result type of an interface operation is declared wide,
every implementor narrows it, and the receiver is known only by its bound. With an
operation `rename` of `UserNamed` that every user type implements with itself as
result, `count(rename(push(x,1),"a"))` has bound `UserNamed` for the argument of
`count` and is accepted, where the set is stack or queue and would reject it. That is
too little to be a slice. The sets are needed in 3.2, where uses are intersected, and
the expression check can be put on them there at no extra cost.

The narrowing step that 3.2 needs, given an operator and a set per argument:

- the feasible receiver types are those `T` in the set of the first argument for which
  every other argument has a type in its set that fits the parameter of `Impl.refine(T)`
  (every position of a variable argument tail has the element type as its parameter);
  for an operation without a receiver there is the one implementation, feasible or not;
- the set of the first argument is cut down to the feasible receiver types, that of
  another argument to the types that fit the parameter for some feasible receiver type,
  and the result to the types that fit the result type for some feasible receiver type.

This forgets which receiver type goes with which argument and result type: after
`sameItems(push(x,1),y)` the sets of `x` and `y` are both stack or queue, not "the same
of the two". That loses precision, not soundness.

### 3.2 Inference per rule

Where: a stage of `RuleCompiler` after `PatternTyper`, over the typed level patterns. It
needs the `OperatorNode`s with their arguments and target, the type edges of attribute
edges (for slice 3), and the level structure. Errors are reported on the aspect elements
through the model map, as the other stages do.

Every `user`-sorted node `n` gets a set `C(n)` of user types, read as: the types `n` can
have in a match of its level in which no operation on that level yields `NaU`.

- Start: the user type of a constant; all user types otherwise (later: the set of the
  declared type).
- An operator node narrows the sets of its arguments and its target as in 3.1. If no
  receiver type is feasible, the operation is an error. Repeat to a fixed point; the
  sets only shrink.
- An empty `C(n)` is an error: no user type of `n` satisfies all operations on it.

A use may narrow a node **only if it sits on the level that binds the node**. An
operation on a universal sub-level is not evaluated when the sub-level has no match, and
one in an embargo does not fail the rule, so neither says anything about the value
outside. A rule with `next(x)` under one `forall` and `count(x)` under another is
correct if `x` is a counter and the first has no match. So:

- a sub-level, and an embargo, takes the sets of its parent as given and narrows only
  the nodes it binds itself;
- an operation there that has no feasible receiver type under those sets is still an
  error, as it is in the expression check regardless of context: the sub-level then
  always writes `NaU`, or the embargo is vacuous.

Soundness: an error means that every match of that level yields `NaU` somewhere.
Nothing is reported for an operation that fails for some types of its argument and not
for others; that is a "may fail", and without declarations nearly every operation on a
variable is one.

Messages, in the wording of the existing check (`describeType` prints a user interface
with its implementors):

- "User operation 'count' is not implemented for a value of type UserTypeStack or
  UserTypeQueue, only for UserTypeCounter", on the operator edge and the argument node.
- "No user type fits all uses of this value: 'next' takes UserContainer (implemented by
  UserTypeStack, UserTypeQueue), 'count' takes UserTypeCounter", on the node and the
  operator edges.

This covers hand-drawn product nodes and variables used more than once, and for rules
subsumes the expression check. It stops at the rule boundary: an attribute read from
the host graph and a rule parameter start as all user types.

It can reject rules that load today and write `NaU`. The expression check of gh #933
set that precedent; see decision 2.

### 3.3 Control programs

Arguments are covered by the expression check. Beyond that, types would have to flow:
out-parameter of a rule, control variable, in-parameter of the next rule, through
recipes and functions. That is feasible as a per-variable union over all assignments,
but not recommended:

- it needs the inferred sets of rule parameters in the rule signatures, which makes the
  signature depend on the rule body;
- through procedures it is an interprocedural fixed point;
- the sets are those of 3.2, valid only for runs without `NaU`, so an error in `r2(s)` may
  really be a mistake in the rule that produced `s`. The message lands far from the cause.

Declared variable types (slice 4) do the same job per call, with the message at the call.

### 3.4 Host graphs and the start graph

Every user value in a host graph is a closed constructor term.
There are no operators and no variables, so there is nothing to infer. What a host
graph could contribute is the set of user types found under each attribute, as the seed
of a whole-grammar analysis: types in the start graph plus types written by any rule.
Not recommended: the start graph is exchangeable (several can be enabled, and the
generator takes another), every rule depends on all others, and a wrong write is
reported at the reads. A declaration in the type graph is the modular form of the same
information.

### 3.5 Summary

| Check | Sound | Stops at |
|---|---|---|
| Expressions, one bound (on the release line) | yes | variables, fields |
| Per rule, sets (3.2) | yes, per level | attributes read, parameters |
| Control flow (3.3) | only for runs without `NaU` | not recommended |
| Whole grammar (3.4) | depends on the start graph | not recommended |

## 4. Question 2: explicit declaration

Feasible. Four places, one representation.

### 4.1 Syntax

Graph labels: `user=Stack:`, the form of `del=q:` and `exists=q:`. The name is the simple
name of a user type or of a user interface (`user=Container:`).

- Rule node: `user=Stack:` for a variable; `user=Stack:push(x,1)` for an expression node,
  which then asserts the type of the outcome.
- Type graph: `user=Stack:stack`.
- Host graph: not allowed; a constant names its user type.
- Operator edges: not allowed; the operator determines the types.

Control: `user<Stack> s`, also in parameters (`out user<Stack> s`). After the keyword
`user` nothing but an identifier can follow today, so `<` there clashes neither with
atomic blocks nor with the comparison operator. `user Stack s` is equally unambiguous
(two tokens of lookahead in a grammar with `k=4`).

Rejected: the bare name as a type (`Stack:` in labels, `Stack s` in control). It reads
best, but a label then parses differently depending on the loaded classes, a missing
class gives "Can't parse prefix" instead of "Unknown user type", a class may be named
like an aspect keyword, and in control a declaration `a.b.C x` and a call `a.b.C(...)`
differ only after an unbounded prefix. Also rejected: `user:Stack`, which is taken
(section 2).

### 4.2 Representation

The declared type is the simple name, a `String`, wherever a model keeps it:

- on the sort aspect of a label. An aspect has one content today, and a sort aspect uses
  it for the field name, constant or expression, so the name needs a second slot;
- on the `TypeEdge` of an attribute declaration, outside its equality. Equal edges with
  different declared types are an error when type graphs are composed, and so is a
  subtype that redeclares an inherited attribute with another type, a narrower one
  included: the attribute is written as well as read;
- in `SortMap`, per variable and per field (`AspectGraph.createSortMap`,
  `TypeGraph.getTypeSortMap`, `SymbolTable.computeSortMap`), so that the expression
  check sees declared variables. The check takes the sort map, which
  `ExprTree.toCallExprs` has at hand. `Variable` and `FieldExpr` stay as they are;
- in `CtrlVar` and `UnitPar`, next to the `CtrlType`.

`UserSignature` resolves a name to the class on demand; an unknown name is "Unknown user
type 'Stak'". For a user type that can go through the constructor operator. For a user
interface it needs a map from simple names; that those are unique among user types and
user interfaces together is checked already (section 2). Names survive a reload, which recompiles the models anyway
(`userOperations` is a reload key). No `Class` enters a compiled rule, a signature or a
hashed collection.

### 4.3 What a declaration means

A declared type `D` stands for the set `S(D)`: one user type, or the implementors of a
user interface. A declared user type is exact, since records are final.

- **As knowledge**: `C(n)` of a declared node, of the target of a declared attribute
  edge and of a declared control variable starts as `S(D)`. Every operation on it is
  then checked against that, in the expression check (where `D` is the bound) and
  in 3.2.
- **As obligation**, where a value enters a declared position: the set of the value has
  to be included in `S(D)`.
  - a host graph value under a declared attribute, checked in `TypeGraph.analyzeHost`:
    "Value UserTypeQueue("q") of 'stack' should have type UserTypeStack";
  - a creator edge of a declared attribute: `C(target) ⊆ S(D)`. "Value of type
    UserTypeQueue assigned to 'stack', which is declared as UserTypeStack", or, if the
    set is larger, "The type of the value assigned to 'stack' is not known to be
    UserTypeStack; declare the node as user=UserTypeStack:";
  - a node declared on an expression or operator target: likewise;
  - a control argument for a declared parameter. `UnitPar.compatibleWith` compares types
    by equality today; with declared types it has to follow the direction of the flow:
    for an input parameter the type of the argument has to fit that of the parameter
    (`S(argument) ⊆ S(parameter)`), for an output parameter that of the parameter has to
    fit the variable. The existing message gets the names, "Rule push(user<Stack>,int)
    not applicable for arguments (user<Queue>,int)". The type of a rule parameter is the
    declared type of its node, never an inferred one, so that the signature does not
    depend on the body. An undeclared parameter takes any user value, as now; an
    undeclared variable passed to a declared parameter is an error under strict
    declarations.

Inclusion is what subtyping asks of a strict declaration: a value known to be a stack
can go into a position declared as `Container`, a value known to be a container cannot
go into one declared as `Stack`. For that last case there is no cast and none is
proposed: the rule has to declare the node it reads from as a stack.

Strictness is what makes the second group worth having. If an unknown value were
admitted into a declared position, a declared attribute could hold another type and the
knowledge derived from it would be a guess. With it, the type of a declared attribute
is an invariant: the start graph satisfies it and every rule preserves it. This is how
sorts are guaranteed today, and it needs no run-time check.

Not enforced at run time, then. The exceptions are error values: an operation that
throws writes `NaU` into a declared attribute. That is so for every sort, and an error
argument makes every operation yield the error before its implementation is invoked
(`Operation.apply`).

### 4.4 Grammar version and existing grammars

Existing grammars declare nothing and behave as now, apart from the new errors of 3.2.
A grammar that uses the new syntax should get version 3.13: the precedents are 3.11 for
the `halt` keyword and 3.12 for `mult=`. Its effect is small, because
`Version.compareGrammarVersion` compares the major digit only: an older build opens such
a grammar without a warning, reports the new labels as "Prefix user should be followed
by ':'" and the control declarations as syntax errors, and stamps its own version on
the next edit. No `repairVersion` step is needed, since nothing changes meaning.

### 4.5 User interfaces

They are what makes a declaration more than a tag. Without them a declared type was
exact and every operation on a declared value had one implementation. With them:

- a declaration `user=Container:` is useful where a rule works on stacks and queues
  alike: it admits `push` and `next` and rules out `count`, and it is the weakest
  declaration under which the rule is free of "may fail" operations;
- a value declared by an interface keeps its bound through an operation whose result
  type is the interface or its type parameter (`push`), so chains of such operations
  stay declared without naming a user type;
- a type graph can declare an attribute as `Container` and have subtypes of the owner
  node differ in what they store only by convention; a narrower redeclaration in a
  node subtype is not allowed (4.2).

Not proposed: a declaration by several interfaces at once (a value that is both `A` and
`B`). The sets handle it, the syntax does not; a Java interface that extends both does.

### 4.6 Display

- A variable node shows "x : **user**" (`LabelValue.getDataLine`, from a map per sort).
  With a declared type it shows "x : **Stack**".
- A type graph attribute shows "stack : **user**" (`AspectEdge.toLine`), then
  "stack : **Stack**".
- The type tree skips sort nodes; nothing changes there.
- Syntax help for sort prefixes is written out in `AspectKind.computeHelp` under `BOOL`;
  `USER` has none. The new form needs an entry.

`LabelValue` is in `gui/look`, so slices 2 and 3 fall under the GUI test gate and the
yFiles backend gate.

### 4.7 Performance and determinism

Everything runs while models are compiled. `MatchCollector.isCompatible`,
`UserOperation.invoke`, `ValueNode` and the search items are untouched, and no state or
event grows. The inference visits each operator node a few times per rule.

Sets of user types must be kept and printed in the order in which `UserSignature` lists
the user types (`getUserTypes`, a list), never in a `HashSet` of classes:
`Class.hashCode` is identity-based, which would reorder error messages from run to run.
The sets do not outlive compilation.

## 5. Slices

Each leaves the tool consistent and can be released on its own; all are cut from the
release line.

1. **Rule inference.** `UserSignature.getUserClasses` and the narrowing step of 3.1,
   written over the profiles of an operator (section 8.3); `getUserClass` and `checkCall`
   are put on sets in this slice, not left on one bound; a new stage
   in `grammar/model`; fixtures with hand-drawn product nodes, a variable with
   conflicting uses, and the quantifier and embargo cases of 3.2. A new `junit/rules`
   grammar needs a `RuleCompilationTest` golden.
2. **Declared rule nodes.** Label syntax and the second slot on the sort aspect; the
   name-to-class map in `UserSignature`; the type in
   `SortMap`, as the bound of a variable in the expression check; initial sets and the
   assertion in the stage of slice 1; display; help; grammar version 3.13.
3. **Declared attributes.** `TypeEdge` type, composition and inheritance conflicts,
   `analyzeHost`, the write obligation, the field entries of the sort map, display.
4. **Declared control variables.** `var_type` in `Ctrl.g` and `CtrlChecker.g`,
   `CtrlTree.getCtrlType`, `CtrlVar`, `UnitPar`, the directed `compatibleWith`,
   `SymbolTable`.
5. Web manual, batched with the other website updates.

Slices 3 and 4 are independent of each other; both need 2. Slice 1 can be dropped
without affecting 2 to 4 if declarations are thought sufficient: the expression check
then works with the declared bound of a variable, product nodes drawn by hand stay
unchecked, and the write obligation of slice 3 has to be defined on bounds instead of
sets, which is the same thing less precisely.

## 6. Decisions for Arend

**Taken on 2026-11-24.** 1: all four slices. 2 to 7: as recommended, so inferred
failures are errors, declarations are strict, the label syntax is `user=Stack:`, the
control syntax is `user<Stack> s`, the grammar version becomes 3.13 with the first
syntax slice, and the display shows the type name in place of `user`. Asked for in
addition: that the slices keep overloading of user operations possible (section 8).
The list below is kept for the alternatives.

**Taken on 2026-11-25**, on a point that slice 2 raised (section 9): "statically known
to fit" in decision 3 means known from declarations, constants and the outcomes of
operations, not inferred from the uses of a value. Counting guarded uses as knowledge
is a later option (section 10). And on a consequence that slice 3 made visible: a
rule node with a declared type is read from an attribute only if the attribute is
declared with a type that fits, so a grammar without type graph cannot declare such
a node.

**Taken on 2026-11-30 and 2026-12-04**, during the review. The declared type of a
control variable stays out of `CtrlVar`, as slice 4 built it (section 9). And decision
7 is reversed: a declared user type is shown as `user<Stack>`, the sort in bold and
the name not, in every view of a graph and in the label tree. The bare name in bold
looked like the name of a node type in a type graph; `user<Stack>` is what control
programs and rule signatures have, and keeps the sort in sight. Section 4.6 and the
display items of slices 2 and 3 in section 9 describe the form that was replaced.

1. **Go-ahead and extent.** All four slices, or inference only (1), or declarations
   only (2 to 4), or stop after declarations in rules and type graphs (no control).
2. **Severity of the inferred errors** (slice 1). They can reject rules that load today
   and write `NaU`. Recommended: errors, as the expression check gives since gh #933.
   Alternative: warnings.
3. **Strict or lenient declarations.** Recommended: strict (4.3). Lenient would reject
   only a value known not to fit; no forced annotations, but a declared type is then an
   assumption and the checks built on it can be wrong.
4. **Label syntax**: `user=Stack:` (recommended) or another form.
5. **Control syntax**: `user<Stack> s` (recommended) or `user Stack s`.
6. **Grammar version 3.13** with the first syntax slice, or stay on 3.12.
7. **Display**: the type name in place of `user` (recommended), or both.
8. **Unique simple names of user interfaces**: taken on 2026-11-16, required from
   release 7.8.0 on, the release that introduces user interfaces, so that it cannot
   break a grammar that loaded before.

## 7. Not verified

Nothing was compiled or run for this note.

- The facts on user interfaces, the implementations and the expression check in
  section 2 are those of the code of gh #933 as merged into `release-7`; the names of
  the methods cited were checked against it for this revision.
- The other facts of section 2 are as they were collected for the first version, on
  `release-7` before gh #933, and were not reread. gh #933 did not touch the files
  concerned, except `ExprTree.toCallExprs`, where it added the call of the check.
- That `user=Name:` produces the quoted error, and what `user:Name` does on a rule node,
  are read from `ContentKind.parse`, `Aspect.isForNode` and `AspectEdge.set`.
- That the stage of slice 1 can report on aspect elements from where it sits is taken
  from the class comment of `RuleCompiler` and the way `PatternBuilder` reports.
- The lookahead claims for `Ctrl.g` were not tried in ANTLR.
- The control, type graph, grammar version and display facts were collected by
  sub-agents with file and line references. Of those, `var_type` in `Ctrl.g`,
  `UnitPar.compatibleWith`, `Version.compareGrammarVersion` and the attribute edge in
  `TypeModel.processModelEdge` were reread; `CtrlHelper`, `SymbolTable`, `TypeGraph`,
  `TypeFactory`, `SystemStore` and `LabelValue` were not.
- The narrowing step of 3.1 and the directed compatibility of control arguments in 4.3
  are reasoning; no code was written to try them.

## 8. Later: overloading of user operations

Asked by Arend on 2026-11-24: can operation names be overloaded beyond what user
interfaces allow, once the inference is in place, and which choices in slices 1 to 4
keep that possible. Advice only; the work itself comes after slice 4. What gh #944 and
gh #942 changed for it is in a comment of 2026-12-13 on gh #940, the open issue that
this would answer.

### 8.1 What there is

- A user operator is identified by the sort `user` and its name (`Operator.equals`,
  `hashCode`); `UserSignature.implementations` maps it to one `Impl`. A second
  operation of the same name is "Duplicate user operation" (`addOperator`), or "has the
  name of operation ... but does not implement it" (`implementsInterfaceOp`).
- The one exception is a user interface: one `Impl`, the interface method, and Java
  selects the method of the user type of the first argument (`UserOperation.invoke`).
- gh #933 first let user types share a name freely, with dispatch on the first
  argument by hand (its slices 1 and 2). That was withdrawn for lack of discipline:
  nothing said which calls were meaningful.

### 8.2 Three kinds of overloading

| Kind | Example | Told apart by | Needs |
|---|---|---|---|
| A. Same sorts, other user types | `size(Stack)`, `size(Queue)`; `add(Poly,Poly)`, `add(Matrix,Matrix)` | the types of the `user` arguments | the inference of slice 1 |
| B. Other sorts or arity | `scale(Poly,int)`, `scale(Poly,real)`; `top(s)`, `top(s,n)` | sorts, as for `int:add` and `real:add` | a wider operator identity |
| C. Result only | `parse(string)` yielding a stack or a queue | the expected type | not proposed |

**Kind A is what the inference makes sound, and it fits what is there.** The model:

- one operator per name, as now, with a list of implementations in place of one;
- the implementations have the same sorts and are **pairwise disjoint**: no tuple of
  loaded user types fits two of them. This is checked when the classes are loaded, with
  the test that `isCompatible` already is. No "most specific wins";
- the implementation applied is the one that fits the user types of the argument
  values; if none does, the outcome is the error value, as for a wrong receiver now;
- the inference and the declarations supply the discipline that was missing in
  gh #933: a call that no implementation can take is an error, and under strict
  declarations what a call yields is known wherever it matters.

A user interface is then the special case in which the implementations are the
methods of the implementors and Java does the selecting.

Disjointness is what keeps a choice open that would otherwise have to be made now.
Selecting by the values (dispatch) and selecting by the inferred types (resolution
during compilation) can only differ when two implementations fit the same value. With
disjoint ones they agree wherever the second succeeds, so resolution is an
optimisation of dispatch and not another semantics. Overlapping implementations
(`f(Container)` next to `f(Stack)`) would force the choice, and would make the meaning
of a call depend on how much the rule declares.

**Kind B does not depend on the inference** and is not helped by it: sorts are known
without it. It needs the parameter sorts in the identity of `Operator`, which reaches
`Operator.getOp(Sort,String)`, the operator edges of product nodes drawn by hand
(`user:scale` no longer names one operator) and the compiled `OperatorNode`. Arity
overloading also meets the variable argument tails of gh #931: `f(p,1,2)` as a tail
call or as the three-parameter `f`. A separate issue if wanted; nothing in slices 1 to
4 stands in its way or prepares it.

### 8.3 Choices for slices 1 to 4

1. **Narrowing over profiles.** Section 3.1 states the narrowing step in terms of the
   feasible receiver types of the one implementation. Write it instead over a list of
   *profiles* per operator: a profile is a set of user types per `user`-sorted argument
   position and one for the result. Today the list has one profile per user type in
   `S(receiver)`, from `Impl.refine`, or a single one for an operation without receiver.
   A profile is feasible if every argument set meets its set for that position; an
   argument is cut down to the union over the feasible profiles, and so is the result;
   no feasible profile is the error. This gives the same sets as 3.1 and no position
   has a special role. Overloading then adds profiles and changes nothing else in the
   stage.
2. **Sets in the expression check, in slice 1.** The result of an overloaded call has
   no single bound: a stack or a counter has no common class. `getUserClass` yields one
   class, so it cannot stay; section 3.1 left this optional.
3. **A declared type is resolved to its set `S(D)` at once**, and the checks work on
   sets only, never on "the declared class". A union of types then needs syntax alone,
   should it be wanted (see 8.4).
4. **One access point.** Slices 1 to 4 obtain profiles from `UserSignature` and do not
   read the map of implementations, so that it can become a map to lists.
5. **Messages name the types accepted**, as "only for UserTypeCounter" does, not "the
   implementation".
6. Left alone: the identity of `Operator`, the map of implementations, the duplicate
   errors, `UserOperation.invoke`. These change with the overloading itself.

The cost of 1 to 5 within slice 1 is small: the profile list is what the receiver
loop of 3.1 computes anyway, under another name.

### 8.4 Limits

- **A set of types has no name.** A rule that handles stacks and queues alike through
  an overloaded `size` cannot declare its node, since a declaration names one user type
  or user interface. Overloading serves call sites where the type is known or inferred;
  a value that is meant to be of several types still wants a user interface.
- **Results are unions.** The result set of a call with an undetermined argument is the
  union over the feasible implementations, and under strict declarations such a result
  cannot be written to a declared attribute until the argument is declared.
- **Selection at run time** costs a lookup by the classes of the arguments for an
  operator with several implementations; one with a single implementation runs as now.
  The lookup must not iterate over a collection keyed by `Class`.
- Not examined: generated accessors of equally named sequence-valued fields, which
  gh #933 routed through a user interface, and indeterminate operations.

## 9. Slice record

### Slice 1, rule inference (branch `user-type-inference`, 2026-11-24)

What was built, where it differs from sections 3 and 5:

- **`UserSignature`**: `TypeSet` (a set of loaded user types, kept as positions in the
  list of user types, with the class it was made from as an optional label for
  messages), `Profile`, `getProfiles(op, argCount)`, `checkTypes(op, args, target)` and
  `getTypeSet(expr)`. `getUserClass` and `isCompatible` are gone; `checkCall` runs on
  `checkTypes`. The messages of gh #933 are unchanged, since a set that equals what a
  class stands for is named after that class.
- **`UserTypeChecker`**, a stage of `RuleCompiler` between the typing and
  `ConditionAssembler`. A scope per level and per embargo; a node is narrowed in the
  scope that binds it and only read further in.
- **"No user type fits all uses" does not arise from an empty set.** Narrowing keeps a
  set non-empty, as it meets the set with profiles that were feasible for it. The
  conflict shows up at the next operation, which finds no feasible profile; it is
  reported under that heading if the faulty node is bound in the scope, was narrowed
  before, and has nothing in common with what the operation takes there. Otherwise the
  message is that of the operation.
- **The target is a position like the arguments**, checked last. An operation whose
  result cannot be what its target is known to be is an error: "User operation 'push'
  yields a value of type ..., but its target has type ...". Such a rule does not write
  an error value, it never matches on that level; it is reported all the same.
- **Operation nodes are not in the model maps**, so an error names the operator edge of
  the normalised graph as well (`RuleCompiler.getOperatorEdge`), which is pulled back
  to the source graph.
- **An operation of a user interface that no loaded user type implements** has no
  profiles, so every call of it is an error now, also on a variable; before, only a
  call on an argument of known class was. No fixture has such an interface; untested.
- Not done: profiles are recomputed at every check, with the reflection of
  `Impl.refine` per user type. That is model compilation and label parsing only; a
  cache per operator, cleared with the user classes, is the remedy if it shows.
- Tests: `UserCallCheckTest` (sets and profiles), `UserTypeInferenceTest` (the cases of
  3.2, on rules built in the test over the grammar `junit/rules/userOps`; no new
  fixture grammar, so no golden).

### Slice 2, declared rule nodes (branch `sequence-sorts`, 2026-11-24)

On top of slice 1 (64e97c3f8). What was built, where it differs from sections 4 and 5:

- **Label and slot.** `user=Name:` is parsed in `AspectKind.parseAspect`, for the `user`
  prefix only; the name has to be a Java identifier and is not looked up there. It is
  kept on the `Aspect` (`getUserType`), in its equality and its printed form, and on
  the `AspectNode`. `Aspect.isForNode` and `isForEdge` admit it on rule nodes only: an
  operator edge, a role prefix, a host graph and, until slice 3, a type graph give
  "Aspect ... not allowed in ...". A second sort label on a node that has a
  declaration is "Duplicate aspects", as two contents are.
- **Sort map.** `SortMap.setUserType` and `getUserType`, filled by
  `AspectGraph.createSortMap` for the nodes with an identifier. `UserSignature.getTypeSet`
  and `checkCall` take the sort map, so a declared variable has its set in the
  expression check, in node expressions and in `let:` and `test:` edges. Fields have no
  entry yet (slice 3).
- **Names.** `UserSignature.getDeclaredSet(name)`, from a map of the simple names of
  the loaded user types and user interfaces, the interfaces found through `implements`
  included. An unknown name is reported by the stage, "Unknown user type 'Stak'", also
  when no user classes are loaded, so the stage no longer returns at once in that case.
- **What "known to fit" means: not the inferred sets.** Section 4.3 puts the obligation
  as `C(value) ⊆ S(D)`, with the sets of 3.2. Those hold for matches in which no
  operation yields `NaU`, and that is not enough for a strict declaration. With `x`
  read from an undeclared attribute, `sameItems(x, UserTypeStack("s"))` on the level
  infers that `x` is a stack; a node `user=UserTypeStack:push(x,1)` would then pass,
  and for a queue `x` the rule matches, `sameItems` yields `NaB`, and the declared
  node holds a queue. So the stage has a second notion, `getKnown`: the declared type
  of a node, the type of its constant, or what the operations that yield it are known
  to yield from what is known of their arguments (`getYield`); all user types
  otherwise. Uses do not narrow it. Obligations are checked against that. It is
  stricter than the note: a value has to be declared, or built from declared values
  and constants, before it can enter a declared node. **Decided on 2026-11-25: it
  stays strict.** Slices 3 and 4 check their obligations (creator edges of declared
  attributes, host graph values, control arguments) against what is known as well.
  Section 10 has the widening that can follow.
- **A declaration is knowledge on a node without expression**: its set starts as
  `S(D)`. What the node is bound by is checked only where this slice can see it: every
  operation that yields the node on the level that binds it has to be known to yield
  `S(D)` (`checkYields`); an operation further in, on a sub-level or in an embargo, only
  tests the value. A declared node read from the host graph is taken on trust until
  slice 3 types the attribute, and then needs `S(attribute) ⊆ S(D)`; a declared
  parameter node until slice 4.
- **A declaration is an assertion on an expression node.** Normalisation moves the
  value of an expression node into another node, which for a variable or a field is
  one the rule has anyway; the declaration cannot go there without turning into
  knowledge about that node. `NormalAspectGraph.getUserTypeAssertions` carries it
  instead, and the stage checks that the node is known to be of the declared type. A
  call, a constant, a variable and a field are treated alike.
- **Messages.** "The value has type UserTypeQueue, but is declared as UserTypeStack";
  "The value is not known to be of type UserTypeStack, as declared: it can be
  UserContainer" (or "any user type"); for an operation drawn by hand, "User operation
  'push' yields a value that is not known to be of type UserTypeStack, as declared for
  its target: it can be UserContainer". An outcome that cannot be the declared type at
  all is the error of slice 1 ("... but its target has type UserTypeStack"). An
  operation on a declared node has the messages of gh #933 with the declared name.
- **Display.** `LabelValue.getDataLine` shows the declared name in place of `user`;
  an expression node without identifier, which shows its expression only, gets
  " : Name" after it. No unit test covers this and it was not looked at in a window.
- **Help.** An entry under `USER` in `AspectKind.computeHelp`, for rule nodes.
- **Grammar version 3.13** in `Version`. Its comment names release 8.1.0, which
  assumes decision 2 of the plan.
- Not done: a `CHANGES` entry (none for slice 1 either; there is no section for the
  next release yet); the web manual; a declared type that is a user interface without
  implementing user type, which makes every operation on the node an error without
  saying why.
- Tests: `UserTypeDeclarationTest` (labels, names, declared variables, expression nodes,
  targets drawn by hand, and that uses are not knowledge), on rules built in the test
  over `junit/rules/userOps`; no new fixture grammar, so no golden.
- Gates (2026-11-25): suite with slow tests 1041 run, 0 failures, 2 skips (`GrammarsTest`,
  worktree); null check clean on the twelve files, 13 warnings overall as before; yFiles
  backend 74 run, 6 Robot skips; GUI tests 23 run in 8 classes.

### Slice 3, declared attributes (branch `sequence-sorts`, 2026-11-25)

On top of slice 2 (38db90f2d). What was built, where it differs from sections 4 and 5:

- **Label.** `user=Name:field` in a type graph: `Aspect.isForEdge` admits a declared
  type on an edge of a type graph that names a field. Without field it is refused, as
  it still is on an edge of a rule or host graph.
- **Type edge.** `TypeEdge.getUserType`, set in `TypeModel.processModelEdge` and
  outside the identity of the edge, like the multiplicities. An unknown name is
  "Unknown user type 'Stak'" on the type graph. The store sets the user classes when it
  loads the grammar properties, before any model is computed, so the names can be
  resolved there.
- **One declaration per attribute.** Twice on one node type with and without user
  type, or with two types, is an error of the type graph; so is the same over the
  type graphs of a grammar (`TypeGraph.add`, which until now overwrote what an equal
  edge had). The same declaration twice is accepted, as before.
- **Inheritance needed nothing.** The attribute edge of a type graph is never
  abstract, and a subtype that declares an attribute of its supertype again is
  "Potential type confusion" already (`TypeGraph.test`), whatever the declared types.
  So is one attribute name inherited from two supertypes. The narrower redeclaration
  that 4.2 rules out cannot be written. This is read from the code, not tried.
- **Host graphs.** `TypeGraph.analyzeHost` tests the value under a declared
  attribute: "Value UserTypeQueue("y") of 's' should have type UserTypeStack". It
  tests the class of the value, so it holds for any algebra value that is of a loaded
  user type and skips an error value.
- **Sort map.** `TypeGraph.getTypeSortMap` carries the declared types of the fields,
  `AspectGraph` copies them to the entries `n.f`, `.f` and `self.f`, and
  `UserSignature.getTypeSet` looks a `FieldExpr` up. So `count(a.s)` and
  `test:count(s) > 0` are checked against the declaration of `s` where they are parsed.
- **Reading.** An attribute edge that ends in a user-sorted node, in the graph that
  binds the node, is a source of its value (`UserTypeChecker.addReads`). The declared
  type of the attribute is known of the value and is what the inferred set starts
  from; a node read from two attributes has what both say, and none at all is the
  error "No user type fits all uses of this value: the value of 'c' is declared as
  UserContainer, the value of 'k' is declared as UserTypeCounter". An attribute edge
  on a sub-level or in an embargo to a node bound further out says nothing.
- **Reading into a declared node is an obligation, as slice 2 announced.** The
  declared type of the attribute has to lie within that of the node: "The value of 'c'
  is declared as UserContainer, but is read into a node declared as UserTypeStack",
  "The value of 'u' has no declared user type, but is read into a node declared as
  UserTypeStack". Every attribute the node is read from is held to this, as every
  operation that yields it is; the weaker rule, that one known source suffices, would
  be sound and is a widening for later, like section 10. **Consequence: in a grammar
  without type graph a declaration on a node that is read from the host graph is an
  error**, since nothing can declare the attribute. Declarations there are left for
  values built from constants and operations. **Decided on 2026-11-25: it stays
  that way.**
- **Writing.** A creator edge of a declared attribute needs its target to be known
  to be of the declared type (`checkWrites`, over the edges of the right hand side
  that are not in the left hand side, per level): "Value of type UserTypeQueue assigned
  to 's', which is declared as UserTypeStack", "The value assigned to 's' is not known
  to be of type UserTypeStack, as declared: it can be UserContainer". A `let:` is the
  same after normalisation. The second message does not suggest a declaration, as 4.3
  had it: what helps depends on where the value comes from.
- **Display.** `AspectEdge.toLine` shows "s : **UserTypeStack**" for the attribute
  in a type graph, and the declared name of the target for an attribute edge of a
  rule that is shown on its node. No unit test, and not looked at in a window.
- **Help.** An entry for the attribute form in type graphs; `USER` is added to the
  node help of type graphs for it, where the attribute forms of the other sorts are.
- Still on trust: a declared node that is a rule parameter (slice 4). Not done:
  `CHANGES`, the web manual, Ecore export and import of a declared attribute (a `user`
  attribute as such was not looked at either).
- Tests: `UserTypeAttributeTest` (type graph, its errors, host graphs, reading, reading
  into declared nodes, writing). `UserTypeFixture` builds a grammar with a type graph
  in a temporary directory; `UserTypeDeclarationTest` of slice 2 moved onto it, since
  its declared nodes are read from attributes, which now have to be declared.
- Gates (2026-11-25): suite with slow tests 1047 run, 0 failures, 2 skips (`GrammarsTest`,
  worktree); null check 13 warnings overall as before, after one in the new test was
  removed; yFiles backend 74 run, 6 Robot skips. The GUI tests were not run: the slice
  touches nothing under `gui/`, though `AspectEdge.toLine` feeds the display. After the
  gates only a `throws` clause of the test and the comment of the grammar version
  changed; the four user typing test classes and the null check of those two files
  were run again.

### Slice 4, declared control variables (branch `sequence-sorts`, 2026-11-25)

On top of slice 3 (4a4d7e85c). What was built, where it differs from sections 4 and 5:

- **Syntax.** `user<Name>` wherever `var_type` stands: variable declarations, with or
  without assignment, and the parameters of functions and recipes, `out` included. The
  tree is `^(USER ID)`; `CtrlTree.getUserType` reads the name. ANTLR accepts it with
  `k=4` as it stood; the one warning of `Ctrl.g` (the operator decision of `in_arg`) is
  there without the change as well. The name is an `ID` of the control lexer; one
  that equals a keyword of the control language is written in backquotes.
- **Names that control cannot write.** An `ID` starts with a letter. On Arend's
  request (2026-11-25) a user type or user interface whose simple name starts with
  anything else, such as `_` or `$`, is an error of the user classes: "The simple name
  of user type '...' does not start with a letter" (`UserSignature.checkTypeNames`).
  So is one with a currency symbol anywhere in its simple name, `$` being the one
  that matters: "... contains the currency symbol '$'". Unlike the unique names of
  decision 8 both can reject user classes that loaded before. Left as it is: a name
  with a letter outside `a` to `z` and `A` to `Z` is accepted as a class and can be
  written in a label, but not in a control program.
- **The declared type is not in `CtrlVar`**, against 4.2. `Template.getExprVars` makes
  the variables of an expression argument anew from their names and sorts, and finds
  them by equality: a declared type in the identity of a variable would cut it off from
  its uses in expressions, and outside the identity it would be a record component that
  `equals` ignores. Nothing after the check needs it either. It is kept where the check
  reads it: per variable in `SymbolTable`, and per parameter in `UnitPar`.
- **`UnitPar`** has `getUserType` and `getTypeName` (`user<UserTypeStack>`), in its
  equality, hash code and string. `Signature.toString` prints the type name, so the
  rule and recipe trees of the simulator show it too.
- **Rule parameters.** The declared type of the parameter node, taken in
  `SignatureExtractor`; for a parameter on a declared expression node, the declaration
  that normalisation turned into an assertion on the node that holds the value. Never
  an inferred type, as 4.3 has it: a parameter node without declaration is `user`,
  whatever the rule knows of it.
- **The check is in `CtrlHelper.fits`, not in `UnitPar.compatibleWith`.** What is
  known of an expression argument depends on the declared types of the control
  variables in it, which the symbol table has and the argument has not. `compatibleWith`
  still decides sort and direction; `fits` adds the user types, in the direction of
  the flow: an input argument has to be known to lie within the types of the parameter,
  and the types of the parameter within those of the variable that takes its output.
  The direction is that of the argument, so a bidirectional parameter is held to the
  one that the call uses. No declaration stands for all user types, a wildcard is not
  checked, and a declared type of an unknown name is not checked beyond "Unknown user
  type 'Stak'" where it is declared. `CtrlArg.Var.compatibleWith`, which the plan
  names, has no caller and was left as it is.
- **Expression arguments.** The symbol table puts the declared types into its sort
  map, so an operation on a declared variable is checked where the argument is parsed
  (`count(s)` on a stack is the error of gh #933), and what the argument is known to
  be is `UserSignature.getTypeSet` over that map: constants, operation outcomes and
  declared variables, which is the known set of slice 2 for control.
- **What this closes.** A declared input parameter node was taken on trust; its
  value now comes from an argument that is known to fit. A declared node that is an
  output or bidirectional parameter gets its value in the rule, from attributes and
  operations, which slices 2 and 3 hold to the declaration; a rule in which nothing
  binds it is "Undetermined variable node" already, unless the algebra family is
  symbolic (read from `Condition.checkResolution`, not tried). An `ask` parameter
  cannot be of sort `user`. A control variable gets its values from output arguments
  and, as a parameter, from input arguments only, so a declared variable holds
  nothing but its type, error values apart.
- **Still strict in the way of slice 3.** A declared input parameter node with an
  attribute edge needs the attribute declared, although the value comes from the call
  and the edge only tests it.
- **Messages.** Those that were there, with the names: "Rule r(user<UserTypeStack>)
  not applicable for arguments (user<UserTypeQueue>)", "(user)" for an undeclared
  variable, and for an expression what is known of it, "(user<UserContainer>)". The
  assignment form has "Outcome of rule r() not assignable to variables
  user<UserTypeQueue>", which names the types of the variables and, as before, not
  those of the outcome.
- **Help.** A second entry under `var_type` in `Ctrl.g`, from which the syntax help of
  the control editor is made.
- Not done: `CHANGES`, the web manual; `UnitPar.parse`, used by a test only, does not
  read `user<Name>`; the variables that a group call makes for stored output
  parameters have no declared type, which nothing can observe.
- Seen on the way, not touched: `SymbolTable.getType` runs from the innermost scope
  outwards without stopping, so a variable declared again in an inner block has the
  type of the outer declaration there. `getUserType` follows it, to stay consistent.
  Read from the code, not tried.
- Tests: `UserTypeControlTest` (syntax, unknown names, rule input and output
  parameters, expression arguments, a parameter on a declared expression node,
  bidirectional parameters, functions and recipes, an exploration with a declared
  variable in an expression argument, `UnitPar`). `UserTypeFixture` takes the grammar
  model of the store now, which sees rules and control programs added later, and has
  helpers for those.
- Gates (2026-11-25, run by a sub-agent; the test counts reread from the surefire
  reports): suite with slow tests 1057 run, 0 failures, 2 skips (`GrammarsTest`,
  worktree); null check clean on the eight files, 13 warnings overall as before.
  Run again after the name checks, with `UserSignatureTest.testTypeNameCharErrors`
  and its three fixture classes: suite 1058 run, 0 failures, 2 skips; whole-project
  null check 13 warnings, as before.
  Not run: the GUI tests and the yFiles backend, as nothing under `gui/` or in the
  view layer is touched; the rule and recipe trees do show the new type names, which
  no test covers and which was not looked at in a window.

### After the slices: the display of a declared type (branch `user-type-display`, 2026-12-04)

Stacked on `sequence-sorts`, from the review.

- **One place for the form.** `Sort.toLine(userType)` gives the line by which the type
  of a value is shown. `AspectEdge.toLine` (attributes in type graphs, attribute edges
  of rules shown on their node), `LabelValue.getDataLine` (variable and expression
  nodes) and `TypeTree.getText` (the label tree) take it from there; the first two
  built the same thing each for itself.
- **The label tree** showed a declared attribute as "s: user": it took the type from
  the target node of the type edge, which is the one sort node for every user-sorted
  attribute. It now reads the declared type of the edge.
- **The form is `user<Stack>`**, by the decision of 2026-12-04 (section 6): the sort in
  bold, the name of the user type after it in angle brackets, not in bold. Looked at
  in images of the sample grammar, for a type graph and a rule; not in the simulator.
- Tests: `UserTypeDisplayTest` (the form, and the label tree of the fixture's type
  graph).

## 10. Later: guarded uses as knowledge

An option, not planned. Recorded on 2026-11-25 with the decision that obligations are
checked against what is known of a value (section 9, slice 2).

**What it would add.** A use narrows what is *known* of a value if the operation
cannot have yielded the error value in a match. Then the narrowing is sound without
the assumption that the inferred sets of 3.2 rest on. An operation is guarded in that
sense if its outcome is constrained to a proper value:

- the predicate of a `test:` edge, whose outcome has to be `true`;
- an operation whose target has a constant, or is the argument of a guarded operation
  that passes the error value on, as every operation does (`Operation.apply`);
- possibly an operation whose target is also bound by an attribute edge that is
  read, once it is certain that no attribute holds an error value. It is not certain
  today: a rule can write `NaU`.

With `test:sameItems(x, UserTypeStack("s"))` on its level, `x` would be known to be a
stack and `user=UserTypeStack:push(x,1)` would pass without a declaration on `x`. With
the outcome of `sameItems` in a node of its own, unconstrained, it would not: the rule
matches for a queue and the outcome is `NaB`.

**Why it can wait.** It only widens. What is known becomes more, the sets get
smaller, and an obligation that holds now still holds: no grammar that loads under the
strict check stops loading. The other direction, from inferred sets to a stricter
check, would have rejected rules that loaded before. No syntax and no grammar version
are involved; it is a change in `UserTypeChecker.getKnown`.

**What needs care.**

- Levels. A guard holds for the matches of the level it sits on. On a universal
  sub-level it says nothing when the sub-level has no match, and in an embargo it holds
  only for the matches that the embargo forbids. So it narrows what is known in its own
  scope and further in, never further out: the rule that slice 1 has for uses.
- A guard on one level and the obligation on another: a value bound further out and
  guarded on a sub-level is known to be narrower only there.
- The fixed point. Known sets would no longer follow the operations in one direction
  only, so `getKnown` becomes an iteration like the one for the inferred sets, kept
  apart from it.
- Messages. "It can be ..." should then say what would make the value known: a
  declaration, or a test.

As a slice it comes after slice 4, when the obligations of all four places exist and
can be tried against rules that feel the strictness.

**State on 2026-12-13**, after gh #944 and gh #942 reached master; from reading the
code, nothing built.

- Still an option, and as described: `UserTypeChecker.getKnown` takes what is known
  of a value from its constant, its declared type, the declared types of the
  attributes it is read from and the outcomes of the operations that yield it; a use
  does not count. The condition in the last sentence above is met, since the
  obligations of all four places exist. No rule is known that feels the strictness,
  so nothing asks for the slice yet.
- It still only widens, so it can come after release 8.1.0 without a compatibility
  cost, a grammar version or syntax.
- The premise holds for every argument and not only for the receiver: at run time an
  argument that is not of the class of its parameter makes the call yield the error
  value (`checkReceiver` in `AlgebraFamily` for the first argument, the reflective
  invocation for the others; `Operation.apply` turns either failure into the error
  value). A guarded operation therefore tells of all its `user` arguments.
- The attribute case stays out: a rule can still write `NaU`, so a value that is
  read from an attribute may be the error value.
- New with the sequences of gh #942: a guard has to say what it tells of the
  elements of a `userseq`, which is the set that `getKnown` holds for such a node.
  A guarded operation with a parameter `UserSeq<Stack>` tells that every element is
  a stack, since a sequence with another element makes the call yield the error
  value (`toUserSeq`); that case fits the option as it stands. A guarded use of
  `at(xs, i)` tells of the one element at that position and nothing of the set, so
  it narrows the outcome of the `at` and not `xs`. An empty sequence passes every
  guard, which is consistent with a set of element types that may be empty.
- Under the point and term algebra families no user operation is invoked and no
  call yields the error value for a wrong type, so there a guard holds trivially.
  The check does not depend on the family, and under those families there are no
  records whose class could be wrong; not thought through further.


## 11. Later: a test on the user type of a value

An option, not planned. Arend, 2026-12-14, in the discussion of fields under gh #951.

**Where it comes from.** A field is written `v.x` only where that is certain without
looking at what is loaded: `x` is a component of the one user type that has an `x`, or
an operation of a user interface that is declared a field, which is a contract
(`@UserOperation(field = true)`: every implementing user type stores the value). An
operation of a user interface without the contract is written `v.x()`, also on a
value that is known to be of a user type that stores it. With the overloading of
section 8.2 (kind A) the same would hold for an `x` that unrelated user types share:
a receiver that is not typed narrowly enough gets `v.x()` only. Arend accepts that,
provided a rule can then say what the type of the value is, at run time.

**The thought.** A way to write, in a rule, that a value is of a given user type,
with the meaning that the rule does not match if the value is of another. Candidates
he named: `(MyUserType) x`, in the manner of a cast, or `user<MyUserType>:x`, closer
to what there is.

**Tracked as gh #966**, with the assessment below. Nothing is built or decided.

**Second round, same day.** My first remarks held that the prefix `user=Name:` has
another meaning already, and that "the rule does not match" cannot come from an
operator. Arend: a type prefix also occurs *inside* an expression, where it settles
the sort when the rule is compiled, and the step from there to a test at run time
is small; and since a test that silently fails is the weak side of that, it may be
better as a cast that yields the error value. Where that leaves it:

- On syntax he is right, and my remark on the position falls away. `user=Name:` is
  only read as the leading aspect of a node (`AspectKind.parseAspect`), where it is a
  declaration with its obligation (section 4.3, and "it stays strict" in section 9,
  slice 2). Inside an expression only the plain sort prefix exists, so
  `user=MyUserType:x` is free there. (`user<Name>` is the form of control programs;
  the cast form `(MyUserType) x` has a precedent in `(int) x`.)
- On meaning the cast is the better of the two, and it is what makes the step small:
  - operations are total and yield an error value; a cast that yields `NaU` is one
    more, and matching gets no new construct;
  - it can be written in user code today: an operation with parameter and result type
    `Stack` that returns its argument is accepted for an argument that may be a stack,
    yields the error value for another (`checkReceiver`, the reflective invocation)
    and has an outcome known to be a stack. The cast is the generic form of that;
  - it is the first place where the checker takes a type on trust because the run
    time enforces it, which is what a strict system needs as its way out, and keeps
    it sound.
- What the cast does not do is keep a rule from matching, which was the wish it
  started from. A rule that only writes what it computes from the cast value matches
  for every value and writes error values; one in which a `test:` depends on the cast
  value does not match for another type, an error value not being `true`, but that
  is a side effect. Arend, same day: granted, the cast cannot both block and yield an
  error value, so a predicate in the manner of `instanceof` is needed next to it for
  the blocking, its syntax to be decided. It takes the name of a user type as an
  operand, which no operator does so far; gh #951 keeps such names from being read as
  a receiver, which leaves room. To be decided with it: what it yields for `NaU`, and
  whether a `test:` on it narrows what is known (the plainest guard of section 10,
  with the care for levels described there) or a rule writes the test for the
  blocking and the cast for the knowledge. The issue has both parts.
- With the cast, the narrowing sits in the outcome, as for any operation, so the
  analysis of guarded uses of section 10 is not needed for it.
- Under overloading (section 8.2, kind A) the implementation is selected by dispatch
  anyway; the prefix is not needed to select, only to make the type known.

**Third round, same day: Arend's preferences on the predicate.**

- *Strict, so `NaB` for `NaU`*, if strictness has been kept so far. It has: every
  operation, built-in or user, is applied through `Operation.apply`, which yields
  the error value of the result sort for any argument that is an error value, before
  the operation is invoked; matching (`OperatorNodeSearchItem`, by `applyStrict`) and
  the evaluation of expressions (`AlgebraFamily`) both go through it, and no operator
  can look at an error value. Not checked: an error value as an element of a
  collection argument. Consequence, and a correction of what I first wrote in the
  issue (that `false` and `NaB` do not differ under `test:`): they differ under a
  negated test. With `NaB` neither the rule for stacks nor the rule for what is not a
  stack matches an error value, which is right, an error value being of no type.
- *A test should narrow what is known*, though that may be fragile, since it makes
  what is known of a value depend on an edge elsewhere. My view: the dependency is of
  the kind a declaration has (take it away and the uses stop typing), and most of what
  makes section 10 delicate does not arise if the narrowing is kept to this one case:
  - only the type predicate itself under `test:`, on a node of the rule, not an
    arbitrary guarded operation; it is recognised by its form, and the message for a
    value that is not known can name it as the remedy next to a declaration;
  - one direction, from the test to the node, so no fixed point;
  - on the level of the test and further in, never further out (as in section 10);
  - only positively. "Not a stack" would narrow to the other user types that are
    loaded, which is the accident of loading that the field contract was made to
    avoid; a negated test, or one under a disjunction, tells nothing.
- If a test narrows, the cast has little left to do: narrowing without blocking,
  which a rule seldom wants and a one-line user operation gives. The predicate would
  then be the part to build first.

**Open.**

- What the prefix binds to. A sort prefix covers the whole chain that follows it
  (gh #951), so `user=Stack:x.items` casts `x.items`; narrowing the receiver, which
  is the use that fields ask for, would be `(user=Stack:x).items`.
- Control programs: the grammar of arguments has its own list of sort prefixes.
- Sequences: `userseq=Stack:xs` as a test of every element, yielding `NaUS`.
- The point and term algebra families, in which a user value has no class, as in
  section 10.
- It widens only: nothing that loads now stops loading. It needs syntax, and with
  that a grammar version.
