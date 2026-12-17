# gh #945, user types and operations in the Simulator: handoff state

*State of 2026-12-17, after slice 1. The design is `claude/user-types-tab.md`; read that
first. This file only says where the work stands.*

## Goal

All six slices of section 7 of the design note in release 8.1.0 (Arend, 2026-12-17).

## Done

- The design note, twice revised, with Arend's decisions (section 8) and his answers to
  the choices of the revision (section 9).
- **Slice 1, the catalogue**: `algebra.UserCatalog`, reached through
  `UserSignature.getCatalog()`, with `UserCatalogTest` on the fixture classes. Section
  4.1 of the note describes it as built. No GUI uses it yet.
- Arend's decision on the panel of the Ops tab (2026-12-17, "Keep Ops in the lower
  panel"): the lower info panel, as in the table of section 4.4 of the note. Slice 4
  is built to that.
- Gates of slice 1: the suite with the slow tests and without the GUI tests, 1308
  tests in 204 classes, no failures, one skip (`UpdateCheckTest.testSaveLink`, which
  assumes that a symbolic link can be made); the null check of the whole project at
  its baseline of 13 task-tag warnings.
- Branch `gh945-user-types-tab`, with master merged in (775914d92, which has gh #951).
  Not pushed.

## What slice 1 left as it was

- `Algebras.getOpDocMap()` still has the user operations, built by
  `UserCatalog.createHelp`, which the catalogue calls as well; the tool tip of an
  operation in the catalogue is the one in the help map, plus the two marks of rule 7
  (indeterminate, hides a built-in sequence operator), which the help map does not have.
  Slice 2 removes the loop over `UserSignature.getImplementations()` from
  `computeOpDocMap`, the reset through `UserSignature.addUser` in the static
  initialiser below it and the staleness test in `AspectEditorTab`.
- The tests that read the help of user operations from the map (`UserSignatureTest`:
  `testOpDocMap`, `testOpDocPars`, `testOpDocFormat`, `testOpDocMethodForm`,
  `testDeclaredField`, `testOpDocReload` and, going by the lines that call the map,
  `testInterfaceOperators` and `testSequenceTail`; `UserSeqOpsTest.testHelp`) are
  unchanged.
  In slice 2 they read `UserCatalog.Op.toolTip()`, found through `getOp(Operator)`;
  the ones that test the syntax item (`[int:]self.intField`) need another source, since
  the catalogue keeps the tool tip and not the item: either `Op` gets the item as a
  component, or those assertions go, the line of the operation being tested in
  `UserCatalogTest`. `testOpDocReload` is covered by `UserCatalogTest.testReload`.

## Next: slice 2, the tree and the tab

As in sections 4.2, 4.3, 4.4 and 4.6 of the note: `gui/tree/UserTypeTree` over the
catalogue; the tab "User types" in the upper info panel of the graph tabs, present
only when the catalogue is not empty; the listener and index repair in
`ResourceDisplay`; the user operations out of the help map and the Ops tab, with the
tests moved. Points that the catalogue settles or leaves to the tree:

- `Entry.getLine()` is the name in bold, italic or plain; `Op.line()` is a
  `util.line.Line`, to be turned into HTML with `toHTMLString()`. A static operation is
  not underlined in the line: the tree does that, from `Op.isStatic()`.
- `Entry.getOps()` has the instance operations by name and then the static ones by
  name; the collapsed nodes of the interfaces go in between (rule 5), from
  `Entry.getInterfaces()` and the `getOps()` of each of those that are not static.
- `Entry.getInterfaces()` of a user type has all user interfaces it implements, also
  through other interfaces, so `UserTypeStack` has both `UserContainer` and `UserNamed`
  and no operation is shown twice if each interface node shows its own operations only.
  A user interface has the interfaces it extends in the same way; the note does not say
  whether the tree shows a node for them under an interface (4.2 has no example).
  Proposed: yes, as under a type.
- Under a type, the node of an interface shows the lines of the interface
  (`push(int): user<UserContainer>`), not those of the overriding methods of the type
  (`push(int): user<UserTypeStack>`). The catalogue has no line for the latter;
  `Impl.refine(Class)` yields the overriding method if that is wanted.
- The warning colour for an operation with `Op.hidden() != null` (rule 7) is for the
  tree.
- Gates of slice 2: the suite with slow tests, the null check, the GUI tests (ask
  Arend first if he is at the machine), and the new GUI test of section 7.

## Key files

- `src/main/java/nl/utwente/groove/algebra/UserCatalog.java` and
  `src/test/java/nl/utwente/groove/test/algebra/UserCatalogTest.java`.
- `src/main/java/nl/utwente/groove/algebra/UserSignature.java`: `getCatalog`,
  `getUserClasses`, `getUserTypes()`, `getImplementations`, `isField`, `Impl`.
- `src/main/java/nl/utwente/groove/algebra/Algebras.java`: `computeOpDocMap`,
  `newOpTokenMap`.
- For slice 2 and later: `gui/display/AspectTab.java` (upper info panel),
  `AspectEditorTab.java` (syntax help, lines 409 to 531 use the help map),
  `ResourceDisplay.java` (info tab index), `StateDisplay.java`, `ControlDisplay.java`,
  `gui/tree/TypeTree.java`, `gui/view/cell/AspectVertexCell.java`.

## Open with Arend

Nothing. The reading by which a component that implements an operation of a user
interface which is not declared a field stands in the node of that interface, which he
had not seen, he accepted on 2026-12-17 ("The interface node reading is fine, go ahead
with slice 2"); that is also the go-ahead for slice 2. Both of his answers of that day
reached the session that built slice 1 through the session that wrote the design.
