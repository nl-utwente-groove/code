/*
 * GROOVE: GRaphs for Object Oriented VErification Copyright 2003--2023
 * University of Twente
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy of
 * the License at http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 *
 * $Id$
 */
package nl.utwente.groove.test.rule;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.io.IOException;
import java.util.Set;
import java.util.TreeSet;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.Test;

import nl.utwente.groove.explore.Exploration;
import nl.utwente.groove.explore.ExploreType;
import nl.utwente.groove.explore.config.ExploreConfig;
import nl.utwente.groove.explore.config.ExploreTypeConverter;
import nl.utwente.groove.grammar.host.HostEdge;
import nl.utwente.groove.grammar.host.HostGraph;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.io.store.SystemStore;
import nl.utwente.groove.lts.GTS;
import nl.utwente.groove.lts.RuleTransition;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests the effect of rules that merge nodes, on fixtures under
 * {@code junit/transform}.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public class MergerTest {
    /**
     * A merger redirects the edges of the node that goes to the node that
     * stays. Such an edge is to be in the result also if it then coincides
     * with an edge of the node that stays that the rule erases: one of the
     * two is preserved, whichever node it was at.
     * <p>
     * In the grammar, every rule merges a node {@code x} into a node
     * {@code y} with the same edge to a third node, one of which the rule
     * erases. In {@code superReads} the node {@code x} has a supertype of the
     * type of {@code y}, and it is the edge of {@code y} that is erased; in
     * {@code superCreates} moreover the edge of {@code x} is created. In
     * {@code equalReads} and {@code equalErases} the nodes have the same
     * type, and the erased edge is that of {@code y}, respectively of
     * {@code x}. The start graph has three such nodes, each with an
     * {@code a}-edge and one of them with a {@code b}-edge: after any of the
     * rules, two {@code a}-edges and the {@code b}-edge are left. The
     * grammar has simple graphs; with parallel edges, a redirected edge
     * coincides with no other.
     */
    @Test
    public void testRedirectedOntoErased() {
        GTS gts = explore("transform/mergerErasure");
        HostGraph start = gts.startState().getGraph();
        assertEquals(4, start.nodeCount());
        Set<String> rules = new TreeSet<>();
        Set<String> wrong = new TreeSet<>();
        for (RuleTransition trans : gts.startState().getRuleTransitions()) {
            // the graph of the target state is that of the application
            // up to isomorphism, which is all that is tested here
            HostGraph graph = trans.target().getGraph();
            if (graph.nodeCount() == start.nodeCount()) {
                // the rule was matched non-injectively: nothing was merged
                continue;
            }
            String rule = trans.getEvent().getAction().getQualName().toString();
            rules.add(rule);
            assertEquals(rule, 3, graph.nodeCount());
            if (count(graph, "a") != 2 || count(graph, "b") != 1) {
                wrong.add(rule);
            }
        }
        assertEquals(Set.of("equalErases", "equalReads", "superCreates", "superReads"), rules);
        assertTrue("Rules that lost an edge: " + wrong, wrong.isEmpty());
    }

    /** Returns the number of edges of a graph with a given label. */
    private int count(HostGraph graph, String label) {
        int result = 0;
        for (HostEdge edge : graph.edgeSet()) {
            if (edge.label().text().equals(label)) {
                result++;
            }
        }
        return result;
    }

    /** Explores a given grammar under the {@code junit} directory, and
     * returns the resulting GTS. */
    private GTS explore(String grammar) {
        try {
            GrammarModel ggModel = SystemStore.newGrammar(new File("junit/" + grammar + ".gps"));
            GTS gts = new GTS(ggModel.toGrammar());
            ExploreType exploreType = ExploreTypeConverter.toExploreType(ExploreConfig.parse(""));
            Exploration exploration = exploreType.newExploration(gts, null).play();
            assertFalse(exploration.isInterrupted());
            return gts;
        } catch (IOException | FormatException exc) {
            fail(exc.toString());
            throw new IllegalStateException(); // unreachable
        }
    }
}
