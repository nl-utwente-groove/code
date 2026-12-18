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
package nl.utwente.groove.test.grammar;

import static nl.utwente.groove.test.grammar.UserTypeFixture.edge;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

import javax.swing.SwingUtilities;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.gui.view.AspectGraphViewController;
import nl.utwente.groove.gui.view.AspectViewVertex;
import nl.utwente.groove.gui.view.GraphCanvas;
import nl.utwente.groove.util.AIGenerated;

/**
 * Tests that the tool tip of a node in a graph view says what can be done with
 * the user values that the node holds or declares (gh #945): one line per
 * user type or user interface, the summary of its operations.
 * The views are made without a tool, so this test does not need a display.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
@NonNullByDefault
public class UserOperationToolTipTest {
    /** Detaches the canvases that the test made from the display options,
     * and unloads the user classes. */
    @AfterEach
    void tearDown() throws Exception {
        SwingUtilities.invokeAndWait(() -> this.canvases.forEach(GraphCanvas::removeListeners));
        this.canvases.clear();
        UserTypeFixture.unloadUserClasses();
    }

    /** The canvases made by the test. */
    private final List<GraphCanvas<?>> canvases = new ArrayList<>();

    /** The node type of a type graph has the summaries of the declared user types
     * of its fields, each once.
     */
    @Test
    void typeGraph() throws IOException {
        var grammar = UserTypeFixture.newGrammar();
        var toolTip = toolTipOfA(load(grammar, GraphRole.TYPE, UserTypeFixture.typeGraph()));
        for (var name : List
            .of("UserTypeStack", "UserTypeQueue", "UserContainer", "UserTypeCounter")) {
            var summary = summary(name);
            assertEquals(1, count(toolTip, summary), () -> name + " in " + toolTip);
        }
    }

    /** A node of a host graph that holds a user value by an assignment has the summary
     * of the type of that value only.
     */
    @Test
    void hostAssignment() throws IOException {
        var grammar = UserTypeFixture.newGrammar();
        var host = UserTypeFixture
            .graph(grammar, GraphRole.HOST, edge("a", "let:s = UserTypeStack(\"s\",1,2)", "a"));
        var toolTip = toolTipOfA(load(grammar, GraphRole.HOST, host));
        assertTrue(toolTip.contains(summary("UserTypeStack")), toolTip);
        assertFalse(toolTip.contains(summary("UserTypeQueue")), toolTip);
        assertFalse(toolTip.contains(summary("UserTypeCounter")), toolTip);
    }

    /** A value node of a host graph gives the summary of the type of its value. */
    @Test
    void hostValueNode() throws IOException {
        var grammar = UserTypeFixture.newGrammar();
        var host = UserTypeFixture
            .graph(grammar, GraphRole.HOST, edge("a", "s", "x"),
                   edge("x", "user:UserTypeStack(\"s\",1)", "x"));
        var toolTips = toolTips(load(grammar, GraphRole.HOST, host));
        var summary = summary("UserTypeStack");
        assertTrue(toolTips.values().stream().anyMatch(t -> t.contains(summary)),
                   toolTips::toString);
    }

    /** A variable node of a rule declared with a user interface gives the summary
     * of that interface.
     */
    @Test
    void ruleDeclaredVariable() throws IOException {
        var grammar = UserTypeFixture.newGrammar();
        var rule = UserTypeFixture
            .graph(grammar, GraphRole.RULE, edge("x", "user=UserContainer:", "x"),
                   edge("a", "c", "x"));
        var toolTips = toolTips(load(grammar, GraphRole.RULE, rule));
        var summary = summary("UserContainer");
        assertTrue(toolTips.values().stream().anyMatch(t -> t.contains(summary)),
                   toolTips::toString);
    }

    /** A node of a rule that assigns a field gets the summary of what is known
     * of the assigned value.
     */
    @Test
    void ruleAssignment() throws IOException {
        var grammar = UserTypeFixture.newGrammar();
        var rule = UserTypeFixture.graph(grammar, GraphRole.RULE, edge("a", "let:u = c", "a"));
        var toolTip = toolTipOfA(load(grammar, GraphRole.RULE, rule));
        assertTrue(toolTip.contains(summary("UserContainer")), toolTip);
    }

    /** A node without user value has no summary. */
    @Test
    void noUserValue() throws IOException {
        var grammar = UserTypeFixture.newGrammar();
        var host = UserTypeFixture
            .graph(grammar, GraphRole.HOST, edge("a", "flag:f", "a"), edge("a", "next", "b"),
                   edge("b", "type:A", "b"));
        var toolTips = toolTips(load(grammar, GraphRole.HOST, host));
        assertFalse(toolTips.isEmpty());
        assertTrue(toolTips.values().stream().noneMatch(t -> t.contains(OPERATIONS_OF)),
                   toolTips::toString);
        // the tool tips are descriptions, not errors that would replace them
        assertTrue(toolTips.values().stream().noneMatch(t -> t.contains("rror")),
                   toolTips::toString);
    }

    /** Without user classes, no node has a summary. */
    @Test
    void unloaded() throws IOException {
        var grammar = UserTypeFixture.newGrammar();
        var host = UserTypeFixture
            .graph(grammar, GraphRole.HOST, edge("a", "let:s = UserTypeStack(\"s\",1,2)", "a"));
        var type = UserTypeFixture.typeGraph();
        UserTypeFixture.unloadUserClasses();
        var toolTips = toolTips(load(grammar, GraphRole.HOST, host));
        toolTips.putAll(toolTips(load(grammar, GraphRole.TYPE, type)));
        assertFalse(toolTips.isEmpty());
        assertTrue(toolTips.values().stream().noneMatch(t -> t.contains(OPERATIONS_OF)),
                   toolTips::toString);
    }

    /** Loads a graph into a view without context, and returns the vertices of the view. */
    private List<AspectViewVertex> load(GrammarModel grammar, GraphRole role, AspectGraph graph) {
        var controller = new AspectGraphViewController(null, role, false);
        controller.setGrammar(grammar);
        var canvas = controller.getCanvas();
        this.canvases.add(canvas);
        var model = canvas.newViewModel();
        model.loadGraph(graph);
        var result = new ArrayList<AspectViewVertex>();
        for (var cell : model.getCells()) {
            if (cell instanceof AspectViewVertex vertex) {
                result.add(vertex);
            }
        }
        return result;
    }

    /** Returns the tool tips of given vertices, by the number of their node. */
    private TreeMap<Integer,String> toolTips(List<AspectViewVertex> vertices) {
        var result = new TreeMap<Integer,String>();
        for (var vertex : vertices) {
            result.put(vertex.getNode().getNumber(), vertex.getToolTipText());
        }
        return result;
    }

    /** Returns the tool tip of the vertex of node {@code a}, which the fixture
     * creates first and so has the lowest number. */
    private String toolTipOfA(List<AspectViewVertex> vertices) {
        var first = toolTips(vertices).firstEntry();
        if (first == null) {
            throw new AssertionError("No vertices");
        }
        return first.getValue();
    }

    /** Returns the summary of the user class of a given name, which must have one. */
    private String summary(String name) {
        var entry = UserSignature.getCatalog().getEntry(name);
        var result = entry == null
            ? null
            : entry.getSummary();
        if (result == null) {
            throw new AssertionError("No summary for " + name);
        }
        return result;
    }

    /** Returns the number of occurrences of a text in another. */
    private int count(String text, String part) {
        int result = 0;
        for (int i = text.indexOf(part); i >= 0; i = text.indexOf(part, i + 1)) {
            result++;
        }
        return result;
    }

    /** Start of every summary. */
    private static final String OPERATIONS_OF = "Operations of";
}
