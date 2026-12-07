# Sequence sorts (gh #942): state after the user operations in all families

Handoff state of 2026-12-05. The plan is
[sequence-sorts-user-typing-plan.md](sequence-sorts-user-typing-plan.md); this file says
where it stands and what slices B1 and B2 and the slice after them settled. Start B3
from here: "Next" at the end, and "User operations in all four families, as built"
for what B3 builds on.

## Where things stand

- Phase A (gh #944, slices A1 to A4, the checks on the names of user classes and the
  display of declared types as `user<Stack>`) is on branch `sequence-sorts`
  (d8c2bbfbe, master ecdd4dcf4 merged in); recorded in section 9 of
  [user-value-typing.md](user-value-typing.md). gh #944 is closed. Arend has reviewed
  the branch in part; it is not merged into master and not pushed.
- Slice B1 of gh #942, the sort `intseq` in all four algebra families, is on branch
  `intseq-sort`, off `sequence-sorts`, in two commits: the sort, and the fixture
  grammar with its tests; a third one has the warning for a user operation that hides
  a sequence operator. Awaiting review, not pushed. The issue is open and has no
  comments.
- Slice B2, the sorts `realseq`, `stringseq` and `boolseq` and the sort prefix on
  control arguments, is on branch `realseq-stringseq-boolseq-sorts`, off `intseq-sort`,
  in three commits: a fix of the symbol of a real constant, the sorts, the prefix.
  Awaiting review, not pushed.
- User operations in all four algebra families are on branch `user-ops-all-families`,
  off `realseq-stringseq-boolseq-sorts`. Awaiting review, not pushed.
- Gates on B1: suite with slow tests, without GUI tests, 1089 run, no failures, 2
  skips (`GrammarsTest`, worktree); `GrammarsTest` against the corpus
  (`groove.grammars.dir`, `groove.samples.dir`) passes; whole-project null check 13
  warnings, the baseline; yFiles backend 74 run, 6 Robot skips; GUI tests 23 in 8
  classes, no failures. After the commit with the warning, which is outside `gui/` and
  off the exploration path: default suite 1051 run, no failures, 2 skips; `GrammarsTest`
  against the corpus; null check of the touched files.

## B1 as built

Decided by Arend on 2026-12-05: constants `[1, 2, 3]`, all four families, `concat`
keeps name and symbol with a reworded help text, `size` and `at` in the signature of
the sequence sort.

- **Signature.** `GSignature` has a type variable `ELEM` after `MAIN`, and the
  operators `size`, `at`, `append`, `replace` as throwing defaults next to `concat`.
  Per sequence sort a thin signature interface (`IntSeqSignature`): the abstract
  redeclarations of the seven operators (`eq` and `neq` included), `getSort`, the
  constant `EMPTY` and the `Op` enum. The four older signature classes pass `Void`
  for `ELEM`. `Algebras` knows `ELEM` for the help texts.
- **Sort.** A sort has an optional element sort (`isSequence`, `getElementSort`,
  `getSeqSort`); `createSeqConstant` and `denotesSeq` serve every sequence sort.
  `Sort.toSort(IntSeq.class)` is `INTSEQ`. New sorts go at the end of the enum:
  `ExprTree.toCallExprs` relies on the sequence sorts coming after `USER`.
- **Algebras.** Generic, one class per family, an instance per sort: `SeqAlgebra`
  (sealed; name, sort, element algebra looked up through the family),
  `AbstractSeqAlgebra` (the operators over five hooks) with `JavaSeqAlgebra` and
  `BigSeqAlgebra`, `PointSeqAlgebra`, `TermSeqAlgebra`. The one place that knows which
  carrier belongs to which sort is `JavaSeqAlgebra.newSeq` and `isSeq`; the point
  value is in `PointSeqAlgebra`. Values: `IntSeq` (default), `ValueSeq` (big; a
  sort-tagged list), `IntSeq.of()` (point), terms. Names `intseq`, `bintseq`,
  `pintseq`, `tintseq`. Error symbol `NaIS`.
- **Constants and syntax.** `Constant` holds a list of element constants; the symbol
  is `[1, 2, 3]`. The scanner has `LSQUARE` and `RSQUARE`; `ExprTreeParser.parseSequence`
  builds the tree and `ExprTree.setSeqElems` the constant. Elements have to be
  constants of one sort (B5 lifts that). `[]` is typed by a prefix or by its context:
  `ExprTree.toExpressions` offers the empty constant of every sequence sort.
- **Per-sort sites**, done by an Opus sub-agent: `AspectKind` (kind, allowed kinds per
  role, `computeHelp`), `AspectContent.ContentKind`, `CtrlType`, `Ctrl.g` and
  `CtrlChecker.g` (type `intseq`, literal `[1, -2]`), `CtrlTokenMaker`, `Look`,
  `RandomOracle` (length under 10, random elements), `Predicate_convert_valuenode` (a
  Prolog list of integers), `GraphsToEcore` (a sequence attribute is an export error).
  `EcoreToGraphs` needed nothing. Tests with per-sort code: `ExpressionTest`,
  `OperationTest`, `RegExprTyperTest` (lists the data type nodes), and the golden of
  `rules/varTypes`, see below. `AlgebrasTest` and `PointAlgebraTest` loop over the
  sorts.
- **Tests.** `SequenceSortTest` (sort, constants, typing, printing, the four
  families, error values), `AspectGraphTest.testIntSeqAspect`,
  `ProgramBuildTest.testIntSeqArgs`, the fixture `junit/rules/sequences` under
  `RuleApplicationTest` (default and big family) and `SequenceExplorationTest`
  (351 states, 1851 transitions; 3 under the point family). The fixture is generated:
  its graphs were written by a script, not drawn, and have a grid layout.

**Decisions taken while building.** Arend answered the first two on 2026-12-05; the
others he has seen and not commented on.

- **A user operator hides the built-in sequence operators of its name, with a
  warning.**
  `SequenceTailTest.testUnsortedArguments` failed on `append(p,c)`, a user operation
  on fields of unknown sort, which got a second typing through the new `append`. The
  call keeps its user typing; `intseq:append(p, c)` asks for the built-in one. Where
  the sorts of the arguments are known they decide as before. This is in
  `ExprTree.toCallExprs`, and is the same idea as the element reading of B3. The test
  passes unmodified. Arend: such a user operator should receive at least a warning.
  Built: `UserSignature.addOperator` adds a warning to the result of the check of the
  user classes for an operation that has the name of an operator of a sequence sort,
  naming the prefixed form of the built-in one. It is per operation and not per call:
  the typing of a call (`toCallExprs`) can only throw, it has no channel for a warning.
- **`[]` in control.** Typed by its context like everywhere, and with one sequence
  sort that always works. Arguments are parsed before the signature of the call is
  known (`CtrlHelper.checkInArg`), and control has no sort prefix, so with a second
  sequence sort a bare `[]` as an argument becomes "does not have a unique type".
  Arend: a sort prefix in control is the way to go. Built in B2, see there. Typing
  a bare `[]` against the formal parameter can come on top later, as a convenience;
  it does not reach a `[]` inside an expression, which the prefix does.
- **No `ite` and no `toString` on sequences**: neither is in the plan.
- **Ecore export** refuses a sequence attribute; `user` attributes still run into the
  assertion in `defaultTypeName`.
- **B1 has a branch of its own**, so that `sequence-sorts` stays free for the review of
  phase A.

**Found on the way:**

- A new sort adds a data type node to every type graph (`TypeFactory`), which shifts
  the numbers of the type nodes. The golden of `rules/varTypes` changed for that
  reason alone: an error message lists two edge types out of a hash set
  (`RuleGraphMorphism.varTyping`), now in the other order. B2 will shift them three
  more times; sorting the types in that message would end it, and is not done here.
- A unary minus before a constant that is not a number threw
  `Exceptions.unreachable()` in `ExprTreeParser.parsePrefixed`, for `-"a"` already;
  it is a typing error now.
- `TermStringAlgebra.ite` passes only its first argument to `newTerm`. Not touched.
- A fixture that is explored under the point family has to be finite there: every
  test holds, so a rule that creates nodes under a test on a value never stops.

**Open:** `CHANGES` and the web manual, together with those of phase A; the syntax
help of the `intseq:` prefix has no entry of its own (the constant syntax is on
`Sort.INTSEQ`); the review.

**User operations and the algebra families.** Arend asked where the claim came from
that some families are not supported. It is not a claim of infeasibility; it is what
the code says, and the sessions repeated it:

- 2024-01 and 02, the first version of user operations: `AlgebraFamily` exempts `user`
  from the completeness check outside the default family, and a check on the
  `userOperations` property refuses families ("User-defined operations cannot be used
  with ..."). As gh #937 found it, the term and big families were refused and the
  point family passed.
- 2026-02: the user algebra is registered for the term family as well. It is the same
  object as in the default family and computes with Java values.
- 2026-11-13, gh #937: under the point family a grammar with user values failed with a
  null pointer, there being no user algebra. The issue named two fixes, to reject the
  point family or to give it a user algebra, and the session took the first: the
  property check and the algebra setting of an exploration now reject every family but
  the default one, term included, "as the manual and the property check say".
- The plan then wrote "`userseq` exists in the default family only, as `user` does",
  and offered in decision 7 to leave a family out.

Nothing stands in the way of the other families. Point: one point value of sort
`user`, and a user operation yields the point value of its result sort without being
invoked. Big: the arguments are converted to Java values where a user operation or
constructor is called, and results back; a user value holds Java values in its
components whatever the family, so precision ends there, and a value that does not
fit should give the error value. Term: an application builds a term, as for the other
sorts. None of this is part of B1 or B2, which do not touch user classes. It is the
precondition for B3 and phase C to hold in all four families; left as it is, the
sequence sorts exist in every family and user operations on them in the default one.

## B2 as built

Built on 2026-12-05, the replication by an Opus sub-agent. Three commits on
`realseq-stringseq-boolseq-sorts`.

- **The sorts.** `REALSEQ`, `STRINGSEQ`, `BOOLSEQ` after `INTSEQ` in `Sort`; error
  symbols `NaRS`, `NaSS`, `NaBS`; `RealSeqSignature`, `StringSeqSignature`,
  `BoolSeqSignature`; an instance per sort of the four algebra classes. `Operator` and
  `Algebras` needed nothing: the signatures redeclare every operator with type
  variables that carry sort names, and `ELEM` never reaches the lookup. The per-sort
  sites are those of B1. `Predicate_convert_valuenode` and `RandomOracle` have a
  recursive helper per value instead of a case per sequence sort.
- **Equality on `realseq`** has the tolerance of `==` on `real`: decision 6 of the
  plan, the recommended option, taken without Arend. `AbstractSeqAlgebra.eq` compares
  lengths and then positions through `sameElem`, which `JavaSeqAlgebra` and
  `BigSeqAlgebra` override for `REALSEQ`. Exact equality would be the removal of
  those two overrides.
- **The symbol of a real constant** (first commit): `Constant(BigDecimal)` appended a
  point to `2.0`, giving `2.0.`. Reachable before through `-2.0`, but nothing parsed
  it back until the constants of `realseq`.
- **`[]` has no sort of its own any more.** `ExprTree.toExpressions` offers four. In a
  context that has a sort nothing changed (`append([], 2)`, `xs + []`, a node
  `realseq:[]`). It needs a prefix:
  - in `let:xs = []` in a host graph, where the declared type of the attribute is not
    consulted (the fixture graph `push-0` was written that way; it has `intseq:[]`
    now). Typing a `let` in a host graph from the type graph would lift this; not
    done, and not asked for.
  - as `append(p, c)` and the like on fields of unknown sort, which used to be the
    operator of `intseq` for want of another.
  - as an argument on its own in control.
- **Sort prefix in control.** `in_atom` in `Ctrl.g` has the alternative
  `sort_prefix COLON in_atom`, with the tree `^(ARG_SORT sort_prefix in_atom)`; the
  same in `CtrlChecker.g`. It is on `in_atom` and not on `in_arg` because that is
  where `ExprTreeParser` binds a prefix: `intseq:[] + [1]` is `(intseq:[]) + [1]`.
  On an operator invocation the prefix is the sort that declares the operator, as in
  rules, so `real:(real) 1` is an error. `CtrlHelper.checkInArg` skips a constant
  that is a part of an argument (`isNestedArg`): the checker types the parts of an
  argument on their own, which a `[]` does not survive, under its own prefix
  either. So in control `f(append([], 1))` and `f([] + [1])` are typed by their
  context, `f([])` wants `f(intseq:[])`, and an invocation inside an argument is
  still typed on its own (`concat([], [])` inside another call wants a prefix).
  Tests: `ProgramBuildTest.testSortPrefixArgs`.
- **The printed form of `[]`** stays without prefix. The one place that parses a
  printed constant back, `Aspect.newAspect`, does so under the aspect of its sort,
  and a prefix in `Constant.createParseString` would give `intseq:intseq:[]` there.
  The label of a call shows `[]` for the empty sequence of any sort; it is not parsed.
- **Tests.** `SequenceSortTest` loops over the sorts (the params artifact of JUnit is
  not on the test class path) and has the tolerance test;
  `ProgramBuildTest.testOtherSeqArgs`, `AspectGraphTest.testOtherSeqAspects`;
  `ExpressionTest`, `OperationTest`, `RegExprTyperTest` extended. The fixture grammar
  has no attribute of the new sorts. The golden of `rules/varTypes` shifted again.
- **Gates.** On the three commits together: suite with slow tests, without GUI tests
  and with the corpus (`groove.grammars.dir`, `groove.samples.dir`), 1124 run, no
  failures, no skips (that sum is over all reports in `target`, so it has the 23 GUI
  tests of the separate run in it: the suite itself ran 1101); whole-project null check 13 warnings, the baseline; yFiles
  backend 74 run, 6 Robot skips. The second commit was not built on its own. GUI
  tests (the slice touches `CtrlTokenMaker` and `Look`, a line per sort each): 23 in
  8 classes. The first run had five timeouts of 60 seconds in `LTSBackgroundGuiTest`
  (1) and `SimulatorGuiTest` (4), with no exception in the log; a rerun of those two
  classes passed in seconds. So every class has passed on the final tree, but not in
  one run, and the cause of the timeouts is not established (the desktop was in use).

## User operations in all four families, as built

Built on 2026-12-05, on branch `user-ops-all-families`, on Arend's decision of that day.
The history of the restriction is at the end of "B1 as built".

- **Host graphs are built in the term family.** `HostModelMorphism` gives every host
  graph of a grammar the values of the term family, and `GTS` converts the start
  graph to the family of the exploration (`HostGraph.clone`, through the term of each
  value). The user algebra registered for the term family was the one of the default
  family, so a "term" host graph held instances of the user types, and a constructor
  ran when the model was built. This is why the term family could not be left for
  later: its user values are those of every start graph.
- **The algebras.** `UserAlgebra<T>` is the sealed base (the sort, and the static
  `toDisplayString` methods of `@UserDisplay`). `JavaUserAlgebra` is the former
  `UserAlgebra`, with an instance for the default family (`DEFAULT`, name `user`) and
  one for the big family (`BIG`, name `buser`): a user value is an instance of a user
  type in both. `PointUserAlgebra` (`puser`) has one value, the record `Point`.
  `TermUserAlgebra` (`tuser`) has the terms of sort `user`. `AlgebraFamily` has no
  exemption for `user` in its completeness check any more.
- **The operations** are in `AlgebraFamily.UserOperation.invoke`, per family:
  - default: as before (`invokeJava`).
  - big: the arguments are converted by `Algebra.toJavaValueExact`, which is new: the
    Java value, or an `IllegalArgumentException` for an integer outside `int`, a real
    that is infinite as a `double`, or a sequence with such an element. The outcome
    is converted back by `toValueFromJava`. A failure is the error value of the
    result sort. `toJavaValue`, which wraps around, is not changed. A user constant
    is evaluated in the family of the algebra, so `UserTypeIntBool(100000000000000000000, true)`
    in a host graph is an error value under big.
  - point: the point value of the result sort, nothing invoked.
  - term: `TermUserAlgebra.newTerm`. A constructor applied to constants is the user
    `Constant`, so that a value in a start graph and one that a rule builds are the
    same value; anything else is a `CallExpr`. Nothing is invoked or simplified,
    as for the other sorts.
- **The rejections of gh #937 are gone**: the family test in the check of the
  `userOperations` property and `ConfiguredExploreType.checkAlgebra`.
- **Printed form.** The symbol of a user constant in the term family is the compact
  one of the default family (`UserTypeDisplay("a.zip","x/y",3)`, commas without
  spaces), built from the constant; otherwise an error message of the type graph and
  a saved start graph would have changed. A real component prints as the constant
  has it, which can differ from `Double.toString` in the last digits.
- **`UserSignature.getValueSet`** takes a term as well; the check of a host graph
  value against the declared type of its attribute (`TypeGraph.checkUserType`) sees
  constants now.
- **Tests.** `UserFamilyTest` (the four families at the level of the algebra: values,
  operations, out of range, symbols and terms). `RuleApplicationTest`:
  `testUserOpsBig` (the fixture `rules/userOps` with its expected graphs),
  `testUserOpsPoint` and `testUserOpsTerm` (every enabled rule matched and applied,
  no comparison; three rules are rejected under term for their enumerator).
  `OverridesTest.testAlgebraOverrideWithUserOperations` (poly-growth: big as default,
  20 states; point 2 states; term refused for `range`, not for the user operations).
  `UserDisplayTest` takes its state in the default family.
- **Gates.** Suite with slow tests, without GUI tests and with the corpus: 1109 run
  (1101 and the 8 new tests), no failures, no skips. Whole-project null check: no
  errors, 13 warnings, the baseline, none in a touched file. Determinism check:
  `DeterminismTest` 3 and `CacheReconstructionTest` 5 pass, nothing on the checklist
  for the touched files. No yFiles backend and no GUI tests: nothing under `gui/` is
  touched.

**The user point constant `AnyU`, as built.** Decided by Arend on 2026-12-07, with
the symbol; built that day on branch `user-point-constant`, off `sequence-sorts`
(d77d95160, which by then held everything above: the branches `intseq-sort`,
`realseq-stringseq-boolseq-sorts` and `user-ops-all-families` are merged into it and
gone). It settles the point of this slice in item 2 of "Next". B3 is built in
parallel, on a branch of its own off the same commit, so the two need a merge.

- **The problem.** The point value of sort `user` had no constant: the point values
  of the other sorts are values of the default family (`0`, `false`, the empty string
  and sequence), and no user type has a value that could stand for the others. Its
  symbol was `_` and its term a variable of that name, so a state with such a value
  did not convert to an aspect graph (`Can't parse p=_`).
- **The constant.** `Keywords.ANYU`, reserved, next to `NaU`. `Constant.userPoint()`
  is a valid constant of sort `user` without a constructor call: `getUserRepr()` is
  null for it, as for the error constant, so every caller tests `isUserPoint()`
  first; it is represented by its symbol for `equals` and `hashCode`.
  `Sort.USER.denotesValidValue` is true for the name, which is what makes the scanner
  yield a constant for it; `createValidConstant` returns it. It reads `user:AnyU` and
  `let:p=AnyU`, and can be an argument of a constructor call.
- **Where it is allowed** (Arend, 2026-12-07, in two steps: first "a run-time
  construct only", refused in every host graph, then "valid in a start graph under
  the point algebra after all"): in states under point, and in a host graph of a
  grammar that has the point family, so that a saved state is a start graph there.
  Not in a host graph under another family (default, big, term, or no grammar),
  not in a rule and not in a control program; the message is
  `Constant.USER_POINT_ERROR`. `Expression.hasUserPoint()` finds it, also as an
  argument. The three places:
  - host graphs: `HostModelMorphism.checkUserPoint`, on the value nodes of the
    normalised graph, unless the family of the grammar is point. Not in
    `AspectNode`, where the error constants are reported: the aspect graph does
    not know the family.
  - rules: `PatternBuilder.computeNodeImage`, where a value node gets its constant.
  - control: `CtrlHelper.checkInArg`. By itself `AnyU` is an identifier to the
    control lexer and is reported as an undeclared variable; inside an argument
    (`push(AnyU, 1)`, `user:AnyU`) the expression parser reads it as the constant,
    also when a variable of that name is declared, so both messages can appear.
  The family is that of the grammar properties. An exploration that overrides the
  family to point runs on a derived model with the property changed
  (`GrammarModel.toGrammar(AlgebraFamily)`), in which the start graph is accepted,
  while the grammar as loaded reports it; whether the Simulator and the Generator
  get as far as the override with such a grammar is not tried.
- **Per family.** Point: the constant of the point value (`toTerm`, `toSymbol`).
  Term: itself, which is what a host graph of a point grammar holds until the GTS
  converts it. Default and big: no value, `JavaUserAlgebra.toValueFromConstant`
  gives the error value of the sort; that only happens when a state under point is
  converted to one of those families.
- **Typing.** As a value it is of no user type: `UserSignature.getValueSet` is null
  for it, so the declared type of an attribute is not checked against it in a host
  graph (`let:s = AnyU` with `s` a stack is accepted under point). In an expression
  `getTypeSet` gives it all user types, as it does for the error constant.
- **Not done.** A user type named `AnyU` is not reported, as one named `NaU` is not.
  The Viewer and Imager, which have no grammar, report a saved point state if they
  build a host model for it (not looked at). No syntax help: the
  error symbols have none either. Not tried in the Simulator.
- **Tests.** `UserFamilyTest.testUserPointConstant` (parsing, value per family, the
  constant as an argument, typing), `OverridesTest.testUserPointState` (poly-growth
  under point: the start state converts without errors and reads `let:p=AnyU`; the
  saved state is a host graph under point and is refused under the three other
  families), `UserTypeAttributeTest.testUserPoint` (host graph per family, with a
  declared attribute; rule) and
  `UserTypeControlTest.testUserPoint` (control arguments).
- **Gates.** After the last commit: suite with slow tests, without GUI tests and with
  the corpus: 1113 run (1109 and the 4 new tests), no failures, no skips. Whole-project null check: no
  errors, 13 warnings, the baseline, none in a touched file. Determinism check:
  `DeterminismTest` 3 and `CacheReconstructionTest` 5 pass; the constant enters
  `hashCode` by its symbol. No yFiles backend and no GUI tests: nothing under `gui/`
  is touched.

**Found on the way:**

- The point value of sort `string` has the same problem today: its symbol is empty
  rather than `""`, and a state gives `Can't parse name=` (`let:name=`). On master
  as well; not touched.
- `Predicate_convert_valuenode` has no case for sort `user` (an assertion). Not
  touched.
- `JavaUserAlgebra.isValidValue` is true for anything, as it was.

## Sample grammar for phase A

`user-types.gps` in the samples repository next to the code checkout
(`C:\Groove\samples`), made on 2026-12-01 for the review and for the manual to refer
to. It is an untracked directory there: not committed, since the samples repository
is on master and the grammar needs phase A.

- The user classes are in the grammar, source next to class file, in
  `classes/user`: the interface `Container` and the user types `Stack` and `Queue`
  of the manual's section on user interfaces, with `pop` added and `reverse` on
  stacks only. Compiled with `--release 21` against the build of this branch; the
  property is `userOperations=user.*`.
- A producer and a consumer share a buffer. The type graph declares
  `user=Container:content` on the buffer and `user=Stack:taken` on the consumer; the
  rules `load`, `snapshot` and `report` have declared parameter nodes; the control
  program `main` fills the buffer with a stack or a queue and has a variable
  `user<Stack> taken`. Exploration: 45 states, 92 transitions, 6 final states (five
  orders through the stack, one through the queue).
- The package `wrong` has one item per error message: four disabled rules, a host
  graph and a control program that is not active. Enabled in a copy, they gave the
  errors their remarks announce.
- **`GrammarsTest` is in the default suite and explores every grammar of that
  directory.** It passes on this branch and fails on master code for this grammar
  ("Prefix user should be followed by ':'"), so the default suite of a checkout on
  master fails until phase A is merged. Arend chose this placement knowing that.
- Not done: an entry in the README of the samples repository, which lists two of
  the samples only, and the zip.

## Next

1. B3, user operations with sequence types in any position (plan, section 4), on a
   branch of its own off `user-ops-all-families`. The element reading of a tail
   argument is in `ExprTree.toCallExprs`, next to the hiding of sequence operators by
   a user operator. It has to hold in all four families, which
   `AlgebraFamily.UserOperation` now makes a matter of conversion: under big a
   sequence argument is a `ValueSeq` that `toJavaValueExact` turns into the `Seq` of
   the user method, and a sequence result goes back through `toValueFromJava` of the
   sequence algebra; under point and term nothing is invoked. `packTail` and
   `accessSeq` run on Java values in every family that invokes. `UserFamilyTest`
   is the place for the family tests of B3.
2. To confirm with Arend, from B2: equality on `realseq` with tolerance (decision 6),
   and that `let:xs = []` in a host graph needs its prefix. From this slice: the
   point value of sort `user` in a state, above.
3. The web manual says that user operations need the default family; that sentence
   goes when the batch of this work is written (the website-updates list).
