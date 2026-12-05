# Sequence sorts (gh #942): state before phase B

Handoff state of 2026-11-30, on branch `sequence-sorts`. The plan is
[sequence-sorts-user-typing-plan.md](sequence-sorts-user-typing-plan.md); this file says
where it stands, what a readiness check found, and corrects the plan's facts for
slice B1. Start phase B from here.

## Where things stand

- Phase A (gh #944, slices A1 to A4 and the checks on the names of user classes) is
  built on this branch, tip 74bc636c8; recorded in section 9 of
  [user-value-typing.md](user-value-typing.md). gh #944 is closed. The branch is not
  reviewed, not merged and not pushed.
- Nothing of gh #942 is built. The issue is open and has no comments.
- The branch is cut from master at 4ecad2453 and is ten commits behind it (master at
  ba3e99951). A merge of master is clean: one file in common, `gui/look/LabelValue.java`,
  merged automatically.

## Readiness check, 2026-11-30

Gates on a trial merge of master into the branch tip (detached, thrown away again):

| Gate | Result |
|---|---|
| Suite with slow tests, without GUI tests | 1067 run, 1 failure, 2 skips (`GrammarsTest`, worktree) |
| Null check, whole project | 13 warnings, the baseline |
| yFiles backend | 74 run, 6 Robot skips |
| GUI tests | not run on the trial merge; run on the branch on 2026-12-04, at 660cfb869: 23 in 8 classes, no failures |

**The failure is master's.** `ImagerTest.testUnavailableBackend` fails on plain master
at ba3e99951 too (1033 run, 1 failure), and passes when the class runs alone. The
imager changes a display option (`Imager.toExportable`), the option's
`OptionRefreshListener` refreshes a graph view that an earlier test left registered,
and that view holds a user value whose classes the imager's grammar has unloaded since:
`AlgebraFamily.getOperation` returns null and `compute` dereferences it. The view is
the preview canvas of `UserDisplayViewTest`. On the branch alone the suite is green (1058 run,
2026-11-25): the display of user values in the imager came with gh #948, on master.
Not fixed here, as it is not this branch's concern: the fix went to master on
2026-12-04 (the test detaches its canvases, and a graph preview dialog detaches its
canvas when closed), and reaches this branch with the merge of master.

**Decisions that B1 needs.** Section 7 of the plan says none is needed before phase B.
That is wrong for three of them:

- 3, operator names. New facts: `concat` exists in `GSignature` as the string
  concatenation, with the symbol `+` and a help text about strings; an operator of that
  name on sequences gets both, since the annotations are per method of `GSignature` and
  not per sort. And `size` and `at` on four sorts all yield the same result sort for an
  argument of unknown sort, which the typing reports as ambiguous (it keys the
  candidates by result sort, `ExprTree.toCallExprs`).
- 4, constant syntax. Neither the expression scanner (`ATermTreeParser`) nor `Ctrl.g`
  has a bracket token, so `[1, 2, 3]` is scanner work in both, and `Constant` needs a
  representation for it.
- 7, algebra families. All four are forced: `AlgebraFamily.checkCompleteness` throws at
  class initialisation unless every family has an algebra for every sort, `user`
  outside the default family being the one exemption. Leaving a family out means
  widening that exemption.

Decision 2 (release) decides the grammar version only: 3.13 is the current one since
A2, so sequences released together with phase A need no new version. Decision 6
(equality on `realseq`) comes up in B2, 5 in B5, 8 in phase C.

**Open from phase A**, none of it in the way of B1: the review of the branch;
`CHANGES` and the web manual. The deviation of A4 from the design note (declared type
not in `CtrlVar`) is settled: Arend confirmed it on 2026-11-30. The GUI tests, which
had not been run since A2, were run on 2026-12-04, after the display of a declared
type was changed to `user<Stack>` (section 9 of the design note).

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

## Corrections to section 4 of the plan

The plan's code facts were reread by a sub-agent on the trial merge, with file and line
references; the ones marked * I reread myself.

- **A generic signature is not possible; a generic algebra is.** `Sort` holds one
  signature class, the `Op` enum of an operator has to sit in a class that declares
  the operator method itself (`Operator.getOperatorMethod` reads `getDeclaredMethods`*),
  and the type variables of that class have to be named after sorts
  (`Algebras.checkSignatureConsistency`*). So there is one thin signature class per
  sequence sort, with its abstract redeclarations and its `Op` enum. Every operator
  also has to be declared in `GSignature`, where the annotations are looked up
  (`Operator`, constructor*); `at`, `append` and `replace` have a position of the
  element sort, for which `GSignature` needs a type variable of its own, which touches
  the `implements` line of the four existing signature classes. On the algebra side
  nothing requires an algebra to extend the signature class of its sort: the family
  registers instances by `getSort()` and finds the operations by method name. One
  sequence algebra class per family, instantiated per sort over
  `getFamily().getAlgebra(elementSort)`, looked up lazily, is feasible: four thin
  signatures and four algebra classes instead of four and sixteen. Not compiled.
- **Equality is not inherited.** `==` and `!=` are the operators `eq` and `neq`, which
  every signature class redeclares and every family implements.
- **Layering fails at run time, not at compile time.** The one exhaustive switch over
  `Sort` in the main sources is `Constant.getRepr`*; what forbids a sort without its
  algebras and aspect kind is `checkCompleteness`*, the assertion in
  `Aspect.getAspect(Sort)` and the `default` that throws in `AspectKind.computeHelp`.
  The conclusion stands: slices per sort.
- **B1 is 17 files with explicit per-sort code, not some 45**, next to the new
  signature and algebra classes: `Sort`, `GSignature`, `AlgebraFamily`, `Constant`,
  `util/Keywords`, `ATermTreeParser`, `AspectKind` (the kind, `computeHelp`, the
  allowed kinds per graph role), `AspectContent.ContentKind`, `CtrlType`, `Ctrl.g`,
  `CtrlChecker.g`, `gui/display/CtrlTokenMaker`, `gui/look/Look`, `RandomOracle`,
  `Predicate_convert_valuenode`, `EcoreToGraphs`, `GraphsToEcore`. The data type nodes
  of type graphs (`TypeFactory`, `TypeLabel`) and the lines of `LabelValue` follow
  `Sort.values()` by themselves, and `AspectEditorTab` has no per-sort code. Tests with
  per-sort code: `ExpressionTest` (exhaustive switch), `OperationTest` (sample values
  for every operator in every family), `AlgebrasTest` (unique algebra names),
  `PointAlgebraTest` (a point value distinct from those of the other sorts). The yFiles
  unit has none.
- **`Look` and `CtrlTokenMaker` are under `gui/`**, so B1 falls under the GUI test gate
  and, for `gui/look`, the yFiles backend gate.
- **Ecore has no refusal to copy.** A `user` attribute is not refused by the exporter:
  it runs into an assertion in `EcoreToGraphs.defaultTypeName`. Refusing sequence
  attributes is new code, and is missing for `user` as well.
- **Prolog**: `convert_valuenode` ends in `assert false` for a sort it does not know,
  `user` included.
- **User operations** recognise a trailing `IntSeq` and so on in `Operator.getTailType`,
  before the sort of a parameter is looked up, so letting `Sort.toSort` map the
  carriers to the new sorts in B1 does not change them. A user operation named like a
  built-in one is not refused; the two meet in the typing and are told apart by the
  sorts of their arguments.
- The carriers have `with` and `append`, and no concatenation.

## Next

1. Arend: decisions 3, 4 and 7; whether master is merged into the branch before B1.
2. The review and merge of `imager-stale-view-refresh`, which fixes the failure of
   `ImagerTest` on master.
3. B1, the `intseq` pilot. Its first step is the signature shape above, tried in code:
   the element type variable on `GSignature`, one thin signature, one algebra class
   for the default family.
