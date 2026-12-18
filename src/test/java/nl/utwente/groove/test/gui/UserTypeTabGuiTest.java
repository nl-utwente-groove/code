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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreeNode;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.grammar.GrammarKey;
import nl.utwente.groove.grammar.model.ResourceKind;
import nl.utwente.groove.gui.Options;
import nl.utwente.groove.gui.display.ControlDisplay;
import nl.utwente.groove.gui.display.DisplayKind;
import nl.utwente.groove.gui.tree.UserTypeTree;
import nl.utwente.groove.test.GuiTest;
import nl.utwente.groove.test.SlowTest;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.io.FileUtils;

/**
 * Asserts that the upper info panel of a graph tab has a tab with the user types
 * exactly when the grammar has user classes, and that the tree in it follows
 * a change of the user classes (gh #945); and the same for the info panels of
 * the state display, where the tree has the fields only, and of the control display.
 * Uses the user-display sample, which has two user types, and for a rule tab the
 * leader-election sample with the same user classes added to it, and changes
 * the {@code userOperations} property.
 * <p>
 * Excluded from the default test run via the {@link SlowTest} and
 * {@link GuiTest} categories, and skipped in headless environments.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
@Tag(SlowTest.TAG)
@Tag(GuiTest.TAG)
@ExtendWith(SimulatorFixture.class)
public class UserTypeTabGuiTest {
    /** Name of the fixture grammar, which has user classes. */
    private static final String GRAMMAR = "user-display";
    /** Name of a fixture grammar that has rules, and no user classes. */
    private static final String RULE_GRAMMAR = "leader-election";
    /** A rule of {@link #RULE_GRAMMAR}. */
    private static final String RULE = "pick-number";
    /** Package of the user classes. */
    private static final String PACKAGE = "nl.utwente.groove.test.algebra.user.";
    /** The user types of the fixture grammar. */
    private static final List<String> TYPES = List.of("UserTypeDisplay", "UserTypeDisplayFailing");
    /** A user type that the fixture grammar does not have. */
    private static final String EXTRA_TYPE = "UserTypeCounter";

    /**
     * The host graph tab has the user types tab while the grammar has user classes;
     * the tree shows the classes that are loaded at any time.
     */
    @Test
    void tabFollowsUserClasses() throws Exception {
        loadGrammar(copyGrammar(GRAMMAR));
        SwingUtilities.invokeAndWait(() -> {
            getModel().doSelect(ResourceKind.HOST, QualName.parse("start"));
            getModel().setDisplay(DisplayKind.HOST);
        });
        waitFor("host graph tab to show its info panel", () -> getInfoTabs() != null);
        assertEquals(List.of(Options.LABEL_PANE_TITLE, Options.USER_TYPE_PANE_TITLE),
                     getInfoTabs());
        assertEquals(TYPES, getClassNames());
        var tree = getTree();
        assertNotNull(tree);
        // a change of the user classes: the same tree shows the new catalogue
        var extended = new ArrayList<>(TYPES);
        extended.add(EXTRA_TYPE);
        setUserClasses(extended);
        waitFor("user types tree to be built again", () -> {
            var names = getClassNames();
            return names != null && names.contains(EXTRA_TYPE);
        });
        var names = getClassNames();
        assertNotNull(names);
        assertTrue(names.containsAll(TYPES), names.toString());
        assertSame(tree, getTree());
        assertSame(UserSignature.getCatalog(), onEDT(tree::getCatalog));
        // without user classes the tab is gone
        setUserClasses(List.of());
        waitFor("user types tab to go", () -> List.of(Options.LABEL_PANE_TITLE).equals(getInfoTabs()));
        // and it is back when there are user classes again
        setUserClasses(TYPES);
        waitFor("user types tab to come back", () -> TYPES.equals(getClassNames()));
        assertSame(tree, getTree());
    }

    /**
     * In the upper info panel of a rule tab the user types come after the labels and before
     * the properties, and the tab that is selected stays so when the user types come and go.
     */
    @Test
    void ruleTabOrder() throws Exception {
        loadGrammar(copyGrammar(RULE_GRAMMAR));
        SwingUtilities.invokeAndWait(() -> {
            getModel().doSelect(ResourceKind.RULE, QualName.parse(RULE));
            getModel().setDisplay(DisplayKind.RULE);
        });
        // the tab of the properties has a component in place of a title
        var withoutTypes = List.of(Options.LABEL_PANE_TITLE, "null");
        var withTypes = List.of(Options.LABEL_PANE_TITLE, Options.USER_TYPE_PANE_TITLE, "null");
        waitFor("rule tab to show its info panel", () -> withoutTypes.equals(getInfoTabs()));
        assertEquals(Options.LABEL_PANE_TITLE, getSelectedInfoTab());
        // the properties stay selected when the user types come in front of them
        selectInfoTab(Options.PROPERTIES_PANE_TITLE);
        setUserClasses(TYPES);
        waitFor("user types tab to come", () -> withTypes.equals(getInfoTabs()));
        assertEquals(Options.PROPERTIES_PANE_TITLE, getSelectedInfoTab());
        // and when they go again
        setUserClasses(List.of());
        waitFor("user types tab to go", () -> withoutTypes.equals(getInfoTabs()));
        assertEquals(Options.PROPERTIES_PANE_TITLE, getSelectedInfoTab());
        // when the user types go while they are selected, the labels are
        setUserClasses(TYPES);
        waitFor("user types tab to come back", () -> withTypes.equals(getInfoTabs()));
        selectInfoTab(Options.USER_TYPE_PANE_TITLE);
        setUserClasses(List.of());
        waitFor("user types tab to go again", () -> withoutTypes.equals(getInfoTabs()));
        assertEquals(Options.LABEL_PANE_TITLE, getSelectedInfoTab());
    }

    /** Returns the name of the component in the selected tab of the info panel that is showing.
     * @return the name; {@code null} if no info panel is showing
     */
    private @Nullable String getSelectedInfoTab() {
        return onEDT(() -> {
            var pane = findInfoPane(frame().getSource());
            var selected = pane == null
                ? null
                : pane.getSelectedComponent();
            return selected == null
                ? null
                : selected.getName();
        });
    }

    /** Selects the tab of the info panel that is showing whose component has a given name. */
    private void selectInfoTab(String name) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var pane = findInfoPane(frame().getSource());
            assertNotNull(pane);
            for (int i = 0; i < pane.getTabCount(); i++) {
                if (name.equals(pane.getComponentAt(i).getName())) {
                    pane.setSelectedIndex(i);
                    return;
                }
            }
            throw new AssertionError("No tab " + name);
        });
    }

    /**
     * The state display has the tab with the user types and their fields, and the control
     * display the one with the user types in full, while the grammar has user classes.
     */
    @Test
    void stateAndControlDisplays() throws Exception {
        loadGrammar(copyGrammar(GRAMMAR));
        var stateTabs = List.of(Options.LABEL_PANE_TITLE, Options.USER_TYPE_PANE_TITLE);
        var controlTabs = List
            .of(ControlDisplay.SYNTAX_PANE_TITLE, Options.OPS_PANE_TITLE,
                Options.USER_TYPE_PANE_TITLE);
        setDisplay(DisplayKind.STATE);
        waitFor("state display to show its info panel", () -> stateTabs.equals(getInfoTabs()));
        assertEquals(TYPES, getClassNames());
        var stateTree = getTree();
        assertNotNull(stateTree);
        assertEquals(Boolean.TRUE, onEDT(stateTree::isReduced));
        // the fields only: no line of the tree is that of an operation
        assertEquals(Boolean.FALSE, onEDT(() -> hasOperations(stateTree)));
        setDisplay(DisplayKind.CONTROL);
        waitFor("control display to show its info panel",
                () -> controlTabs.equals(getInfoTabs()));
        assertEquals(TYPES, getClassNames());
        var controlTree = getTree();
        assertNotNull(controlTree);
        assertEquals(Boolean.FALSE, onEDT(controlTree::isReduced));
        assertEquals(Boolean.TRUE, onEDT(() -> hasOperations(controlTree)));
        // without user classes the tab is gone, in both displays
        setUserClasses(List.of());
        waitFor("user types tab of the control display to go",
                () -> controlTabs.subList(0, controlTabs.size() - 1).equals(getInfoTabs()));
        setDisplay(DisplayKind.STATE);
        waitFor("user types tab of the state display to go",
                () -> List.of(Options.LABEL_PANE_TITLE).equals(getInfoTabs()));
        // and it is back when there are user classes again
        setUserClasses(TYPES);
        waitFor("user types tab of the state display to come back",
                () -> stateTabs.equals(getInfoTabs()) && TYPES.equals(getClassNames()));
        assertSame(stateTree, getTree());
        setDisplay(DisplayKind.CONTROL);
        waitFor("user types tab of the control display to come back",
                () -> controlTabs.equals(getInfoTabs()) && TYPES.equals(getClassNames()));
        assertSame(controlTree, getTree());
    }

    /** Indicates if a user types tree has a line of an operation.
     * To be called on the event dispatch thread.
     */
    private boolean hasOperations(UserTypeTree tree) {
        var nodes = ((DefaultMutableTreeNode) tree.getModel().getRoot()).depthFirstEnumeration();
        while (nodes.hasMoreElements()) {
            // the text of a node is HTML, which may have a colour in functional notation
            if (nodes.nextElement().toString().replaceAll("<[^>]*>", "").contains("(")) {
                return true;
            }
        }
        return false;
    }

    /** Puts a given display in front. */
    private void setDisplay(DisplayKind kind) throws Exception {
        SwingUtilities.invokeAndWait(() -> getModel().setDisplay(kind));
    }

    /** Sets the user classes of the grammar, through the same simulator-model
     * action the properties dialog uses.
     * @param names the simple names of the user classes
     */
    private void setUserClasses(List<String> names) throws Exception {
        var value = String.join(" ", names.stream().map(n -> PACKAGE + n).toList());
        SwingUtilities.invokeAndWait(() -> {
            try {
                var properties = getModel().getGrammar().getProperties().clone();
                properties.setProperty(GrammarKey.USER_OPS, value);
                getModel().doSetProperties(properties);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /** Returns the titles of the tabs in the info panel that is showing and can have the user
     * types: the upper info panel of a graph tab, or the info panel of the state display
     * or the control display.
     * @return the titles; {@code null} if no such info panel is showing
     */
    private @Nullable List<String> getInfoTabs() {
        return onEDT(() -> {
            var pane = findInfoPane(frame().getSource());
            if (pane == null) {
                return null;
            }
            var result = new ArrayList<String>();
            for (int i = 0; i < pane.getTabCount(); i++) {
                result.add(String.valueOf(pane.getTitleAt(i)));
            }
            return result;
        });
    }

    /** Returns the names of the user classes in the user types tree of the info panel
     * that is showing, in the order of the tree.
     * @return the names; {@code null} if there is no such tree
     */
    private @Nullable List<String> getClassNames() {
        return onEDT(() -> {
            var tree = findTree();
            if (tree == null) {
                return null;
            }
            var result = new ArrayList<String>();
            var root = (TreeNode) tree.getModel().getRoot();
            for (int i = 0; i < root.getChildCount(); i++) {
                // the text of a node is HTML
                result.add(root.getChildAt(i).toString().replaceAll("<[^>]*>", ""));
            }
            return result;
        });
    }

    /** Returns the user types tree of the info panel that is showing.
     * @return the tree; {@code null} if there is none
     */
    private @Nullable UserTypeTree getTree() {
        return onEDT(this::findTree);
    }

    /** Looks up the user types tree in the info panel that is showing.
     * To be called on the event dispatch thread.
     */
    private @Nullable UserTypeTree findTree() {
        var pane = findInfoPane(frame().getSource());
        int index = pane == null
            ? -1
            : indexOfTab(pane, Options.USER_TYPE_PANE_TITLE);
        return pane == null || index < 0
            ? null
            : findTree(pane.getComponentAt(index));
    }

    /** Recursively searches a component tree for a user types tree. */
    private @Nullable UserTypeTree findTree(Component comp) {
        if (comp instanceof UserTypeTree result) {
            return result;
        }
        if (comp instanceof Container container) {
            for (Component child : container.getComponents()) {
                var result = findTree(child);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    /** Recursively searches a component tree for the info panel that is showing and
     * can have the user types: the tabbed pane with the label tree or the control syntax.
     * There is at most one, as the info panels of the displays that are not in front
     * do not show.
     */
    private @Nullable JTabbedPane findInfoPane(Component comp) {
        if (comp instanceof JTabbedPane result && result.isShowing()
            && (indexOfTab(result, Options.LABEL_PANE_TITLE) >= 0
                || indexOfTab(result, ControlDisplay.SYNTAX_PANE_TITLE) >= 0)) {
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

    /** Returns the index of the tab of a given title in a tabbed pane, or -1 if there is none.
     * Unlike {@link JTabbedPane#indexOfTab(String)}, this allows for tabs without a title,
     * such as the one of the rule properties.
     */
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

    /** Copies a fixture grammar of a given name to a scratch directory. */
    private Path copyGrammar(String name) throws IOException {
        var tmp = this.tmp;
        assert tmp != null; // injected by JUnit
        Path result = tmp.resolve(name + ".gps");
        FileUtils.copyDirectory(new File("junit/samples/" + name + ".gps"), result.toFile(), false);
        return result;
    }

    /** Scratch directory for the grammar copy. */
    @TempDir
    private @Nullable Path tmp;
}
