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
 */
package nl.utwente.groove.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.grammar.aspect.AspectEdge;
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.graph.plain.PlainGraph;
import nl.utwente.groove.gui.view.AspectGraphViewController;
import nl.utwente.groove.gui.view.ParallelEdges;
import nl.utwente.groove.gui.view.ViewEdge;
import nl.utwente.groove.io.Groove;
import nl.utwente.groove.util.AIGenerated;

/**
 * Regression test for the sides on which parallel edges are drawn (gh #947): these
 * follow the order of the edges in the graph, every time the graph is loaded.
 * The JGraph backend used to connect the edges in the order of their identity
 * hash codes, which differs from one load to the next.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
@NonNullByDefault
public class ParallelEdgeOrderTest {
    /** Any grammar will do: it only serves to set up the view. */
    private static final String GRAMMAR = "junit/samples/mergers.gps";
    /** Labels with different aspects, so that no two edges share a cell. */
    private static final List<String> LABELS
        = List.of("use", "new:create", "del:erase", "not:forbid", "rem:remark");
    /** The number of times the graph is loaded. With an arbitrary order of the five
     * edges, each load has a chance of 1 in 120 of getting them right. */
    private static final int LOAD_COUNT = 10;

    /** The ranks of parallel edges follow the order of the edges in the graph. */
    @Test
    void ranksFollowGraphOrder() throws IOException {
        GrammarModel grammar = Groove.loadGrammar(GRAMMAR);
        AspectGraph graph = createGraph();
        List<AspectEdge> expected = new ArrayList<>(graph.edgeSet());
        assertEquals(LABELS.size(), expected.size());
        for (int i = 0; i < LOAD_COUNT; i++) {
            assertEquals(expected, loadByRank(grammar, graph), "load " + i);
        }
    }

    /** Creates a rule graph with parallel edges between two nodes. */
    private AspectGraph createGraph() {
        var plain = new PlainGraph("parallel", GraphRole.RULE);
        var source = plain.addNode();
        var target = plain.addNode();
        LABELS.forEach(l -> plain.addEdge(source, l, target));
        var result = AspectGraph.newInstance(plain);
        assertFalse(result.hasErrors());
        return result;
    }

    /** Loads a graph into a fresh headless canvas, and returns its edges in the
     * order of the rank of their cells. */
    private List<AspectEdge> loadByRank(GrammarModel grammar, AspectGraph graph) {
        var controller = new AspectGraphViewController(null, graph.getRole(), false);
        controller.setGrammar(grammar);
        var model = controller.getCanvas().newViewModel();
        model.loadGraph(graph);
        List<ViewEdge<?>> cells = new ArrayList<>();
        for (var cell : model.getCells()) {
            if (cell instanceof ViewEdge<?> edge) {
                cells.add(edge);
            }
        }
        cells.sort((c1, c2) -> Integer.compare(ParallelEdges.rank(c1), ParallelEdges.rank(c2)));
        List<AspectEdge> result = new ArrayList<>();
        for (var cell : cells) {
            for (var edge : cell.getEdges()) {
                result.add((AspectEdge) edge);
            }
        }
        return result;
    }
}
