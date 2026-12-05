# Sequence sorts (gh #942): state before phase B

Handoff state of 2026-11-30, brought up to date on 2026-12-05, on branch `sequence-sorts`. The plan is
[sequence-sorts-user-typing-plan.md](sequence-sorts-user-typing-plan.md); this file says
where it stands, what a readiness check found, and corrects the plan's facts for
slice B1. Start phase B from here.

## Where things stand

- Phase A (gh #944, slices A1 to A4, the checks on the names of user classes and the
  display of declared types as `user<Stack>`) is built on this branch; recorded in
  section 9 of [user-value-typing.md](user-value-typing.md). gh #944 is closed. Arend
  has reviewed the branch in part; it is not merged into master and not pushed.
- Nothing of gh #942 is built. The issue is open and has no comments.
- Master (ecdd4dcf4) was merged into the branch on 2026-12-05, without conflicts. Gates
  on the merge: suite with slow tests and the grammar corpus (`groove.samples.dir`,
  `groove.grammars.dir`) 1070 run, no failures, no skips; whole-project null check 13
  warnings, the baseline; yFiles backend 74 run, 6 Robot skips. The GUI tests were not
  run on the merge; they passed on the branch and on master before it.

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
That was wrong for three of them, which Arend took up on 2026-12-05. On `concat`, the
constant syntax and the families the decision is his; on where `size` and `at` are
declared he asked for a proposal, which is below and awaits his answer.

- **3, operator names: `size`, `at`, `append`, `replace`, `concat`, each declared in
  the signature of its sequence sort.** `concat` exists in `GSignature` as the string
  concatenation, with the symbol `+` and a help text about strings; the annotations
  are per method of `GSignature` and not per sort, so sequences get the `+` as well,
  and the help text is to be reworded to cover both.
  `size` has the result sort `int` for all four sequence sorts. A call is typed by
  trying every operator of that name and keeping one typing per result sort
  (`ExprTree.toCallExprs`), so `size(xs)` is "ambiguous: add type prefixes" when the
  sort of `xs` is not known, which is a field in a grammar without type graph. That is
  what `==`, `<` and `toString` do today, which have one result sort over all sorts,
  and it is cured the same way, by a type graph or by `intseq:size(xs)`. `at` has the
  element sort as its result, a different one per sequence sort, and is not ambiguous
  in this sense: an earlier version of this note had that wrong.
  Declaring `size` in `int` and `at` in the element sorts, which Arend asked about, is
  not proposed. A signature class declares an operator name once ("Operator
  overloading for 'int:size' not allowed", `Operator.getOperatorMethod`) and an
  operator is identified by declaring sort and name, so `int` cannot hold four `size`s.
  `at` could go to the element sorts, one each, but nothing is gained: the candidates
  are collected by name over all sorts wherever they are declared, the prefix that
  disambiguates is the declaring sort and would then read `int:at(xs, i)`, the help
  would list `at` under `int`, and the implementation would move from one sequence
  algebra per family into the sixteen algebra classes of the element sorts.
- **4, constant syntax: `[1, 2, 3]` and `[]` after the prefix**, also as the printed
  form of a sequence outside a tail. Neither the expression scanner (`ATermTreeParser`)
  nor `Ctrl.g` has a bracket token, so it is scanner work in both, and `Constant` needs
  a representation for it. `[]` has no sort of its own: like an identifier of unknown
  sort it is typed by its context or by a prefix.
- **7, algebra families: all four, from B1 on.** They are forced anyway:
  `AlgebraFamily.checkCompleteness` throws at class initialisation unless every family
  has an algebra for every sort, `user` outside the default family being the one
  exemption. The carriers `IntSeq` and so on hold Java values, so they serve the
  default family only: the big family needs sequences of its own values, the point
  family a point value of its own per sequence sort, and the term family builds terms.

Decision 2 (release) decides the grammar version only: 3.13 is the current one since
A2, so sequences released together with phase A need no new version. Decision 6
(equality on `realseq`) comes up in B2, 5 in B5, 8 in phase C.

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

1. Arend: whether `size` and `at` stay in the sequence signatures, as proposed above.
2. B1, the `intseq` pilot, in all four families. Its first step is the signature shape
   below, tried in code: the element type variable on `GSignature`, one thin
   signature, one algebra class for the default family.
3. Before B3, to be decided: user operations under the point, big and term families,
   without which B3 and phase C hold for the default family only.
