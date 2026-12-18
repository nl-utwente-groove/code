# gh #945, user types and operations in the Simulator: handoff state

*State of 2026-12-18, after slice 2 and Arend's review of it. The design is
`claude/user-types-tab.md`; read that first. This file only says where the work stands.*

## Goal

All six slices of section 7 of the design note in release 8.1.0 (Arend, 2026-12-17).

## Done

- The design note, twice revised, with Arend's decisions (section 8) and his answers to
  the choices of the revision (section 9).
- **Slice 1, the catalogue**: `algebra.UserCatalog`, reached through
  `UserSignature.getCatalog()`, with `UserCatalogTest` on the fixture classes. Section
  4.1 of the note describes it as built.
- **Slice 2, the tree and the tab**: `gui/tree/UserTypeTree` over the catalogue; the tab
  "User types" as the last tab of the upper info panel of the graph tabs
  (`AspectTab.getUpperInfoPanel`), there only while the catalogue is not empty; the
  listener on that panel for every resource kind and the restored index clamped; the
  user operations out of `Algebras.getOpDocMap()` and so out of the Ops tab, with the
  reset through `UserSignature.addUser` and the staleness test in `AspectEditorTab`
  gone. Sections 4.2, 4.3 and 4.6 of the note say what was chosen where the design left
  a choice. Tests: `UserTypeTreeTest` (no display needed, in the default suite) and
  `UserTypeTabGuiTest` (the GUI test of section 7).
- Arend's decision on the panel of the Ops tab (2026-12-17, "Keep Ops in the lower
  panel"): the lower info panel, as in the table of section 4.4 of the note. Slice 4
  is built to that.
- Gates of slice 2: the suite with the slow tests and without the GUI tests, 1312
  tests in 205 classes, no failures, one skip (`UpdateCheckTest.testSaveLink`, which
  assumes that a symbolic link can be made), run with `groove.samples.dir` and
  `groove.grammars.dir` so that `GrammarsTest` had its corpus; the null check of the
  whole project at its baseline of 13 task-tag warnings; the GUI tests, 24 tests in
  9 classes without failures or skips (`EditorCancelGuiTest` 2, `DisplaySwitchGuiTest`
  5, `LabelCountGuiTest` 2, `LTSBackgroundGuiTest` 1, `SaveGrammarAsGuiTest` 3,
  `SimulatorGuiTest` 6, `UserDisplayGuiTest` 2, `UserTypeTabGuiTest` 1,
  `WarningDisplayGuiTest` 2).

## Arend's review of slice 2 (2026-12-18), applied

He asked for four changes to the tree, which are in (8ceedf5e3; the note has them at
the end of 4.2): the look of the Labels panel (its tree user interface, row insets and
background), the supertype icon of the label tree in front of the node of an interface
under a class, interfaces in bold italic, and the constructor as a line of its own, the
first after the fields. He then said to go on with slices 3 and 4.

- Gates of these changes: `UserTypeTreeTest` and `UserCatalogTest` pass, the null check
  of the touched files is clean, and the tree was looked at in an offscreen rendering.
  **Not run after them: the full suite and the GUI tests**; they are part of the gates
  of slices 3 and 4.
- In the offscreen rendering the handle of an expanded top-level node did not show,
  while that of a collapsed one did. The handles are the icons of the look-and-feel
  drawn by `BasicTreeUI`, exactly as in the label tree, so this is either an artefact of
  the rendering or something the Labels panel has as well; not looked into. Worth a
  look in the running Simulator.
- Chosen without asking, for him to see: the constructor line is not underlined.
- The other choices of slice 2 (a collapsed node for the interfaces that an interface
  extends, no node for an interface with fields only, holder classes collapsed at
  first, nothing selectable, the syntax item gone from the tests) he did not comment
  on; they stand.
- He also asked that `items` be a field of the interface in the sample grammar
  `C:/Groove/samples/user-types.gps` (untracked in the samples repository): done,
  `@UserOperation(field = true)` in `classes/user/Container.java`, the three classes
  compiled anew with `--release 21` against this branch. No graph or control program of
  the sample calls `items`. Not verified by a run of `GrammarsTest` yet: the full suite
  with `groove.samples.dir` does that.

## Branches

The main checkout held `gh945-user-types-tab` (at 420e6619f) while the review changes
were made, so they are on the side branch `gh945-review-points`, which is that tip plus
the commits since. When the main checkout has let go of the work branch (ask Arend if
it has not): attach it, fast-forward it to `gh945-review-points` and delete the side
branch. Until then, work on the side branch.

## Next: slices 3 and 4

Arend, 2026-12-18: "continue with slices 3 and 4". One commit per slice.

### Slice 3, the state display and the control display

As in the table of 4.4 and in 4.6 of the note:

- **State display**: its info panel is a single `TitledPanel` with the label tree
  (`StateDisplay.createInfoPanel`); it becomes a tabbed pane with "Labels" and "User
  types (reduced)". The reduced form is rule 8 of 4.2: the classes with their fields
  only, no holder classes; user interfaces are listed (section 9, point 6).
  `UserTypeTree` has no reduced form yet: a constructor flag, `createNode(Entry)`
  leaving out the operations, the interface nodes and the holders. A catalogue with
  holders only is then empty for the state display, so "present only when not empty"
  has to be asked of the reduced tree, not of the catalogue.
- **Control display**: one panel, tabbed: "Control syntax", "Ops" (slice 4), "User
  types". `ControlDisplay.createInfoPanel` is a single `TitledPanel` now and
  `buildInfoPanel` does nothing.
- Both refresh at `Change.GRAMMAR`, by `UserTypeTree.refresh()`; the adding and removing
  of the tab is as in `AspectTab.updateUserTypePanel`, which may be worth sharing.
- `StateDisplay` sets the background of its label panel to `Values.STATE_BACKGROUND`;
  the tree takes the background of its `TitledPanel` through `setEnabledBackground`.
- `UserTypeTabGuiTest` finds the info panel of a graph tab as the showing tabbed pane
  that has a tab "Labels"; once the state display has such a pane too, that still works
  as long as the test has the host display in front. `JTabbedPane.indexOfTab` fails
  on a pane that has a tab without a title, as the rule properties tab is; the test
  has a lookup of its own for that reason.
- The look that Arend asked for holds here too: the tree in the state display gets
  the background of the label tree next to it.

### Slice 4, the Ops list as a class of its own

Section 4.3 and the table of 4.4: the list of the built-in operators and its renderer
move out of `AspectEditorTab` (`createSyntaxList`, `SyntaxCellRenderer`, the `docMap`
for the tool tips) into a class of their own; the tab "Ops" is then also in the lower
info panel of the rule view (next to "Nesting levels", so that panel becomes a tabbed
pane and is there for every rule) and of the host view, and in the tabbed panel of the
control display that slice 3 makes. `AspectTab.getLowerInfoPanel` is where the view
tabs get it; the remembered index of the lower panel (`getInfoTabIndex(false)`) has no
listener yet.

### Gates of both

The suite with slow tests (with `groove.samples.dir` and `groove.grammars.dir`), the
null check, the GUI tests with per-class counts (they open Simulator windows: ask
Arend first if he is at the machine; `query session` shows it), and GUI tests for
what the slices add. Neither slice touches `gui/view`, `gui/view/cell`, `gui/layout`
or `gui/look` as planned; if one does, the yFiles backend gate applies.

## Key files

- `src/main/java/nl/utwente/groove/algebra/UserCatalog.java` and
  `src/test/java/nl/utwente/groove/test/algebra/UserCatalogTest.java`.
- `src/main/java/nl/utwente/groove/gui/tree/UserTypeTree.java`,
  `src/test/java/nl/utwente/groove/test/gui/UserTypeTreeTest.java` and
  `UserTypeTabGuiTest.java` next to it.
- `src/main/java/nl/utwente/groove/gui/display/AspectTab.java`: `getUpperInfoPanel`,
  `updateUserTypePanel`.
- For slice 3 and later: `gui/display/StateDisplay.java`, `ControlDisplay.java`,
  `AspectEditorTab.java` (the syntax help and its list, which slice 4 moves out),
  `gui/tree/TypeTree.java`, `gui/view/cell/AspectVertexCell.java`.

## Open with Arend

- Whether the constructor line should be underlined after all.
- The handle of an expanded top-level node (see above), if it does not show in the
  Simulator either.
- Freeing the work branch in the main checkout.
