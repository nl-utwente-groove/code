# Sequence sorts (gh #942): state after slice C4 and the merge of master

State of 2026-12-13. The plan is
[sequence-sorts-user-typing-plan.md](sequence-sorts-user-typing-plan.md); this file says
where the work stands and what the slices settled. Phases A and B and the
slices C1 to C3 of phase C are built and merged into `sequence-sorts` (4430eb87e);
slice C4, documentation, is merged into it as well (b610408de) and has its manual
text on the website branch `prepare-release-8_1_0`. With it the plan is carried out.
Master (51b975168) is merged into the branch on `sequence-sorts-merge-master`, see
"Merge of master" below; once `sequence-sorts` is forwarded to that, it can go into
master. "Next" at the end says what is left for the release.

This is the compacted note. The record per slice (what was built in which order, the
gates of every slice, the history of the family restriction on user operations) is in
the version of 315547c05: `git show 315547c05:claude/sequence-sorts-state.md`.

## Where things stand

- **Release.** Arend, 2026-12-12: the whole of `sequence-sorts` goes into the next
  release, which is 8.1.0. That is decision 2 of the plan: one release with phase A
  and the sequences, grammar version 3.13. The pom is still at 8.0.1-SNAPSHOT (as on
  master), and the entries of this work in `release/include/CHANGES.md` stand under
  "Release 8.0.1, unreleased": the heading changes with the version, not here.
- **One branch.** Everything up to C3 is on `sequence-sorts` (4430eb87e), not pushed
  and not on master. It holds phase A (gh #944, closed; slices A1 to A4, recorded in
  section 9 of [user-value-typing.md](user-value-typing.md)), all of phase B of
  gh #942 (open, no comments), and of phase C the slices C1, C2 and C3 and the
  removal of the accessors. Arend merged them and deleted their branches
  (`userseq-sort`, `userseq-user-ops`, `seq-accessor-removal`,
  `userseq-element-types`); the bullets and sections below name those branches as
  they were.
- **Slice C3** came in as 2990214f4 (the slice), e10ec94d2 (a repair found in the
  review of C2), 76fa6c065 (a display test) and 4430eb87e (node labels without a
  second prefix). Its gates are recorded in its section below.
- **Slice C1** is on branch `userseq-sort` off `userseq-design` (not pushed), one
  commit, plus a second one after Arend's review (`AnyU` refused as an element, list
  values, `@UserDisplay` per element). Gates of the first commit (2026-12-10): suite with slow tests, without GUI tests, against
  the corpus, from a clean build, 1190 run, no failures after the repair of
  `RegExprTyperTest` (which the run found and a rerun of the class confirmed);
  `DeterminismTest` 3, `CacheReconstructionTest` 5, `CrossJvmDeterminismTest` 1 pass;
  whole-project null check no errors, 13 warnings, the baseline; yFiles backend 74
  run, 6 skips (the Robot tests). The GUI tests were not run: they wait for Arend's
  go-ahead. The second commit was checked with the classes it touches (algebra,
  sequence, display, rule application and compilation tests) and a clean null check.
- **Slice C2** is on branch `userseq-user-ops` off `userseq-sort` (c33b01bae, Arend's
  last commit there), not pushed: the slice (18398c904), a merge of `user-value-check`
  (2c761e5d7, the check of user-operation outcomes, Arend's ruling), the extension of
  that check to `userseq` results (a0c9f8c60), this note, and a merge of
  `userseq-sort` at d9ab8140d (dd62fe9a5; Arend's `@NonNullByDefault` over the algebra
  and signature hierarchy, no conflict, no null-check fallout in C2 code). Its gates are
  recorded in its section below.
- **Gates of the slice B5** (2026-12-09, on 8103fb66a before the merge): suite
  with slow tests, without GUI tests, against the corpus, from a clean build, 1174
  run, no failures, no skips; whole-project null check no errors, 13 warnings, the
  baseline; `DeterminismTest` 3 and `CacheReconstructionTest` 5 pass. Not rerun on
  the merge commit. No GUI tests and no build of the yFiles backend since B2: nothing
  under `gui/` or `yfiles/` was touched by B3 to B5.
- **Gates** on 2c7ce57b5, the tip before the two commits on this note (2026-12-08,
  from a clean build): suite with slow tests, without GUI tests, against the corpus
  (`groove.grammars.dir`, `groove.samples.dir`), 1133 run, no failures, no skips;
  `DeterminismTest` 3 and `CacheReconstructionTest` 5 pass; whole-project null check no
  errors, 13 warnings, the baseline. The GUI tests last ran on d51310b24 (the tip of
  B2; 23 tests in 8 classes), and nothing under `gui/` or `yfiles/` has changed since.
  That run had five timeouts of 60 seconds in `LTSBackgroundGuiTest` and
  `SimulatorGuiTest` that a rerun of the two classes did not show; the cause is not
  established (the desktop was in use).

## The sequence sorts (B1, B2)

Decided by Arend on 2026-12-05: constants `[1, 2, 3]`, all four families, `concat`
keeps name and symbol, `size` and `at` in the signature of the sequence sort.

- **Sorts.** `INTSEQ`, `REALSEQ`, `STRINGSEQ`, `BOOLSEQ` at the end of `Sort`
  (`ExprTree.toCallExprs` relies on the sequence sorts coming after `USER`). A sort
  has an optional element sort (`isSequence`, `getElementSort`, `getSeqSort`). Error
  symbols `NaIS`, `NaRS`, `NaSS`, `NaBS`.
- **Signatures.** `GSignature` has a type variable `ELEM` after `MAIN`, and the
  operators `size`, `at`, `append`, `replace` as throwing defaults next to `concat`.
  Per sequence sort a thin signature interface (`IntSeqSignature` and so on): the
  abstract redeclarations of the seven operators (`eq` and `neq` included), `getSort`,
  the constant `EMPTY` and the `Op` enum. The four older signatures pass `Void` for
  `ELEM`.
- **Algebras.** Generic, one class per family, an instance per sort: `SeqAlgebra`
  (sealed), `AbstractSeqAlgebra` (the operators over five hooks) with `JavaSeqAlgebra`
  and `BigSeqAlgebra`, `PointSeqAlgebra`, `TermSeqAlgebra`. The one place that knows
  which carrier belongs to which sort is `JavaSeqAlgebra.newSeq` and `isSeq`. Values:
  `IntSeq` and its siblings (default), `ValueSeq` (big; a sort-tagged list), the empty
  sequence (point), terms. Names `intseq`, `bintseq`, `pintseq`, `tintseq`, likewise
  for the others.
- **Constants and syntax.** `Constant` holds a list of element constants; the symbol is
  `[1, 2, 3]`. The scanner has `LSQUARE` and `RSQUARE`; `ExprTreeParser.parseSequence`
  builds the tree and `ExprTree.setSeqElems` the constant, if the elements are
  constants of one sort; otherwise the sequence is a bracket expression (B5).
- **`[]` has no sort of its own.** `ExprTree.toExpressions` offers the empty constant
  of every sequence sort, and the context decides (`append([], 2)`, `xs + []`, a node
  `realseq:[]`). It needs a prefix in `let:xs = []` in a host graph (the declared type
  of the attribute is not consulted), on fields of unknown sort, and as an argument on
  its own in control. Its printed form stays without prefix: `Aspect.newAspect` parses
  a printed constant back under the aspect of its sort.
- **Sort prefix in control** (Arend, 2026-12-05). `in_atom` in `Ctrl.g` and
  `CtrlChecker.g` has the alternative `sort_prefix COLON in_atom`, with the tree
  `^(ARG_SORT sort_prefix in_atom)`; on `in_atom` because that is where `ExprTreeParser`
  binds a prefix. `CtrlHelper.checkInArg` skips a constant that is a part of an
  argument (`isNestedArg`). So `f(append([], 1))` is typed by its context, `f([])`
  wants `f(intseq:[])`, and an invocation inside an argument is still typed on its
  own. Typing a bare `[]` against the formal parameter could come on top later.
- **Equality on `realseq`** has the tolerance of `==` on `real` (decision 6 of the
  plan, the recommended option; built without Arend in B2 and confirmed by him on
  2026-12-09): `AbstractSeqAlgebra.eq` goes through `sameElem`, which `JavaSeqAlgebra`
  and `BigSeqAlgebra` override for `REALSEQ` with the `approximatelyEquals` of the
  algebra of the reals of their family, the test that `eq` on `real` is.
  `SequenceSortTest.testRealSeqTolerance` has it for both families.
- **A user operator hides the built-in sequence operators of its name, with a
  warning** (Arend, 2026-12-05). On fields of unknown sort `append(p, c)` keeps its
  user typing and `intseq:append(p, c)` asks for the built-in one
  (`ExprTree.toCallExprs`); where the sorts of the arguments are known they decide.
  The warning is per operation (`UserSignature.addOperator`), not per call: the typing
  of a call can only throw.
- **Per-sort sites**, for a further sort: the signature with its `Op` enum (B4 added
  `elems` there), `AspectKind` (kind, allowed kinds per role,
  `computeHelp`), `AspectContent.ContentKind`, `CtrlType`, `Ctrl.g` and
  `CtrlChecker.g`, `CtrlTokenMaker`, `Look`, `RandomOracle` and
  `Predicate_convert_valuenode` (a recursive helper per value), `GraphsToEcore` (a
  sequence attribute is an export error). Tests with per-sort code: `ExpressionTest`,
  `OperationTest`, `RegExprTyperTest`, and the golden of `rules/varTypes` (a new sort
  adds a data type node to every type graph, which shifts the numbers of the type
  nodes and with them the order of two edge types in an error message).
- **Not in the plan, not built:** `ite` and `toString` on sequences.
- **Tests.** `SequenceSortTest` (loops over the sorts), `AspectGraphTest`,
  `ProgramBuildTest` (`testIntSeqArgs`, `testOtherSeqArgs`, `testSortPrefixArgs`), the
  fixture `junit/rules/sequences` under `RuleApplicationTest` and
  `SequenceExplorationTest` (351 states, 1851 transitions; 3 under point). The fixture
  is generated (graphs written by a script, grid layout) and has `intseq` attributes
  only. A fixture that is explored under the point family has to be finite there:
  every test holds, so a rule that creates nodes under a test on a value never stops.

## User operations in all four families

Decided by Arend on 2026-12-05; the rejections of gh #937 are gone.

- **Host graphs are built in the term family** (`HostModelMorphism`), and `GTS`
  converts the start graph to the family of the exploration (`HostGraph.clone`,
  through the term of each value). So the user values of the term family are those of
  every start graph.
- **The algebras.** `UserAlgebra<T>` is the sealed base. `JavaUserAlgebra` has an
  instance for the default family (`user`) and one for big (`buser`): a user value is
  an instance of a user type in both. `PointUserAlgebra` (`puser`) has one value.
  `TermUserAlgebra` (`tuser`) has the terms of sort `user`.
- **The operations** are in `AlgebraFamily.UserOperation.invoke`. Default: as before.
  Big: the arguments are converted by `Algebra.toJavaValueExact` (an
  `IllegalArgumentException` for a value that does not fit, which becomes the error
  value of the result sort) and the outcome by `toValueFromJava`. Point: the point
  value of the result sort, nothing invoked. Term: `TermUserAlgebra.newTerm`; a
  constructor applied to constants is the user `Constant`, so that a value in a start
  graph and one that a rule builds are the same value, and anything else is a
  `CallExpr`. Nothing is simplified under term.
- **Printed form.** The symbol of a user constant under term is the compact one of
  the default family (`UserTypeDisplay("a.zip","x/y",3)`), built from the constant.
- **`UserSignature.getValueSet`** takes a term as well, so the check of a host graph
  value against the declared type of its attribute (`TypeGraph.checkUserType`) sees
  constants.
- **Tests.** `UserFamilyTest`; `RuleApplicationTest.testUserOpsBig`, `testUserOpsPoint`,
  `testUserOpsTerm` on the fixture `rules/userOps` (three rules are rejected under
  term for their enumerator); `OverridesTest.testAlgebraOverrideWithUserOperations`.

## The user point constant `AnyU`

Decided by Arend on 2026-12-07, with the symbol.

- **The constant.** `Keywords.ANYU`, reserved. `Constant.userPoint()` is a valid
  constant of sort `user` without a constructor call: `getUserRepr()` is null for it,
  so every caller tests `isUserPoint()` first. `Sort.USER.denotesValidValue` is true
  for the name, which makes the scanner yield a constant. It reads `user:AnyU` and
  `let:p=AnyU`, and can be an argument of a constructor call
  (`Expression.hasUserPoint()` finds it there).
- **Where it is allowed** (Arend, 2026-12-07): in states under point, and in a host
  graph of a grammar that has the point family, so that a saved state is a start
  graph there. Not in a host graph under another family or without a grammar, not in
  a rule and not in a control program; the message is `Constant.USER_POINT_ERROR`.
  The checks: `HostModelMorphism.checkUserPoint` (the aspect graph does not know the
  family, so not in `AspectNode`), `PatternBuilder.computeNodeImage`,
  `CtrlHelper.checkInArg`. In control a bare `AnyU` is an identifier and is reported
  as an undeclared variable; inside an argument the expression parser reads it as the
  constant, so both messages can appear.
- **The family is that of the grammar properties.** An exploration that overrides the
  family to point runs on a derived model (`GrammarModel.toGrammar(AlgebraFamily)`)
  that accepts the start graph, while the grammar as loaded reports it. Whether the
  Simulator and the Generator get as far as the override with such a grammar is not
  tried.
- **Per family and typing.** Point: the constant of the point value. Term: itself.
  Default and big: `JavaUserAlgebra.toValueFromConstant` gives the error value. As a
  value it is of no user type (`UserSignature.getValueSet` is null), so a declared
  attribute type is not checked against it; in an expression `getTypeSet` gives it
  all user types.
- **Not done.** A user type named `AnyU` is not reported, as one named `NaU` is not.
  The Viewer and Imager, which have no grammar, were not looked at. No syntax help.
  Not tried in the Simulator.
- **Tests.** `UserFamilyTest.testUserPointConstant`, `OverridesTest.testUserPointState`,
  `UserTypeAttributeTest.testUserPoint`, `UserTypeControlTest.testUserPoint`.

## User operations with sequences (B3)

- **Any position.** A parameter of a user operation or a component of a user type of
  type `IntSeq`, `RealSeq`, `StringSeq` or `BoolSeq` that is not the last one is a
  parameter of the sequence sort. In last position it is a variable argument tail, as
  it was. A user operation may return one of the four types. `UserSeq` is as it was:
  last parameter only, no result, no component (phase C).
- **The tail as a whole.** `Operator.getTailSeqSort` is the sequence sort of a tail of
  system values; `isWholeTail(index, argCount)` says that a position is the only one
  in the tail, and `takesSort(index, argCount, sort)` is the one test of an argument
  sort (`CallExpr`, `ExprTreeParser.checkCall`, the product node check in
  `AspectNode`). `getParamSort` is unchanged: at a tail position, the element sort.
- **The element reading wins**, per argument (`ExprTree.newCallExpr`): the single
  argument at the tail position is looked up under the element sort, and under the
  sequence sort only if that fails. So `horner(n, x)` on fields of unknown sort is
  typed as in release 7.7.0, and `horner(n, xs)`, `horner(n, [1, 2])` and
  `horner(n, coeffs(p))` take a whole sequence. With two or more arguments in the
  tail all are elements.
- **Invocation.** `packTail` passes a single tail argument on as it is if it is a
  sequence of the type of the parameter; `invokeBig` converts with the algebra of the
  sequence sort.
- **A user constant is canonical.** `Constant.instance(Operator, Constant...)`
  replaces a sequence constant that is the tail as a whole by its elements, so
  `UserTypePoly("p", [1, 2, 3])` and `UserTypePoly("p", 1, 2, 3)` are one constant. A
  call that is not a constant is not rewritten: under term `horner(2, [1, 2, 3])` and
  `horner(2, 1, 2, 3)` are two terms. A sequence component outside the tail prints as
  its constant (`UserTypeSeqPair([1, 2],3,4)`), and `[]` in a user constant takes the
  sort of its position (`ExprTree.getConstant`, `getEmptySeqSort`).
- **Accessors.** A sequence-valued field `c`, in any position, has the operator `c`
  of the sequence sort; the reservation of the name is gone. The generated `cAt` and
  `cSize` that it had next to it are removed since (section "Generated accessors
  removed").
- **The help text** of a tail parameter says "any number of INT-typed expressions,
  or one INTSEQ-typed expression".
- **Tests.** `SequencePositionTest`; `UserFamilyTest.testBigSequences`,
  `testPointSequences`, `testTermSequences`; the fixture `junit/rules/userSeqOps`
  under `RuleApplicationTest` with its golden under `junit/rulecompilation/rules`
  (generated, one node per graph; its type graph declares a user attribute as a
  self-edge `user:p`); fixture classes `UserOpsSeqAny` and `UserTypeSeqPair`.
  `SequenceTailTest.testAccessorErrors` and some tests of `UserSignatureTest` were
  changed for the lifted restrictions.

## The enumerator `elems` (B4)

Built on 2026-12-08 as the plan proposed, a rewrite in normalisation; the two things
the plan wanted checked are the second and the fifth point.

- **The operator.** `elems` in `GSignature` (`Set<ELEM> elems(MAIN)`), redeclared in
  the four signatures with `Op.ELEMS`; an enumerator like `range`, with the element
  sort as result. A prefix is the sort of the sequence, as for the other sequence
  operators: `intseq:elems(xs)`, and on a node `int:elems(a.xs)`. `elems([])` on its own is
  ambiguous, like every call on a bare `[]`.
- **The rewrite** is `NormalAspectGraph.expandElems`, a pass over the operator edges
  at the end of `doNormalise`: `elems(s)` becomes `at(s, i)` for a fresh `int` node `i`
  with the value `range(size(s))`, on the level and with the embargo status of the
  product node. Not a case in `addCall`, so that an `elems` edge drawn by hand is
  covered by the same code. Such an edge now makes its graph not normal
  (`AspectEdge.set`): a rule without expressions was not normalised at all. The
  product node of the call is reused for `at`, unless it was drawn with further
  operators, in which case `at` gets one of its own. An edge on a product node that
  does not suit `elems` is left as it is, so the error is about what was drawn.
- **The algebras do not compute it.** `SeqAlgebra.elems` throws in every family: a
  set cannot hold an element twice, and no rule calls it after normalisation. The
  method has to exist because every operator has one (`computeSystemOperations`).
  Evaluating a call outside a match is the error value, as for `range`.
- **Matches.** One per position. The position is in no anchor
  (`junit/rulecompilation/rules/elems.txt`). Under a quantifier the positions are
  told apart: `count` is the size, `sum` adds every occurrence, a creator makes a node
  per position, and a known value joins as a bag. At top level the matches for
  positions with the same element are one event; and a membership test is found
  once, however often the value occurs, since the search does not return to an item
  that binds nothing of the anchor (`PlanSearchEngine`, relevance). The issue says
  "three sub-matches" for the bag, which holds under a quantifier only.
- **Display.** The rule is displayed from the graph before normalisation, so it
  shows `v ∈ elems(a.xs)`; nothing under `gui/` changed.
- **Families.** As `range`, through the indexed form. Default and big: per position.
  Point: one position and one element, so one match, also for a sequence without
  elements, and an embargo on membership never holds. Term: the rule is rejected in
  `PatternBuilder`, since the size of a symbolic sequence is a term with no positions
  to range over; a constant sequence is no exception, as `range(3)` is none. The
  message names `elems`: `NormalAspectGraph.getEnumerator` maps the generated `range`
  edge back.
- **Restrictions** are those of every enumerator, counted together with `range`: one
  per expression, in a test only as the value a field is equated to, no embargo edge
  to an enumeration node that is read, rules only. A rule that needs the position as
  data uses the indexed form itself.
- **The name is taken from user classes.** A user operation `elems`, or a sequence
  field `elems` of a user type (its accessor), now hides a built-in operator, so it
  gets the warning of B1 and wins on arguments of unknown sort; the grammar loads and
  types as before. The fixtures of gh #931 have both, and
  `UserSignatureTest.testSequenceAccessorClashes` expects the warning. Not put to Arend
  as a decision, since the rule is his of 2026-12-05; reported at the handover.
- **Not done.** No other error of the generated structure is translated back: a
  message of `PatternBuilder` about a level would name `size`, `range` or `at`. The
  help text of the operator (`GSignature`, shown in the Ops tab) was not looked at in
  the Simulator, and nothing was tried there.
- **Tests.** `SequenceElemsTest` (19); the fixture `junit/rules/elems` under
  `RuleApplicationTest` (`testElems` for default and big, `testElemsPoint`), with its
  golden. The fixture is generated; its type graph has a field for a sequence and a
  value of every sort, which the unit test uses: a rule that a test builds outside
  the grammar has to use labels that the grammar knows, and it gets no sorts from the
  type graph, so its expressions carry their prefixes. The loops over all operators
  of a sequence sort in `SequenceSortTest` skip the enumerator.

## Bracket expressions (B5)

Decided by Arend on 2026-12-09 (decision 5 of the plan): "Do allow bracket
expressions with non-constant elements". Built that day.

- **Representation.** `[x, y + 1]` is one call of a built-in operator of the sequence
  sort that takes the elements as its arguments, however many: the bracket operator
  (`Operator.isBracket`), `seqOf` in the signatures and the algebras. A `CallExpr`
  like any other, made by `CallExpr.newSeq`; a rule has one operator node for it
  with an argument per element (`junit/rulecompilation/rules/seqBrackets.txt`).
  It is another expression than the calls of `append` that build the same sequence.
- **The operator.** In the signature a method on a list, `MAIN seqOf(List<ELEM>)`,
  as the collection operators are (`bigmax`); the operator value says which of the
  two a list is (`OpValue.isBracket`). In `Operator` it has a variable argument tail
  and nothing else (`hasTail`, arity 1, no tail as a whole), the mechanism of the
  user operations of B3, so normalisation, `OperatorNode` and the matcher needed
  nothing. `SystemOperation.invoke` passes the arguments as the one list.
- **Its name is `[...]`** (`Operator.BRACKET_NAME`), no identifier: it cannot be
  called by name, the expression parser does not register it
  (`ExprTreeParser.createOpList`), and no user operation can have the name, so the
  hiding rule of B1 never applies. Not `[]`: the content of a sort-prefixed label
  in a rule is taken for an operator name before it is tried as an expression
  (`AspectContent`), and `intseq:[]` is the empty sequence. The name does occur in
  one place a user can reach: the operator edge of a product node drawn by hand,
  `intseq:[...]`, as for any operator. The algebras find their methods by the name
  of the method, which differs from the name here only (`Operator.getMethodName`).
- **A sequence of constants stays the constant.** `ExprTree.setSeqElems` decides at
  parse time as before; `newSeq` gives the constant as well if the elements turn out
  to be valid constants only when typed.
- **First built otherwise** (d598d1b86), as the chain `append(append([], x), y + 1)`
  with a flag on the outermost call for the display. Arend, 2026-12-09: that sounds
  expensive, and an operator of arbitrary arity with an inaccessible name could do
  it. It was: an operator node and an intermediate sequence per element. The
  objection to an operator of its own had been that the built-in signatures have no
  variable argument tail and that its name would hide user operations; the first
  was a matter of one flag, the second goes with a name that is no identifier.
  Rebuilt in 8103fb66a. Still rejected: a fifth kind of `Expression`, and the
  collection operators as they are (`isVarArgs`), which range over the matches of
  a quantifier.
- **Typing.** The tree keeps the element trees (`ExprTree.seqElems`, an atom like the
  constant). `toSeqExprs` offers one expression per sequence sort that every element
  can be typed as an element of, so `[x, 1]` is an `intseq` and `[x, 1.0]` a
  `realseq`. `[x, y]` on fields of unknown sort has all four, like `[]`: the context
  chooses (`size`, an operator, the sort of the node or of the assigned field), or a
  prefix does, `intseq:[x, y]`, and on its own it is "does not have a unique type;
  add type prefix". Errors: elements of different sorts ("are not of one sort";
  there is no conversion from `int` to `real`, as elsewhere), a sort without
  sequences (`[[1], xs]`, user values), a prefix that the elements do not fit, a
  prefix that is no sequence sort, and an element that is an error constant.
- **Where it is allowed.** In rules, wherever an expression is: assignments, tests,
  embargoes, value nodes, under quantifiers. As an argument of a user operation
  wherever a sequence is, without anything new: a parameter of a sequence sort, and
  the tail as a whole (`horner(2, [x, 3])`: the element reading fails on a sequence,
  so the rule of B3 gives the whole-tail one). In control, as an input argument or a
  part of one: `Ctrl.g` had the constants as a literal with literal elements, which
  are input arguments now (`f([y, y + 1])`); the tree keeps its shape, and
  `CtrlHelper.isNestedArg` counts a literal element as a part. Not in host graphs,
  which have constants only: a value node is parsed by `Sort.createConstant`.
- **A call in a host graph was a crash**, and is an error now. `let:x = 1 + 1` or
  `let:xs = append([], 1)` in a host graph was normalised as in a rule, which fails
  the assertion in `AspectNode.set` on the product node (a `ClassCastException`
  with assertions off). `NormalAspectGraph.addCall` had the refusal commented out
  since e1f9c1b2b, when user constants were still calls; it is back ("Call
  expression ... only allowed in rules"). Done in this slice because `let:xs = [1 + 1]`
  was a parse error before and is a call now. No golden changed for it.
- **Families.** Default and big: the sequence of the values of the elements (the
  helper `seqOf` that both algebras had, made public), and the error value of the
  sequence sort if an element is an error (`Operation.apply`). Point: the one
  sequence. Term: the term of the operator on the terms of the elements, and the
  constant if all of those are constants, a sequence constant being exactly that
  (`TermSeqAlgebra.seqOf` through `newSeq`). So `[a.v, 0]` for `v = 3` is the
  constant `[3, 0]`, and `[y, y + 1]` for `y = 4` is the term `[4, 4 + 1]`, since
  nothing else is simplified there; a state shows either in brackets.
- **Display.** A call of the operator is printed as the bracket expression in all
  three forms: `Expression.toLine`, from which rules are displayed, the parse
  string (with the prefix if there was one) and `toString`. Nothing under `gui/`
  changed.
- **Help.** The operator has its own entry in the syntax help, `[sort:][elems]`
  ("Sequence of elements"), generated from the annotations of `GSignature.seqOf`
  like every operator; `Algebras` got a line for a parameter that is a list of
  elements. The texts of the four sequence constants (`Sort`) also say that the
  elements may be expressions in a rule or a control program, and the control
  grammar has its own lines. The entry was read from `Algebras.getOpDocMap`, not
  looked at in the Simulator. The parameter line of the collection operators reads
  "java.util.List<sort>-typed expression" there, on master as well; not touched.
- **Not done.** `ExprTree.getDerivedSort` is null for a bracket expression, so the
  early check of a call signature in the parser does not see it (the typing does).
  `ExprTree.clone` does not copy the elements, as it does
  not copy a declared sort; it is only used to add an error to a tree.
- **Tests.** `SequenceBracketTest` (15); `ProgramBuildTest.testBracketArgs`; the
  fixture `junit/rules/seqBrackets` under `RuleApplicationTest` (`testSeqBrackets`
  for default and big, `testSeqBracketsPointAndTerm`) with its golden; the fixture
  `junit/control/seqArgs`, explored by the unit test under the four families. Both
  fixtures are generated. `SequenceSortTest.testTypingErrors` lost `[1, x]`.

## The sort `userseq`, undeclared (C1)

Built on 2026-12-10 on branch `userseq-sort` off `userseq-design`, as section 5 of the
plan says, without declarations (C3) and without user operations on the sort (C2).

- **Sort and signature.** `Sort.USERSEQ` after `BOOLSEQ` (ordinal 9), element sort
  `USER`, prefix `userseq:`, error symbol `NaUS` (`Keywords.USERSEQ`, `NAUS`).
  `UserSeqSignature<INT,BOOL,USER,USERSEQ>`, a copy of the others; `Operator.toSort`
  resolves the type variable `USER` by its name, as planned. `Sort.isSystem` is false
  for it as for `user`. `Sort.toSort(Type)` did not map `UserSeq` to the sort: that
  made `UserSeq` tails whole-tail capable, which C2 did.
- **Algebras.** `UserSeqAlgebra` (default `userseq`, big `buserseq`), one class with a
  flag as `JavaUserAlgebra`, a third subclass of `AbstractSeqAlgebra`; a value is an
  unmodifiable `List` of the user objects (not a `UserSeq`, whose equality looks at
  the element class). `toValueFromJava` takes a `UserSeq` as well, for C2. Point:
  `PointSeqAlgebra` lost its bound `SEQ extends Seq<?>`, its value is `List.of()`.
  Term: `TermSeqAlgebra.USERSEQ`. A first version typed the values `Object`, so that
  `userseq:[AnyU]` could evaluate to an error; Arend's review: the point value is
  `[]`, so `AnyU` is never a correct element, and it is now refused by the parser.
- **The repairs of 5.2**, as the survey said: `AbstractSeqAlgebra.toValidTerm` makes
  the user constant of an element through the new `JavaUserAlgebra.toConstant`, and
  `TermSeqAlgebra.toValueFromJava` has a case for the sort. `JavaSeqAlgebra.newSeq`
  and `isSeq` are not reached for it.
- **Syntax.** Nothing in the parser: `[p, q]` and `[UserTypeStack("a")]` are typed by
  the code of B1 and B5 once `USER` has a sequence sort. A host graph value is written
  `userseq:[...]`. A user constant takes system constants only as arguments
  (`ExprTree.addArg` tests `isSystem`), so a user constructor applied to a sequence of
  user values is a call, which then fails to type. `AnyU` is refused as a sequence
  element by `ExprTree.setSeqElems` (`SEQ_USER_POINT_ERROR`), everywhere, since the
  only sequence of the point family is `[]`; `Constant`'s sequence constructor asserts
  it.
- **Per-sort sites**: `Constant.getRepr`/`getSymbol`, `AlgebraFamily`, `AspectKind`
  (kind, the help case of the sequences, allowed in host and rule nodes and edges and
  type edges, not type nodes, as `user`), `AspectContent`, `CtrlType`, `Ctrl.g` (type
  and sort prefix; `userseq<...>` is C3), `CtrlChecker.g`, `CtrlTokenMaker`, `Look`.
  Refused as `user` is: `ask` parameters (`AspectNode`, a message of its own),
  `DefaultOracle` (assertion), `RandomOracle` and `Predicate_convert_valuenode` (their
  default cases), Ecore (every sequence).
- **Display.** `UserAlgebra.toDisplayString(Constant)` takes a `userseq` constant: the
  elements with a display string show by it, the others by their symbols, and a
  sequence none of whose elements has one has none (so `[]` has none).
  `Assignment.getUserDisplay` passes `userseq` constants to it, which is all the GUI
  needs. Not tried in the Simulator.
- **Error values.** `NaUS` occurs, as `NaIS` and its siblings do: `replace` with a
  position out of range, and any sequence operation or bracket expression with an
  error argument (`[at(s, 9)]`), yield the error value of the sequence sort
  (`Operation.apply`); a state holding one is an error state (`DefaultHostGraph.addNode`).
  As a written constant it is refused in host graphs (`AspectNode`, "Error value").
- **Tests.** `UserSeqSortTest` (8), `UserSeqControlTest` (4, exploration included),
  the fixture `junit/rules/userSeqs` under `RuleApplicationTest` (`testUserSeqs`,
  `testUserSeqsPointAndTerm`; the term family rejects `pick` for `elems`) with its
  golden; generated by a script (one node per graph). `SequenceSortTest`,
  `OperationTest`, `ExpressionTest` adjusted for the fifth sequence sort; the golden of
  `rules/varTypes` shifted again, as foreseen.

## User operations on `userseq` (C2)

Built on 2026-12-10 on branch `userseq-user-ops` off `userseq-sort`, as 5.4 of the plan
says, with one addition (the fourth point).

- **Any position.** `Sort.toSort(Type)` maps `UserSeq` to `USERSEQ`, which is all the
  typing needed: a `UserSeq<X>` that is not the last parameter is a parameter of sort
  `userseq`, a result of that type gives the operator the sort, and a `UserSeq<X>` tail
  has `getTailSeqSort` = `USERSEQ`, so `takesSort`, `isWholeTail`, the element reading
  of B3 (`ExprTree.newCallExpr`), the empty sequence in the position of the tail
  (`reversed([])`) and the help text ("or one userseq-typed expression") come from B3.
  `Operator` lost its two rejections; the lookup of the element type is
  `Operator.getUserSeqElementType`, shared by tail, other parameters and result
  (`getSeqElementTypes` gives it per parameter), and still rejects an untyped `UserSeq`,
  a type variable and a system sort as element type, now also for a result.
- **The boundary.** `AlgebraFamily.UserOperation` caches the element types per
  parameter. `packSeqs` turns the list at a `userseq` parameter into
  `UserSeq.copyOf(X, list)`, after `packTail`, which does the same for a whole tail:
  a single tail argument is the whole tail if it is a list that is no user value
  (`JavaUserAlgebra.isValidValue`). An element of another class than `X` throws, so the
  outcome is the error value of the result sort, in the default and the big family
  alike (`invokeBig` converts the arguments with `toJavaValueExact`, which keeps the
  list). A `UserSeq` result is turned into the list of the family: big through
  `toValueFromJava` as for any result, default through `unpackSeq`, since the default
  family used the outcome as it was. Point and term invoke nothing and needed nothing;
  under term `reversed([p, q])` and `reversed(p, q)` are two terms, as in B3.
- **Not checked before run time.** The type checker of phase A ignores arguments of
  sort `userseq` (`UserSignature.getTypeSet` is null for them), so `reversed([b])` for a
  value `b` of another user type types and yields `NaUS`, while `reversed(b)` is a type
  error. That is 5.5's "undeclared is safe": declared element types are C3.
- **Not in the plan: a user interface method without parameters that yields a
  `UserSeq`** was taken for the declaration of a sequence-valued field and rejected as
  one. C2 made it an operation of the interface, which a user type implements with a
  method (fixture `UserGroup`, `UserTypeRoster.members`). Arend questioned the field
  reading of interface methods as such, which led to the removal of the generated
  accessors (next section); since then every such method is an operation, and the
  exception of C2 is gone with the branch it patched. A `UserSeq` component of a user
  type is rejected as before, with the message "only allowed as a parameter or result
  of a user operation".
- **Declared classes.** `UserSignature.checkMethod` asks that the element type of a
  `userseq` parameter or result is among the loaded user classes, as for `user`.
- **Improper results.** Settled by Arend on 2026-12-10 in the session of C1: the rules
  and graphs only give rise to proper user values, so the outcome of user code is
  checked where it comes in. Branch `user-value-check` (2c761e5d7, off `userseq-sort`)
  has `AlgebraFamily.UserOperation.checkResult`, merged here (d503ac66f; the one
  conflict was the default case of `invoke`, now `unpackSeq(checkResult(...))`). C2
  extends it (a0c9f8c60): every element of a returned `UserSeq` has to pass
  `JavaUserAlgebra.checkValue`, since the element type can be a user interface that a
  class that is no user type implements, and an element can have a null component;
  otherwise the outcome is `NaUS`. `UserSeqOpsTest.testImproperResults`.
- **Tests.** `UserSeqOpsTest` (9: operators, default, wrong elements, improper results,
  typing, big, point, term, help); the fixture `junit/rules/userSeqUserOps` under `RuleApplicationTest`
  (`testUserSeqUserOps` for default and big, `testUserSeqUserOpsPointAndTerm`), with its
  golden, generated by a script like the others (one node per graph; one rule,
  `wrongElement`, yields an error state, expressed by a result graph holding `NaI`,
  which does not load); fixture classes `UserOpsUserSeq`, `UserTypeRoster`, `UserGroup`.
  `SequencePositionTest` (the tail of `countCoeffs` has the sequence sort now),
  `UserSignatureTest` (`UserOpsSeqErrors` lost the two cases that are legal now and
  gained three about results and a non-last `UserSeq<String>`; the interface field
  `polys` of `UserInterfaceSeqErrors` is gone, see the fourth point).
- **Gates** (2026-12-10, on a0c9f8c60): suite with slow tests, without GUI tests, against the
  corpus, from a clean build, 1203 run, no failures, no skips; `DeterminismTest` 3,
  `CacheReconstructionTest` 5, `CrossJvmDeterminismTest` 1 pass; whole-project null
  check no errors, 13 warnings, the baseline. Again on the merge of `userseq-sort`
  (dd62fe9a5): the same suite 1203 run, no failures, two skips for want of a display
  (`GraphPreviewDialogTest`, one test of `UserDisplayViewTest`), both of which pass in a
  rerun of the two classes; the three determinism classes pass; null check the baseline.
  The yFiles backend was not built: nothing under `gui/` changed. The GUI tests were not
  run (nor were C1's): they wait for Arend's go-ahead.
- **Not done.** Control: a user operation with a `userseq` parameter called from a
  control program was not tried; the control language reaches user operations through
  the same expressions. Nothing tried in the Simulator.

## Generated accessors removed

- **Decision.** Arend, 2026-12-12: a parameterless sequence-valued method of a user
  interface should not silently count as a field declaration with generated helpers.
  Of the options (helpers declared by hand; `@UserOperation(field = true)`; helpers
  for every sequence-valued operation of any arity; no helpers at all) he chose the
  last, removed in the release with the sequence sorts, without a deprecation period.
  Since B1 and B3, `at(c(v), i)` and `size(c(v))` do what `cAt(v, i)` and `cSize(v)`
  did, for every operation that yields a sequence.
- **What went.** `Operator.SeqAccessor` and the accessor constructor of `Operator`;
  the component `accessor` of `UserSignature.Impl`; `UserSignature.addSeqAccessors`
  and the interface branch that read a method without parameters as a field;
  `AlgebraFamily.UserOperation.accessSeq`; the exception for accessors in the syntax
  help (`Algebras`) and in `describeSource`. `checkSeqField` stays for record
  components only. A sequence-valued interface method now goes through `checkMethod`
  like any other: a raw `Seq` result is "Return type Seq has no known element type".
- **Incompatible.** Grammars of 7.7.0 (record components) and 7.8.0/8.0.0 (interface
  declarations) that call `cAt` or `cSize` no longer type ("unknown operator");
  the rewrite is mechanical. The change-log entry is under 8.0.1 in
  `release/include/CHANGES.md`, to move with decision 2. No grammar-version repair.
- **Fixtures rewritten.** `junit/rules/userOps.gps` (rules `coeffsAt`, `coeffsSize`,
  `coeffCells`, `coeffSumVar`, and `coeffSum`, whose product nodes now go through an
  `intseq` node of `user:coeffs`), its rule-compilation golden, and
  `junit/samples/poly-growth.gps` (`leap`, `step`, `spread`; exploration counts
  unchanged). The corpus under `C:/Groove/samples` and `C:/Groove/grammars` has no
  calls of the accessors. Test classes: `SequenceTailTest.testFieldElements` and
  `testFieldElementErrors` replace the accessor tests; `UserSignatureTest`,
  `UserCallCheckTest`, `UserFamilyTest`, `SequencePositionTest` adapted; the fixtures
  `UserTypeSeqClash` and `UserTypeAccessorClash` now show the old names are free.
- **The web manual** describes `cAt` and `cSize`; that goes with the batch of this work.

## Declared element types (C3)

Section 5.5 of the plan, on branch `userseq-element-types` (2990214f4).

- **Syntax.** `userseq=Stack:` wherever `user=Stack:` stands: attribute declarations
  in a type graph, nodes and `let` edges in rules and host graphs, and
  `userseq<Stack>` for a control variable or parameter (`Ctrl.g`, `CtrlChecker.g`,
  `CtrlTree.getUserType`). Storage is that of `user`: `Aspect.userType`,
  `SortMap.userTypeMap` (now for both sorts), `UnitPar`. The syntax help of the
  prefix has the two declared forms.
- **Sets.** The set of a `userseq` value is the set of user types that its elements
  can have; the empty set is a sequence without elements. `TypeSet.fits` is the test
  for sequence positions: one of the two is empty, or they meet.
- **Deviation from 5.5.** The plan asked inclusion for a `UserSeq<X>` parameter: the
  set of the argument within the types of `X`. With undeclared sequences starting at
  all types, that refuses every call on an undeclared sequence, which is the case
  decision 8 wanted to keep. Built instead: such a parameter (and a whole tail) is
  refused only when the two sets are known to be disjoint, as an inferred `user`
  argument is. What 5.5 wanted to catch by inclusion, a mixed sequence such as
  `[stack, queue]` passed where `UserSeq<Stack>` is asked, is caught through the
  elements that are surely in the sequence: those of a constant or bracket
  expression, the element put in by `append` or `replace`, the operands of `append`
  and `concat` (`UserSignature.collectElems`, in `checkCall`; in the rule checker by
  narrowing backwards over the operator, and by an inclusion test for a constant
  sequence node, which is never narrowed). Declared positions keep the inclusion of
  phase A: a `userseq=Stack` attribute, variable or parameter takes a sequence whose
  set is known to lie within `Stack`. **Confirmed by Arend, 2026-12-12** ("The deviation from the plan is OK").
- **Transfer through the built-in operators** as in the table of 5.5
  (`UserSignature.getSeqOp`, `getSeqOpSources`, `getSeqOpSet`): `at` and `elems` give
  the set of the sequence, `append`, `replace`, `concat` and the bracket operator the
  join of their sources. In the rule checker (`UserTypeChecker.applySeqOp`) the
  target is narrowed by that join; an element argument has to meet the target and is
  narrowed by it, a whole-sequence argument has to fit and is narrowed. The sequence
  argument of `replace` is neither checked nor narrowed backwards: the replaced
  element may be the one that did not fit.
- **User operations.** `Impl.returnClass` and `parClass` give the element type for a
  `UserSeq<X>` result and parameter; `checkTypes` has a flag for a tail passed as a
  whole (`isWholeUserTail`).
- **The other checks**: host graph values per element (`TypeGraph.checkUserType`,
  "Value ... should have elements of type ..."), control arguments and parameters
  (`CtrlHelper.fits`, inclusion in the direction of the flow), creator edges and
  reads (`checkWrites`, `addReads`).
- **Run time is unchanged**: the declarations are static, and a value of the wrong
  class still makes the operation yield the error value (C2).
- **Tests.** `UserSeqElementTypeTest` (10: type graph and its errors, host graph,
  reads, sure elements, reads into declared positions, declared expressions, writes,
  `elems`, control), with the fixture `UserOpsStackSeq`;
  `UserTypeDisplayTest.testSequenceLabelTree` for the display.
  `UserSeqOpsTest.testWrongElements` used to feed sequences with a wrong element
  through expressions; those no longer type, so it applies the operations to values.
- **Repair from the review of C2** (e10ec94d2). `JavaUserAlgebra.checkValue` tested
  only that the class of a result carries `@UserType` and then asserted that the type
  has a constructor operator. An operation that yields a user interface can return an
  instance of a user type that is not loaded: an `AssertionError`, a
  `NullPointerException` without assertions, neither caught by `Operation.apply`. Such
  a result is now refused and the call yields the error value
  (`UserSeqOpsTest.testImproperResults`, fixtures `outsider`, `outsiders`). Nothing
  else was found wrong in C1, C2 or the removal of the accessors (main code of
  7204f5411..63feadd75 read: `AlgebraFamily.UserOperation`, the user and sequence
  algebras, `Operator`, `UserSignature`).
- **Node labels no longer need a second prefix** (Arend, 2026-12-12: "Having to type
  userseq:userseq:append(...) makes no sense to me"). The cause was not in C3. A node
  label is tested twice: when it is parsed (`AspectContent.parseContent`), with an
  empty sort map, so that every field has every sort; and when the graph is typed
  (`AspectNode.createExpression`), with the sorts of the type graph. The first test
  asked for the unique typing, as the second does, and two things went wrong in it
  that the second would not have got wrong:
  - a user operation of the name (`append` of `UserTypePoly` in the fixture) typed
    the call, since its arguments could be of any sort, and so hid the built-in
    operator (the hiding rule of B1): "is not of required type userseq";
  - an operator that every sequence sort has with one result sort was ambiguous:
    `int:size(a.ss)` gave "Typing is ambiguous: add type prefixes", without any user
    operation, as `bool:a.x == a.y` does since long before sequences.

  Repaired in two places. The test at parse time is now `ExprTree.checkSort`: there
  is a typing of the required sort for some sorts of the fields; no hiding and no
  ambiguity there, since the sorts that decide both are not known yet. And where the
  context requires a sort (`toExpression(Sort, SortMap)`), a user operation whose
  result is not of that sort does not hide the built-in one, so that
  `userseq:append(a.ss, a.s)` is also typed in a grammar without type graph. Left as
  it is: inside another call in a grammar without type graph the user operation
  still hides (`int:size(append(a.ss, a.s))` needs `userseq:append`), which is what
  the warning on the user operation says. Errors that the first test used to give
  for a node label now come from the second, with the same text. Tests:
  `UserSeqElementTypeTest.testNodeExpressionSorts`, `SequenceSortTest.testCheckSort`
  and `testHidingUserOperation`.
- **Found, not touched.** The elements of a `userseq` constant print with a space
  after the comma of their arguments (`[UserTypeCounter("z", 1)]`), a single user
  value without (`UserTypeCounter("z",1)`). From C1.
- **Gates after the repair of the node labels** (2026-12-12, on the tip): suite with
  slow tests, without GUI tests, against the corpus, 1217 run, no failures, no skips;
  whole-project null check no errors, 13 warnings, the baseline. No GUI tests:
  nothing under `gui/` is touched.
- **Gates of the slice** (2026-12-12): suite with slow tests, without GUI tests, against the
  corpus, 1213 run, no skips, one failure: `UserSignatureTest.testSequenceErrors`
  counted the messages for the fixture class that the repair extended. The
  expectation was extended and the class rerun, which passes; the suite was not
  rerun after that (a change of two expected strings). The determinism tests were
  part of the suite run. Whole-project null check no errors, 13 warnings, the
  baseline. Not run: the GUI tests and the yFiles backend, since nothing under `gui/`
  is touched and no display code changes: a declared `userseq` goes through
  `Sort.toLine` and shows as `userseq<Stack>`, which
  `UserTypeDisplayTest.testSequenceLabelTree` tests for the label tree (added after
  the suite run, run by itself, null check of the file clean).

## Documentation (C4)

Written on 2026-12-13, for gh #944 and all of gh #942. Every claim of the change log
and of the manual was checked against the code by a second reader (a sub-agent that
read the tests and ran probes); its corrections are in the texts, and the ones that
correct this note are the second point.

- **Change log.** `release/include/CHANGES.md`, under "Release 8.0.1, unreleased",
  which becomes 8.1.0 together with the pom. Seventeen entries, the incompatible ones
  marked: the removal of `cAt` and `cSize`, and the restriction on the names of user
  types.
- **What the check corrected in this note.** A user operation hides the sequence
  operator of its name wherever it can type the call, also on arguments of known
  sort (`size([1, 2])` is the user operation if that takes an `IntSeq`); the built-in
  one is used where the user operation does not fit the arguments, where the context
  asks for a sort it does not yield, and under a prefix. The names that can be hidden
  include `eq` and `neq`. The grammar version 3.13 is stamped on every grammar that
  this version saves, not only on those that use the new syntax. A node label
  `int:size(a.xs)` still needs its prefix in a grammar without type graph.
- **Syntax help.** The Expr tab had one entry for the constants of the five sequence
  sorts, that of `userseq`: the help map has one item per syntax line, and the five
  shared `[elems]`. There is one item for all of them now (`Algebras.getSeqLiteralHelp`;
  the annotations on the constants of `Sort` are gone) and one for `AnyU`. The Ops tab
  showed the result of an enumerator as `java.util.Set<sort>` and the parameter of a
  collective operator as `java.util.List<sort>`, both of which a tool tip renders
  with the part in angle brackets dropped; they name the sort now. That is a change
  for `range` and `sum` of the releases as well. The node help of a constant in a host
  graph says how a sequence is written. The control help of a sequence literal names
  user values. `OperatorLister` marks a variable argument tail (`int*`), which the
  bracket operator has. Test: `AlgebrasTest.testSequenceDocs`.
- **`Version`.** The comment of grammar version 3.13 names the sequence sorts and the
  removal of the accessors next to the declared user types.
- **Web manual**, website branch `prepare-release-8_1_0` (off `main`, not pushed; its
  worktree is removed, the branch holds everything):
  a section "Sequences" in the data chapter; the section on sequence components
  rewritten as "Sequences in user code"; "Declared user types" and "User values in
  the four algebras" new; the limitations brought up to date; the control chapter.
  Both chapters say 8.1.0, so the branch is for the release, not before. The sample
  grammar `user-seq.gps` uses `at` and `size` in place of the accessors, and its two
  figures are rendered anew; the method `append` of `Poly` is renamed to `extend`,
  since it would hide the sequence operator. `MakeRefs` marks a tail as
  `OperatorLister` does; it runs against this build (tried, the pages not committed:
  the reference pages are generated from the release build). The site builds, and
  the links inside the data chapter resolve.
- **Gates** (2026-12-13, on the working tree of the three commits): suite with slow
  tests, without GUI tests, against the corpus, 1217 run, no failures, no skips;
  whole-project null check no errors, 13 warnings, the baseline. The same suite on
  the commit before the slice (12a30f1f8) runs 1216, so the 1217 that the section of
  C3 gives for it was one too many; the one test added here is
  `AlgebrasTest.testSequenceDocs`. No GUI tests and no build of the yFiles backend:
  nothing under `gui/` is touched.
- **Not done.** Nothing was looked at in the Simulator: the help entries were read
  from the maps, not from the panel. The sample `user-types.gps` has no entry in the
  README of the samples repository.

## Merge of master (2026-12-13)

Branch `sequence-sorts-merge-master` (off `sequence-sorts` b610408de): the merge
501e6a43c of master 51b975168, and one commit after it, ff9fcf29a. To take it,
`sequence-sorts` is forwarded to the branch; merging that into master is then a
fast-forward.

- **Two conflicts**, both where master handled the sort `user` in a place where this
  branch handles the sequence sorts. `GraphsToEcore` keeps both refusals (sequence
  sorts first, then `user`, gh #963). `Predicate_convert_valuenode` keeps the method
  `toTerm` of this branch with the switch without default of master (gh #962), which
  forced the case `userseq` to be written: a list of the object terms of the records.
- **One conflict that git did not see** (ff9fcf29a). Master converts a user value to a
  Java object term, which gnu-prolog unifies by reference; this branch gave the user
  values an algebra in the term family, in which the start graph is held, and there
  every conversion evaluates the term to a new record. The term of a node of the
  start graph no longer unified with itself (`PrologUserValueTest.testUserValueTerm`
  of master failed). `convert_valuenode` now takes a representative per user value,
  by equality, from a weak map: equal user values unify, whichever node or graph they
  come from. Rejected: a representative per value node, a cache in the term algebra.
  The tooltip of the predicate and the change log name the list form of a sequence;
  test `PrologSequenceValueTest`.
- **Gates** on ff9fcf29a: suite with slow tests, without GUI tests, against the
  corpus, 1239 run, no failures, no skips; whole-project null check no errors, 13
  warnings; the yFiles unit 76 run, 6 skips, all of them the Robot tests. The GUI
  tests are not run on the merged tree (both sides touch `gui/`; each side was
  run by itself).
- Test merges of `gh952-assisted-install` (4c6ec9c9e) and
  `gh960-expression-arguments` (97574da61) into the merged tip show no textual
  conflict; neither was built or tested together with it.

## Found on the way, not touched

- An expression over a parameter of a function that is called with a constant fails
  at run time: `function fill(int y) { put(y + 1); } fill(4);` ends in an
  `ArrayIndexOutOfBoundsException` in `Valuator.setVarInfo` (index 0, empty stack),
  from `MatchCollector.extractBinding`. Independent of sequences, and on master
  (47a064551) as well: filed as gh #960, with a table of what fails and what does
  not. `put(y)` works, and so does the function when it is called with a variable.
  The fixture `junit/control/seqArgs` has a top-level variable for that reason.

- The point value of sort `string` has an empty symbol rather than `""`, so a state
  under point gives `Can't parse name=`. On master as well: gh #961, fixed in a session
  of its own off master.
- `Predicate_convert_valuenode` has no case for sort `user` (an assertion): gh #962,
  fixed in a session of its own off master.
- The Ecore export runs into the assertion in `defaultTypeName` for a `user`
  attribute: gh #963, fixed in a session of its own off master.
- `JavaUserAlgebra.isValidValue` was true for anything, and `TermStringAlgebra.ite`
  passed only its first argument to `newTerm`: both fixed by Arend on `userseq-sort`
  (c33b01bae, 95c87452b). The `ite` fix and the removal of the constructor
  `transform.Model(GrammarModel, AspectGraph)` (c4ea3b89a) are cherry-picked to master.
- A user operation could return a record with a null component, or (default family)
  null itself, which c33b01bae's `assert field != null` in `JavaUserAlgebra.toValidTerm`
  did not allow for. Found in the review of `userseq-sort`; repaired on
  `user-value-check` (2c761e5d7), merged into `userseq-user-ops`.
- The error message "Invalid edge types ... for creator variable" (`PatternTyper`)
  listed the types out of a hash set, so the golden of `rules/varTypes` shifted with
  every new sort. Repaired after the merge, on master since 2026-12-13 (b3c5b9dd6):
  the types are listed in the order of their text.

## Sample grammar for phase A

`user-types.gps` in the samples repository next to the code checkout
(`C:\Groove\samples`), made on 2026-12-01 for the review and for the manual to refer
to. It is an untracked directory there: the samples repository is on master and the
grammar needs phase A.

- The user classes are in the grammar, source next to class file, in `classes/user`
  (`Container`, `Stack`, `Queue`); the property is `userOperations=user.*`. A producer
  and a consumer share a buffer; 45 states, 92 transitions, 6 final states. The
  package `wrong` has one item per error message, disabled.
- **`GrammarsTest` is in the default suite and explores every grammar of that
  directory.** It passes on this branch and fails on master code for this grammar
  ("Prefix user should be followed by ':'"), so the default suite of a checkout on
  master fails until phase A is merged. Arend chose this placement knowing that.
- Not done: an entry in the README of the samples repository, and the zip.

## Next

1. **Merged**: all of it is on master since 2026-12-13 (44163de2a), and gh #942 is
   closed. The website branch `prepare-release-8_1_0` goes into `main` of the
   website repository at the release.
2. **At the release 8.1.0**: the pom `revision` (both poms) and the heading of the
   change log change together; the reference pages of the web manual are regenerated
   from the release build (`make-refs.sh`), and the figures if wanted
   (`make-figures.sh`, which needs a build of 8.1.0 for `user-seq.gps`).
3. Put to Arend and not answered, not to be asked again: that `let:xs = []` in a
   host graph needs its prefix. The manual says that it does.
4. Open from the slices: nothing under "Found on the way, not touched" (all of it
   is fixed); the later options of the design note, neither of them built:
   overloading of user operations (section 8; what has changed for it is in a
   comment of 2026-12-13 on gh #940) and guarded uses as knowledge (section 10,
   with its state on 2026-12-13).
