/* GROOVE: GRaphs for Object Oriented VErification
 * Copyright 2003--2026 University of Twente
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
package nl.utwente.groove.test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.GraphicsEnvironment;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.annotation.UserDisplay;
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.gui.dialog.GraphPreviewDialog;
import nl.utwente.groove.gui.view.AspectGraphViewController;
import nl.utwente.groove.gui.view.AspectViewVertex;
import nl.utwente.groove.gui.view.GraphCanvas;
import nl.utwente.groove.gui.view.GraphViewModel;
import nl.utwente.groove.io.Groove;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.line.StringFormat;

/**
 * Asserts that a graph view outside any tool, as the imager and the viewer have,
 * shows a user value by its custom display string (see {@link UserDisplay}, gh #948)
 * with the constructor term in the tooltip of the node, unless the view is an editor.
 * Uses the user-display sample, whose start graph has a single node with
 * a user value that has a display string and one of which the display method fails.
 * The corresponding behaviour of the simulator is tested by
 * {@code nl.utwente.groove.test.gui.UserDisplayGuiTest}.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-11")
@NonNullByDefault
public class UserDisplayViewTest {
    /** Location of the fixture grammar. */
    private static final String GRAMMAR = "junit/samples/user-display.gps";
    /** Name of the file of the start graph of the fixture grammar. */
    private static final String START_GRAPH = "start.gst";
    /** Display string of the user value in the start graph. */
    private static final String DISPLAY = "walk <x/y>";
    /** Start of the constructor term of the user value in the start graph. */
    private static final String TERM = "UserTypeDisplay(";
    /** Start of the constructor term of the user value of which the display method fails. */
    private static final String FAILING_TERM = "UserTypeDisplayFailing(";

    /**
     * Detaches the canvases that the test made from the display options.
     * A canvas without context registers with the global options, which outlive
     * the test: a later test that changes an option would refresh the canvas, and
     * with it the user values of this fixture, when their classes are no longer loaded.
     */
    @AfterEach
    void detachCanvases() throws Exception {
        SwingUtilities.invokeAndWait(() -> this.canvases.forEach(GraphCanvas::removeListeners));
        this.canvases.clear();
    }

    /** The canvases made by the test. */
    private final List<GraphCanvas<?>> canvases = new ArrayList<>();

    /** A view without context must show the display string, with the term in the tooltip. */
    @Test
    void viewShowsDisplayString() throws IOException {
        var vertex = loadVertex(false);
        String label = getLabel(vertex);
        assertTrue(label.contains(DISPLAY), label);
        assertFalse(label.contains(TERM), label);
        // without a display string, the term is shown
        assertTrue(label.contains(FAILING_TERM), label);
        String toolTip = vertex.getToolTipText();
        assertTrue(toolTip.contains(TERM), toolTip);
        assertFalse(toolTip.contains(FAILING_TERM), toolTip);
    }

    /** An editor without context must show the constructor term, in the label only. */
    @Test
    void editorShowsTerm() throws IOException {
        var vertex = loadVertex(true);
        String label = getLabel(vertex);
        assertTrue(label.contains(TERM), label);
        assertFalse(label.contains(DISPLAY), label);
        String toolTip = vertex.getToolTipText();
        assertFalse(toolTip.contains(TERM), toolTip);
    }

    /**
     * The panel in which the viewer shows a graph file of a grammar must show
     * the display string. The panel is made by a dialog, so this needs a display.
     */
    @Test
    void viewerPanelShowsDisplayString() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display");
        GrammarModel grammar = Groove.loadGrammar(GRAMMAR);
        var graph = Groove.loadGraph(new File(GRAMMAR, START_GRAPH));
        var label = new String[1];
        SwingUtilities.invokeAndWait(() -> {
            var canvas = GraphPreviewDialog.createPanel(grammar, graph).getCanvas();
            this.canvases.add(canvas);
            var model = canvas.getViewModel();
            assertNotNull(model);
            label[0] = getLabel(findVertex(model));
        });
        assertTrue(label[0].contains(DISPLAY), label[0]);
        assertFalse(label[0].contains(TERM), label[0]);
    }

    /**
     * Loads the start graph of the fixture grammar into a view without context,
     * and returns the vertex of its single node.
     * @param editing if {@code true}, the view is an editor
     */
    private AspectViewVertex loadVertex(boolean editing) throws IOException {
        GrammarModel grammar = Groove.loadGrammar(GRAMMAR);
        AspectGraph startGraph = grammar.getStartGraphModel().getSource();
        assert startGraph != null; // the fixture grammar has a start graph
        var controller = new AspectGraphViewController(null, GraphRole.HOST, editing);
        controller.setGrammar(grammar);
        var canvas = controller.getCanvas();
        this.canvases.add(canvas);
        var model = canvas.newViewModel();
        model.loadGraph(startGraph);
        return findVertex(model);
    }

    /** Returns the vertex of the single node of the graph shown by a given view model. */
    private AspectViewVertex findVertex(GraphViewModel<?> model) {
        for (var cell : model.getCells()) {
            if (cell instanceof AspectViewVertex result) {
                return result;
            }
        }
        throw new AssertionError("graph has no node");
    }

    /** Returns the text of the label of a given vertex. */
    private String getLabel(AspectViewVertex vertex) {
        return vertex.getVisuals().getLabel().toString(StringFormat.instance()).toString();
    }
}
