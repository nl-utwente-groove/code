# gh #951, method form and fields of user values: state of the branch

Handoff state for branch `gh951-method-call-syntax` (off master 011c246b4), written
2026-12-14. Transient: delete when the branch is merged.

## Goal

Calls of user operations in method form, `s.push(1)` next to `push(s, 1)`, and fields
of user values without parentheses, `p.name`, in rules, host graphs and the arguments
of control programs. gh #940 (qualified names) stays open and unbuilt.

## Done

Everything that was planned; the branch waits for Arend's review.

- Parser and tree: `ExprTreeParser.parseSuffixes` / `parseNameCall` on hooks in
  `ATermTreeParser`; flags `methodCall` / `fieldAccess` on `ExprTree`.
- Resolution of `a.b...` in `ExprTree.getBaseSize`: `a` is a node if the graph has a
  node of that identifier (`SortMap.isNodeId`, filled by `AspectGraph.createSortMap`;
  a control program has none), else a variable.
- Display and generated text in method form: `CallExpr.toCallLine`,
  `createParseString`. Labels are saved as typed; no warning on the call form.
- Control: suffix on `in_atom` in `Ctrl.g` (node `ARG_METHOD`), the cast and the sort
  prefix moved out of the atom.
- Fixtures `userOps` and `poly-growth` use the new forms; syntax help, change log and
  the description of grammar version 3.13 have them.
- The field flag, `@UserOperation(field = true)`, as a contract of a user interface:
  only on an abstract operation without parameters; every implementing user type has
  to have the component (`UserSignature.checkFieldFlag`, `checkFieldContract`,
  `isField`). Without the flag an operation of a user interface is `v.x()`, whatever
  the user types do.

## Decisions (Arend, 2026-12-14)

- No deprecation of the call form. Method form only for operations with a receiver.
  The name of a loaded user class is no receiver (`self.Name` for such a field).
- A field is a component. No computed fields; no field syntax that rests on which
  classes are loaded; no type-directed field syntax (a receiver known to be a storing
  type of an unflagged interface operation still writes `v.x()`).
- What that leaves to be wished for is gh #966, the predicate on the user type of a
  value; `claude/user-value-typing.md`, section 11, has the discussion.

## Gates

- Full suite with slow tests and the release corpus, clean build, on ad37cefe6: 1296
  run, no failures, one skip (`UpdateCheckTest.testSaveLink`). Only notes under
  `claude/` were committed after it.
- Null check: run per commit on the files touched, no findings left. Not run as one
  pass over all touched files on the tip.
- Not run: GUI tests and the yFiles unit. "Nothing under `gui/` changed" was no
  reason to skip them: the Simulator crashed at start-up on the help comment of the
  method form in `Ctrl.g`, which only the control display reads (fixed 2026-12-16 in
  29bb24c61..1a9e5a5c1, with `CtrlDocTest` in the default suite; default suite and
  null check run on 1a9e5a5c1; gh #971). Arend runs the GUI tests from another session.

## Next

- Review remarks, if any.
- Possibly squash e9352f611 (field flag as a syntax switch) into ad37cefe6 (as a
  contract), which reverses half of it: offered to Arend, not answered.
- After the merge: close gh #971 (the start-up crash, fixed on this branch), and
  close gh #951 with a summary of what differs from the issue text;
  web manual text is on the batched list (memory note on website updates).
- Known limits, left as they are: a flagged non-static method of a plain class gets
  two errors; a user type that implements an invalid flagged operation gets no
  contract error of its own.
