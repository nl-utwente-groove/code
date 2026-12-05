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
 * express or implied. See the License for the specific
 * language governing permissions and limitations under the License.
 *
 * $Id$
 */
package nl.utwente.groove.test.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.fail;

import java.io.File;
import java.io.IOException;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.Test;

import nl.utwente.groove.explore.Exploration;
import nl.utwente.groove.explore.ExploreType;
import nl.utwente.groove.explore.config.ExploreConfig;
import nl.utwente.groove.explore.config.ExploreTypeConverter;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.grammar.model.ResourceKind;
import nl.utwente.groove.io.store.SystemStore;
import nl.utwente.groove.lts.GTS;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests that a state takes over the matches of its parent per call and not
 * per rule. A state whose incoming step leaves the control position and the
 * bindings as they were, and whose incoming rule cannot disable a rule
 * {@code r}, takes the parent's transitions as the matches of a call of
 * {@code r}, without a search. Only the transitions of that same call qualify:
 * a call of {@code r} with other arguments has other matches.
 * <p>
 * In the fixture grammar, rule {@code r} has an integer in-parameter and
 * matches for the value 2 only; it sets a flag, so that it neither enables
 * nor disables itself or the rule {@code s}, which sets another flag. The
 * graphs are simple, so that setting a flag for the second time changes
 * nothing and the state space is the diamond of the two flags. Formerly, under
 * {@code try r(1); else choice r(2); or s;} in a loop, a successor state took
 * the parent's {@code r(2)}-transition as a match of {@code r(1)}; the first
 * attempt then counted as a success, and {@code s} was never tried.
 * <p>
 * Every program is explored breadth-first, where a state is matched after its
 * parent is closed and so reuses its matches, and depth-first, where it is
 * matched before.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public class CallReuseTest {
    /** Location of the fixture grammar. */
    static public final String GRAMMAR = "junit/control/callReuse.gps";

    /** Without a failing first attempt both calls are tried in every state:
     * the base line for the other programs. */
    @Test
    public void testPlainChoice() {
        testCounts("plainChoice", 4, 8);
    }

    /** The parent's transitions for {@code r(2)} are not matches of
     * {@code r(1)}: the second attempt is made in every state. */
    @Test
    public void testElseChoice() {
        testCounts("elseChoice", 4, 8);
    }

    /** As {@link #testElseChoice()}, with the calls of {@code r} wrapped in a
     * function: the rule calls are equal then, and only the function calls
     * around them tell the two attempts apart. */
    @Test
    public void testElseChoiceFunction() {
        testCounts("elseChoiceFunction", 4, 8);
    }

    /** A call that the parent did not try has to be searched for, also if
     * the parent tried an equal rule call inside another function call: here
     * {@code f(2)} is reached only in the successor, after {@code once} has
     * disabled itself. */
    @Test
    public void testUntriedFunction() {
        testCounts("untriedFunction", 3, 3);
    }

    /** Explores the fixture grammar under a given control program, both
     * breadth-first and depth-first, and tests the state and transition
     * counts. */
    private void testCounts(String control, int stateCount, int transCount) {
        for (String config : CONFIGS) {
            GTS gts = explore(control, config);
            String message = String.format("Program %s, exploration '%s'", control, config);
            assertEquals(message, stateCount, gts.getStateCount());
            assertEquals(message, transCount, gts.getTransitionCount());
        }
    }

    /** Explores the fixture grammar under a given control program
     * and exploration configuration, and returns the resulting GTS. */
    private GTS explore(String control, String config) {
        try {
            GrammarModel ggModel = SystemStore.newGrammar(new File(GRAMMAR));
            ggModel.setLocalActiveNames(ResourceKind.CONTROL, QualName.name(control));
            GTS gts = new GTS(ggModel.toGrammar());
            ExploreType exploreType = ExploreTypeConverter.toExploreType(ExploreConfig.parse(config));
            Exploration exploration = exploreType.newExploration(gts, null).play();
            assertFalse(exploration.isInterrupted());
            return gts;
        } catch (IOException | FormatException exc) {
            fail(exc.toString());
            throw new IllegalStateException(); // unreachable
        }
    }

    /** The exploration configurations under which every program is run. */
    static private final String[] CONFIGS = {"", "next=newest"};
}
