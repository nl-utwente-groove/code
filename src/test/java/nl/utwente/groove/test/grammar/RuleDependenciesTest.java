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
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
 * express or implied. See the License for the specific language governing
 * permissions and limitations under the License.
 *
 * $Id$
 */
package nl.utwente.groove.test.grammar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.io.IOException;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.Test;

import nl.utwente.groove.explore.Exploration;
import nl.utwente.groove.explore.ExploreType;
import nl.utwente.groove.explore.config.ExploreConfig;
import nl.utwente.groove.explore.config.ExploreTypeConverter;
import nl.utwente.groove.grammar.Rule;
import nl.utwente.groove.grammar.RuleDependencies;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.io.store.SystemStore;
import nl.utwente.groove.lts.GTS;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests the static dependencies between rules ({@link RuleDependencies}) on
 * the points where they have to take into account what a rule does to edges
 * that it does not show: merging nodes and the dangling edge check. Each case
 * is tested both on the relation itself and on the state space, which has a
 * transition too many if the exploration relies on a dependency that is
 * missing.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public class RuleDependenciesTest {
    /**
     * Rule {@code merge} merges an {@code A}-node into a {@code B}-node, and
     * rule {@code idle} tests for a {@code B}-node without outgoing {@code x}-edge.
     * The {@code A}-node of the start graph has such an edge, which the rule
     * does not show and which the merge target receives: {@code merge}
     * therefore disables {@code idle}.
     */
    @Test
    public void testMergerRedirectsEdges() {
        GTS gts = explore("merger");
        RuleDependencies dependencies = new RuleDependencies(gts.getGrammar());
        Rule merge = getRule(gts, "merge");
        Rule idle = getRule(gts, "idle");
        assertTrue(dependencies.getDisableds(merge).contains(idle));
        assertEquals(2, gts.nodeCount());
        assertEquals(2, gts.edgeCount());
    }

    /**
     * Under the dangling edge check, rule {@code del} erases an {@code A}-node
     * with its one {@code next}-edge, and rule {@code add} gives that node a
     * second {@code next}-edge: {@code add} therefore disables {@code del},
     * though {@code next} is the edge type that {@code del} erases.
     */
    @Test
    public void testDanglingEdgeDisables() {
        GTS gts = explore("dangling");
        RuleDependencies dependencies = new RuleDependencies(gts.getGrammar());
        Rule del = getRule(gts, "del");
        Rule add = getRule(gts, "add");
        assertTrue(dependencies.getDisableds(add).contains(del));
        assertEquals(3, gts.nodeCount());
        assertEquals(7, gts.edgeCount());
    }

    /**
     * Under the dangling edge check, an erased node takes along the edges
     * that the rule shows and no others. Rule {@code del} therefore disables
     * rule {@code linked}, which tests for the {@code next}-edge that it
     * erases, but not rule {@code idle}, which tests for a {@code C}-node.
     */
    @Test
    public void testDanglingCheckLimitsErasure() {
        GTS gts = explore("dangling");
        RuleDependencies dependencies = new RuleDependencies(gts.getGrammar());
        Rule del = getRule(gts, "del");
        Rule linked = getRule(gts, "linked");
        Rule idle = getRule(gts, "idle");
        assertTrue(dependencies.getDisableds(del).contains(linked));
        assertFalse(dependencies.getDisableds(del).contains(idle));
        assertFalse(dependencies.getEnableds(del).contains(idle));
    }

    /** Returns the rule with a given name in the grammar of a GTS. */
    private Rule getRule(GTS gts, String name) {
        Rule result = gts.getGrammar().getRule(QualName.name(name));
        assertTrue(result != null);
        return result;
    }

    /** Explores a given grammar among the fixtures of this test from its
     * start graph, and returns the resulting GTS. */
    private GTS explore(String grammar) {
        try {
            GrammarModel ggModel
                = SystemStore.newGrammar(new File("junit/dependencies/" + grammar + ".gps"));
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
