/* GROOVE: GRaphs for Object Oriented VErification
 * Copyright 2003--2023 University of Twente
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific
 * language governing permissions and limitations under the License.
 *
 * $Id$
 */
package nl.utwente.groove.test.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreePath;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.algebra.UserCatalog.OpForm;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.gui.Icons;
import nl.utwente.groove.gui.tree.UserTypeTree;
import nl.utwente.groove.test.algebra.user.UserContainer;
import nl.utwente.groove.test.algebra.user.UserOps;
import nl.utwente.groove.test.algebra.user.UserTypeQueue;
import nl.utwente.groove.test.algebra.user.UserTypeStack;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests the tree of the user classes (gh #945) on the fixture classes of
 * {@code nl.utwente.groove.test.algebra.user}: the nodes and their order,
 * which of them are expanded, and that the expansion survives the loading of
 * the user classes.
 * The tree is not shown, so this test does not need a display.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Fable 5.2, 2026-12")
public class UserTypeTreeTest {
    /** Unloads the user classes. */
    @AfterEach
    public void tearDown() {
        UserSignature.setUserClass(Collections.emptyList());
    }

    /** The nodes of the user classes, in the order and with the lines of the design. */
    @Test
    public void testNodes() {
        load("UserOps", "UserTypeIntString", "UserTypeDocumented", "UserTypeStack");
        var tree = new UserTypeTree();
        assertNull(tree.getCatalog());
        assertEquals(List.of(), texts(root(tree)));
        assertSame(UserSignature.getCatalog(), tree.refresh());
        assertSame(UserSignature.getCatalog(), tree.getCatalog());
        // user types and user interfaces by name, then the other classes
        assertEquals(List
            .of("UserContainer", "UserNamed", "UserTypeDocumented", "UserTypeIntString",
                "UserTypeStack", "UserOps"),
                     texts(root(tree)));
        // a user interface: fields, operations, the user interfaces that it extends
        var container = child(root(tree), "UserContainer");
        assertEquals(List
            .of("items: intseq", "isEmpty(): bool", "next(): int", "push(int): user<UserContainer>",
                "sameItems(user<UserContainer>): bool", "UserNamed"),
                     texts(container));
        assertEquals(List.of("name(): string"), texts(child(container, "UserNamed")));
        assertEquals(List.of("name(): string"), texts(child(root(tree), "UserNamed")));
        // a user type: fields, constructor, operations on a value, static operations
        var documented = child(root(tree), "UserTypeDocumented");
        assertEquals(List
            .of("value: int", "UserTypeDocumented(int): user<UserTypeDocumented>",
                "plus(int): int", "scaledBy(int): int", "addUp(int, int): int",
                "isBetween(int, int, int): bool", "nought(): int", "whole(int): int"),
                     texts(documented));
        // no line is underlined: the icon says which operations are static
        assertTrue(children(documented).stream().noneMatch(n -> n.toString().contains("<u>")));
        // a user type has the operations of a user interface in the node of that interface,
        // without the fields, which are its own
        var stack = child(root(tree), "UserTypeStack");
        assertEquals(List
            .of("items: intseq", "UserTypeStack(string, int*): user<UserTypeStack>", "UserContainer",
                "UserNamed"),
                     texts(stack));
        assertEquals(List
            .of("isEmpty(): bool", "next(): int", "push(int): user<UserContainer>",
                "sameItems(user<UserContainer>): bool"),
                     texts(child(stack, "UserContainer")));
        assertEquals(List.of("name(): string"), texts(child(stack, "UserNamed")));
        // the line of a class is in bold for a user type and in bold italic for a user interface
        assertEquals("<html><strong>UserTypeStack</strong></html>", stack.toString());
        assertEquals("<html><i><strong>UserContainer</strong></i></html>", container.toString());
        assertEquals(container.toString(), child(stack, "UserContainer").toString());
        // the node of a class has no icon; that of an interface under a class has
        // the one of a supertype
        assertNull(icon(tree, "UserTypeStack"));
        assertNull(icon(tree, "UserContainer"));
        assertSame(Icons.ARROW_OPEN_DOWN_ICON, icon(tree, "UserTypeStack", "UserContainer"));
        assertSame(Icons.ARROW_OPEN_DOWN_ICON, icon(tree, "UserContainer", "UserNamed"));
        // a field or operation has the icon of its form
        assertSame(UserTypeTree.getIcon(OpForm.FIELD),
                   icon(tree, "UserTypeStack", "items: intseq"));
        assertSame(UserTypeTree.getIcon(OpForm.FIELD), icon(tree, "UserContainer", "items: intseq"));
        assertSame(UserTypeTree.getIcon(OpForm.CONSTRUCTOR),
                   icon(tree, "UserTypeDocumented",
                        "UserTypeDocumented(int): user<UserTypeDocumented>"));
        assertSame(UserTypeTree.getIcon(OpForm.METHOD),
                   icon(tree, "UserTypeDocumented", "plus(int): int"));
        assertSame(UserTypeTree.getIcon(OpForm.METHOD),
                   icon(tree, "UserTypeStack", "UserContainer", "isEmpty(): bool"));
        assertSame(UserTypeTree.getIcon(OpForm.STATIC),
                   icon(tree, "UserTypeDocumented", "nought(): int"));
        // the icons differ from each other and are as large as that of a supertype
        var icons = Arrays.stream(OpForm.values()).map(UserTypeTree::getIcon).toList();
        assertEquals(OpForm.values().length, new HashSet<>(icons).size());
        for (var icon : icons) {
            assertEquals(Icons.ARROW_OPEN_DOWN_ICON.getIconWidth(), icon.getIconWidth());
            assertEquals(Icons.ARROW_OPEN_DOWN_ICON.getIconHeight(), icon.getIconHeight());
        }
        var ops = child(root(tree), "UserOps");
        assertEquals("<html>UserOps</html>", ops.toString());
        // a holder class has static operations only, which their icon says
        assertFalse(texts(ops).isEmpty());
        for (var text : texts(ops)) {
            assertSame(UserTypeTree.getIcon(OpForm.STATIC), icon(tree, "UserOps", text));
        }
        assertTrue(children(ops).stream().noneMatch(n -> n.toString().contains("<u>")));
    }

    /** A user interface without operations on a value has no node under a user type
     * that implements it: the fields are those of the user type.
     */
    @Test
    public void testFieldInterface() {
        load("UserTypeBox", "UserTypeCrate");
        var tree = new UserTypeTree();
        tree.refresh();
        // the component volume implements an operation that is no field
        var box = child(root(tree), "UserTypeBox");
        assertEquals(List
            .of("weight: int", "label: int", "UserTypeBox(int, int, int): user<UserTypeBox>",
                "UserSized"),
                     texts(box));
        assertEquals(List.of("volume(): int"), texts(child(box, "UserSized")));
    }

    /** An operation that hides a built-in operator on sequences has a colour. */
    @Test
    public void testHidden() {
        load("UserOpsSeqName", "UserOps", "UserTypeIntString");
        var tree = new UserTypeTree();
        tree.refresh();
        var elems = children(child(root(tree), "UserOpsSeqName"))
            .stream()
            .filter(n -> toText(n).startsWith("elems("))
            .findFirst()
            .orElseThrow();
        assertTrue(elems.toString().contains("color"), elems.toString());
        assertTrue(children(child(root(tree), "UserOps"))
            .stream()
            .noneMatch(n -> n.toString().contains("color")));
    }

    /** User types and user interfaces are expanded at first, the nodes below them
     * and the other classes are not; the expansion is kept when the user classes
     * are loaded anew.
     */
    @Test
    public void testExpansion() {
        load("UserOps", "UserTypeIntString", "UserTypeDocumented", "UserTypeStack");
        var tree = new UserTypeTree();
        tree.refresh();
        assertEquals(List
            .of("UserContainer", "UserNamed", "UserTypeDocumented", "UserTypeIntString",
                "UserTypeStack"),
                     expanded(tree));
        // collapse a type, expand a class of static operations and an interface under a type
        tree.collapsePath(path(tree, "UserTypeDocumented"));
        tree.expandPath(path(tree, "UserOps"));
        tree.expandPath(path(tree, "UserTypeStack", "UserNamed"));
        var expected = List
            .of("UserContainer", "UserNamed", "UserTypeIntString", "UserTypeStack",
                "UserTypeStack/UserNamed", "UserOps");
        assertEquals(expected, expanded(tree));
        // the same catalogue leaves the tree as it is
        var root = root(tree);
        tree.refresh();
        assertSame(root, root(tree));
        // the same classes, loaded anew
        load("UserOps", "UserTypeIntString", "UserTypeDocumented", "UserTypeStack");
        tree.refresh();
        assertEquals(expected, expanded(tree));
        // a class that was not there before is expanded as at first
        load("UserOps", "UserTypeIntString", "UserTypeDocumented", "UserTypeStack",
             "UserTypeCounter");
        tree.refresh();
        assertEquals(List
            .of("UserContainer", "UserNamed", "UserTypeCounter", "UserTypeIntString",
                "UserTypeStack", "UserTypeStack/UserNamed", "UserOps"),
                     expanded(tree));
        // without user classes the tree is empty
        tearDown();
        assertTrue(tree.refresh().isEmpty());
        assertEquals(List.of(), texts(root(tree)));
    }

    /** The reduced form has the user types with their fields, and nothing else. */
    @Test
    public void testReduced() {
        load("UserOps", "UserTypeIntString", "UserTypeDocumented", "UserTypeStack");
        var tree = new UserTypeTree(true);
        assertTrue(tree.isReduced());
        assertFalse(new UserTypeTree().isReduced());
        assertTrue(tree.isEmpty());
        assertSame(UserSignature.getCatalog(), tree.refresh());
        assertFalse(tree.isEmpty());
        // no node for a user interface or for the class that only has static operations
        assertEquals(List.of("UserTypeDocumented", "UserTypeIntString", "UserTypeStack"),
                     texts(root(tree)));
        // the fields only: no constructor, no operations, no node of a user interface;
        // a field that a user interface declares is among those of the user type
        assertEquals(List.of("value: int"), texts(child(root(tree), "UserTypeDocumented")));
        assertEquals(List.of("items: intseq"), texts(child(root(tree), "UserTypeStack")));
        assertSame(UserTypeTree.getIcon(OpForm.FIELD),
                   icon(tree, "UserTypeStack", "items: intseq"));
        // the lines and tool tips are those of the full form
        var full = new UserTypeTree();
        full.refresh();
        assertEquals(child(root(full), "UserTypeStack").toString(),
                     child(root(tree), "UserTypeStack").toString());
        assertEquals(toolTip(full, full.getRowForPath(path(full, "UserTypeStack"))),
                     toolTip(tree, tree.getRowForPath(path(tree, "UserTypeStack"))));
        // the classes are expanded
        assertEquals(List.of("UserTypeDocumented", "UserTypeIntString", "UserTypeStack"),
                     expanded(tree));
        // a user interface only: the full form has it, the reduced form is empty
        load("UserNamed");
        assertFalse(full.refresh().isEmpty());
        assertEquals(List.of("UserNamed"), texts(root(full)));
        assertSame(full.getCatalog(), tree.refresh());
        assertTrue(tree.isEmpty());
        // classes with static operations only: the same
        load("UserOpsExample");
        assertFalse(full.refresh().isEmpty());
        assertFalse(full.isEmpty());
        assertFalse(tree.refresh().isEmpty());
        assertTrue(tree.isEmpty());
        // without user classes both are empty
        tearDown();
        full.refresh();
        assertTrue(full.isEmpty());
    }

    /** The tool tip of a node is the documentation of its class or operation. */
    @Test
    public void testToolTips() {
        load("UserTypeDocumented");
        var tree = new UserTypeTree();
        var catalog = tree.refresh();
        var entry = catalog.getEntries().get(0);
        // row 0 is the class, row 1 its field, row 2 its constructor
        assertEquals(entry.getToolTip(), toolTip(tree, 0));
        assertEquals(entry.getFields().get(0).toolTip(), toolTip(tree, 1));
        var constructor = entry.getConstructor();
        if (constructor == null) {
            throw new AssertionError("No constructor");
        }
        assertEquals(constructor.toolTip(), toolTip(tree, 2));
        assertEquals(entry.getOps().get(0).toolTip(), toolTip(tree, 3));
        var bounds = tree.getRowBounds(tree.getRowCount() - 1);
        assertNull(tree
            .getToolTipText(new MouseEvent(tree, MouseEvent.MOUSE_MOVED, 0, 0, bounds.x,
                bounds.y + 2 * bounds.height, 0, false)));
    }

    /** Revealing the node of a class expands it and emphasises its line, until another
     * node is revealed, the mouse is pressed on the tree or the user classes are loaded
     * anew; the tab of the tree is brought in front. The reduced tree has no node
     * for a user interface to reveal.
     */
    @Test
    public void testReveal() {
        load("UserOps", "UserTypeIntString", "UserTypeStack");
        var tree = new UserTypeTree();
        tree.refresh();
        // a type, an interface and a holder have a node; a class not loaded has none
        assertTrue(tree.hasNode(UserTypeStack.class));
        assertTrue(tree.hasNode(UserContainer.class));
        assertTrue(tree.hasNode(UserOps.class));
        assertFalse(tree.hasNode(UserTypeQueue.class));
        assertFalse(tree.reveal(UserTypeQueue.class));
        assertFalse(tree.isRevealed(UserTypeQueue.class));
        // revealing expands the node and emphasises it alone
        var stackPath = path(tree, "UserTypeStack");
        tree.collapsePath(stackPath);
        assertFalse(tree.isExpanded(stackPath));
        assertTrue(tree.reveal(UserTypeStack.class));
        assertTrue(tree.isExpanded(stackPath));
        assertTrue(tree.isRevealed(UserTypeStack.class));
        assertFalse(tree.isRevealed(UserContainer.class));
        assertFalse(tree.isRevealed(UserOps.class));
        // another reveal moves the emphasis
        var containerPath = path(tree, "UserContainer");
        tree.collapsePath(containerPath);
        assertTrue(tree.reveal(UserContainer.class));
        assertTrue(tree.isExpanded(containerPath));
        assertTrue(tree.isRevealed(UserContainer.class));
        assertFalse(tree.isRevealed(UserTypeStack.class));
        // a mouse press on the tree ends it
        tree
            .dispatchEvent(new MouseEvent(tree, MouseEvent.MOUSE_PRESSED, 0, 0, 1, 1, 1, false,
                MouseEvent.BUTTON1));
        assertFalse(tree.isRevealed(UserContainer.class));
        // loading the user classes anew ends it
        assertTrue(tree.reveal(UserTypeStack.class));
        load("UserOps", "UserTypeIntString", "UserTypeStack", "UserTypeQueue");
        tree.refresh();
        assertFalse(tree.isRevealed(UserTypeStack.class));
        assertTrue(tree.hasNode(UserTypeQueue.class));
        // the reduced tree has the user types only
        var reduced = new UserTypeTree(true);
        reduced.refresh();
        assertTrue(reduced.hasNode(UserTypeStack.class));
        assertFalse(reduced.hasNode(UserContainer.class));
        assertFalse(reduced.hasNode(UserOps.class));
        assertFalse(reduced.reveal(UserContainer.class));
        assertFalse(reduced.isRevealed(UserContainer.class));
        assertTrue(reduced.reveal(UserTypeStack.class));
        assertTrue(reduced.isRevealed(UserTypeStack.class));
    }

    /** Revealing a node selects the tab of the tabbed pane that the tree is in. */
    @Test
    public void testRevealSelectsTab() {
        load("UserTypeStack");
        var tree = new UserTypeTree();
        tree.refresh();
        var tabs = new JTabbedPane();
        tabs.addTab("first", new JLabel("first"));
        var scroll = new JScrollPane(tree);
        tabs.addTab("second", scroll);
        tabs.setSelectedIndex(0);
        assertEquals(0, tabs.getSelectedIndex());
        assertTrue(tree.reveal(UserTypeStack.class));
        assertSame(scroll, tabs.getSelectedComponent());
        assertTrue(tree.isRevealed(UserTypeStack.class));
    }

    /** Returns the tool tip that a tree shows for the mouse over a given row. */
    private String toolTip(UserTypeTree tree, int row) {
        var bounds = tree.getRowBounds(row);
        var result = tree
            .getToolTipText(new MouseEvent(tree, MouseEvent.MOUSE_MOVED, 0, 0, bounds.x + 1,
                bounds.y + 1, 0, false));
        if (result == null) {
            throw new AssertionError("No tool tip at row " + row);
        }
        return result;
    }

    /** Returns the icon with which a tree shows the node reached from the root
     * through the nodes of given texts.
     * @return the icon; {@code null} if the node is shown without one
     */
    private @Nullable Icon icon(UserTypeTree tree, String... texts) {
        var path = path(tree, texts);
        var node = (TreeNode) path.getLastPathComponent();
        var label = (JLabel) tree
            .getCellRenderer()
            .getTreeCellRendererComponent(tree, node, false, tree.isExpanded(path), node.isLeaf(),
                                          tree.getRowForPath(path), false);
        return label.getIcon();
    }

    /** Returns the paths of the inner nodes of a tree that show expanded,
     * each as the texts of its nodes separated by slashes.
     */
    private List<String> expanded(UserTypeTree tree) {
        var result = new ArrayList<String>();
        for (var classNode : children(root(tree))) {
            if (tree.isExpanded(path(tree, toText(classNode)))) {
                result.add(toText(classNode));
            }
            for (var node : children(classNode)) {
                if (!node.isLeaf() && tree.isExpanded(path(tree, toText(classNode), toText(node)))) {
                    result.add(toText(classNode) + "/" + toText(node));
                }
            }
        }
        return result;
    }

    /** Returns the path in a tree to the node reached from the root through the nodes
     * of given texts.
     */
    private TreePath path(UserTypeTree tree, String... texts) {
        var result = new TreePath(root(tree));
        for (var text : texts) {
            result = result.pathByAddingChild(child((TreeNode) result.getLastPathComponent(), text));
        }
        return result;
    }

    /** Returns the root of a tree. */
    private TreeNode root(UserTypeTree tree) {
        return (TreeNode) tree.getModel().getRoot();
    }

    /** Returns the node of a given text below a given node. */
    private TreeNode child(TreeNode parent, String text) {
        return children(parent)
            .stream()
            .filter(n -> toText(n).equals(text))
            .findFirst()
            .orElseThrow(() -> new AssertionError("No node " + text + " in " + texts(parent)));
    }

    /** Returns the nodes below a given node. */
    private List<TreeNode> children(TreeNode parent) {
        var result = new ArrayList<TreeNode>();
        for (int i = 0; i < parent.getChildCount(); i++) {
            result.add(parent.getChildAt(i));
        }
        return result;
    }

    /** Returns the texts of the nodes below a given node, without their formatting. */
    private List<String> texts(TreeNode parent) {
        return children(parent).stream().map(this::toText).toList();
    }

    /** Returns the text of a node, which is HTML, without its formatting. */
    private String toText(TreeNode node) {
        return node
            .toString()
            .replaceAll("<[^>]*>", "")
            .replace("&#60;", "<")
            .replace("&#62;", ">");
    }

    private void load(String... classNames) {
        var qualClassNames = Arrays.stream(classNames).map(PACKAGE_NAME::extend).toList();
        try {
            UserSignature.checkUserClass(qualClassNames).throwException();
        } catch (FormatException exc) {
            throw new AssertionError(exc.getMessage(), exc);
        }
        UserSignature.setUserClass(qualClassNames);
    }

    static private final QualName PACKAGE_NAME
        = QualName.name("nl.utwente.groove.test.algebra.user");
}
