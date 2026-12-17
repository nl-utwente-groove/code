# gh #945, user types and operations in the Simulator: handoff state

*State of 2026-12-17, after slice 2. The design is `claude/user-types-tab.md`; read that
first. This file only says where the work stands.*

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
  whole project at its baseline of 13 task-tag warnings. **The GUI tests are not run
  yet**, see "Open with Arend".

## Chosen in slice 2, for Arend to see

The note has them in 4.2 and 4.3; in short:

- A user interface that extends another has a collapsed node for it, as a type has for
  the interfaces it implements (the proposal of the previous state file), and under an
  interface that node also has the fields of the extended one.
- No node for an interface through which a type has only fields.
- Holder classes are collapsed at first; types and interfaces are expanded.
- Nothing can be selected in the tree.
- The tests that asserted the syntax item of a user operation (`[int:]self.intField`)
  assert the form and the line of the operation in the catalogue instead; the catalogue
  did not get the item, since nothing shows it any more.

## Next: slice 3, the state display and the control display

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
  as long as the test has the host display in front.
- Gates of slice 3: the suite with slow tests, the null check, the GUI tests (ask Arend
  first if he is at the machine).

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

- **The GUI tests of slice 2 are not run.** They open Simulator windows, his console
  session was active, and the question whether to run them was not answered before
  the session was interrupted. Command, from the worktree:
  `mvn -q test "-Dexcluded.test.groups=" "-Dtest=*GuiTest" -DfailIfNoSpecifiedTests=false > gui.log 2>&1`
  (through PowerShell, for the wildcard); expected are the nine classes of `test/gui`
  that end in `GuiTest` plus `gui.jgraph.EditorCancelGuiTest`, among them the new
  `UserTypeTabGuiTest`, which has not run at all yet.
- The choices listed above under "Chosen in slice 2".
