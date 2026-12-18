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

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import nl.utwente.groove.algebra.Algebras;
import nl.utwente.groove.grammar.model.ResourceKind;
import nl.utwente.groove.gui.Options;
import nl.utwente.groove.gui.display.ControlDisplay;
import nl.utwente.groove.gui.display.DisplayKind;
import nl.utwente.groove.gui.display.SyntaxList;
import nl.utwente.groove.test.GuiTest;
import nl.utwente.groove.test.SlowTest;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.io.FileUtils;

/**
 * Asserts that the built-in operators are listed where nothing is edited (gh #945):
 * in the lower info panel of the host view and the rule view, where the nesting levels
 * of a rule that has them come first, and in the info panel of the control display.
 * Uses the leader-election sample, which has rules with and without nesting levels
 * and no user classes.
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
public class OpsTabGuiTest {
    /** Location of the fixture grammar. */
    private static final String GRAMMAR = "junit/samples/leader-election.gps";
    /** A rule of the fixture grammar that has nesting levels. */
    private static final String NESTED_RULE = "next-phase";
    /** A rule of the fixture grammar that has no nesting levels. */
    private static final String FLAT_RULE = "pick-number";
    /** Title of the tab with the operators. */
    private static final String OPS = Options.OPS_PANE_TITLE;
    /** Title of the tab with the nesting levels. */
    private static final String LEVELS = Options.LEVEL_PANE_TITLE;

    /** The host view has the operators as its lower info panel. */
    @Test
    void hostView() throws Exception {
        loadGrammar(copyGrammar());
        select(ResourceKind.HOST, "start");
        setDisplay(DisplayKind.HOST);
        waitFor("host view to show the operators", () -> List.of(OPS).equals(getTabs(OPS)));
        assertEquals(Algebras.getOpDocMap().size(), getOpsCount(OPS));
    }

    /**
     * The rule view has the operators in its lower info panel for every rule, after the
     * nesting levels of a rule that has them. The nesting levels are selected when they come,
     * until the user selects the operators in their presence.
     */
    @Test
    void ruleView() throws Exception {
        loadGrammar(copyGrammar());
        select(ResourceKind.RULE, FLAT_RULE);
        setDisplay(DisplayKind.RULE);
        waitFor("rule view to show the operators", () -> List.of(OPS).equals(getTabs(OPS)));
        assertEquals(Algebras.getOpDocMap().size(), getOpsCount(OPS));
        select(ResourceKind.RULE, NESTED_RULE);
        waitFor("nesting levels to come", () -> List.of(LEVELS, OPS).equals(getTabs(OPS)));
        assertEquals(LEVELS, getSelectedTab(OPS));
        select(ResourceKind.RULE, FLAT_RULE);
        waitFor("nesting levels to go", () -> List.of(OPS).equals(getTabs(OPS)));
        assertEquals(OPS, getSelectedTab(OPS));
        select(ResourceKind.RULE, NESTED_RULE);
        waitFor("nesting levels to come back", () -> List.of(LEVELS, OPS).equals(getTabs(OPS)));
        assertEquals(LEVELS, getSelectedTab(OPS));
        // the user selects the operators: they stay selected when the nesting levels come again
        SwingUtilities.invokeAndWait(() -> {
            var pane = findPane(frame().getSource(), OPS);
            assertNotNull(pane);
            pane.setSelectedIndex(indexOfTab(pane, OPS));
        });
        select(ResourceKind.RULE, FLAT_RULE);
        waitFor("nesting levels to go again", () -> List.of(OPS).equals(getTabs(OPS)));
        select(ResourceKind.RULE, NESTED_RULE);
        waitFor("nesting levels to come once more",
                () -> List.of(LEVELS, OPS).equals(getTabs(OPS)));
        assertEquals(OPS, getSelectedTab(OPS));
        // and the other way around
        SwingUtilities.invokeAndWait(() -> {
            var pane = findPane(frame().getSource(), OPS);
            assertNotNull(pane);
            pane.setSelectedIndex(indexOfTab(pane, LEVELS));
        });
        select(ResourceKind.RULE, FLAT_RULE);
        waitFor("nesting levels to go a last time", () -> List.of(OPS).equals(getTabs(OPS)));
        select(ResourceKind.RULE, NESTED_RULE);
        waitFor("nesting levels to come a last time",
                () -> List.of(LEVELS, OPS).equals(getTabs(OPS)));
        assertEquals(LEVELS, getSelectedTab(OPS));
    }

    /** The control display has the operators as the second tab of its info panel. */
    @Test
    void controlDisplay() throws Exception {
        loadGrammar(copyGrammar());
        setDisplay(DisplayKind.CONTROL);
        var syntax = ControlDisplay.SYNTAX_PANE_TITLE;
        waitFor("control display to show its info panel",
                () -> List.of(syntax, OPS).equals(getTabs(syntax)));
        assertEquals(syntax, getSelectedTab(syntax));
        assertEquals(Algebras.getOpDocMap().size(), getOpsCount(syntax));
    }

    /** Selects a resource of the grammar. */
    private void select(ResourceKind kind, String name) throws Exception {
        SwingUtilities.invokeAndWait(() -> getModel().doSelect(kind, QualName.parse(name)));
    }

    /** Puts a given display in front. */
    private void setDisplay(DisplayKind kind) throws Exception {
        SwingUtilities.invokeAndWait(() -> getModel().setDisplay(kind));
    }

    /** Returns the titles of the tabs of the tabbed pane that is showing and has
     * a tab of a given title.
     * @return the titles; {@code null} if no such tabbed pane is showing
     */
    private @Nullable List<String> getTabs(String title) {
        return onEDT(() -> {
            var pane = findPane(frame().getSource(), title);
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

    /** Returns the title of the selected tab of the tabbed pane that is showing and has
     * a tab of a given title.
     * @return the title; {@code null} if no such tabbed pane is showing
     */
    private @Nullable String getSelectedTab(String title) {
        return onEDT(() -> {
            var pane = findPane(frame().getSource(), title);
            return pane == null
                ? null
                : pane.getTitleAt(pane.getSelectedIndex());
        });
    }

    /** Returns the number of operators listed in the tab with the operators of the
     * tabbed pane that is showing and has a tab of a given title.
     * @return the number of operators; {@code null} if there is no such list
     */
    private @Nullable Integer getOpsCount(String title) {
        return onEDT(() -> {
            var pane = findPane(frame().getSource(), title);
            int index = pane == null
                ? -1
                : indexOfTab(pane, OPS);
            var list = pane == null || index < 0
                ? null
                : findList(pane.getComponentAt(index));
            return list == null
                ? null
                : list.getModel().getSize();
        });
    }

    /** Recursively searches a component tree for a list of syntax items. */
    private @Nullable SyntaxList findList(Component comp) {
        if (comp instanceof SyntaxList result) {
            return result;
        }
        if (comp instanceof Container container) {
            for (Component child : container.getComponents()) {
                var result = findList(child);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    /** Recursively searches a component tree for a tabbed pane that is showing
     * and has a tab of a given title.
     */
    private @Nullable JTabbedPane findPane(Component comp, String title) {
        if (comp instanceof JTabbedPane result && result.isShowing()
            && indexOfTab(result, title) >= 0) {
            return result;
        }
        if (comp instanceof Container container) {
            for (Component child : container.getComponents()) {
                var result = findPane(child, title);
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

    /** Copies the fixture grammar to a scratch directory. */
    private Path copyGrammar() throws IOException {
        var tmp = this.tmp;
        assert tmp != null; // injected by JUnit
        Path result = tmp.resolve("leader-election.gps");
        FileUtils.copyDirectory(new File(GRAMMAR), result.toFile(), false);
        return result;
    }

    /** Scratch directory for the grammar copy. */
    @TempDir
    private @Nullable Path tmp;
}
