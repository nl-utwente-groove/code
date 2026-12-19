# User types and operations in the Simulator (gh #945)

*Status (2026-12-19): done. All six slices are on master since 2026-12-19
(be06b8b45, a fast-forward of branch `gh945-user-types-tab`, which is deleted), for
release 8.1.0; gh #945 is closed. What landed: the catalogue `algebra.UserCatalog`;
the tree `gui/tree/UserTypeTree` as a tab "User types" of the rule, host graph and
type graph tabs and of the control display, and reduced to types and fields in the
state display; the user operations out of the Ops tab, which is now also shown where
nothing is edited (`gui/display/SyntaxList`); the line "Operations of ..." in the
tool tip of a node and of a label tree entry with a user value, and the pop-up item
"Show user type". The change log has the entries. Gates on the tree that was merged:
the suite with the slow tests (1326 tests in 207 classes), the null check of the
whole project (baseline), the GUI tests (31 in 11 classes); the yFiles backend tests
ran on slice 5 (76 with the 6 known skips) and not on what came after it, which
touched `gui/tree` only. Where the result differs from the proposal is said per
section under "as built" and "changed after Arend's review"; the icons of the tree
went through four designs, of which the last, a letter in a box, is his choice
(section 4.2). Not done, and left on purpose: the text for the web manual, which is
written in one batch for the release (a description of the tab, and the one sentence
of `manual/data.md` that sends the reader to the syntax help panel for the user
operations); the interaction of rule 9 of section 4.2 beyond tool tips, expansion
and "Show user type"; and a choice between the three icon designs that
`UserTypeTree.MemberIcon.STYLE` keeps, should he want to look at the square and the
diamond again. The handoff state that went with this note is deleted; what it had
beyond this note were the gates per slice and the record of the reviews, which the
commit messages of the branch carry.*

*Proposal of 2026-12-14, revised 2026-12-17 for Arend's decisions of that day (section 8)
and for gh #951. Section 9 lists what the revision chose on its own and what Arend
said to it. The panel of the Ops tab is decided: the lower one (section 4.5).*

## 1. The request, and how it is read here

gh #945 asks for a tab "User types" in the upper info panel of the graph tabs, with a
tree of the user types and user interfaces and their operations. The request for this
note added: better visibility for the user operations that are not field accessors.

Since gh #951 a field of a user value is written `s.items` and an operation
`s.push(1)`, so a user type reads like a node type: it has a name, fields that are its
attributes, and operations on top of that. The tree follows that analogy (Arend,
2026-12-17): the line of a type is its name, the fields come first below it, the
operations after them. The operations are what a node type does not have and what a
reader of a graph cannot find anywhere now; they get a place in every display where
they can be written or met.

## 2. What exists

Checked on master 775914d92; paths are under `src/main/java/nl/utwente/groove`.

- **One listing, in editors only.** User operations appear in the "Ops" tab of the
  "Label syntax help", the lower info panel of the rule editor and, since gh #950, of
  the host graph editor (`gui/display/AspectEditorTab.createSyntaxHelp`). No read-only
  tab has it, nor the state display, nor the control display (its "Control syntax" tree
  comes from `CtrlDoc`).
- **The listing is flat and mixed.** "Ops" is a `JList` over the keys of
  `Algebras.getOpDocMap()`, a `TreeMap`: user operations stand alphabetically between
  the built-in operators, as `[USER:]self.push(arg0)` or, for a field,
  `[INTSEQ:]self.items`. The parameter names come from `Parameter.getName()`, so for
  classes compiled without `-parameters` they are expected to read `arg0`, `arg1` (not
  looked at in the running Simulator).
- **Fields are known.** `UserSignature.isField(Operator)` holds for the accessor of a
  record component that is an operator of its own, and for an operation of a user
  interface that is declared a field (`@UserField`; `@UserOperation(field = true)`
  when this was written), the promise that every
  implementing user type has the value as a component. A component that implements an
  interface operation *without* that declaration is no field: it is written `v.items()`.
- **No structured description of the user classes.** `UserSignature` has
  `getImplementations()` (operator to `Impl(executable, receiver)`, in load order) and
  `getUserTypes(Class)`; the lists of user types and of user interfaces are private.
- **Declared types are shown since gh #944.** `Sort.toLine` gives `user<Stack>` in the
  type graph, rule and host views and in the Labels panel (`gui/tree/TypeTree`). The
  issue text predates this: its first argument against the label tree (the type graph
  does not know the user types) no longer holds, and its "relation to #944" step can be
  part of the work.
- **Info panels.** `AspectTab.getUpperInfoPanel()` builds a `JTabbedPane` per tab
  instance (one shared view tab per display, one tab per edited graph): Labels, plus
  Properties for rules only. The lower panel of a view tab is "Nesting levels", for a
  rule that has them; that of an editor tab is the syntax help.
  `ResourceDisplay.buildInfoPanel()` asks the selected tab for its panels at every
  selection and at every grammar change. The state display has a single `TitledPanel`
  with the label tree, the control display a single `TitledPanel` with the syntax tree.
- **Reload.** User classes are (re)loaded by `SystemStore.loadProperties()`, at a reload
  and at a change of the properties `userOperations` and `userClassPath`. The GUI hears
  of it only as `Change.GRAMMAR`. `AspectEditorTab` rebuilds its help when
  `Algebras.getOpDocMap()` returns another object, on purpose without a callback
  through `UserSignature.addUser` (such a callback kept closed editor tabs alive,
  dc4a15161).

## 3. Proposal in one paragraph

A read-only catalogue of the loaded user classes in `algebra`; one tree component over
it in `gui/tree`; that tree as a tab "User types" in the graph tabs, the control
display and, reduced to names and fields, the state display; the user operations taken
out of the Ops tab, which becomes a list of the built-in operators and is then also
shown when a rule is viewed and in the control display; and a summary of the operations
in the tool tips of the cells and label tree entries that carry a user type. The
neutral view layer is touched in one place only (a tool tip, slice 5).

## 4. Design

### 4.1 The catalogue (`algebra.UserCatalog`)

`UserSignature` is over 2300 lines; the catalogue is a class of its own, built from
`getImplementations()` and the lists of user types and of all user classes (which have
package-private getters). As built in slice 1:

```java
public final class UserCatalog {
    public List<Entry> getEntries();          // types and interfaces by name, then holders
    public boolean isEmpty();
    public @Nullable Entry getEntry(Class<?> userClass);
    public @Nullable Entry getEntry(String name);   // a type or interface, as in user<Name>
    public @Nullable Op getOp(Operator operator);

    public enum ClassKind { TYPE, INTERFACE, HOLDER }
    public enum OpForm { CONSTRUCTOR, FIELD, METHOD, STATIC }

    /** A loaded user class. */
    public static final class Entry {
        Class<?> getUserClass(); String getName(); ClassKind getKind();
        Line getLine();                // the name; bold for a TYPE, italic for an INTERFACE
        @Nullable Op getConstructor(); // TYPE only
        List<Op> getFields();          // TYPE: its fields, in declaration order;
                                       // INTERFACE: its declared fields, by name
        List<Op> getOps();             // the other operations declared here: the ones
                                       // on a value by name, then the static ones by name
        List<Entry> getInterfaces();   // the user interfaces it implements or extends
        List<Entry> getImplementers(); // INTERFACE: the user types that implement it
        String getToolTip();           // HTML; for a TYPE with the constructor call
    }

    public record Op(Operator operator, UserSignature.Impl impl, OpForm form,
        Line line,                     // as shown in the tree, see 4.2
        String toolTip,                // HTML, as in the Ops tab, plus the marks of rule 7
        @Nullable Sort hidden) {}      // a sequence sort whose built-in operator it hides
}
```

Where this differs from the sketch of the proposal, and why:

- **Classes with identity rather than records**, for the catalogue and its entries.
  Entries refer to each other in both directions (interfaces and implementers), which
  a record cannot be built with and whose generated `equals`, `hashCode` and `toString`
  would not end; and a catalogue is tested for being up to date by identity, which the
  `equals` of a record would blur.
- **`OpForm` rather than `OpKind`**: `Operator.getKind()` yields a
  `util.parse.OpKind`, which is something else.
- **The constructor is an operation of the entry**, with form `CONSTRUCTOR`, so that
  every operator of `getImplementations()` has exactly one `Op` (`getOp`) and the tests
  of the constructor documentation have a place to read it from in slice 2.
- **A line is a `util.line.Line`**, as `Sort.toLine` yields, which the tree turns into
  HTML; whether an operation is static is not in the line (`Op.isStatic()`).
- **The order of the top level is that of `getEntries()`** (rule 6 of 4.2), so that
  the full and the reduced tree have it from one place.
- **A user interface has `getInterfaces()` too**: the ones it extends.

Further:

- `UserSignature.getCatalog()` is lazy and reset with the user classes, like
  `getOperators()`. A reload yields another object, so a GUI component tests staleness
  by identity.
- `HOLDER` is a class that is neither user type nor user interface and only has static
  `@UserOperation` methods (the `UserOps*` fixtures). The tree of the issue has "one
  node for each user type and each user interface", so these operations would have had
  no place.
- An operation is listed under its declaring class only (decision 1).
- The field of a type that implements a declared field of a user interface is the
  operator of the interface: the entry of the type lists it all the same, since it is a
  component of the type.
- The tool tip text of a user operation moves out of the loop in
  `Algebras.computeOpDocMap` and `createUserHelp` into the catalogue
  (`UserCatalog.createHelp`), unchanged in content: the header, the body, "Can also be
  written `push(self, arg)`", the parameters, the declaring class and implementers.
  The catalogue adds the two marks of rule 7 of 4.2 to it.
- A class that is neither user type nor user interface and of which no operation
  could be installed has no entry.

### 4.2 The tree (`gui/tree/UserTypeTree`)

For an interface `Container` that declares `items` a field, records `Queue` and `Stack`
that implement it, of which `Stack` adds `reverse`, and a holder `UserOps`:

```
Container                          italic, as an abstract node type
    items: intseq
    isEmpty(): bool
    peek(): int
    pop(): user<Container>
    push(int): user<Container>
Queue                              bold, as a node type
    items: intseq
  > Container                      collapsed: isEmpty, peek, pop, push
Stack
    items: intseq
    reverse(): user<Stack>
  > Container
    ofSize(int): user<Stack>       underlined: static
UserOps                            plain
    addUp(int, int): int           underlined: static
```

(`ofSize` is made up for the example, to show where a static operation of a type goes.)

Rules of the layout:

1. **The line of a class is its simple name.** A user type in bold and a user interface
   in bold italic (italic only until the review of slice 2), as node types and abstract
   node types are; a holder class in plain style.
   The tool tip of a user type holds the constructor call (`Stack(items)`), the Java
   class, the interfaces and the `@UserDisplay` method if any; that of an interface the
   implementing user types.
2. **Fields first**, as the attributes of a node type in the Labels panel and rendered
   by the same method (`Sort.toLine`): `items: intseq`. A field is what is written as
   one (`UserSignature.isField`): for a user type its components in declaration order,
   for a user interface its declared fields. A component that implements an operation
   of a user interface that is not declared a field is written `v.items()` and is
   therefore no field here: it is one of the instance operations, `items(): intseq`,
   in the node of that interface (rule 5).
3. **Then all instance operations, then the static ones, both by name**, in method
   form without the receiver: `push(int): user<Container>`, which is what is written
   after `s.`, as a field line is. A static operation is underlined (the UML
   convention) and is called without a receiver: `addUp(1, 2)`. Parameter names are
   left to the tool tip, since they are often not in the class file.
4. **Types are written as in graphs and control programs**: a system sort by its
   keyword, a user value as `user<Name>` or `userseq<Name>`, a tail as `int*`.
5. **The instance operations of a user type** are its own, followed by one collapsed
   node per user interface with the operations the type has through it, fields left
   out (they are under rule 2). The static operations come after these nodes.
6. **Top level:** user types and user interfaces together by simple name, holder
   classes after them. Types and interfaces are expanded at first.
7. **Marks:** an indeterminate operation and an operation that hides a built-in
   sequence operator are said so in the tool tip; the second also gets the warning
   colour.
8. **The reduced form** for the state display (decision 4): the user types with their
   fields only, so rules 1 and 2; no holder classes and, since the review of slices 3
   and 4, no user interfaces.
9. **No interaction in the first cut** beyond tool tips and expansion. Possible later:
   selecting a type emphasises the cells that declare it (needs the canvas), a double
   click copies a call template.

The component follows the Prolog and control syntax trees: a `JTree` of
`DefaultMutableTreeNode`s without icons, HTML lines, tool tips through
`getToolTipText(MouseEvent)`. The expansion state is kept across a rebuild by class
name.

As built in slice 2 (`UserTypeTree`, tested without a display by `UserTypeTreeTest`),
where the rules above leave a choice:

- **A user interface that extends another has a node for it too**, collapsed, as a
  user type has for the interfaces it implements. Under a user interface that node
  also has the fields of the extended interface, since the entry of the extending
  interface lists only the fields it declares itself; under a user type it has not
  (rule 5).
- **No node for an interface through which a type has nothing but fields**: the node
  would be an empty one. The tool tip of the type names the interface.
- **Holder classes are collapsed at first** (rule 6 read to the letter); a class with
  many static operations then does not push the types out of sight.
- **Nothing can be selected**: the tree has no selection model, so a click does not
  paint a row as selected.
- The tree shows the catalogue it is given (`setCatalog`, or `refresh()` for the
  current one) and does nothing when that is the one it shows. The reduced form of
  rule 8 is not built yet (slice 3).

Changed after Arend's review of slice 2 (2026-12-18), against the rules above:

- **The look is that of the Labels panel.** The tree has the user interface of the
  label tree (`BasicTreeUI`, as `CheckboxTree` installs it, not that of the
  look-and-feel), its row insets and its background: the default one of a tree in a
  view tab, the editor background in an editor tab, none while disabled. The first
  cut had followed the control syntax tree and took the background of its panel.
- **The node of an interface under a class has the supertype icon** of the label tree
  (`TypeTree.getModeIcon(false)`, the open arrow that the Labels panel puts in front
  of a supertype).
- **A user interface is in bold italic**, as an abstract node type is in the label
  tree (rule 1 said italic).
- **The constructor is a line of its own**, the first after the fields:
  `Stack(int*): user<Stack>`. It is not underlined, though it is called without a
  receiver as a static operation is: its name says what it is. (Rule 1 and section 6
  had it in the tool tip only; it is still there, with the names of the components.)

As built in slice 3, the reduced form of rule 8: `new UserTypeTree(true)`. It has the
user types (and had the user interfaces until the review), each with its fields; the line and the tool tip of a
class are those of the full form (so the tool tip of a type still names its
constructor and its interfaces). A class without fields is a line without a handle.
`UserTypeTree.isEmpty()` says whether the tree has nodes, which for the reduced form
is not what the catalogue says: a grammar with holder classes or user interfaces
only has a catalogue that is not empty and a reduced tree that is.

Changed after Arend's review of slices 3 and 4 (2026-12-18):

- **Every field and operation has an icon** (`UserTypeTree.getIcon(OpForm)`): a
  square for a field, a circle for an operation, a diamond for a constructor; filled
  for what a user value has (a field, an operation on a value), open for what is
  called without one (a constructor, a static operation). The icons are painted and
  as large as the supertype icon. A first cut of his proposal, which left open
  whether constructors and statics get one. **Replaced on his review of that cut
  (2026-12-18)** by the icons of the outline of a Java class in Eclipse: an open
  square for a field and an open circle for every operation and for the
  constructor, with a superscript C for a constructor and S for a static
  operation. The shape is at the lower left of the icon for all four, so that the
  shapes of a column line up whether or not there is a letter. After he had seen
  them: the shapes in black with an outline that runs through the middle of the
  pixels (a square whose sides are one pixel of the full colour, a circle with a
  slightly wider line that stays within the pixels of its bounds), and the letter
  smaller, in dark grey and two pixels away from the circle. The letter is plain,
  not bold: at this size a bold S is a blot.
  **Replaced once more (2026-12-19)**: next to the sharp square the circle still
  looked the heavier of the two and the square thin and to the left of it, and he
  suggested a diamond in place of the circle. Now nothing of the icon is drawn as a
  line: every pixel is painted, without anti-aliasing. A square of 7 pixels with
  sides of one pixel for a field; for an operation a diamond of 9 pixels around the
  same centre, made of two rings of pixels (one ring is a line whose pixels touch at
  the corners only, which is lighter than a side of the square; the diamond is the
  larger of the two because it fills half the square around it); the C and the S as
  letters of 4 by 5 pixels in dark grey. Six designs were put to him in one picture
  (the thin diamond, letters from the font, both shapes two pixels thick, both
  filled, a smaller pair), this one built as the one advised. On a screen that is
  scaled the pixels are scaled with it, so the icon is blocky there, not blurred.
  **And once more, the same day, on another principle that he asked to see: a letter
  in a box.** F for a field, C for a constructor, O for an operation on a value and
  S for a static operation, as letters of 5 by 7 pixels in black, in a grey box of
  11 pixels that stands on the base line of the text and reaches as high as a
  capital. His choice out of five forms of it (a black box, a light grey inside,
  white on a dark box, a smaller box with letters of 5 by 5): the grey box lets the
  letter carry the icon. What was said against the principle and did not weigh for
  him: four boxes are told apart by reading and not at a glance, and the box is as
  tall as the text next to it. The square and the diamond, and the same with a
  light grey inside (which does not show on the light grey background of an
  inactive resource), are kept for him to consider again:
  `UserTypeTree.MemberIcon.STYLE` selects the design, and the three are in the
  class.
- **No line is underlined** (his decision of 2026-12-18, on the advice given with
  the new icons): the S of the icon says that an operation is static, and the
  underline next to it made a holder class a block of underlined lines. This
  replaces the underline of rule 3 and of the example above; the constructor line
  never had one. The order of the lines is unchanged: fields, constructor,
  operations on a value, interface nodes, static operations.
- **No user interfaces in the reduced form** (his decision, against point 6 of
  section 9): a value in a state always is of a user type, whose node has all its
  fields, also those that a user interface declares.
- **The tool tip of a field** starts with "Field x contains int-typed value", that of
  **a constructor** with "Constructor Name"; both had the header and the "yields"
  phrase of an operation.

### 4.3 The Ops tab

With the tree in place the user operations leave the Ops tab (decision 6):
`Algebras.getOpDocMap()` holds the built-in operators only. It then no longer depends
on the user classes, so its reset through `UserSignature.addUser` and the staleness
test in `AspectEditorTab` go as well. The tests that read the help of user operations
from the map (`UserSignatureTest`, `UserSeqOpsTest`) read it from the catalogue; the
reload test becomes the identity test of the catalogue.

The list and its renderer move out of `AspectEditorTab` into a class of their own, so
that the Ops tab can also be shown where nothing is edited (slice 4).

As built in slice 2: the syntax help of an editor is built once again, so the removal
of the listener of a superseded help (80ecb49ed) went with the staleness test. The
catalogue has no syntax item (`[int:]self.intField`), and nothing shows one any more;
the tests that asserted it now assert `Op.form()` and `Op.line()` (`intField: int`,
form `FIELD`). `testOpDocReload` went, `UserCatalogTest.testReload` covers it.

As built in slice 4: `gui/display/SyntaxList`, a list of syntax items over a map from
item to documentation, in which nothing can be selected; `SyntaxList.createOpsList()`
is the list of the built-in operators. The editor builds every tab of its syntax help
from this class, and its own documentation map no longer holds the operators.

### 4.4 Where each is shown

| Place | Upper panel | Lower panel |
|---|---|---|
| Rule view | Labels, **User types**, Properties | Nesting levels (if any), **Ops** |
| Rule editor | Labels, **User types**, Properties | syntax help as now (Nodes, Edges, RegExpr, Expr, Ops) |
| Host view | Labels, **User types** | **Ops** (section 9, point 4) |
| Host editor | Labels, **User types** | syntax help as now (Nodes, Edges, Ops) |
| Type view and editor | Labels, **User types** | as now |
| State display | Labels, **User types (reduced)** | |
| Control display | one panel, tabbed: Control syntax, **Ops**, **User types** | |
| LTS, Prolog, Groovy, properties | unchanged | |

- The lower panel of a rule view becomes a tabbed pane; it is there for every rule,
  where now it is there only for a rule with nesting levels.
- The tab "User types" is there only when the catalogue is not empty (decision 7).
  When the user classes have errors, `setUserClass` installs what it could; the tree
  shows that, and the errors stay where they are reported now (the grammar property).
- Prolog sees user values as Java object terms and cannot call the operations.

As built in slices 3 and 4, where the table leaves a choice:

- **The info panels of the state display and the control display are tabbed panes
  that stay enabled** (`InfoTabbedPane`): disabling one disables the content of its
  tabs, as the single titled panel did before, but the tabs can still be selected.
  So the user types can be read in the control display while no control program is
  selected, and in the state display while there is no state.
- **A single tab is still a tabbed pane**: the state display without user types has
  the one tab "Labels" where it had a panel with that title, and the lower info panel
  of a host view has the one tab "Ops". This is what a host view has in its upper
  panel.
- **The nesting levels are the first tab of the lower panel of a rule view**, there
  only for a rule that has them. The tab is selected when it comes, until the user
  selects "Ops" while it is there; from then on "Ops" stays in front, until the user
  selects the nesting levels again (`AspectTab.updateLevelPanel`). The type view has
  no lower panel. Whether the rule has nesting levels is asked through
  `RuleLevelTree.hasLevels()`, which brings the tree up to date with the canvas
  first: its enabling alone can be that of the rule shown last.
- **Backgrounds.** Tree and list have the background of what is next to them: in a
  view tab that of an active or inactive resource (white or light grey), as the
  label tree and the nesting levels; in the state display that of the state, also
  for an error state and an internal one; in the control display that of the control
  syntax tree. The user types tree of the state display is hatched for an absent
  state as the label tree is (since the review of slices 3 and 4; slice 3 had left
  that out).
- The remembered index of the lower panel in `ResourceDisplay` is still not used:
  the view tab of a display is one object, so its pane keeps its own selection, and
  the syntax help of an editor follows the cell that is edited.

### 4.5 Decided: the Ops tab stays in the lower panel

*Arend, 2026-12-17, after the advice below: "Keep Ops in the lower panel". The table of
4.4 stands. The considerations are kept for the record.*

Arend's question of 2026-12-17. The table of 4.4 has the Ops tab in the lower panel.
The alternative: a tab "Ops" in the upper panel of the rule and host tabs, next to
"User types", and out of the syntax help of the editors.

For the upper panel:

- Built-in and user operations stand side by side, as two tabs of one pane.
- The upper panel exists in every tab, so view and editor are alike without further
  work, and the lower panel of a rule view stays what it is: the nesting levels, and
  nothing for a rule without them.

For the lower panel:

- The two panels have different subjects now: the upper one is about this grammar and
  this graph (its labels, its properties, its user types), the lower one about the
  language (the syntax help). The built-in operators are language.
- In an editor the two can be seen at once: the user types above, the built-in
  operators below, with the Expr tab that explains how they are combined next to the
  Ops tab. In one tabbed pane only one of them shows at a time.
- A rule tab would get four upper tabs (Labels, Properties, User types, Ops) in a
  narrow panel.

Advice: the lower panel, mainly for the second point; what it costs is that a rule
view always has a split info panel, with the nesting levels and the operators as two
tabs of its lower half. The control display has one panel either way.

### 4.6 Refresh and tab selection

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
- As built in slice 2, all of this is in `AspectTab.getUpperInfoPanel()`, where the
  listener was installed; `ResourceDisplay` did not change. When the tab goes while it
  is selected, the tab before it is selected and remembered.
- Since the review of slices 3 and 4 the properties are the last tab of a rule tab
  (Arend's decision; the table of 4.4 has the new order), so the user types come and
  go in front of them. The selected tab is therefore remembered by the name of its
  component (`ResourceDisplay.getInfoTabName`), not by its index, and when the user
  types go while they are selected, `UserTypePanel` selects the tab before them.
- As built in slice 3, the coming and going of the tab is in `gui/display/UserTypePanel`
  (`update(JTabbedPane)`: refresh the tree, then add the panel as the last tab or
  remove it, by what the tree says), shared by the graph tabs, the state display and
  the control display. The two displays call it when their info panel is made and at
  `Change.GRAMMAR`.

### 4.7 Operations at the point of use

The tab answers "what is there"; the question in front of a graph is "what can be done
with *this*". Two additions (decision 5), both fed by one method `Entry.getSummary()`
(one HTML line: `Stack: reverse(); through Container: isEmpty(), peek(), pop(), push()`,
fields left out since the value shows them):

- **Cell tool tips.** A node that holds or declares a user value gets one summary line
  per distinct user type: a rule node `user=Stack:`, a type node with a field
  `stack: user<Stack>`, a host or state node with a `Stack` value (run-time class,
  through `UserSignature.getValueSet`). Place: `AspectVertexCell.getNodeDescription`,
  next to `appendUserValues`. This is the one change under `gui/view/cell`.
- **Labels panel.** The entry `stack: user<Stack>` of `TypeTree` gets the same summary
  in its tool tip, and a pop-up item "Show user type" that selects the User types tab
  and the node of `Stack`. This is the step the issue set aside under "Relation to
  #944".

As built in slice 5, where the above leaves a choice or was changed:

- **The summary says what it is**: `Operations of Stack: reverse(); through Container:
  isEmpty(), peek(), pop(), push()`. The bare `Stack: ...` of the proposal did not say,
  in a tool tip between other lines, what the list is. A type that has operations
  through its interfaces only reads `Operations of Stack through Container: ...`.
  The operations are the ones on a value, by name and without parameter types; the
  constructor and the static operations are not in it. `Entry.getSummary()` is `null`
  for a class without operations on a value, and such a class gets no line anywhere.
- **Which values a cell counts.** Declared: a node `user=Stack:`, and a field that a
  node type declares by a loop `user=Stack:stack`. Held: a value node of a host graph
  or state, and an attribute `let:stack = Stack(...)` of a host graph. Beyond the
  proposal: a value that a rule assigns (`let:c = s.push(1)`) has the user types that
  are known of the expression, through the new `AspectEdge.getAssignedUserTypes()`
  (the typing of the variables is with the aspect graph, not with the cell). A set of
  user types counts as the type or interface it was made from, else as its members;
  the set of all user types stands for "not known" and gets no line. A sequence of
  user values gets the lines of the types of its elements.
- **"Show user type" is for the entry under the mouse**, where the other items of
  that menu are for the selection (a right click does not select in this tree); where
  the menu is asked for next to the entries, it is for the selected entry if that is
  the only one.
- **Revealing in place of selecting** (`UserTypeTree.reveal`): the tree has no
  selection, so the tab is brought in front, the node of the class is expanded and
  scrolled to (its line at the top if there is more below it than fits), and its line
  gets the background of a selection in a tree without the focus, until the mouse is
  pressed on the tree, another class is revealed or the user classes are loaded anew.
- **In the state display the item is there for a user type only**: its tree has no
  user interfaces (4.2, rule 8), and the item is offered where the tree has a node for
  the declared type (`UserTypeTree.hasNode`). The summary in the tool tip is there for
  an interface too. The same test leaves the item out for a declared type of which no
  class is loaded.
- The label tree is told its user types tree by `TypeTree.setUserTypeTree`; the two
  hooks in `LabelTree` (`addEntryItems`, `getToolTipLine`) do nothing for the tree of
  the LTS display.

## 5. What this does for the operations that are not fields

| | Now | After |
|---|---|---|
| Instance operation of a user type | Ops tab, rule and host editor only | under its type after the fields, in every graph tab and the control display; in the tool tip of every cell and label entry of that type |
| Operation of a user interface | Ops tab, with "implemented by" in the tool tip | under the interface, and under each implementing type as a sub-node |
| Static operation | Ops tab | under its class, marked by its icon (underlined until 2026-12-18); a holder class gets a node of its own |
| Constructor | Ops tab | the tool tip of the type |
| Field | Ops tab | first lines under its type, also in the state display |

## 6. Rejected

- **In the label tree itself.** The issue gives four reasons; the first is gone since
  gh #944, the others stand (no entries for data types, entries stand for cells, the
  tree belongs to a graph). The link of 4.7 gives the connection without mixing them.
- **A display of its own, next to Prolog and Groovy.** Fits the grammar-level nature,
  but the content is wanted next to a graph or program, and the displays are for
  resources that can be edited.
- **The lower info panel for the tree.** It is the syntax help in editors and the
  nesting levels in rule view tabs; only the upper panel exists everywhere.
- **The constructor call as the line of a type** (first version of this note). It
  breaks the analogy with a node type; it is in the tool tip.
- **Listing an operation under every type its signature names** (first version). Not
  for now (decision 1).

## 7. Slices

All for release 8.1.0 (decision 8). Each is mergeable on its own; sizes are estimates
from reading the code.

| # | Content | Touches | Gates beyond suite and null check |
|---|---|---|---|
| 1 | `UserCatalog` with lines and tool tips; tests on the fixture classes of `test/algebra/user`. The help map still holds the user operations, built by the same code | `algebra` (about 300 lines + tests) | |
| 2 | `UserTypeTree`; the tab in the graph tabs; listener and index repair; user operations out of the help map and the Ops tab, tests moved | `gui/tree`, `gui/display`, `algebra` (about 350 lines) | GUI tests, plus a new one: tab present for `junit/samples/user-display.gps`, absent without user classes, rebuilt after a change of `userOperations` |
| 3 | State display (reduced form) and control display. Built | `gui/display`, `gui/tree` | GUI tests |
| 4 | The Ops list as a class of its own; in the rule and host view and the control display. Built | `gui/display` | GUI tests |
| 5 | Summary in cell tool tips; Labels panel tool tip and "Show user type". Built | `gui/view/cell`, `gui/tree`, `algebra`, `grammar/aspect` | GUI tests, yFiles backend |
| 6 | CHANGES; the list of web manual updates (the manual text of gh #951 that sends the reader to the Ops tab for user operations, if any, changes with it). Built: the entries are in CHANGES; the manual has one such sentence, in the section on the user sort of the data chapter | | |

Slice 2 removes the user operations from the Ops tab in the same change that adds the
tree, so that no state of master is without a listing.

## 8. Decisions (Arend, 2026-12-17)

1. **Placement:** by declaring class only, for now.
2. **Signature form:** the form of GROOVE, not the Java form. Since gh #951 that is
   the method form; see section 9, point 1.
3. **Fields:** first under the type, as attributes under a node type; the line of a
   type is its name, the constructor call is in the tool tip.
4. **Scope:** state and control display too; in the state display only the type names
   and the fields.
5. **Point of use:** as proposed (4.7).
6. **Ops tab:** the user operations are no longer in it. The tab itself is also shown
   when a rule is viewed and in the control display.
7. **Presence:** the tab "User types" only when user classes are loaded.
8. **Release:** all of it in 8.1.0.
9. **Panel of the Ops tab:** the lower one (section 4.5).

## 9. Chosen in the revision, and what Arend said to it (2026-12-17)

He commented on points 1 and 3; the others stood without comment and are taken as
accepted.

1. **Operations in method form without the receiver**, `push(int): user<Container>`,
   static ones underlined (until 2026-12-18, see 4.2: the icon says it now). The decision "call form" was taken on a note that showed
   `push(self, int): Container` and predates gh #951 on master. Arend: instance
   operations first, static ones next, both by name. So it is in rule 3 of 4.2.
2. **`user<Container>` in the lines**, not the bare name. It is what `Sort.toLine`
   gives for the fields, and what graphs and control programs show.
3. **A component that implements an operation of a user interface that is not declared
   a field.** The revision put it with the fields, with parentheses. Arend: fields
   first, all instance operations next; so it is an instance operation and stands with
   those (rule 2 of 4.2). Read here as: in the node of its interface, where the other
   operations of that interface are, since it is one of them. In the state display
   such a type shows without that component. Arend, later that day, on this reading:
   "The interface node reading is fine". The catalogue is built to it.
4. **Ops in the host view too.** Not asked for; the host editor has the tab since
   gh #950, and the rule is then "where the editor has it, the view has it".
5. **The other help tabs** (Nodes, Edges, RegExpr, Expr) stay with the editors.
6. **State display:** user interfaces are listed (name and declared fields), since a
   declared attribute type can be one; holder classes are not. *Overturned by Arend on
   2026-12-18: no user interfaces in the state display, as they cannot occur in the
   graph.*

## 10. Related issues

- gh #951 (method form, fields): on master, worked into this revision.
- gh #940 (qualified names, overloading), open: several operations of one name would
  be told apart by exactly this tree; the catalogue is keyed by `Operator`, so it
  follows whatever identity that issue gives an operator.
- gh #949 (deferred operations), open: one more mark in rule 7 of 4.2.
