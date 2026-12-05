# Sequence sorts (gh #942): state after slice B2

Handoff state of 2026-12-05. The plan is
[sequence-sorts-user-typing-plan.md](sequence-sorts-user-typing-plan.md); this file says
where it stands and what slices B1 and B2 settled. Start B3 from here, after the
decision under "Next".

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
  failures, no skips; whole-project null check 13 warnings, the baseline; yFiles
  backend 74 run, 6 Robot skips. The second commit was not built on its own. GUI
  tests (the slice touches `CtrlTokenMaker` and `Look`, a line per sort each): 23 in
  8 classes. The first run had five timeouts of 60 seconds in `LTSBackgroundGuiTest`
  (1) and `SimulatorGuiTest` (4), with no exception in the log; a rerun of those two
  classes passed in seconds. So every class has passed on the final tree, but not in
  one run, and the cause of the timeouts is not established (the desktop was in use).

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

1. **User operations under all four algebra families.** Decided by Arend on
   2026-12-05: user operations are to be supported under every family, and B3 goes
   ahead on that understanding. It is not built: today the `userOperations` property
   check and the algebra setting of an exploration reject every family but the
   default one (gh #937), `AlgebraFamily` registers `UserAlgebra` for the default
   and the term family only, and that instance computes with Java values in both.
   What each family takes is at the end of "B1 as built": a point value of sort
   `user` and results without invocation (point); conversion of the arguments to
   Java values and of the results back, with the error value for what does not fit
   (big); a term per application (term). A slice of its own, on a branch of its own
   off `realseq-stringseq-boolseq-sorts`, before B3; the tests of gh #937 that pin
   the rejections go with it, and the manual says the default family only.
2. B3, user operations with sequence types in any position (plan, section 4). The
   element reading of a tail argument is in `ExprTree.toCallExprs`, next to the
   hiding of sequence operators by a user operator.
3. To confirm with Arend, from B2: equality on `realseq` with tolerance (decision 6),
   and that `let:xs = []` in a host graph needs its prefix.
