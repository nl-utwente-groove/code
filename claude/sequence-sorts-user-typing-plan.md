# Plan for sequences as sorts (gh #942) and typing of user values (gh #944)

Plan of 2026-11-24, for decision. Phase A is built (section 3), nothing else. The design of gh #944 is in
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

After A and B. Sort `USERSEQ` with carrier `UserSeq<T>`; the built-in operators of B1
and `elems`; `UserSeq<T>` as parameter or result of a user operation in any position.
Not as a component of a user type, by the standing decision against user-typed
components.

- Declared element type through the syntax of A2 to A4; undeclared means any user type,
  with the consequences that an undeclared `user` position has.
- The sets of A1 on `userseq` nodes are sets of element types; the narrowing step treats
  the built-in operators as it treats a tail.
- Constants: `userseq:[UserTypeStack("a"), UserTypeStack("b")]`, closed terms as for
  `user`. A declared element type is checked on them when the host graph is loaded.
- `userseq` exists in the default family only, as `user` does.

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
   (section 5).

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
