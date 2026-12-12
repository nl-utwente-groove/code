# Plan for sequences as sorts (gh #942) and typing of user values (gh #944)

Plan of 2026-11-24, for decision. Phases A and B are built (sections 3 and 4); phase C
is designed (section 5, of 2026-12-09) and not started. The design of gh #944 is in
[user-value-typing.md](user-value-typing.md) and is not repeated here; the design of
gh #942 is the issue text plus the compatibility rules in
[archive/sequence-components.md](archive/sequence-components.md). This note says in what
order to do them, in which slices, and what has to be decided first. Code facts are those
of master at 4ecad2453, collected by a sub-agent with file and line references
(section 8 says what was not reread).

## 1. In brief

- Three phases: **A** gh #944 (four slices), **B** gh #942 for the four sequence sorts
  with system elements (four slices, one optional fifth), **C** `userseq`, which needs
  both. Then documentation and release.
- A and B do not depend on each other and can swap. C is last either way: the open
  question of gh #942 about `userseq` ("the element type is invisible to the type check")
  is answered by the declarations of gh #944.
- Recommended order A, B, C. A is designed, runs at model compilation only and waits
  for decisions alone; with it in place, B and C can be built against a finished typing
  of `user` values instead of around a gap.
- One release (8.1.0) and one grammar version (3.13) for both, unless A is wanted
  earlier on its own.

## 2. Where the two issues touch

| Area | gh #944 | gh #942 |
|---|---|---|
| `UserSignature`, `ExprTree.toCallExprs` | sets of user types, `checkCall` on sets | sequence types in any position, tail call with one sequence argument |
| Label syntax (`AspectContent.ContentKind.parse`, `AspectKind`) | `user=Stack:` | prefixes `intseq:` and so on, constants |
| `SortMap` and its three producers | declared type per variable and field | new sorts as values only |
| Control (`Ctrl.g` `var_type`, `CtrlChecker.g`, `CtrlTree`, `CtrlVar`, `CtrlType`) | `user<Stack> s` | a `CtrlType` per new sort |
| Type graphs (`TypeModel.processModelEdge`, `TypeFactory`) | declared type on the attribute edge | a data type node per new sort |
| Display (`LabelValue`, in `gui/look`) | type name in place of `user` | a line per new sort |
| `Version` | 3.13 | 3.13 or 3.14 |

So the two cannot run in parallel sessions: they edit the same files. They do not
conflict in design. The one real dependency is `userseq`:

- its element type is a user type or user interface, which gh #944 lets a grammar
  declare: `userseq=Stack:` on a node or attribute, `userseq<Stack> s` in control;
- the inference of gh #944 (sets of user types per `user` node) extends to a set of
  element types per `userseq` node, and `at`, `elems` and `append` carry it across;
- strict declarations need every way in which a user value arises to be typed, and
  `at(s,i)` and `elems(s)` on a `userseq` are two new ways.

## 3. Phase A: gh #944

Slices as in section 5 of the design note, cut from master instead of the release line:

| Slice | Content | Gates beyond the standard ones |
|---|---|---|
| A1 | Inference per rule: sets in `UserSignature`, a stage of `RuleCompiler` after `PatternTyper.type` | `RuleCompilationTest` golden for the new fixture |
| A2 | Declared rule nodes `user=Stack:`; second slot on the sort aspect; `SortMap`; display; help; grammar version | GUI tests, yFiles backend (`LabelValue`) |
| A3 | Declared attributes in type graphs; host graph check; write obligation | GUI tests, yFiles backend |
| A4 | Declared control variables `user<Stack> s`; directed `compatibleWith` | control tests |

The names the note relies on all exist on master (`getUserClass`, `checkCall`,
`getUserTypes`, `getImplementations`, `checkTypeNames`, `Impl.refine`, `toCallExprs`,
the three `SortMap` producers, `UnitPar.compatibleWith`, `var_type`). Two additions to
the note: there is a `CtrlArg.compatibleWith` next to the one in `UnitPar`, which A4 has
to treat alike; and `RuleCompiler` runs `ConditionAssembler` and `SignatureExtractor`
after the typing, so the stage of A1 sits between `PatternTyper.type` and the map
composition.

A1 needs decisions 1 and 2 of the note only and can start as soon as those are taken.

**Built**, 2026-11-24 and 25, on branch `sequence-sorts`; section 9 of the note records
each slice. Two things there bear on phases B and C. A4 left `CtrlVar` and `CtrlType`
as they were: the declared type of a control variable is in `SymbolTable` and
`UnitPar`, and the check of a call is `CtrlHelper.fits`, so `userseq<Stack> s` has to
go the same way. And `CtrlArg.compatibleWith` turned out to have no caller.

## 4. Phase B: gh #942, sequences of system values

**Reread on 2026-11-30**, before the phase starts:
[sequence-sorts-state.md](sequence-sorts-state.md) corrects several of the facts and
the extent of B1 below. In short: the signature cannot be generic, only the algebras
can; equality is not inherited; B1 has 17 files with per-sort code, not some 45; all
four families are forced; `concat` exists as an operator on strings; Ecore has no
refusal of `user` attributes to copy. The text below is left as it was written.

Facts that shape the slices:

- `Sort` is `BOOL, INT, REAL, USER, STRING`. The new constants go after `STRING`, named
  `INTSEQ` and so on without underscore: `CtrlType.getType` uses `valueOf(sort.name())`
  and `CtrlTree` upper-cases the keyword.
- A new `Sort` constant does not compile on its own: `Constant.getRepr` and other
  switches are exhaustive. So a sort cannot be brought in layer by layer (algebra first,
  graphs later). The slices are per sort and per feature instead.
- Built-in operators are declared in `GSignature<MAIN,INT,REAL,BOOL,STRING>`, whose type
  variables must carry sort names (`Operator`, `Algebras.checkSignatureConsistency`), with
  a sealed algebra class per sort and one concrete class per family. Nothing lets an
  algebra be parameterised by another one. Done as the existing sorts are, four sequence
  sorts cost four signatures and sixteen algebra classes. **The first design task of B1
  is one generic sequence signature and one algebra per family over the element algebra
  (`getFamily().getAlgebra(sort)`), with a thin class per sort.** Whether the reflective
  operator lookup can resolve a type variable for "the element sort" was not examined;
  if it cannot, the fallback is the four parallel signatures.
- The carriers `IntSeq`, `RealSeq`, `BoolSeq`, `StringSeq` are final, compare by content
  and cache a content hash, so they can serve as values of the default family as they
  are. `Sort.toSort(Type)` returns null for them today.
- Enumerators are generic in the matcher and in the display (`Operator.isEnumerator`,
  `OperatorNodeSearchItem`, the `∈` rendering); only the algebra methods are specific to
  `range`. The "visual reminder" question of the issue is thereby settled for `elems`
  too.

| Slice | Content |
|---|---|
| B1 | **Pilot: `intseq` end to end.** *Built 2026-12-05 on branch `intseq-sort`; as built, see [sequence-sorts-state.md](sequence-sorts-state.md).* Sort, signature (`size`, `at`, `append`, `replace`, `concat`; equality inherited), algebras for the four families, constant syntax, `Sort.toSort`, every site with per-sort code (some 45 files, listed by package in the survey), prefix `intseq:` in rules, host graphs and type graphs, data type node, display, control type, oracles, Prolog conversion. No change to user operations. |
| B2 | **`realseq`, `boolseq`, `stringseq`**, by replication of B1. *Built 2026-12-05 on branch `realseq-stringseq-boolseq-sorts`, with the sort prefix on control arguments; as built, see [sequence-sorts-state.md](sequence-sorts-state.md).* Mechanical; an Opus sub-agent. |
| B3 | **User operations.** A sequence type as component, parameter or result in any position (today: last position only, no results). A tail operator also takes one sequence-sorted argument, the element reading winning. The bare accessor `coeffs(p)`; `coeffsAt` and `coeffsSize` stay. |
| B4 | **`elems`.** *Built 2026-12-08 on branch `sequence-elems-enumerator`; as built, see [sequence-sorts-state.md](sequence-sorts-state.md).* One enumerator per sequence sort, ranging per position. |
| B5 | Optional: bracket expressions with non-constant elements, `[x, y+1]`. *Built 2026-12-09 on branch `sequence-bracket-expressions`, at first as a chain of `append` calls, then on Arend's remark as one call of a built-in operator with listed arguments; as built, see [sequence-sorts-state.md](sequence-sorts-state.md).* |

Notes per slice:

- **B1** is the large one and carries the design risk (the generic signature). Its
  acceptance: an attribute `intseq:xs` in a type graph, a constant in a host graph, a
  rule that appends to it and tests `at` and `size`, explored under the default family;
  `AlgebrasTest`, `PointAlgebraTest`, `OperationTest` and `ExpressionTest` extended. An
  index out of range yields the error value of the element sort.
- **B3** is where the acceptance criterion of the issue bites. The element reading is
  enforced in `ExprTree.toCallExprs`: a sequence typing of a tail argument is admitted
  only if no element typing exists. `SequenceTailTest`, `testUnsortedArguments` in
  particular, has to pass unmodified, as do the fixtures and goldens of gh #931. The
  printed form of a user constant keeps the flattened tail; a sequence in another
  position prints in the constant syntax of B1.
- **B4**: proposed as a rewrite in normalisation, not as new matcher code. The issue
  defines `elems(s)` as the indexed form with the position hidden, so
  `NormalAspectGraph` can replace it by `at(s, i)` with a fresh `int` node
  `i = range(size(s))`. That gives everything the issue asks for with what exists: one
  match per position, a bound target joining as a bag, the position bound by the search
  item and outside the anchor, TERM rejecting it and POINT collapsing it through
  `range`. To be checked in the slice: operator edges drawn by hand, which do not pass
  through `addCall`, and that the display keeps showing the unnormalised `x ∈ elems(s)`.
- Not in scope: the collection operators of gh #930 with a sequence-valued variant;
  Ecore import and export of sequence attributes (to be refused the way `user`
  attributes are).

## 5. Phase C: `userseq`

Design of 2026-12-09, after phases A and B were built (all on `sequence-sorts`,
7204f5411). It replaces the outline of 2026-11-24, which predated the user algebras
of all four families, slice B3 and the bracket operator. Decision 8 is taken (section
7). Code facts are from a sub-agent's survey of 7204f5411 with file and line
references; only `UserSeq.equals` was reread. Nothing was compiled.

### 5.1 The sort

- **`USERSEQ`**, element sort `USER`, at the end of `Sort` (`ExprTree` relies on the
  sequence sorts coming after `USER`). Prefix `userseq:`, error symbol `NaUS`.
- **Signature** `UserSeqSignature<INT,BOOL,USER,USERSEQ> extends
  GSignature<USERSEQ,USER,INT,Void,BOOL,Void>`, in the pattern of `IntSeqSignature`:
  `size`, `at`, `elems`, `seqOf`, `append`, `replace`, `concat`, `eq`, `neq`, the
  constant `EMPTY`, the `Op` enum with `SEQ_OF` as the bracket operator. No signature
  has a type variable `USER` yet; `Operator.toSort` resolves it by name.
- **Everything of B1, B4 and B5 is generic** and comes with the signature: the
  operators, `elems` as the indexed form in normalisation, bracket expressions
  (`ExprTree.toSeqExprs` goes over all sorts, so `[p, q]` on user values is typed once
  `USER` has a sequence sort, and "There are no sequences of user values" goes).
  `[]` gets a fifth candidate sort; its rule is unchanged (context or prefix).
- **Equality**, `s == t`: elementwise by the `equals` of the user classes, which is
  what `AbstractSeqAlgebra.sameElem` does. Sort `user` has no operators of its own, so
  this is the first operator that compares user values; but two equal user values are
  one value node already (`HostFactory.values`), so a rule that shares a node tests the
  same thing. Taken by Arend (point 1 of 5.6).
- **The hiding rule of B1 applies**: a user operation named `size`, `at`, `append`,
  `replace`, `concat` or `elems` hides the built-in operator of that name, on `userseq`
  as on the other sequence sorts, and the prefix reaches it (`userseq:size(s)`). A user
  interface with a method `size` is likelier here than it was for `intseq`.

### 5.2 Values per family

- **Default and big: `ValueSeq`**, the sort-tagged list that the big family has for
  the other sequence sorts, of the user objects, which are the same in both families
  (`JavaUserAlgebra` has an instance for each). One algebra class for both, as for
  `user`. Not `UserSeq<T>`: its `equals` compares the element class it was made with
  (`UserSeq.java:105`), so the same elements packed for a `UserSeq<Stack>` and a
  `UserSeq<Container>` parameter would be two values on the exploration path.
  `UserSeq<T>` stays what it is now, the form in which user code receives and returns
  a sequence (5.4).
- **Point**: the empty sequence, shown as `[]`, as for the other sequence sorts; `at`
  gives the point value of `user`, `AnyU`.
- **Term**: terms of sort `userseq`. A constant is `Constant(USERSEQ, List<Constant>)`
  of user constants; the bracket operator folds constants into it (`CallExpr.newSeq`).
  Every user value has a constant, since a user type has system components only.
- **To repair in the generic algebras** (all found by the survey, none tried):
  `AbstractSeqAlgebra.toValidTerm` and `TermSeqAlgebra.toValueFromJava` cast the term
  of an element to `Constant`, and `JavaUserAlgebra.toValidTerm` gives a `CallExpr`
  (the user constant has to be made of it, as `TermUserAlgebra.newTerm` does);
  `JavaSeqAlgebra.newSeq` and `isSeq` and the conversions of `BigSeqAlgebra` and
  `TermSeqAlgebra` that call them switch over the four system sorts; `sameElem` has a
  case for `REALSEQ` only, which is right.
- **Hashing.** A `ValueSeq` hashes its elements, so the `hashCode` of the user class
  is on the exploration path, as it is for a single user value already (the value
  pool and the isomorphism seed). Nothing new, but a sequence makes it likelier to
  matter; a user type with an identity-based hash (an enum component) is not
  deterministic across runs either way. Not addressed here.

### 5.3 Syntax

- **Rules, host graphs, type graphs**: `userseq:` and, declared, `userseq=Stack:`, in
  every place where `user:` and `user=Stack:` are (node, expression node, attribute
  edge of a type graph). Control: `userseq s`, `userseq<Stack> s`. Display:
  `userseq<Stack>` (`Sort.toLine`).
- **Constants**: `userseq:[UserTypeStack("a"), UserTypeStack("b")]`, the elements as
  the user constants of a host graph are. In a host graph the prefix is needed, as
  for `[]`.
- **Per-sort sites** to give a case: the survey lists them (question 6); in short
  `Sort` and `Keywords`, `Constant.getRepr`/`getSymbol`, the registries of
  `AlgebraFamily`, `AspectKind` (kinds, help, allowed kinds per role),
  `AspectContent`, `CtrlType` with `Ctrl.g` and `CtrlChecker.g`, `Look` and
  `LabelValue` under `gui/look`. Where `user` is refused, `userseq` is refused in the
  same way and for the same reason: no `ask` parameter (`AspectNode`), no oracle
  value (`RandomOracle`, `DefaultOracle`), no Prolog conversion
  (`Predicate_convert_valuenode`), no Ecore feature (`GraphsToEcore` refuses every
  sequence).

### 5.4 User operations

- **`UserSeq<X>` in any position** of a user operation, and as its result; `X` a user
  type or a user interface, as now. Not last: a parameter of sort `userseq`. Last: the
  variable argument tail it is now, which can also be given as a whole
  (`getTailSeqSort` = `USERSEQ`), with the rule of B3 that the element reading wins;
  the sorts tell the two apart, so `push(s, p)` and `pushAll(s, ps)` need no prefix.
  This lifts two rejections of `Operator` ("only allowed for the last parameter",
  "is not a sequence of values of a system sort") and none of `UserSignature`.
- **Not a component of a user type**, by the standing decision that a user type has
  system components only ("Type of field is not a system sort", "a sequence of user
  values, which is only allowed as an operation parameter"). User constants stay
  closed terms over system values because of it, and 5.2 relies on that.
- **At the boundary** (`AlgebraFamily.UserOperation`): an argument of sort `userseq`
  is packed as `UserSeq.copyOf(X, elements)`, as `packTail` does for a tail, and a
  result is unpacked into a `ValueSeq`. The packing checks every element against `X`
  and throws for one that does not fit, which `Operation.apply` turns into the error
  value of the result sort. So user code never sees an element of the wrong class,
  whatever was or was not declared, at a cost linear in the sequence per call.
- **Help**: the parameter text of a tail says "or one USERSEQ-typed expression", as
  it does for the system sorts.

### 5.5 Declared element types

Decision 8: a declaration is possible wherever `user` has one, and none is needed.

- **Storage** as for `user`: the simple name in `Aspect.userType`, `AspectNode`,
  `TypeEdge`, `UnitPar`, `SortMap.userTypeMap` (which is confined to sort `USER` now).
  On a `userseq` it is the type of the elements.
- **Type sets.** The checker of phase A keeps a set of user types per `user` node
  (`UserTypeChecker`, `TypeSet`; undeclared starts as all types). A `userseq` node
  gets the set of types that its elements can have. Sequences are values, so a
  `userseq=Stack` fits where a `userseq=Container` is asked: inclusion of the sets,
  nothing to decide. The empty sequence has the empty set and fits every declaration.
- **Transfer through the built-in operators**, which is new: no built-in operator
  carries a user type today (`UserSignature.getTypeSet` gives all types for a call
  that is not a user operation).

  | Expression | Set of the result |
  |---|---|
  | `at(s, i)`, `elems(s)` (as the indexed form) | that of `s`, as the set of a `user` value |
  | `append(s, e)`, `replace(s, i, e)` | that of `s` joined with that of `e` |
  | `concat(s, t)` | the join |
  | `[e1, ..., en]`, a constant | the join over the elements |
  | a user operation with result `UserSeq<X>` | the types that `X` denotes |
  | `size`, `==`, `!=` | none |

  A `UserSeq<X>` parameter asks that the set of the argument is within the types that
  `X` denotes; a whole tail likewise, a listed tail as now. (**Built otherwise in
  C3**: inclusion refuses every undeclared sequence, so the parameter is refused only
  when the sets are disjoint, and the elements that are surely in the argument are
  checked one by one. The state note has the reasons; confirmed by Arend on 2026-12-12.) In the narrowing step a
  built-in operator is treated as a tail is: what is asked of the result is asked of
  the sequence and of every element that goes into it.
- **Strictness** is that of phase A: a declared position takes a value whose set is
  known to fit, and the set of an undeclared `userseq` is all types. So `at(s, i)` on
  an undeclared `s` cannot be written into a `user=Stack` attribute, and declaring
  `s` is the way out.
- **The other checks** extend the same way: host graph values against declared
  attributes (`TypeGraph.checkUserType`, per element of the constant), control
  parameters and arguments (`CtrlHelper.fits`), creator edges and reads
  (`UserTypeChecker.checkWrites`, `bind`).
- **Undeclared is safe** in the sense that `user` is: a value of the wrong class
  reaches no user code (5.4) and no crash, it makes an operation yield the error
  value. What an undeclared `userseq` allows that nothing did before is a sequence of
  mixed types, `[stack, queue]`; with a declared element type that is a sequence of
  the interface.

### 5.6 Slices and what was settled

| Slice | Content | Gates beyond the standing ones |
|---|---|---|
| C1 | The sort end to end, undeclared: 5.1 to 5.3 without declarations. Replication of B1 and B2 over the per-sort sites, plus the repairs of 5.2. | GUI tests and the yFiles backend (`gui/look` is touched); determinism |
| C2 | User operations: 5.4. The counterpart of B3. | determinism |
| C3 | Declared element types: 5.5 and the declared forms of 5.3. | GUI tests and yFiles backend if the display changes |
| C4 | `CHANGES`, syntax help, the manual batch (section 6). | none |

C1 and C2 follow slices that exist and suit a session on Opus; C3 changes the
checker of phase A and is the one to review for its reasoning, not only its tests.

Taken by Arend on 2026-12-09, all five "as recommended":

1. **Equality on `userseq`**, `==` and `!=`, by the `equals` of the user classes. It
   comes with the generic algebra and agrees with node sharing. (Not taken: no
   equality on this sort, since `user` has none.)
2. **The tail as a whole** for `UserSeq<X>` in last position, as B3 did for the
   system sorts.
3. **No `UserSeq` component of a user type**: the standing decision; the term family
   and the constants rely on it.
4. **`userseq` is refused where `user` is**: `ask` parameters, oracles, Prolog, Ecore.
5. **Grammar version**: `userseq:` is new syntax and takes the version of the
   sequence sorts. Which release and which version that is, is decision 2 of section
   7, which this did not ask; it was taken on 2026-12-12 (release 8.1.0, version 3.13).

Mine unless objected to: `ValueSeq` as the value in the default and big families
with `UserSeq<X>` at the boundary only; the check of every element at the boundary;
the point value `[]`; the order C1, C2, C3.

## 6. Documentation and release

- Per slice: syntax help (`AspectKind.computeHelp`, the Ops tab from
  `Algebras.get*DocMap`), `OperatorLister`, `CHANGES`.
- Grammar version 3.13 with the first slice that adds syntax (A2 in the recommended
  order), documented on the constant in `Version`; no `repairVersion` step, since no
  existing grammar changes meaning.
- Web manual and regenerated reference pages batched at the end, on a website branch.

Gates for every slice: null check on the touched files, the default suite, and where
the slice touches them the GUI tests (`gui/`), the yFiles backend (`gui/look`), the
determinism check and the grammar smoke test (algebra, matching, normalisation). A new
test package needs its `--add-opens` line in both Eclipse JUnit launch files.

Branches: one per slice, named for its concern, handed over detached. Phase A can go to
master slice by slice. For B and C an integration branch (as `multi-valued-operators`
was for gh #931) keeps master releasable while only some of the sorts exist.

## 7. Decisions for Arend

**Taken on 2026-11-24:** phase A comes first (decision 1 below), and the seven decisions
in section 6 of [user-value-typing.md](user-value-typing.md) are taken as recommended,
with all four slices. Slices A1 to A4 are to keep overloading of user operations
possible; section 8 of that note says how, and it changes the way A1 is written.
Decisions 2 to 8 below are open. As written on 2026-11-24: none is needed before
phase B, except that 2 has to agree with grammar version 3.13 coming in with A2.
Corrected on 2026-11-30: none was needed before phase *A*; slice B1 needs 3, 4 and 7,
on which the state note has new facts.

**Taken on 2026-12-05:** 4, the constant syntax `[1, 2, 3]`; 7, all four algebra
families; and of 3, that `concat` keeps its name, with the help text reworded for
strings and sequences. On the rest of 3 the proposal is to keep `size` and `at` in
the signatures of the sequence sorts, which awaits Arend's answer. The state note has
the reasons and what was asked. Open beyond that: 2, 5, 6 and 8, none of which B1
needs.

**Taken on 2026-12-09:** 5, in Arend's words "Do allow bracket expressions with
non-constant elements", which is slice B5; and 6, "Equality on realseq elements: with
the same tolerance as for real, as recommended", which is what slice B2 had built.
The rest of 3 (`size` and `at` in the signatures of the sequence sorts) was taken on
2026-12-05 as proposed. Open: 2 and 8.

**Taken on 2026-12-09, later:** 8. Arend: "clearly, type specifications should be
enabled for userseq:. If user: is allowed without element type spec (as I think it
is), then so should userseq: be - unless you see problems arising with that regarding
type safety. Still, if users hit a wall for the unspecified usage, then they have a
recourse, so that wouldn't be a showstopper." It is allowed for `user:`, and no
problem of type safety was found (section 5.5, last item). Section 5 is the design
that follows from it. The five points that it left for Arend (5.6) were taken the
same day, as recommended. Open: 2.

**Taken on 2026-12-12:** 2. Arend: "The whole sequence-sorts branch is planned to be
part of the next release, which will be 8.1.0." One release with phase A and the
sequences, grammar version 3.13. Nothing is open.

New with this plan:

1. **Order.** A, B, C (recommended, taken), or B first.
2. **Release.** One release with both and grammar version 3.13 (recommended), or A as
   8.1.0 with 3.13 and sequences later with 3.14.
3. **Operator names.** `size`, `at`, `append`, `replace`, `concat` (recommended; they
   match `coeffsAt` and `coeffsSize`), or names chosen so that no user operation of
   release 7.7.0 and later can collide (the first two "may stop loading" cases of the
   issue).
4. **Constant syntax.** `[1, 2, 3]` and `[]` after the prefix, as in `intseq:[1, 2, 3]`,
   which is also the printed form of a sequence outside a tail.
5. **Bracket expressions with non-constant elements** (B5): later, or not at all, with
   `append` as the only way to build a sequence in a rule.
6. **Equality on `realseq`.** Elementwise with the tolerance of `==` on `real`
   (recommended, so that `s == t` agrees with comparing the elements), or exact. The
   carrier's `equals` stays exact either way.
7. **Algebra families.** All four from B1 on (recommended if the generic algebra works
   out), or default, point and term first.
8. **`userseq` element types** through the declarations of gh #944, undeclared allowed
   (section 5). Taken.

Mine unless objected to: the generic signature and algebra of B1, `elems` as a rewrite
in normalisation, the integration branch.

## 8. Not verified

Nothing was compiled or run for this plan.

- The code facts come from a sub-agent's survey of master with file and line
  references; only the carrier classes' `equals` and `hashCode` were reread.
- That a generic sequence signature fits the reflective operator lookup, and that an
  algebra can delegate to the element algebra of its family without cost on the
  exploration path, are untried.
- That the rewrite of `elems` in normalisation covers hand-drawn operator edges and
  leaves the display alone is expectation.
- The count of some 45 files with per-sort code is of main sources; of the test
  sources four have per-sort code. The GUI beyond `LabelValue` and `AspectEditorTab`
  showed no per-sort code in the survey; the yFiles unit was not surveyed.
- How `user` attributes are treated by the Ecore exporter and importer, taken above as
  the model for sequence attributes, was not looked up.
- Section 7 of the design note of gh #944 lists what is unverified there; apart from
  the existence of the names, that list was not reduced.
