# gh #945, user types and operations in the Simulator: handoff state

*State of 2026-12-17. The design is `claude/user-types-tab.md`; read that first. This
file only says where the work stands.*

## Goal

All six slices of section 7 of the design note in release 8.1.0 (Arend, 2026-12-17).

## Done

- The design note, twice revised, with Arend's decisions (section 8) and his answers to
  the choices of the revision (section 9).
- Branch `gh945-user-types-tab`: the notes, with master merged in (775914d92, which has
  gh #951). Not pushed. No code yet.

## Next: slice 1, the catalogue

Arend's go-ahead for slice 1 is given ("When that is settled, go ahead with slice 1";
slice 1 does not depend on the open point below).

- `algebra.UserCatalog` as in section 4.1, reached through `UserSignature.getCatalog()`:
  lazy, reset with the user classes, another object after every reload.
- Entries for user types, user interfaces and holder classes (static operations only),
  each with its fields, its other operations by name, its interfaces or implementers
  and a tool tip; for a user type the tool tip holds the constructor call.
- The line of each operation as in section 4.2, rules 2 to 4: a field as
  `Sort.toLine` renders an attribute, an operation in method form without the
  receiver, types as `user<Name>`. Whether a line is static (to be underlined) is a
  property of the entry, not markup in the line, unless the tree turns out to want the
  HTML ready-made.
- The tool tip of a user operation comes out of `Algebras.computeOpDocMap` and
  `createUserHelp` into code that the catalogue and the help map share. The help map
  keeps its user entries in this slice; slice 2 takes them out together with adding
  the tree.
- Tests on the fixture classes in `src/test/java/nl/utwente/groove/test/algebra/user`:
  kinds, fields against `UserSignature.isField`, an interface with a declared field
  (`UserContainer`) and one without, a holder class, order, identity after a reload.
- No GUI in this slice. Gates: the suite with slow tests, the null check on the touched
  files. Well-scoped and verifiable, so an Opus sub-agent can write it to this
  specification, with review.

## Key files

- `src/main/java/nl/utwente/groove/algebra/UserSignature.java`: `getImplementations`,
  `isField`, `getUserTypes`, `Impl`, `Profile`, `getOperators` (the model for a lazy
  value that is reset), `addUser`; the lists of user types and interfaces are private.
- `src/main/java/nl/utwente/groove/algebra/Algebras.java`: `computeOpDocMap`,
  `createUserHelp`; `annotation/Help.java`.
- `src/main/java/nl/utwente/groove/algebra/Sort.java`: `toLine`.
- Tests that read the help of user operations from the map: `UserSignatureTest`,
  `UserSeqOpsTest`, `AlgebrasTest`.
- For the later slices: `gui/display/AspectTab.java` (upper info panel),
  `AspectEditorTab.java` (syntax help), `ResourceDisplay.java` (info tab index),
  `StateDisplay.java`, `ControlDisplay.java`, `gui/tree/TypeTree.java`,
  `gui/view/cell/AspectVertexCell.java`.

The line numbers of the survey behind the design note are from before gh #951 and are
not in the note for that reason.

## Open with Arend

1. **The Ops tab in the upper panel instead of the lower one** (section 4.5 of the
   note). He asked for advice; the advice given is the lower panel. Decides slice 4
   only.
2. **A component that implements an interface operation that is not a declared
   field** is shown in the node of its interface, as `items(): intseq`. That is how his
   "fields first, all instance operations next" was read; he has not seen the reading.
