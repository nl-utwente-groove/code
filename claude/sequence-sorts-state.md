# Sequence sorts (gh #942): state before slice B4

Handoff state of 2026-12-08. The plan is
[sequence-sorts-user-typing-plan.md](sequence-sorts-user-typing-plan.md); this file says
where the work stands and what the slices so far settled. Start B4 from "Next" at the
end.

This is the compacted note. The record per slice (what was built in which order, the
gates of every slice, the history of the family restriction on user operations) is in
the version of 315547c05: `git show 315547c05:claude/sequence-sorts-state.md`.

## Where things stand

- **One branch.** Everything below is on `sequence-sorts`, not pushed and not on
  master; master (e56f81c61) is merged in. It holds phase A (gh #944, closed; slices A1
  to A4, recorded in section 9 of [user-value-typing.md](user-value-typing.md)) and of
  gh #942 (open, no comments) the slices B1 to B3, the user operations in all four
  families and the user point constant. Arend has reviewed the branch in part.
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
  builds the tree and `ExprTree.setSeqElems` the constant. Elements have to be
  constants of one sort (B5 lifts that).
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
  plan, the recommended option, taken without Arend): `AbstractSeqAlgebra.eq` goes
  through `sameElem`, which `JavaSeqAlgebra` and `BigSeqAlgebra` override for
  `REALSEQ`. Exact equality would be the removal of those two overrides.
- **A user operator hides the built-in sequence operators of its name, with a
  warning** (Arend, 2026-12-05). On fields of unknown sort `append(p, c)` keeps its
  user typing and `intseq:append(p, c)` asks for the built-in one
  (`ExprTree.toCallExprs`); where the sorts of the arguments are known they decide.
  The warning is per operation (`UserSignature.addOperator`), not per call: the typing
  of a call can only throw.
- **Per-sort sites**, for a further sort: `AspectKind` (kind, allowed kinds per role,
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
  of the sequence sort next to the generated `cAt` and `cSize`
  (`UserSignature.addSeqAccessors`); the reservation of the name is gone. The
  generated two do not depend on the position, since a user interface declares a
  field without one.
- **The help text** of a tail parameter says "any number of INT-typed expressions,
  or one INTSEQ-typed expression".
- **Tests.** `SequencePositionTest`; `UserFamilyTest.testBigSequences`,
  `testPointSequences`, `testTermSequences`; the fixture `junit/rules/userSeqOps`
  under `RuleApplicationTest` with its golden under `junit/rulecompilation/rules`
  (generated, one node per graph; its type graph declares a user attribute as a
  self-edge `user:p`); fixture classes `UserOpsSeqAny` and `UserTypeSeqPair`.
  `SequenceTailTest.testAccessorErrors` and some tests of `UserSignatureTest` were
  changed for the lifted restrictions.

## Found on the way, not touched

- The point value of sort `string` has an empty symbol rather than `""`, so a state
  under point gives `Can't parse name=`. On master as well.
- `Predicate_convert_valuenode` has no case for sort `user` (an assertion).
- `JavaUserAlgebra.isValidValue` is true for anything.
- `TermStringAlgebra.ite` passes only its first argument to `newTerm`.
- The Ecore export runs into the assertion in `defaultTypeName` for a `user`
  attribute.
- The error message of `RuleGraphMorphism.varTyping` lists two edge types out of a
  hash set; sorting them would stop the golden of `rules/varTypes` from shifting
  with every new sort.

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

1. B4, `elems`: one enumerator per sequence sort, ranging per position (plan,
   section 4: proposed as a rewrite in normalisation, `at(s, i)` with a fresh node
   `i = range(size(s))`; to be checked there: operator edges drawn by hand, and that
   the display keeps the unnormalised form). On a branch of its own off
   `sequence-sorts`.
2. Put to Arend and not answered, not needed so far: equality on `realseq` with
   tolerance (decision 6), and that `let:xs = []` in a host graph needs its prefix.
3. `CHANGES` and the web manual, together with those of phase A. The manual says that
   user operations need the default family, that a sequence is allowed in last
   position only and that the name of a sequence-valued field is reserved; all three
   go when the batch of this work is written (the website-updates list). The syntax
   help has no entry for the sequence prefixes (the constant syntax is on the sorts).
