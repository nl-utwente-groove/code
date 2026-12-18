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

import static nl.utwente.groove.test.gui.SimulatorFixture.frame;
import static nl.utwente.groove.test.gui.SimulatorFixture.getModel;
import static nl.utwente.groove.test.gui.SimulatorFixture.loadGrammar;
import static nl.utwente.groove.test.gui.SimulatorFixture.waitFor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTabbedPane;
import javax.swing.MenuElement;
import javax.swing.MenuSelectionManager;
import javax.swing.SwingUtilities;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreePath;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.grammar.GrammarKey;
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.model.ResourceKind;
import nl.utwente.groove.grammar.type.TypeEdge;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.graph.plain.PlainGraph;
import nl.utwente.groove.gui.Options;
import nl.utwente.groove.gui.display.DisplayKind;
import nl.utwente.groove.gui.tree.TypeTree;
import nl.utwente.groove.gui.tree.UserTypeTree;
import nl.utwente.groove.io.store.SystemStore;
import nl.utwente.groove.test.GuiTest;
import nl.utwente.groove.test.SlowTest;
import nl.utwente.groove.test.algebra.user.UserContainer;
import nl.utwente.groove.test.algebra.user.UserTypeStack;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.FileType;
import nl.utwente.groove.util.QualName;

/**
 * Asserts that an entry of the label tree whose attribute has a declared user type
 * says in its tool tip what can be done with a value of that type, and offers
 * in its pop-up menu to show the type in the user types tab of the same info panel
 * (gh #945); in the state display, where the user types tree has no user interfaces,
 * only for a user type.
 * Uses a grammar built in a scratch directory, with a type graph whose node type
 * has a stack, a container and an integer attribute, and a start graph with a stack.
 * <p>
 * Excluded from the default test run via the {@link SlowTest} and
 * {@link GuiTest} categories, and skipped in headless environments.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
@NonNullByDefault
@Tag(SlowTest.TAG)
@Tag(GuiTest.TAG)
@ExtendWith(SimulatorFixture.class)
public class UserTypeLinkGuiTest {
    /** Package of the user classes. */
    private static final String PACKAGE = "nl.utwente.groove.test.algebra.user.";
    /** Name of the type graph. */
    private static final String TYPE = "type";
    /** Name of the start graph. */
    private static final String START = "start";

    /** Closes any pop-up menu that a failing test left open. */
    @AfterEach
    void closePopup() throws Exception {
        SwingUtilities.invokeAndWait(() -> MenuSelectionManager.defaultManager().clearSelectedPath());
    }

    /**
     * In the label tree of a host graph tab, the entries of the stack and container
     * attributes have the summary of their type in the tool tip and an item in the
     * pop-up menu that reveals the type in the user types tab; the integer attribute
     * has neither.
     */
    @Test
    void hostLabelTree() throws Exception {
        loadGrammar(newGrammar());
        SwingUtilities.invokeAndWait(() -> {
            getModel().doSelect(ResourceKind.HOST, QualName.parse(START));
            getModel().setDisplay(DisplayKind.HOST);
        });
        waitFor("host graph tab to show its label tree", () -> getLabelTree() != null);
        var tree = getLabelTree();
        assertNotNull(tree);
        // the tool tip of the stack entry
        var stackPath = getPath(tree, "s");
        var stackToolTip = onEDT(() -> toolTip(tree, stackPath));
        var stackSummary = summary(UserTypeStack.class);
        assertNotNull(stackToolTip);
        assertTrue(stackToolTip.contains(stackSummary), stackToolTip);
        // the pop-up menu of the stack entry reveals the stack
        revealThroughPopup(tree, stackPath, UserTypeStack.class);
        // the same for the container, from the labels tab
        selectInfoTab(Options.LABEL_PANE_TITLE);
        var containerPath = getPath(tree, "c");
        var containerToolTip = onEDT(() -> toolTip(tree, containerPath));
        assertNotNull(containerToolTip);
        assertTrue(containerToolTip.contains(summary(UserContainer.class)), containerToolTip);
        revealThroughPopup(tree, containerPath, UserContainer.class);
        // the integer attribute offers nothing
        selectInfoTab(Options.LABEL_PANE_TITLE);
        var intPath = getPath(tree, "n");
        assertNull(onEDT(() -> tree.getShowUserTypeAction(intPath)));
        openPopup(tree, intPath);
        assertNull(onEDT(() -> findShowItem()));
        closePopupMenu();
        var intToolTip = onEDT(() -> toolTip(tree, intPath));
        assertFalse(intToolTip != null && intToolTip.contains("Operations of"), intToolTip);
    }

    /**
     * In the label tree of the state display, the entry of the stack offers to reveal
     * the stack in the user types tab of that display; the entry of the container does
     * not, as the reduced tree has no user interfaces.
     */
    @Test
    void stateLabelTree() throws Exception {
        loadGrammar(newGrammar());
        SwingUtilities.invokeAndWait(() -> getModel().setDisplay(DisplayKind.STATE));
        waitFor("state display to show its label tree", () -> {
            var tree = getLabelTree();
            return tree != null && onEDT(() -> findPath(tree, "s")) != null;
        });
        var tree = getLabelTree();
        assertNotNull(tree);
        var containerPath = getPath(tree, "c");
        assertNull(onEDT(() -> tree.getShowUserTypeAction(containerPath)));
        openPopup(tree, containerPath);
        assertNull(onEDT(() -> findShowItem()));
        closePopupMenu();
        var stackPath = getPath(tree, "s");
        assertNotNull(onEDT(() -> tree.getShowUserTypeAction(stackPath)));
        revealThroughPopup(tree, stackPath, UserTypeStack.class);
    }

    /**
     * Opens the pop-up menu of a label tree entry, clicks its item that shows the user
     * type, and asserts that the user types tab comes in front with the node of a given
     * class revealed and in view.
     */
    private void revealThroughPopup(TypeTree tree, TreePath path, Class<?> userClass)
        throws Exception {
        openPopup(tree, path);
        SwingUtilities.invokeAndWait(() -> {
            var item = findShowItem();
            assertNotNull(item, "No item " + Options.SHOW_USER_TYPE_ACTION_NAME);
            item.doClick();
            MenuSelectionManager.defaultManager().clearSelectedPath();
        });
        waitFor("user types tab to come in front",
                () -> Options.USER_TYPE_PANE_TITLE.equals(getSelectedInfoTabTitle()));
        var userTypeTree = getUserTypeTree();
        assertNotNull(userTypeTree);
        assertEquals(Boolean.TRUE, onEDT(() -> userTypeTree.isRevealed(userClass)));
        assertEquals(Boolean.TRUE, onEDT(() -> {
            var classPath = findClassPath(userTypeTree, userClass.getSimpleName());
            var bounds = classPath == null
                ? null
                : userTypeTree.getPathBounds(classPath);
            return bounds != null && userTypeTree.getVisibleRect().intersects(bounds);
        }));
    }

    /** Opens the pop-up menu of a label tree at the entry on a given path,
     * as a right click of the mouse does. */
    private void openPopup(TypeTree tree, TreePath path) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var bounds = tree.getPathBounds(path);
            assertNotNull(bounds);
            int x = (int) bounds.getCenterX();
            int y = (int) bounds.getCenterY();
            tree
                .dispatchEvent(new MouseEvent(tree, MouseEvent.MOUSE_RELEASED,
                    System.currentTimeMillis(), InputEvent.BUTTON3_DOWN_MASK, x, y, 1, true,
                    MouseEvent.BUTTON3));
        });
        waitFor("pop-up menu to show", () -> onEDT(this::findPopup) != null);
    }

    /** Closes the pop-up menu that is showing, if any. */
    private void closePopupMenu() throws Exception {
        SwingUtilities.invokeAndWait(() -> MenuSelectionManager.defaultManager().clearSelectedPath());
    }

    /** Returns the pop-up menu that is showing, if any.
     * To be called on the event dispatch thread.
     */
    private @Nullable JPopupMenu findPopup() {
        for (MenuElement element : MenuSelectionManager.defaultManager().getSelectedPath()) {
            if (element instanceof JPopupMenu result && result.isShowing()) {
                return result;
            }
        }
        return null;
    }

    /** Returns the item of the pop-up menu that is showing that shows the user type, if any.
     * To be called on the event dispatch thread.
     */
    private @Nullable JMenuItem findShowItem() {
        var popup = findPopup();
        if (popup == null) {
            return null;
        }
        for (var comp : popup.getComponents()) {
            if (comp instanceof JMenuItem item
                && Options.SHOW_USER_TYPE_ACTION_NAME.equals(item.getText())) {
                return item;
            }
        }
        return null;
    }

    /** Returns the tool tip of the renderer of the label tree entry on a given path.
     * To be called on the event dispatch thread.
     */
    private @Nullable String toolTip(TypeTree tree, TreePath path) {
        var node = path.getLastPathComponent();
        var comp = tree
            .getCellRenderer()
            .getTreeCellRendererComponent(tree, node, false, tree.isExpanded(path),
                                          ((TreeNode) node).isLeaf(), tree.getRowForPath(path),
                                          false);
        return comp instanceof JComponent jComp
            ? jComp.getToolTipText()
            : null;
    }

    /** Returns the path of the entry of the attribute of a given name in a label tree,
     * failing if there is none. */
    private TreePath getPath(TypeTree tree, String text) {
        var result = onEDT(() -> findPath(tree, text));
        assertNotNull(result, "No entry " + text);
        return result;
    }

    /** Returns the path of the entry of the attribute of a given name in a label tree.
     * @return the path; {@code null} if there is none
     */
    private @Nullable TreePath findPath(TypeTree tree, String text) {
        var root = (TreeNode) tree.getModel().getRoot();
        return findPath(new TreePath(root), text);
    }

    /** Searches the subtree below a given path for the entry of an attribute of a given name. */
    private @Nullable TreePath findPath(TreePath path, String text) {
        var node = (TreeNode) path.getLastPathComponent();
        if (node instanceof TypeTree.TypeTreeNode typeNode
            && typeNode.getEntry().getContent() instanceof TypeEdge edge
            && text.equals(edge.text())) {
            return path;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            var result = findPath(path.pathByAddingChild(node.getChildAt(i)), text);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    /** Returns the path of the node of a class of a given name in a user types tree.
     * To be called on the event dispatch thread.
     */
    private @Nullable TreePath findClassPath(UserTypeTree tree, String name) {
        var root = (TreeNode) tree.getModel().getRoot();
        for (int i = 0; i < root.getChildCount(); i++) {
            var child = root.getChildAt(i);
            if (child.toString().replaceAll("<[^>]*>", "").equals(name)) {
                return new TreePath(new Object[] {root, child});
            }
        }
        return null;
    }

    /** Returns the summary of the operations of a given user class. */
    private String summary(Class<?> userClass) {
        var entry = UserSignature.getCatalog().getEntry(userClass);
        var result = entry == null
            ? null
            : entry.getSummary();
        assertNotNull(result, "No summary of " + userClass.getSimpleName());
        return result;
    }

    /** Returns the title of the selected tab of the info panel that is showing.
     * @return the title; {@code null} if no info panel is showing
     */
    private @Nullable String getSelectedInfoTabTitle() {
        return onEDT(() -> {
            var pane = findInfoPane(frame().getSource());
            int index = pane == null
                ? -1
                : pane.getSelectedIndex();
            return pane == null || index < 0
                ? null
                : pane.getTitleAt(index);
        });
    }

    /** Selects the tab of a given title of the info panel that is showing. */
    private void selectInfoTab(String title) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var pane = findInfoPane(frame().getSource());
            assertNotNull(pane);
            int index = indexOfTab(pane, title);
            assertTrue(index >= 0, "No tab " + title);
            pane.setSelectedIndex(index);
        });
    }

    /** Returns the label tree of the info panel that is showing.
     * @return the tree; {@code null} if there is none
     */
    private @Nullable TypeTree getLabelTree() {
        return onEDT(() -> {
            var pane = findInfoPane(frame().getSource());
            int index = pane == null
                ? -1
                : indexOfTab(pane, Options.LABEL_PANE_TITLE);
            return pane == null || index < 0
                ? null
                : find(pane.getComponentAt(index), TypeTree.class);
        });
    }

    /** Returns the user types tree of the info panel that is showing.
     * @return the tree; {@code null} if there is none
     */
    private @Nullable UserTypeTree getUserTypeTree() {
        return onEDT(() -> {
            var pane = findInfoPane(frame().getSource());
            int index = pane == null
                ? -1
                : indexOfTab(pane, Options.USER_TYPE_PANE_TITLE);
            return pane == null || index < 0
                ? null
                : find(pane.getComponentAt(index), UserTypeTree.class);
        });
    }

    /** Recursively searches a component tree for a component of a given class. */
    private <T> @Nullable T find(Component comp, Class<T> type) {
        if (type.isInstance(comp)) {
            return type.cast(comp);
        }
        if (comp instanceof Container container) {
            for (Component child : container.getComponents()) {
                var result = find(child, type);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    /** Recursively searches a component tree for the info panel that is showing
     * and has the label tree. */
    private @Nullable JTabbedPane findInfoPane(Component comp) {
        if (comp instanceof JTabbedPane result && result.isShowing()
            && indexOfTab(result, Options.LABEL_PANE_TITLE) >= 0) {
            return result;
        }
        if (comp instanceof Container container) {
            for (Component child : container.getComponents()) {
                var result = findInfoPane(child);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    /** Returns the index of the tab of a given title in a tabbed pane, or -1 if there is none. */
    private int indexOfTab(JTabbedPane pane, String title) {
        for (int i = 0; i < pane.getTabCount(); i++) {
            if (title.equals(pane.getTitleAt(i))) {
                return i;
            }
        }
        return -1;
    }

    /** Computes a value on the event dispatch thread. */
    private <T> @Nullable T onEDT(Supplier<@Nullable T> supplier) {
        var result = new AtomicReference<@Nullable T>();
        try {
            SwingUtilities.invokeAndWait(() -> result.set(supplier.get()));
        } catch (InterruptedException | InvocationTargetException exc) {
            throw new IllegalStateException(exc);
        }
        return result.get();
    }

    /**
     * Creates the grammar of this test in the scratch directory: a type graph with
     * a node type {@code A} that has a stack {@code s}, a container {@code c} and an
     * integer {@code n}, and a start graph with a node of that type that holds a stack;
     * the user classes are those of the stack.
     */
    private Path newGrammar() throws IOException {
        var tmp = this.tmp;
        assert tmp != null; // injected by JUnit
        var result = tmp.resolve("userLinks" + FileType.GRAMMAR.getExtension());
        var store = SystemStore.newStore(result.toFile(), true, true);
        // the graphs are parsed with the user classes loaded
        var userClass = QualName.parse(PACKAGE + "UserTypeStack");
        UserSignature.setUserClass(List.of(userClass));
        store
            .putGraphs(ResourceKind.TYPE,
                       List.of(graph(TYPE, GraphRole.TYPE, "type:A", "user=UserTypeStack:s",
                                     "user=UserContainer:c", "int:n")),
                       false);
        store
            .putGraphs(ResourceKind.HOST,
                       List.of(graph(START, GraphRole.HOST, "type:A",
                                     "let:s = UserTypeStack(\"s\",1)")),
                       false);
        var properties = store.getProperties().clone();
        properties.setProperty(GrammarKey.USER_OPS, userClass.toString());
        properties.setActiveNames(ResourceKind.TYPE, List.of(QualName.name(TYPE)));
        properties.setActiveNames(ResourceKind.HOST, List.of(QualName.name(START)));
        store.putProperties(properties);
        return result;
    }

    /** Returns a graph of a given name and role with one node that has given loops. */
    private AspectGraph graph(String name, GraphRole role, String... labels) {
        var plain = new PlainGraph(name, role, true);
        var node = plain.addNode();
        for (var label : labels) {
            plain.addEdge(node, label, node);
        }
        plain.setFixed();
        return AspectGraph.newInstance(plain);
    }

    /** Scratch directory for the grammar. */
    @TempDir
    private @Nullable Path tmp;
}
