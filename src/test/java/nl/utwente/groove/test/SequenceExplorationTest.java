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
package nl.utwente.groove.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.algebra.AlgebraFamily;
import nl.utwente.groove.explore.ExploreType;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.io.Groove;
import nl.utwente.groove.lts.GTS;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;

/**
 * Tests the exploration of a grammar with a sequence-valued attribute (gh #942):
 * the fixture {@code junit/rules/sequences}, which has a type graph declaring an
 * {@code intseq} attribute and rules that extend, change and inspect its value.
 * The rules as such are tested by {@code RuleApplicationTest}; this test is about
 * sequence values as part of the states of a transition system.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public class SequenceExplorationTest {
    /** Location of the fixture grammar. */
    private static final String GRAMMAR = "junit/rules/sequences";
    /** Name of the start graph to explore from: a buffer with the empty sequence. */
    private static final String START = "push-0";
    /** The number of states of the full state space. */
    private static final int STATE_COUNT = 351;
    /** The number of transitions of the full state space. */
    private static final int TRANSITION_COUNT = 1851;

    /**
     * The state space under the default family is finite and of the pinned size:
     * states that hold equal sequences are recognised as the same state.
     * A second run gives the same result.
     */
    @Test
    public void testDefaultFamily() throws Exception {
        for (int run = 0; run < 2; run++) {
            GTS gts = explore(AlgebraFamily.DEFAULT);
            assertFalse(gts.hasErrors());
            assertEquals(STATE_COUNT, gts.nodeCount());
            assertEquals(TRANSITION_COUNT, gts.edgeCount());
        }
    }

    /** The big family computes with other values and gives the same state space. */
    @Test
    public void testBigFamily() throws Exception {
        GTS gts = explore(AlgebraFamily.BIG);
        assertFalse(gts.hasErrors());
        assertEquals(STATE_COUNT, gts.nodeCount());
        assertEquals(TRANSITION_COUNT, gts.edgeCount());
    }

    /**
     * Under the point family all sequences are one value, so that the state space
     * is a quotient of the one above.
     */
    @Test
    public void testPointFamily() throws Exception {
        GTS gts = explore(AlgebraFamily.POINT);
        assertFalse(gts.hasErrors());
        assertTrue(gts.nodeCount() < STATE_COUNT, () -> "State count " + gts.nodeCount());
    }

    /** Explores the fixture grammar under a given algebra family and returns the state space. */
    private GTS explore(AlgebraFamily family) throws Exception {
        GrammarModel grammarModel = Groove.loadGrammar(GRAMMAR);
        var properties = grammarModel.getProperties().clone();
        properties.setAlgebraFamily(family);
        grammarModel.setProperties(properties);
        var hostModel = grammarModel.getHostModel(QualName.name(START));
        assert hostModel != null; // the start graph is part of the fixture
        grammarModel.setStartGraph(hostModel.getSource());
        GTS gts = new GTS(grammarModel.toGrammar());
        var exploration = ExploreType.getDefault().newExploration(gts, null).play();
        assertFalse(exploration.isHalted(), () -> exploration.getLastMessage());
        return gts;
    }
}
