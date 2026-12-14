# User types and operations in the Simulator (gh #945)

*Proposal of 2026-12-14, written against master 0643b3dfc. Nothing is built. The
decisions in section 8 are open.*

## 1. The request, and how it is read here

gh #945 asks for a tab "User types" in the upper info panel of the graph tabs, with a
tree of the user types and user interfaces and their operations. The request for this
note adds: better visibility for the user operations that are not field accessors.

The addition is read as follows. The fields of a user type are in plain sight: a value
is shown as its constructor term (`Stack([1, 2])`), a declared attribute as
`stack: user<Stack>`, and the constructor names the fields. The operations that are
*not* accessors (`push`, `pop`, `reverse`, the operations of a user interface, static
operations in a class that is no type at all) are the ones a reader of a graph cannot
see anywhere, and they are the reason to write a user class in the first place. The
proposal therefore treats them as the main content and the accessors as secondary.

## 2. What exists

Checked in the code; paths are under `src/main/java/nl/utwente/groove`.

- **One listing, in one place.** User operations appear only in the "Ops" tab of the
  "Label syntax help", which is the lower info panel of the *rule editor*
  (`gui/display/AspectEditorTab.createSyntaxHelp`: the tabs RegExpr, Expr and Ops are
  added for `GraphRole.RULE` only). No read-only tab, no host or type editor, not the
  state display, not the control display (its "Control syntax" tree comes from `CtrlDoc`
  and knows nothing of user classes).
- **The listing is flat and mixed.** "Ops" is a `JList` over the keys of
  `Algebras.getOpDocMap()`, a `TreeMap`: user operations stand alphabetically between
  the built-in operators, as `[USER:]name(self,p1,...)`. The parameter names come from
  `Parameter.getName()`, so for classes compiled without `-parameters` they are expected
  to read `arg0`, `arg1` (not looked at in the running Simulator).
- **Accessors are the ones missing there.** `Algebras.createUserHelp` makes an entry for
  a `@UserType` constructor and for a method that carries `@UserOperation`. A record
  accessor has an operator but no entry, unless the component is annotated or the
  accessor implements an operation of a user interface. So today the non-accessor
  operations are listed badly and the accessors are not listed at all.
- **No structured description of the user classes.** `UserSignature` has
  `getImplementations()` (operator to `Impl(executable, receiver)`, in load order) and
  `getUserTypes(Class)`; the list of user types and of user interfaces is private, and
  whether an operator is an accessor is known only inside `parseUserClass` (a local set
  `accessors`, dropped afterwards).
- **Declared types are shown since gh #944.** `Sort.toLine` gives `user<Stack>` in the
  type graph, rule and host views and in the Labels panel (`gui/tree/TypeTree`). The
  issue text predates this: its first argument against the label tree (the type graph
  does not know the user types) no longer holds, and its "relation to #944" step can
  now be part of the work.
- **Info panels.** `AspectTab.getUpperInfoPanel()` builds a `JTabbedPane` per tab
  instance (one shared view tab per display, one tab per edited graph): Labels, plus
  Properties for rules only (`ResourceKind.hasProperties()` is true for `RULE` alone).
  `ResourceDisplay.buildInfoPanel()` asks the selected tab for its panels at every
  selection and at every grammar change. The state display has a single `TitledPanel`
  with the label tree, the control display a single `TitledPanel` with the syntax tree.
- **Reload.** User classes are (re)loaded by `SystemStore.loadProperties()`, at a reload
  and at a change of the properties `userOperations` and `userClassPath`. The GUI hears
  of it only as `Change.GRAMMAR`; there is no change kind of its own.
  `AspectEditorTab` rebuilds its help when `Algebras.getOpDocMap()` returns another
  object, on purpose without a callback through `UserSignature.addUser` (such a
  callback kept closed editor tabs alive, dc4a15161).

## 3. Proposal in one paragraph

A read-only catalogue of the loaded user classes in `algebra`, which knows for every
operation what kind it is; one tree component over it in `gui/tree`; that tree as a tab
"User types" in every place where a graph or a control program is read or edited; a
summary of the operations in the tool tips of the cells and label tree entries that
carry a declared user type; and three repairs of the Ops tab. The neutral view layer is
touched in one place only (a tool tip, slice 4).

## 4. Design

### 4.1 The catalogue (`algebra.UserCatalog`)

`UserSignature` is 2100 lines; the catalogue is a class of its own, built from
`getImplementations()` and the lists of types and interfaces (which get package-private
getters).

```java
public record UserCatalog(List<Entry> entries) {
    public enum ClassKind { TYPE, INTERFACE, HOLDER }
    public enum OpKind { CONSTRUCTOR, ACCESSOR, INSTANCE, INTERFACE, STATIC }

    /** A loaded user class. */
    public record Entry(Class<?> claz, ClassKind kind,
        List<Field> fields,            // record components, in declaration order
        List<Op> ops,                  // operations declared here, sorted by name
        List<Entry> interfaces,        // TYPE: the user interfaces it implements
        List<Entry> implementers,      // INTERFACE: the user types that implement it
        List<Op> related) {}           // operations declared elsewhere that name this class

    /** A field of a user type; the accessor is null if it implements an interface operation. */
    public record Field(String name, String type, @Nullable Op accessor, @Nullable Op implemented) {}

    public record Op(Operator operator, UserSignature.Impl impl, OpKind kind,
        String signature,              // call form, see 4.2
        String toolTip,                // HTML, as in the Ops tab
        @Nullable Sort hidden) {}      // built-in sequence operators it hides (warning of B1)
}
```

- `UserSignature.getCatalog()` is lazy and reset with the user classes, like
  `getOperators()`. A reload yields another object, so a GUI component tests staleness
  by identity, as `AspectEditorTab` does with the help map.
- `HOLDER` is a class that is neither user type nor user interface and only has static
  `@UserOperation` methods (the `UserOps*` fixtures). The tree of the issue has "one
  node for each user type and each user interface", so these operations would have had
  no place at all.
- `Impl` gets `isAccessor()`: the executable is the accessor of a record component of
  the receiver. That makes the knowledge of `parseUserClass` permanent without a new
  field.
- `related`: a static operation declared in class A whose parameters or result name the
  user type or interface B is also listed under B. Example: `static Stack toStack(Queue)`
  in a holder `Convert` shows under `Convert`, `Stack` and `Queue`. The types come from
  the `Profile`s of slice A1 of gh #944, so `UserSeq<Stack>` counts as naming `Stack`.
- The tool tip text moves from the loop in `Algebras.computeOpDocMap` into a method per
  operator that both the help map and the catalogue call, extended to accessors
  ("Field *items* of *Stack*", yields `intseq` value).

### 4.2 The tree (`gui/tree/UserTypeTree`)

For the sample grammar `user-types.gps` (interface `Container`, records `Queue` and
`Stack`, of which `Stack` adds `reverse`):

```
Container                          italic, as an abstract node type
    isEmpty(self): bool
    items(self): intseq
    peek(self): int
    pop(self): Container
    push(self, int): Container
Queue(items: intseq)               bold, as a node type
  > Container                      collapsed; the five operations above
Stack(items: intseq)
    reverse(self): Stack
  > Container
```

and for a record without interface (`UserTypeDocumented` of the tests):

```
UserTypeDocumented(value: int)
    plus(self, int): int
    scaledBy(self, int): int
    addUp(int, int): int
    isBetween(int, int, int): bool
    nought(): int
    whole(int): int
    value(self): int               grey: field accessor
```

Rules of the layout:

1. **The line of a user type is its constructor**, `Stack(items: intseq)`. It shows the
   fields and their sorts and is the syntax of a constant, so the fields need no group
   of their own. Its tool tip: the Java class, the interfaces, the `@UserDisplay`
   method if any, and the constructor documentation.
2. **Below it, in this order:** the instance operations declared in the type, the static
   operations, the related operations (4.1), one collapsed node per user interface with
   the operations the type has through it, and last the accessors in grey. An accessor
   that implements an interface operation (`Queue.items`) has no line of its own.
3. **Signatures are in the call form of GROOVE, with GROOVE type names**:
   `push(self, int): Container`. The receiver is `self`, which also tells an instance
   operation from a static one; a system sort is its keyword (`int`, `intseq`), a user
   value the simple name of its type or interface (unique since gh #944), a `UserSeq`
   `userseq<Stack>`, a tail `int*`. The issue proposed the Java form
   `add(Poly, Poly): Poly`; the call form is what has to be typed. Parameter names are
   left to the tool tip, since they are often not in the class file.
4. **Top level:** user types and user interfaces together by simple name, holder classes
   after them in plain style. Types and interfaces are expanded at first, interface
   sub-nodes collapsed.
5. **Marks:** an indeterminate operation (`@UserOperation(indeterminate = true)`) and an
   operation that hides a built-in sequence operator are said so in the tool tip; the
   second also gets the warning colour.
6. **No interaction in the first cut** beyond tool tips and expansion. Possible later:
   selecting a type emphasises the cells that declare it (needs the canvas), a double
   click copies a call template.

The component follows the Prolog and control syntax trees: a `JTree` of
`DefaultMutableTreeNode`s without icons, HTML lines, tool tips through
`getToolTipText(MouseEvent)`. The expansion state is kept across a rebuild by class
name.

### 4.3 Where it is shown

| Place | Now | Proposed |
|---|---|---|
| Rule, host, type display: view tab and editor tabs | upper panel: Labels (+ Properties for rules) | + tab "User types" (`AspectTab.getUpperInfoPanel`) |
| State display | one titled panel "Labels" | tabbed: Labels, User types |
| Control display | one titled panel "Control syntax" | tabbed: Control syntax, User types |
| LTS, Prolog, Groovy, properties | | unchanged |

The state display is where user values are met (as display strings, since gh #938), and
control programs call user operations and declare `user<Name>` variables, so both belong
in the list although the issue names only the graph tabs. Prolog sees user values as
Java object terms and cannot call the operations.

The tab is there only when the catalogue is not empty, as the issue says. When the user
classes have errors, `setUserClass` installs what it could; the tree shows that, and
the errors stay where they are reported now (the grammar property).

### 4.4 Refresh and tab selection

- One tree per place, all over the same catalogue object. A Swing component has one
  parent, and moving a single tree between displays at every switch is fragile.
- Each place tests `UserSignature.getCatalog() != shown` at the moments it already acts:
  `getUpperInfoPanel()` (called for every selection and grammar change),
  `StateDisplay` and `ControlDisplay` at `Change.GRAMMAR`. No registration through
  `addUser`, no new `SimulatorModel.Change` kind.
- `ResourceDisplay` remembers the selected upper tab as an index, and the listener is
  installed only for rules. The listener becomes unconditional and the restored index
  is clamped; "User types" is the last tab, so its coming and going does not shift the
  others.

### 4.5 Operations at the point of use

The tab answers "what is there"; the question in front of a graph is "what can be done
with *this*". Two additions, both fed by one method `Entry.getSummary()` (one HTML line:
`Stack: reverse; through Container: isEmpty, items, peek, pop, push`, accessors left
out):

- **Cell tool tips.** A node that holds or declares a user value gets one summary line
  per distinct user type: a rule node `user=Stack:`, a type node with a field
  `stack: user<Stack>`, a host or state node with a `Stack` value (run-time class,
  through `UserSignature.getValueSet`). Place: `AspectVertexCell.getNodeDescription`,
  next to `appendUserValues`. This is the one change under `gui/view/cell`.
- **Labels panel.** The entry `stack: user<Stack>` of `TypeTree` gets the same summary
  in its tool tip, and a pop-up item "Show user type" that selects the User types tab
  and the node of `Stack`. This is the step the issue set aside under "Relation to
  #944".

### 4.6 Syntax help (Ops tab of the rule editor)

Stays a flat list of everything that can be called, as the issue says. Three repairs:

1. Accessors get an entry (they can be called and are not listed).
2. A parameter without a name in the class file is shown by its type (`push(self,int)`)
   instead of `arg0`.
3. The entry and the tree share one tool tip text (4.1), so they cannot drift apart.

Not proposed: a second tab "User ops" in the syntax help. In the rule editor the tree
is in the panel right above it.

## 5. What this does for the operations that are not accessors

| | Now | After |
|---|---|---|
| Instance operation of a user type | Ops tab, rule editor only | first lines under its type, in every graph tab, the state and the control display; in the tool tip of every cell and label entry of that type |
| Operation of a user interface | Ops tab, with "implemented by" in the tool tip | under the interface, and under each implementing type as a sub-node |
| Static operation in a user type | Ops tab | under its type, and under every type its signature names |
| Static operation in a holder class | Ops tab | a node for the holder, and under every type its signature names |
| Constructor | Ops tab | the line of the type |
| Accessor | nowhere | grey, last under the type; in the Ops tab |

## 6. Rejected

- **In the label tree itself.** The issue gives four reasons; the first is gone since
  gh #944, the others stand (no entries for data types, entries stand for cells, the
  tree belongs to a graph). The link of 4.5 gives the connection without mixing them.
- **A display of its own, next to Prolog and Groovy.** Fits the grammar-level nature,
  but the content is wanted next to a graph or program, and the displays are for
  resources that can be edited.
- **The lower info panel.** It is the syntax help in editors and the nesting levels in
  rule view tabs; only the upper panel exists everywhere.
- **Organising by use alone** (under each type everything that takes or yields it, no
  node per class). Operations over system sorts only would have no place, and an
  operation would have no primary position. The `related` lists give the by-use view on
  top of the by-class one.

## 7. Slices

Each is mergeable on its own; sizes are estimates from reading the code.

| # | Content | Touches | Gates beyond suite and null check |
|---|---|---|---|
| 1 | `UserCatalog`, `Impl.isAccessor`, tool tip per operator incl. accessors; tests on the fixture classes of `test/algebra/user` | `algebra` (about 300 lines + tests) | |
| 2 | `UserTypeTree`; tab in the graph tabs; listener and index repair | `gui/tree`, `gui/display` (about 300 lines) | GUI tests, plus a new one: tab present for `junit/samples/user-display.gps`, absent without user classes, rebuilt after a change of `userOperations` |
| 3 | State and control display | `gui/display` (under 100 lines) | GUI tests |
| 4 | Summary in cell tool tips; Labels panel tool tip and "Show user type" | `gui/view/cell`, `gui/tree` (about 100 lines) | GUI tests, yFiles backend |
| 5 | Ops tab repairs | `algebra`, `annotation` (about 50 lines); `AlgebrasTest` | |
| 6 | CHANGES line; an entry on the list of web manual updates | | |

Slices 1 and 2 are the issue as written, with the non-accessor operations in front.
Slice 4 is where a reader of a graph gains most; slice 3 is cheap once 2 exists.

## 8. Decisions

1. **Placement** (4.1, 4.2): by declaring class, plus the related operations under every
   type they name. Recommended; the alternative is the declaring class only.
2. **Signature form** (4.2 rule 3): call form with GROOVE type names,
   `push(self, int): Container`. Recommended over the Java form of the issue.
3. **Accessors** (4.2 rule 2): in the constructor line, and as grey lines at the end.
   Alternative: the constructor line only, with the call syntax in its tool tip.
4. **Scope** (4.3): state and control display too. Recommended.
5. **Point of use** (4.5): cell tool tips and the Labels panel link. Recommended; it is
   the only slice with the yFiles gate.
6. **Ops tab** (4.6): the three repairs, among them entries for accessors.
7. **Presence**: the tab only when user classes are loaded, as in the issue. The
   alternative, always present and disabled, would advertise the feature to grammars
   that do not use it.
8. **Release**: 8.1.0 already carries gh #942 and gh #944, which this makes visible;
   slices 1 to 3 would fit it. Or after it.

## 9. Related open issues

- gh #951 (method-call syntax `s.pop()`): changes rule 3 of 4.2 to `self.push(int)`, in
  the one method that renders a signature.
- gh #940 (qualified names, overloading): several operations of one name would be told
  apart by exactly this tree; the catalogue is keyed by `Operator`, so it follows
  whatever identity that issue gives an operator.
- gh #949 (deferred operations): one more mark in rule 5 of 4.2.
